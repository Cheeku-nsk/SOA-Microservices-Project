# Docker Setup Guide — PrecisionAuto Care

## Architecture
- **PostgreSQL 17 (`postgres:17-alpine`)**: Private `precisionauto-net` network, persistent `pgdata` volume, auto-initializes `precisionauto_auth`, `precisionauto_booking`, `precisionauto_records`, `precisionauto_billing` via `docker/postgres-init/init-dbs.sql`.
- **Eureka Server (`8761`)**: Service discovery registry (`eureka-server`).
- **Domain Services (internal only)**: `auth-service` (`2004`), `book-service` (`2005`), `record-service` (`2006`), `bill-service` (`2007`).
- **API Gateway (`8089:8080` locally, `8080:8080` in cloud)**: Single entry point with JWT validation & `lb://` discovery routing.
- **Frontend (`3000:80` locally, `80:80` in cloud)**: React + Vite SPA served by Nginx, proxying `/auth`, `/bookings`, `/vehicles`, `/records`, `/billing`, `/maintenance` to `http://api-gateway:8080`.

## Commands
```powershell
cp .env.example .env
# Edit .env with your local or production passwords/secrets
docker compose build
docker compose up -d
docker compose ps
docker compose logs -f api-gateway
```
