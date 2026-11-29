data "aws_ami" "ubuntu_2404" {
  most_recent = true
  owners      = ["099720109477"] # Canonical

  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*"]
  }

  filter {
    name   = "virtualization-type"
    values = ["hvm"]
  }
}

data "aws_iam_instance_profile" "precisionauto_ec2" {
  name = "precisionauto-review3-ec2"
}

resource "aws_vpc" "precisionauto_vpc" {
  cidr_block           = "10.10.0.0/16"
  enable_dns_support   = true
  enable_dns_hostnames = true

  tags = {
    Name = "precisionauto-vpc"
  }
}

resource "aws_internet_gateway" "precisionauto_igw" {
  vpc_id = aws_vpc.precisionauto_vpc.id

  tags = {
    Name = "precisionauto-igw"
  }
}

resource "aws_subnet" "precisionauto_public_subnet" {
  vpc_id                  = aws_vpc.precisionauto_vpc.id
  cidr_block              = "10.10.1.0/24"
  availability_zone       = "${var.aws_region}a"
  map_public_ip_on_launch = true

  tags = {
    Name = "precisionauto-public-subnet"
  }
}

resource "aws_route_table" "precisionauto_public_rt" {
  vpc_id = aws_vpc.precisionauto_vpc.id

  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.precisionauto_igw.id
  }

  tags = {
    Name = "precisionauto-public-rt"
  }
}

resource "aws_route_table_association" "precisionauto_public_rta" {
  subnet_id      = aws_subnet.precisionauto_public_subnet.id
  route_table_id = aws_route_table.precisionauto_public_rt.id
}

resource "aws_security_group" "precisionauto_sg" {
  name        = "precisionauto-ec2-sg"
  description = "Allow public HTTP (80) and API Gateway (8080); optionally allow restricted SSH; keep PostgreSQL and internal services private"
  vpc_id      = aws_vpc.precisionauto_vpc.id

  ingress {
    description = "Frontend HTTP"
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  ingress {
    description = "API Gateway"
    from_port   = 8080
    to_port     = 8080
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  dynamic "ingress" {
    for_each = var.key_name == "" ? [] : [var.admin_cidr]
    content {
      description = "SSH Admin Access"
      from_port   = 22
      to_port     = 22
      protocol    = "tcp"
      cidr_blocks = [ingress.value]
    }
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name = "precisionauto-ec2-sg"
  }
}

resource "aws_instance" "precisionauto_ec2" {
  ami                         = data.aws_ami.ubuntu_2404.id
  instance_type               = var.instance_type
  subnet_id                   = aws_subnet.precisionauto_public_subnet.id
  vpc_security_group_ids      = [aws_security_group.precisionauto_sg.id]
  key_name                    = var.key_name != "" ? var.key_name : null
  associate_public_ip_address = true

  root_block_device {
    volume_size           = 20
    volume_type           = "gp3"
    encrypted             = true
    delete_on_termination = true
  }

  iam_instance_profile = data.aws_iam_instance_profile.precisionauto_ec2.name

  metadata_options {
    http_endpoint               = "enabled"
    http_tokens                 = "required"
    http_put_response_hop_limit = 1
  }

  user_data = templatefile("${path.module}/user-data.sh.tpl", {
    dockerhub_username       = var.dockerhub_username
    image_tag                = var.image_tag
    aws_region               = var.aws_region
    ssm_parameter_path       = var.ssm_parameter_path
    docker_compose_base64    = base64encode(file("${path.module}/../docker-compose.yml"))
    postgres_init_sql_base64 = base64encode(file("${path.module}/../docker/postgres-init/init-dbs.sql"))
  })

  tags = {
    Name = "precisionauto-app-server"
  }
}
