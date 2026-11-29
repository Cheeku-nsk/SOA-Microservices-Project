# Database Documentation — PostgreSQL 17

| Database | Service | Tables |
|---|---|---|
| `precisionauto_auth` | `auth-service` | `users` (`id`, `name`, `email`, `password`, `role`, `status`) |
| `precisionauto_booking` | `book-service` | `customer`, `vehicle` (incl. `current_mileage`), `service_bay`, `slot`, `booking` |
| `precisionauto_records` | `record-service` | `service_record` (`record_id`, `booking_id`, `vehicle_id`, `service_type`, `status`, `remarks`, `technician_id`, `customer_email`) |
| `precisionauto_billing` | `bill-service` | `invoice` (`invoice_id`, `invoice_number`, `service_record_id`, `booking_id`, `labor_charges`, `parts_charges`, `subtotal`, `tax_amount`, `total_amount`, `payment_status`) |

## Cloud Security
- PostgreSQL runs only on the private Docker bridge network `precisionauto-net` (`postgres:5432`) and is **never** exposed in AWS Security Groups.
- For remote inspection on AWS EC2, use an SSH tunnel:
  `ssh -i precisionauto-key.pem -L 5433:127.0.0.1:5432 ubuntu@<EC2_PUBLIC_IP>`
