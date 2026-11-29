# AWS Deployment Guide (`ap-south-1` Mumbai)

## Phase 4A — Non-Root IAM Identity Center SSO
Never deploy using root credentials.
1. Assign `PrecisionAutoDeployment` permission set to `precisionauto-deployer` for account `517973841900`.
2. Configure SSO profile `precisionauto`:
   ```powershell
   aws configure sso --profile precisionauto
   aws sso login --profile precisionauto
   aws sts get-caller-identity --profile precisionauto
   ```
3. Clear cached root credentials from `~/.aws/credentials`.

## Phase 4B–4E — Docker Hub & Terraform EC2 Deployment
1. Push tagged images (`v3.0.0`) to Docker Hub.
2. Provision VPC, Subnet, IGW, Security Group, and `t3.medium` EC2 via Terraform (`terraform/`):
   ```powershell
   cd terraform
   terraform init
   terraform plan
   terraform apply
   ```
3. SSH to the EC2 instance, copy `docker-compose.yml`, `docker/postgres-init/init-dbs.sql`, and production `.env`, then run:
   ```bash
   docker compose pull
   docker compose up -d
   docker compose ps
   ```
4. **Cleanup after demonstration:**
   ```powershell
   cd terraform && terraform destroy
   ```
