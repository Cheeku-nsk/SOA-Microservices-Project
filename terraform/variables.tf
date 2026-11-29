variable "aws_region" {
  description = "AWS region for deployment"
  type        = string
  default     = "ap-south-1"
}

variable "aws_profile" {
  description = "Non-root AWS CLI SSO profile name"
  type        = string
  default     = "precisionauto"
}

variable "environment" {
  description = "Deployment environment"
  type        = string
  default     = "review3"
}

variable "instance_type" {
  description = "EC2 instance type sized for 6 Spring Boot microservices + PostgreSQL 17 + Nginx"
  type        = string
  default     = "t3.medium"
}

variable "key_name" {
  description = "Existing AWS EC2 key pair name for SSH access (optional)"
  type        = string
  default     = ""
}

variable "admin_cidr" {
  description = "CIDR block allowed for SSH (port 22) access — restrict to your public IP/32"
  type        = string
  default     = "0.0.0.0/0"
}

variable "dockerhub_username" {
  description = "Docker Hub username hosting PrecisionAuto images"
  type        = string
  default     = "precisionauto"
}

variable "image_tag" {
  description = "Docker image version tag"
  type        = string
  default     = "v3.0.0"
}
