# PrecisionAuto Care — Windows cURL Commands (Importable in Postman via Raw Text)

> **Gateway Base URL:** `http://localhost:8080` (or `http://localhost:8089` if `PEMHTTPD-x64` occupies `8080`)  
> Every command below uses Windows-compatible `curl.exe` syntax and can be copied directly into Postman (**Import → Raw text**) or run in Command Prompt / PowerShell.

---

## 1. User Registration (Customer & Technician)

```bat
curl.exe -X POST "http://localhost:8080/auth/register" -H "Content-Type: application/json" -d "{\"name\":\"Demo Customer\",\"email\":\"demo.cust@precisionauto.com\",\"password\":\"Pass@Precision2026!\",\"role\":\"CUSTOMER\"}"
```

```bat
curl.exe -X POST "http://localhost:8080/auth/register" -H "Content-Type: application/json" -d "{\"name\":\"Demo Technician\",\"email\":\"demo.tech@precisionauto.com\",\"password\":\"Pass@Precision2026!\",\"role\":\"TECHNICIAN\"}"
```

## 2. User Login & Administrator Login

```bat
curl.exe -X POST "http://localhost:8080/auth/login" -H "Content-Type: application/json" -d "{\"email\":\"demo.cust@precisionauto.com\",\"password\":\"Pass@Precision2026!\",\"role\":\"CUSTOMER\"}"
```

```bat
curl.exe -X POST "http://localhost:8080/auth/login" -H "Content-Type: application/json" -d "{\"email\":\"admin@precisionauto.com\",\"password\":\"Admin@PrecisionAuto2026!\",\"role\":\"ADMIN\"}"
```

## 3. JWT Authentication & Profile / User CRUD

```bat
curl.exe -X GET "http://localhost:8080/auth/profile" -H "Authorization: Bearer %USER_TOKEN%"
```

```bat
curl.exe -X PUT "http://localhost:8080/auth/profile" -H "Authorization: Bearer %USER_TOKEN%" -H "Content-Type: application/json" -d "{\"name\":\"Demo Customer Updated\"}"
```

```bat
curl.exe -X GET "http://localhost:8080/auth/users" -H "Authorization: Bearer %ADMIN_TOKEN%"
```

```bat
curl.exe -X PUT "http://localhost:8080/auth/technicians/1/approve" -H "Authorization: Bearer %ADMIN_TOKEN%"
```

## 4. Vehicle & Booking CRUD

```bat
curl.exe -X POST "http://localhost:8080/vehicles" -H "Authorization: Bearer %USER_TOKEN%" -H "Content-Type: application/json" -d "{\"registrationNumber\":\"KA01-DEMO-1\",\"make\":\"Toyota\",\"model\":\"Camry\",\"year\":2024,\"vehicleType\":\"Sedan\",\"fuelType\":\"Petrol\"}"
```

```bat
curl.exe -X GET "http://localhost:8080/bookings/bays"
```

```bat
curl.exe -X GET "http://localhost:8080/bookings/slots?date=2026-12-15"
```

```bat
curl.exe -X POST "http://localhost:8080/bookings" -H "Authorization: Bearer %USER_TOKEN%" -H "Content-Type: application/json" -d "{\"vehicleId\":1,\"slotId\":1,\"serviceType\":\"Oil & Fluid Service\",\"notes\":\"Synthetic oil change\"}"
```

```bat
curl.exe -X GET "http://localhost:8080/bookings/my" -H "Authorization: Bearer %USER_TOKEN%"
```

```bat
curl.exe -X GET "http://localhost:8080/bookings/1" -H "Authorization: Bearer %USER_TOKEN%"
```

```bat
curl.exe -X PUT "http://localhost:8080/bookings/1" -H "Authorization: Bearer %USER_TOKEN%" -H "Content-Type: application/json" -d "{\"serviceType\":\"Oil & Fluid Service\",\"notes\":\"Updated notes\"}"
```

```bat
curl.exe -X DELETE "http://localhost:8080/bookings/1" -H "Authorization: Bearer %USER_TOKEN%"
```

## 5. Records CRUD

```bat
curl.exe -X POST "http://localhost:8080/records" -H "Authorization: Bearer %ADMIN_TOKEN%" -H "Content-Type: application/json" -d "{\"bookingId\":999001,\"vehicleId\":1,\"serviceType\":\"Brake Services\",\"description\":\"Demo brake check\",\"customerEmail\":\"demo.cust@precisionauto.com\"}"
```

```bat
curl.exe -X GET "http://localhost:8080/records/customer" -H "Authorization: Bearer %USER_TOKEN%"
```

```bat
curl.exe -X GET "http://localhost:8080/records/technician" -H "Authorization: Bearer %TECH_TOKEN%"
```

```bat
curl.exe -X PUT "http://localhost:8080/records/1" -H "Authorization: Bearer %TECH_TOKEN%" -H "Content-Type: application/json" -d "{\"description\":\"Updated brake inspection\",\"technicianName\":\"Demo Technician\"}"
```

```bat
curl.exe -X PUT "http://localhost:8080/records/1/status" -H "Authorization: Bearer %TECH_TOKEN%" -H "Content-Type: application/json" -d "{\"status\":\"IN_PROGRESS\",\"technicianName\":\"Demo Technician\"}"
```

```bat
curl.exe -X PUT "http://localhost:8080/records/1/status" -H "Authorization: Bearer %TECH_TOKEN%" -H "Content-Type: application/json" -d "{\"status\":\"COMPLETED\",\"remarks\":\"Replaced pads and bled brake lines.\"}"
```

```bat
curl.exe -X DELETE "http://localhost:8080/records/999" -H "Authorization: Bearer %ADMIN_TOKEN%"
```

## 6. Billing CRUD

```bat
curl.exe -X POST "http://localhost:8080/billing/invoices" -H "Authorization: Bearer %ADMIN_TOKEN%" -H "Content-Type: application/json" -d "{\"serviceRecordId\":999002,\"bookingId\":999002,\"customerEmail\":\"demo.cust@precisionauto.com\",\"customerName\":\"Demo Customer\",\"vehicleRegistrationNumber\":\"KA01-DEMO-1\",\"vehicleMake\":\"Toyota\",\"vehicleModel\":\"Camry\",\"serviceType\":\"Brake Services\",\"technicianName\":\"Demo Technician\"}"
```

```bat
curl.exe -X GET "http://localhost:8080/billing/my-invoices" -H "Authorization: Bearer %USER_TOKEN%"
```

```bat
curl.exe -X GET "http://localhost:8080/billing/invoices/1" -H "Authorization: Bearer %USER_TOKEN%"
```

```bat
curl.exe -X GET "http://localhost:8080/billing/invoices/1/pdf" -H "Authorization: Bearer %USER_TOKEN%" -o "invoice-1.pdf"
```

```bat
curl.exe -X PUT "http://localhost:8080/billing/invoices/1" -H "Authorization: Bearer %ADMIN_TOKEN%" -H "Content-Type: application/json" -d "{\"discount\":15.00,\"remarks\":\"Applied loyalty credit\"}"
```

```bat
curl.exe -X DELETE "http://localhost:8080/billing/invoices/999" -H "Authorization: Bearer %ADMIN_TOKEN%"
```

## 7. Security & Negative Test Cases

```bat
REM Invalid Credentials (401)
curl.exe -X POST "http://localhost:8080/auth/login" -H "Content-Type: application/json" -d "{\"email\":\"demo.cust@precisionauto.com\",\"password\":\"WrongPass!\",\"role\":\"CUSTOMER\"}"
```

```bat
REM Missing JWT (401)
curl.exe -X GET "http://localhost:8080/vehicles"
```

```bat
REM Invalid JWT (401)
curl.exe -X GET "http://localhost:8080/bookings/my" -H "Authorization: Bearer invalid.jwt.token"
```

```bat
REM Direct Port Bypass Blocked (401)
curl.exe -X GET "http://localhost:2005/bookings" -H "X-User-Role: ADMIN"
```

```bat
REM Unauthorized Role Access (403)
curl.exe -X GET "http://localhost:8080/auth/users" -H "Authorization: Bearer %USER_TOKEN%"
```

```bat
REM Invalid Request Body (400)
curl.exe -X POST "http://localhost:8080/vehicles" -H "Authorization: Bearer %USER_TOKEN%" -H "Content-Type: application/json" -d "{\"registrationNumber\":\"X\",\"make\":\"\",\"model\":\"\",\"year\":1800}"
```

```bat
REM Record Not Found (404)
curl.exe -X GET "http://localhost:8080/bookings/999999" -H "Authorization: Bearer %ADMIN_TOKEN%"
```

## 8. Gateway Routing, Inter-Service Communication & Health Checks

```bat
curl.exe -X GET "http://localhost:8761/actuator/health"
curl.exe -X GET "http://localhost:8080/actuator/health"
curl.exe -X GET "http://localhost:2004/actuator/health"
curl.exe -X GET "http://localhost:2005/actuator/health"
curl.exe -X GET "http://localhost:2006/actuator/health"
curl.exe -X GET "http://localhost:2007/actuator/health"
curl.exe -X POST "http://localhost:8080/records/1/reconcile-invoice" -H "Authorization: Bearer %ADMIN_TOKEN%"
```
