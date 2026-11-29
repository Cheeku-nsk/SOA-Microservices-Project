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
  default     = "127.0.0.1/32"

  validation {
    condition     = can(cidrhost(var.admin_cidr, 0)) && endswith(var.admin_cidr, "/32") && !strcontains(var.admin_cidr, ":")
    error_message = "admin_cidr must be a single IPv4 address with a /32 mask."
  }
}

variable "ssm_parameter_path" {
  description = "Prefix for SecureString parameters read by the EC2 instance"
  type        = string
  default     = "/precisionauto/review3"

  validation {
    condition     = can(regex("^/[A-Za-z0-9_.-]+(/[A-Za-z0-9_.-]+)*$", var.ssm_parameter_path))
    error_message = "ssm_parameter_path must contain only alphanumeric, underscore, dot, or hyphen path segments."
  }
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
