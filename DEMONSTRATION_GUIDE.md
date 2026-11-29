# PrecisionAuto Care — Review 3 Demonstration Guide

1. **GitHub Repository:** `https://github.com/Cheeku-nsk/SOA-Backend-Project`
2. **Architecture & Service Discovery:** Open Eureka (`http://localhost:8761`) or `docker compose ps` showing `precisionauto-eureka`, `auth`, `booking`, `records`, `billing`, `api-gateway`, `frontend`, `postgres`.
3. **AWS Infrastructure (Terraform):** Show `terraform/` VPC, Subnet, IGW, Security Group (`80`, `8080`, restricted `22`; PostgreSQL `5432` & internal ports private), and `t3.medium` EC2 (`ap-south-1`).
4. **End-to-End Customer → Technician → Billing Workflow:**
   - Register/Login Customer → Add Vehicle (with `currentMileage`) → Check Smart Maintenance Recommendations (`POST /maintenance/recommendations` / **Smart Maintenance** tab) → Book Recommended Service → Technician Login & Mark `IN_PROGRESS` → `COMPLETED` → Auto-generated Invoice & PDF → Re-run Smart Maintenance to show updated history.
5. **PostgreSQL & Automated Tests:** Show pgAdmin queries ([PGADMIN_VERIFICATION.md](PGADMIN_VERIFICATION.md)) and Maven `clean verify` + JaCoCo reports ([TESTING_REPORT.md](TESTING_REPORT.md)).
