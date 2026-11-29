-- PrecisionAuto Care: Multi-database Initialization Script
-- Initializes separate databases for each microservice if they do not already exist.

SELECT 'CREATE DATABASE precisionauto_auth'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'precisionauto_auth')\gexec

SELECT 'CREATE DATABASE precisionauto_booking'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'precisionauto_booking')\gexec

SELECT 'CREATE DATABASE precisionauto_records'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'precisionauto_records')\gexec

SELECT 'CREATE DATABASE precisionauto_billing'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'precisionauto_billing')\gexec

GRANT ALL PRIVILEGES ON DATABASE precisionauto_auth TO postgres;
GRANT ALL PRIVILEGES ON DATABASE precisionauto_booking TO postgres;
GRANT ALL PRIVILEGES ON DATABASE precisionauto_records TO postgres;
GRANT ALL PRIVILEGES ON DATABASE precisionauto_billing TO postgres;
