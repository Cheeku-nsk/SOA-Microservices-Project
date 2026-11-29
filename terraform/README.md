# PrecisionAuto Terraform Infrastructure (`ap-south-1`)

Provisions an isolated VPC, public subnet, Internet Gateway, route table, Security Group, and an Ubuntu 24.04 `t3.medium` EC2 instance (20 GB encrypted `gp3` EBS) running Docker & Docker Compose.

## Security Boundaries
- **Publicly exposed:** Port `80` (Frontend + Nginx API proxy), Port `8080` (API Gateway), Port `22` (SSH restricted to `var.admin_cidr`).
- **Private (Docker internal bridge network only):** PostgreSQL 17 (`5432`), `auth-service` (`2004`), `book-service` (`2005`), `record-service` (`2006`), `bill-service` (`2007`), `eureka-server` (`8761`).

## Commands (Non-root SSO profile `precisionauto`)
```powershell
cp terraform.tfvars.example terraform.tfvars
terraform fmt
terraform init
terraform validate
terraform plan
# After approval:
terraform apply
# Cleanup after demo:
terraform destroy
```
