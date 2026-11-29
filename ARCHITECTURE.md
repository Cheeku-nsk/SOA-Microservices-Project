# PrecisionAuto Architecture

## High-Level Topology

```
Browser / Postman
   │
   ▼
[Frontend Nginx :80/:3000] ──(/auth,/bookings,/vehicles,/records,/billing,/maintenance)──▶ [API-GATEWAY :8089/:8080]
                                                                                                 │
                                                ┌────────────────────────────────────────────────┼────────────────────────────────────────────────┐
                                                ▼ (lb://)                                        ▼ (lb://)                                        ▼ (lb://)
                                        [AUTH-SERVICE :2004]                            [BOOK-SERVICE :2005]                            [RECORD-SERVICE :2006] ──▶ [BILL-SERVICE :2007]
                                                │                                                │                                                │                          │
                                                ▼                                                ▼                                                ▼                          ▼
                                      precisionauto_auth                              precisionauto_booking                            precisionauto_records       precisionauto_billing
```

## Service Discovery & Inter-Service Communication
- All services register with **Netflix Eureka (`8761`)**.
- **API Gateway** validates JWT Bearer tokens, strips spoofable `X-User-*` headers, injects verified `X-User-Id`, `X-User-Email`, `X-User-Role`, and routes via `lb://<service-name>`.
- **Inter-Service Calls (`@LoadBalanced RestTemplate` + `X-Internal-Secret`):**
  - `BookingService` → `record-service` (`POST /records`) on booking creation.
  - `ServiceRecordService` → `book-service` (`PUT /bookings/{id}/status`) & `bill-service` (`POST /billing/internal/invoices/generate`) on completion.
  - `SmartMaintenanceService` → `book-service` (`GET /vehicles/{id}`) & `bill-service` (`GET /billing/pricing`).
  - `BillingService` → `book-service` & `record-service` for metadata enrichment and reconciliation.
