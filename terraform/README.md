# PrecisionAuto Terraform Infrastructure (`ap-south-1`)

Provisions an isolated VPC, public subnet, Internet Gateway, route table, Security Group, and an Ubuntu 24.04 `t3.medium` EC2 instance (20 GB encrypted `gp3` EBS). It uses the pre-created least-privilege instance profile `precisionauto-review3-ec2`. On first boot it installs Docker, reads runtime secrets from SSM Parameter Store, pulls the published private Docker Hub images, and starts the Compose stack without building images.

## Security Boundaries
- **Publicly exposed:** Port `80` (Frontend), Port `8080` (API Gateway). Port `22` is opened to `var.admin_cidr` only when an EC2 key pair name is configured; without a key pair, SSH is closed.
- **Private (Docker internal bridge network only):** PostgreSQL 17 (`5432`), `auth-service` (`2004`), `book-service` (`2005`), `record-service` (`2006`), `bill-service` (`2007`), `eureka-server` (`8761`).
- **Runtime secrets:** Before apply, create SecureString parameters under `/precisionauto/review3/`: `POSTGRES_PASSWORD`, `JWT_SECRET`, `INTERNAL_SERVICE_SECRET`, `ADMIN_PASSWORD`, and `DOCKERHUB_TOKEN`. Use 64-character hexadecimal values for the four application secrets and a read-only Docker Hub PAT for the token. Use the default `aws/ssm` KMS key. The EC2 role can read only these five parameter ARNs under `var.ssm_parameter_path`; Terraform does not contain their values.
- **Private image pulls:** Publish all seven `v3.0.0` images to the private repositories under `karthik30633`. Use a read-only Docker Hub access token for `DOCKERHUB_TOKEN`.
- The Compose manifest and PostgreSQL initialization SQL are embedded from the checked-out project files into EC2 user-data; no mutable Git branch or runtime source download is used.

## IAM prerequisites
An IAM administrator must create role and instance profile `precisionauto-review3-ec2` before `terraform plan`:
- Trust policy: allow `ec2.amazonaws.com` to call `sts:AssumeRole`.
- Role policy: allow only `ssm:GetParameter` on the five SecureString parameter ARNs listed above. Use the AWS-managed `aws/ssm` key.
- Terraform references the profile by name, so the `precisionauto` deployer needs only `iam:PassRole` on the role, conditioned on `iam:PassedToService = ec2.amazonaws.com`. It does not need IAM read or role-creation permissions.

## Commands (Non-root SSO profile `precisionauto`)
```powershell
cp terraform.tfvars.example terraform.tfvars
# Set admin_cidr to your own current public IPv4 /32 if you configure an EC2 key pair.
# Ensure the IAM administrator has created the instance profile before planning.
terraform fmt
terraform init
terraform validate
terraform plan
# Create the SSM SecureString parameters before apply.
# Apply only after reviewing the plan and approving the cost.
terraform apply
# Cleanup after demo:
terraform destroy
```
