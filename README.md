# PrecisionAuto Care — SOA Microservices Automotive Service Platform

PrecisionAuto Care is a full-stack Spring Boot 4 / Spring Cloud 2025 microservices application with Netflix Eureka service discovery, Spring Cloud Gateway WebMVC, PostgreSQL 17 persistence, React + Vite frontend (`Frontend/GaragePro`), Docker Compose orchestration, and Terraform AWS EC2 infrastructure (`ap-south-1`).

## Microservices & Ports

| Component | Service Name | Internal Port | Host / Gateway | Database |
|---|---|---|---|---|
| Discovery Server | `EUREKA-SERVER` | `8761` | `http://localhost:8761` | — |
| API Gateway | `API-GATEWAY` | `8080` | `http://localhost:8089` (local) / `:8080` (cloud) | — |
| Auth Service | `AUTH-SERVICE` | `2004` | `/auth/**` | `precisionauto_auth` |
| Booking Service | `BOOK-SERVICE` | `2005` | `/bookings/**`, `/vehicles/**` | `precisionauto_booking` |
| Records & Maintenance | `RECORD-SERVICE` | `2006` | `/records/**`, `/maintenance/**` | `precisionauto_records` |
| Billing Service | `BILL-SERVICE` | `2007` | `/billing/**` | `precisionauto_billing` |
| Frontend SPA | `GaragePro` | `80` (Nginx) | `http://localhost:3000` (Docker) / `:5173` (dev) | — |

## Key Features
- **JWT Authentication & RBAC:** BCrypt password hashing, HMAC-SHA256 JWT tokens, `CUSTOMER` / `TECHNICIAN` (admin approval workflow) / `ADMIN` roles, dual-layer JWT enforcement (Gateway + every microservice port).
- **Booking & Slot Management:** Bay/slot availability, vehicle registration with mileage tracking, booking creation, updates, cancellation, and status sync.
- **Service Records & Automated Billing:** Technician workflow (`PENDING → IN_PROGRESS → COMPLETED`), automatic idempotent invoice generation, itemized PDF invoice download, admin billing telemetry.
- **Smart Vehicle Maintenance & Cost Estimator:** Configurable rule-based interval & issue-keyword engine integrating vehicle data (`book-service`), maintenance history (`record-service`), and pricing rate cards (`bill-service`).

## Quick Start
- Local Spring Boot: see [LOCAL_SETUP.md](LOCAL_SETUP.md)
- Docker Compose: see [DOCKER_SETUP.md](DOCKER_SETUP.md)
- AWS Cloud (Terraform): see [AWS_DEPLOYMENT.md](AWS_DEPLOYMENT.md) and [TERRAFORM_GUIDE.md](TERRAFORM_GUIDE.md)
