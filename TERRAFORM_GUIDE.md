# Terraform Deployment & Cost Guide

## Estimated AWS Monthly / Demo Cost (`ap-south-1` Mumbai)
> **Note:** AWS hosting is **not** free; `t3.medium` is outside the 12-month `t2.micro`/`t3.micro` free tier.

| Resource | Specification | Est. Hourly / Monthly | 48-Hour Demo Est. |
|---|---|---|---|
| EC2 `t3.medium` | 2 vCPU, 4 GB RAM (Linux) | ~$0.0448/hr (~$32.70/mo) | ~$2.15 |
| EBS `gp3` Storage | 20 GB encrypted | ~$0.0912/GB-mo (~$1.82/mo) | ~$0.12 |
| Public IPv4 Address | 1 in-use IPv4 | ~$0.005/hr (~$3.60/mo) | ~$0.24 |
| Data Transfer Out | ~1–5 GB | ~$0.109/GB after free tier | ~$0.10–$0.50 |
| **Total Estimate** | | **~$38.12 / month** | **~$2.60 – $3.00** |

## Execution Sequence
1. Authenticate via non-root SSO profile: `aws sso login --profile precisionauto`
2. Verify identity: `aws sts get-caller-identity --profile precisionauto`
3. Configure `terraform/terraform.tfvars` from `terraform.tfvars.example`
4. Run `terraform init`, `terraform validate`, `terraform plan`
5. Obtain explicit approval before `terraform apply`
6. After demonstration, destroy all billable resources: `terraform destroy`
