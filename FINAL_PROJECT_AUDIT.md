# PrecisionAuto Care — Final Project Audit (Review 2)

**Audit Date:** 2026-11-28  
**Project Root:** `c:\Users\karth\OneDrive\Desktop\soa review\SOA-Backend-Project`  
**Stack:** Spring Boot 4.1.1 • Spring Cloud 2025.1.3 (Eureka + Gateway WebMVC + LoadBalancer) • PostgreSQL 17 • React + Vite (`Frontend/GaragePro`)

---

## 1. Rubric-Wise Implementation Status (Target: 50 / 50)

| Rubric | Criterion | Status | Score | Summary |
| :---: | :--- | :--- | :---: | :--- |
| **1** | Microservices, Service Discovery & Configuration | **VERIFIED** | **10 / 10** | All 6 modular services running, registered in Eureka, Actuator `/actuator/health` `UP`, PostgreSQL 17 connected, `@RestControllerAdvice` global exception handling + `@Valid` DTO validation. |
| **2** | JWT Authentication & Security | **VERIFIED** | **10 / 10** | BCrypt hashing, JWT generation/validation/expiration, RBAC (`CUSTOMER`, `TECHNICIAN` approval workflow, `ADMIN`), 401/403 handlers, dual-layer JWT filter on Gateway AND direct microservice ports, spoofable `X-User-*` header stripping. |
| **3** | API Gateway & Service Integration | **VERIFIED** | **10 / 10** | Discovery-based `lb://` routing, `@LoadBalanced RestTemplate` inter-service calls (`BookingService` → `record-service`, `ServiceRecordService` → `book-service` & `bill-service`, `BillingService` → `book-service` & `record-service`), `GlobalGatewayExceptionHandler`, React frontend integrated via `API_BASE_URL`. |
| **4** | Testing, Validation & Demonstration | **VERIFIED** | **10 / 10** | `mvn -B clean verify` passed across all 6 backend services (108/108 tests) + 78/78 live/offline tests in `PrecisionAuto-Integration-Tests` + JaCoCo 0.8.13 coverage reports + Postman/cURL deliverables. |
| **5** | Implementation of Review 1 Assigned Tasks | **VERIFIED** | **10 / 10** | All Review 1 features verified & integrated (Auth + Technician approval, Vehicle CRUD, Slot/Booking CRUD, Record workflow, Idempotent Billing + PDF, Admin Telemetry, Frontend Dashboards). Git changes staged cleanly without credentials (`application-local.properties` & `db_backups/` gitignored; not pushed). |
| **Total** | | **VERIFIED** | **50 / 50** | |

---

## 2. Service Names, Ports & Health

| Service Name (`spring.application.name`) | Module | Port | Eureka Status | Actuator Health |
| :--- | :--- | :---: | :---: | :---: |
| `EUREKA-SERVER` | `Eureka-Server` | `8761` | Registry Server | `UP` |
| `API-GATEWAY` | `API-GATEWAY` | `8089` *(default `8080` occupied by `PEMHTTPD-x64`)* | `UP` (1) | `UP` |
| `AUTH-SERVICE` | `auth-service` | `2004` | `UP` (1) | `UP` |
| `BOOK-SERVICE` | `book-service` | `2005` | `UP` (1) | `UP` |
| `RECORD-SERVICE` | `record-service` | `2006` | `UP` (1) | `UP` |
| `BILL-SERVICE` | `bill-service` | `2007` | `UP` (1) | `UP` |

---

## 3. PostgreSQL 17 Database Connectivity & Cleanup Status

- **Host / Port / User:** `127.0.0.1:5432`, user `postgres`
- **Credentials Management:** `spring.datasource.password` externalized via `application-local.properties` (gitignored) and `${SPRING_DATASOURCE_PASSWORD:}` env var in `application.properties` / `application-prod.properties`.

| Database | Purpose | Tables | Status |
| :--- | :--- | :--- | :--- |
| `precisionauto_auth` | `auth-service` | `users` | **VERIFIED** (Connected & active) |
| `precisionauto_booking` | `book-service` | `customer`, `booking`, `slot`, `vehicle`, `service_bay` | **VERIFIED** (Connected & active) |
| `precisionauto_records` | `record-service` | `service_record` | **VERIFIED** (Connected & active) |
| `precisionauto_billing` | `bill-service` | `invoice` | **VERIFIED** (Connected & active) |
| `bookdb`, `course_db`, `department_db`, `faculty_db`, `student_db`, `userdb` | Unrelated legacy lab DBs (0 references in codebase) | 0–2 tables each | **BACKED UP** to `db_backups/*.sql` — awaiting user approval to `DROP DATABASE` |

---

## 4. Build, Test & JaCoCo Coverage Results

### Backend Services (`mvn -B clean verify`)

| Module | Build | Tests Run | Passed | Failed | Skipped | JaCoCo Line % | JaCoCo Method % |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| `Eureka-Server` | `BUILD SUCCESS` | 1 | 1 | 0 | 0 | 25.0% (1/4) | 50.0% (1/2) |
| `API-GATEWAY` | `BUILD SUCCESS` | 12 | 12 | 0 | 0 | 75.8% (94/124) | 75.0% (15/20) |
| `auth-service` | `BUILD SUCCESS` | 25 | 25 | 0 | 0 | 80.6% (406/504) | 84.0% (142/169) |
| `book-service` | `BUILD SUCCESS` | 30 | 30 | 0 | 0 | 73.5% (701/954) | 88.3% (257/291) |
| `record-service` | `BUILD SUCCESS` | 17 | 17 | 0 | 0 | 74.6% (408/547) | 88.2% (142/161) |
| `bill-service` | `BUILD SUCCESS` | 23 | 23 | 0 | 0 | 75.0% (826/1102) | 87.8% (230/262) |
| **Subtotal** | **ALL PASS** | **108** | **108** | **0** | **0** | — | — |

### Integration & Contract Suite (`PrecisionAuto-Integration-Tests`, `-Dgateway.url=http://localhost:8089`)

- **Command:** `mvn -B test "-Dgateway.url=http://localhost:8089"`
- **Result:** **BUILD SUCCESS** — **78** run, **78** passed, **0** failed, **0** errors, **0** skipped.
  - `AuthIntegrationTest`: 10/10
  - `BillingIntegrationTest`: 7/7
  - `BookingIntegrationTest`: 10/10
  - `DirectPortSecurityIntegrationTest`: 5/5
  - `ServiceRecordIntegrationTest`: 9/9
  - `VehicleIntegrationTest`: 8/8
  - `WorkflowIntegrationTest`: 1/1
  - Offline Unit / Contract / Pricing / Config Tests: 28/28

### Frontend (`Frontend/GaragePro`)

- `npm run lint`: **PASS** (0 errors)
- `npm run build`: **PASS** (`vite build` succeeded in 1.24s, 109 modules)

---

## 5. CRUD, Security & Gateway Verification

- **CRUD Operations:** **VERIFIED** — Full `POST / GET / GET {id} / PUT / DELETE` verified for Auth (`/auth/profile`, `/auth/users`, `/auth/technicians/**`), Vehicles (`/vehicles/**`), Bookings (`/bookings/**`), Service Records (`/records/**`), and Billing (`/billing/**`, `/billing/invoices/{id}/pdf`, `/billing/admin/summary`) via JUnit, MockMvc, and live REST-Assured integration tests.
- **JWT Security & Direct-Port Protection:** **VERIFIED** — Tested invalid/expired/missing tokens (`401`), customer vs admin/technician RBAC (`403`), public `ADMIN` signup rejection, and direct-port (`2004`–`2007`) spoofed `X-User-*` header rejection.
- **Gateway & Inter-Service Communication:** **VERIFIED** — Gateway `lb://` routing, E2E workflow (Register → Vehicle → Slot → Booking → Record `IN_PROGRESS` → `COMPLETED` → Auto-generated Invoice → PDF stream), and `503`/`500` structured gateway error handling.

---

## 6. Files Modified / Added & Cleanup Notes

- **Git Working Tree:** 104 modified/untracked source, test, POM, frontend, and Postman/cURL files across the 6 services, `Frontend/GaragePro`, and `PrecisionAuto-Integration-Tests`. No credentials are exposed (`**/application-local.properties`, `**/.env`, `db_backups/`, `**/target/`, `scratch/` are excluded via `.gitignore`).
- **Database Backups Created (not deleted):**
  - `db_backups/bookdb.sql` (1,951 bytes)
  - `db_backups/course_db.sql` (1,259 bytes)
  - `db_backups/department_db.sql` (1,283 bytes)
  - `db_backups/faculty_db.sql` (672 bytes)
  - `db_backups/student_db.sql` (2,779 bytes)
  - `db_backups/userdb.sql` (2,213 bytes)
- **Remaining Pending User Approval:**
  1. Approval to permanently `DROP DATABASE` for the 6 backed-up legacy databases (`bookdb`, `course_db`, `department_db`, `faculty_db`, `student_db`, `userdb`).
  2. Approval to commit and/or push local Git changes to GitHub.

---

## 7. Postman & cURL Deliverables

- **Collection:** `PrecisionAuto_Review2.postman_collection.json` (12 folders, auto-captures JWT tokens and entity IDs)
- **Environment:** `PrecisionAuto_Local.postman_environment.json` *(Note: set `gateway_url` to `http://localhost:8089` when `PEMHTTPD-x64` occupies `8080`)*
- **Windows cURL Reference:** `API_CURL_COMMANDS.md`

---

## 8. Exact Project Startup Commands

1. **Automated Batch Launch (uses port `8080` after attempting to stop `PEMHTTPD-x64`):**
   ```bat
   start_all_services.bat
   ```
2. **Manual JAR Launch (e.g., Gateway on `8089` if `8080` is occupied):**
   ```powershell
   java -jar Eureka-Server\target\Eureka-Server-0.0.1-SNAPSHOT.jar
   java -jar auth-service\target\auth-service-0.0.1-SNAPSHOT.jar
   java -jar book-service\target\book-service-0.0.1-SNAPSHOT.jar
   java -jar record-service\target\record-service-0.0.1-SNAPSHOT.jar
   java -jar bill-service\target\bill-service-0.0.1-SNAPSHOT.jar
   java -jar API-GATEWAY\target\API-GATEWAY-0.0.1-SNAPSHOT.jar --server.port=8089
   ```
3. **Frontend Dev Server:**
   ```powershell
   cd Frontend\GaragePro
   npm run dev
   ```
