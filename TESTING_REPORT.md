# PrecisionAuto Care — Testing Report (Review 3)

## 1. Backend Service Builds & JaCoCo Coverage (`mvn -B clean verify`)

| Module | Build | Tests Run | Passed | Failed | Skipped |
|---|---|---:|---:|---:|---:|
| `Eureka-Server` | `BUILD SUCCESS` | 1 | 1 | 0 | 0 |
| `API-GATEWAY` | `BUILD SUCCESS` | 12 | 12 | 0 | 0 |
| `auth-service` | `BUILD SUCCESS` | 25 | 25 | 0 | 0 |
| `book-service` | `BUILD SUCCESS` | 30 | 30 | 0 | 0 |
| `record-service` *(incl. Smart Maintenance)* | `BUILD SUCCESS` | 24 | 24 | 0 | 0 |
| `bill-service` | `BUILD SUCCESS` | 23 | 23 | 0 | 0 |
| **Backend Subtotal** | **ALL PASS** | **115** | **115** | **0** | **0** |

## 2. Frontend (`Frontend/GaragePro`)
- `npm run lint`: **PASS** (0 errors)
- `npm run build`: **PASS** (110 modules built)

## 3. Docker Compose Integration Tests (`PrecisionAuto-Integration-Tests`)
- Target: `http://localhost:8089` (Dockerized `api-gateway` routing to `auth`, `book`, `record`, `bill` via `eureka-server` & `postgres:17-alpine`)
- **Total Run:** `82` | **Passed:** `82` | **Failed:** `0` | **Skipped:** `0` (`BUILD SUCCESS`)
- **Passed Suites:** `AuthIntegrationTest` (10/10), `BookingIntegrationTest` (10/10), `BillingIntegrationTest` (7/7), `ServiceRecordIntegrationTest` (9/9), `SmartMaintenanceIntegrationTest` (4/4 — incl. E2E Recommend → Book → Complete → Recalculate), `VehicleIntegrationTest` (8/8), `WorkflowIntegrationTest` (1/1), `DirectPortSecurityIntegrationTest` (5/5 — verifies internal ports `2004–2007` are isolated from host/public network and Gateway enforces 403/401), Offline Unit/Contract/Pricing/Config tests (28/28).
- **Internal Docker Network Verification:** Confirmed via `docker exec precisionauto-gateway` that `http://auth-service:2004/auth/users` and `http://book-service:2005/bookings` still return `401 Unauthorized` inside `precisionauto-net`.
