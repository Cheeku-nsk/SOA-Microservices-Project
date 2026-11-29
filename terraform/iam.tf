data "aws_caller_identity" "current" {}

data "aws_iam_policy_document" "ec2_assume_role" {
  statement {
    actions = ["sts:AssumeRole"]

    principals {
      type        = "Service"
      identifiers = ["ec2.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "precisionauto_ec2" {
  name               = "precisionauto-review3-ec2"
  assume_role_policy = data.aws_iam_policy_document.ec2_assume_role.json

  tags = {
    Name = "precisionauto-review3-ec2"
  }
}

resource "aws_iam_role_policy" "precisionauto_ssm_secrets" {
  name = "precisionauto-review3-read-secrets"
  role = aws_iam_role.precisionauto_ec2.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Action = ["ssm:GetParameter"]
      Resource = [
        for name in [
          "POSTGRES_PASSWORD",
          "JWT_SECRET",
          "INTERNAL_SERVICE_SECRET",
          "ADMIN_PASSWORD",
          "DOCKERHUB_TOKEN"
        ] : "arn:aws:ssm:${var.aws_region}:${data.aws_caller_identity.current.account_id}:parameter${var.ssm_parameter_path}/${name}"
      ]
    }]
  })
}

resource "aws_iam_instance_profile" "precisionauto_ec2" {
  name = "precisionauto-review3-ec2"
  role = aws_iam_role.precisionauto_ec2.name
}
