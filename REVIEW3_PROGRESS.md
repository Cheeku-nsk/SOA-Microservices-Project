# PrecisionAuto Review 3 — Progress Tracker

**Updated:** 2026-11-29 — continuation checks

## Completed
- [x] **Phase 0:** `PEMHTTPD-x64` identified on `8080`; `PrecisionAuto-Integration-Tests` configured with `spring.main.web-application-type=none` and `server.port=0`.
- [x] **Rubric 1 & 2:** Implemented Smart Vehicle Maintenance Recommendation & Cost Estimation (`record-service`, `book-service` mileage, `bill-service` `/billing/pricing`, `API-GATEWAY` `/maintenance/**`, `Frontend/GaragePro/src/components/dashboard/SmartMaintenance.jsx`).
- [x] **Rubric 3:** 115/115 backend unit/controller/security/repo tests passed (`mvn clean verify`), Frontend lint & build passed, 78/81 integration tests passed against Docker Compose (only 3 direct-port checks refused as expected since internal ports `2004-2007` are private in Docker).
- [x] **Phase 4B:** Multi-stage Dockerfiles + `docker-compose.yml` + `.dockerignore` + `.env.example` + `init-dbs.sql`; all 8 containers running & `(healthy)`.
- [x] **Phase 4D (prep):** `terraform/` created, `terraform fmt`, `terraform init -backend=false`, `terraform validate` passed.
- [x] **Rubric 5 (docs):** Created `README.md`, `ARCHITECTURE.md`, `API_DOCUMENTATION.md`, `LOCAL_SETUP.md`, `DOCKER_SETUP.md`, `AWS_DEPLOYMENT.md`, `TERRAFORM_GUIDE.md`, `DATABASE_DOCUMENTATION.md`, `TESTING_REPORT.md`, `DEMONSTRATION_GUIDE.md`, `CONTRIBUTIONS.md`, `REVIEW3_RUBRIC_CHECKLIST.md`, `PGADMIN_VERIFICATION.md`, and Postman environments (`Local`, `Docker`, `Cloud`).
- [x] **GitHub publishing:** `gh` auth is valid; canonical remote is `Cheeku-nsk/SOA-Microservices-Project`. Local `main` and remote `main` both point to `faccf22` (verified). Two untracked audit outputs (`build_report.txt`, `project_structure.txt`) were left untouched and excluded.
- [x] **AWS Identity Center discovery:** `precisionauto-deployer` and `PrecisionAutoDeployment` exist; the permission set is provisioned and assigned to that user for account `517973841900`. No IAM change is currently needed.

## Current Blockers / Next Steps
- [ ] **Docker verification / Hub publishing:** Docker Hub username `karthik30633` and approval to push to private repositories are received. The user reports `docker info` returns a server version in their terminal, but Docker CLI requests from this session still hang for over 30 seconds; `com.docker.service` is stopped. Images, Compose health, network integration tests, image scan, tagging, login status and pushes remain unverified.
- [x] **AWS authentication:** `precisionauto` SSO login/MFA verified as `precisionauto-deployer` through the existing `PrecisionAutoDeployment` permission set. Cached root login credentials for the default profile were cleared; the `precisionauto` profile still works.
- [ ] **AWS cost review:** Cost Explorer, Budgets, and `pricing:GetProducts` access are denied for the deployer. Read-only EC2 inventory across enabled regions found no instances in `ap-south-1`, but found an existing running `t3.micro` (`i-0fb35b58bf618358`) in `eu-north-1`, with an 8 GiB gp3 volume and public IPv4; this may contribute to costs but cannot be attributed without billing data. Other service inventory APIs were denied. `t3.medium` is 2 vCPU / 4 GiB; Docker runtime usage is still unavailable from this session. Verify actual usage, credits, and payable charges in the AWS Console before deployment.
- [ ] **Terraform:** Review deployment bootstrap and image references, run `fmt -check`, `init`, `validate`, and `plan` with `precisionauto`, then obtain explicit apply approval. No apply has been run.
- [ ] **Security notice:** The already-public GitHub history contains literal password/JWT-like values in an older `.env.example`. The current template is sanitized; preserve history/no-force-push means older values remain in history. Rotate them if they were ever used.
