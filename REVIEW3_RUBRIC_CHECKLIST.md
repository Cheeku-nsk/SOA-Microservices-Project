# Review 3 Rubric Checklist

| Rubric | Status | Evidence |
|---|---|---|
| **Phase 0** — Fix `PrecisionAuto-Integration-Tests` Port 8080 Conflict | **VERIFIED** | `PEMHTTPD-x64` identified on `8080`; `spring.main.web-application-type=none` & `server.port=0` configured |
| **Rubric 1** — Complete End-to-End Application | **VERIFIED** | 6 Spring Boot microservices + React SPA + PostgreSQL 17 |
| **Rubric 2** — Smart Vehicle Maintenance & Cost Estimator | **VERIFIED** | `SmartMaintenanceService` + `SmartMaintenanceController` (`/maintenance/**`) + `SmartMaintenance.jsx` |
| **Rubric 3** — Code Quality, Testing & JaCoCo | **VERIFIED** | JUnit 5, Mockito, AssertJ, MockMvc, REST-Assured, JaCoCo 0.8.13 |
| **Rubric 4** — Docker, Terraform & AWS Cloud Deployment | **IN PROGRESS** | Dockerfiles + `docker-compose.yml` + `terraform/` validated; awaiting user approval for AWS IAM SSO assignment, Docker Hub push, and `terraform apply` |
| **Rubric 5** — Documentation, Postman, pgAdmin & GitHub | **IN PROGRESS** | Docs, Postman environments & pgAdmin guide created; Git push awaiting approval |
