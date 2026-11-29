# PrecisionAuto API Documentation (via API Gateway)

Base URL: `http://localhost:8089` (local) | `http://<EC2_IP>:8080` (AWS)

## Authentication (`/auth`)
- `POST /auth/register` (Public; `CUSTOMER` or `TECHNICIAN`, blocks public `ADMIN`)
- `POST /auth/login` (Public; returns JWT `token`)
- `GET /auth/profile`, `PUT /auth/profile` (Authenticated)
- `GET /auth/users`, `GET /auth/users/{id}`, `PUT /auth/users/{id}`, `DELETE /auth/users/{id}` (`ADMIN`)
- `GET /auth/technicians`, `GET /auth/technicians/pending`, `PUT /auth/technicians/{id}/approve`, `PUT /auth/technicians/{id}/reject` (`ADMIN`)

## Vehicles & Bookings (`/vehicles`, `/bookings`)
- `POST /vehicles`, `GET /vehicles`, `GET /vehicles/{id}`, `PUT /vehicles/{id}`, `DELETE /vehicles/{id}` (`CUSTOMER` owner / `ADMIN`)
- `GET /bookings/slots?date=YYYY-MM-DD`, `GET /bookings/bays` (Public)
- `POST /bookings`, `GET /bookings/my`, `GET /bookings/{id}`, `PUT /bookings/{id}`, `PUT /bookings/{id}/cancel` (`CUSTOMER` / `ADMIN`)
- `GET /bookings` (`ADMIN`), `PUT /bookings/{id}/status` (`TECHNICIAN`/`ADMIN`), `DELETE /bookings/{id}` (`ADMIN`)

## Records & Smart Maintenance (`/records`, `/maintenance`)
- `GET /records/customer` (`CUSTOMER`), `GET /records/technician` (`TECHNICIAN`/`ADMIN`), `GET /records` (`ADMIN`)
- `GET /records/{id}`, `POST /records`, `PUT /records/{id}`, `DELETE /records/{id}`, `PUT /records/{id}/status`, `POST /records/{id}/reconcile-invoice`
- `POST /maintenance/recommendations` — Rule-based recommendations + itemized cost estimate (`CUSTOMER`/`ADMIN`)
- `GET /maintenance/vehicle/{vehicleId}` — Query-param evaluation (`CUSTOMER`/`ADMIN`)
- `GET /maintenance/rules` — View configured maintenance interval rules

## Billing (`/billing`)
- `GET /billing/pricing` — Service labor/parts rate card & tax percentage
- `GET /billing/my-invoices`, `GET /billing/invoices/{id}`, `GET /billing/invoices/{id}/pdf`
- `POST /billing/invoices`, `PATCH /billing/invoices/{id}`, `DELETE /billing/invoices/{id}`, `GET /billing/admin/invoices`, `GET /billing/admin/summary` (`ADMIN`)
