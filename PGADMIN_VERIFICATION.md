# pgAdmin 4 Database Verification Queries

Connect in pgAdmin 4 to `127.0.0.1:5432` (user `postgres`). For AWS Docker PostgreSQL, tunnel port `5432` over SSH rather than exposing `5432` publicly.

## 1. Auth (`precisionauto_auth`)
```sql
SELECT id, name, email, role, status FROM users ORDER BY id;
```

## 2. Vehicles & Bookings (`precisionauto_booking`)
```sql
SELECT vehicle_id, registration_number, make, model, year, vehicle_type, current_mileage FROM vehicle ORDER BY vehicle_id DESC;

SELECT b.booking_id, b.service_type, b.status, b.notes, v.registration_number, s.slot_date, s.slot_time
FROM booking b
JOIN vehicle v ON b.vehicle_id = v.vehicle_id
JOIN slot s ON b.slot_id = s.slot_id
ORDER BY b.created_at DESC;
```

## 3. Service Records & Maintenance (`precisionauto_records`)
```sql
SELECT record_id, booking_id, vehicle_id, service_type, status, technician_name, remarks, created_at, end_time
FROM service_record ORDER BY created_at DESC;
```

## 4. Billing & Invoices (`precisionauto_billing`)
```sql
SELECT invoice_id, invoice_number, service_record_id, booking_id, customer_email,
       labor_charges, parts_charges, subtotal, tax_amount, total_amount, payment_status
FROM invoice ORDER BY generated_at DESC;
```
