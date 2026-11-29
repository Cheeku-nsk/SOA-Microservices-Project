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
1. Push all seven existing `v3.0.0` images to private Docker Hub repositories under `karthik30633`.
2. Create AWS Systems Manager Parameter Store `SecureString` parameters under `/precisionauto/review3/`: `POSTGRES_PASSWORD`, `JWT_SECRET`, `INTERNAL_SERVICE_SECRET`, `ADMIN_PASSWORD`, and a read-only `DOCKERHUB_TOKEN`. Use 64-character hexadecimal values for the four application secrets and a read-only Docker Hub PAT for the token. Use the default `aws/ssm` KMS key. Never put secret values in Terraform variables, user-data, Git, or chat.
3. Have an IAM administrator create role and instance profile `precisionauto-review3-ec2` with EC2 trust and `ssm:GetParameter` access only to those five parameter ARNs. Give the `precisionauto` deployer only `iam:GetInstanceProfile` and `iam:PassRole` for that profile/role, with `iam:PassRole` conditioned to EC2. Do not grant role creation or AdministratorAccess.
4. Provision the VPC, subnet, IGW, Security Group, and `t3.medium` EC2 via Terraform (`terraform/`):
   ```powershell
   cd terraform
   terraform init
   terraform plan
   # Review the plan and cost, then obtain explicit approval before applying.
   terraform apply
   ```
   On first boot, the instance reads the SecureString parameters, writes the checked-out Compose manifest and database initialization SQL, pulls the existing private images, and starts the stack without rebuilding.
5. Verify all eight containers and the frontend/API Gateway URLs before demonstrating. The current Terraform outputs use HTTP; do not send real credentials until HTTPS is configured.
6. **Cleanup after demonstration:**
   ```powershell
   cd terraform && terraform destroy
   ```
