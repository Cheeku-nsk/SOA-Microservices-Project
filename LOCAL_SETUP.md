# Local Setup Guide — PrecisionAuto Care

## Prerequisites
- Java 21+, Maven 3.9+, PostgreSQL 17 (`127.0.0.1:5432`), Node.js 20+

## 1. Local Credentials
Create `application-local.properties` inside each service's `src/main/resources/` (already gitignored) or set environment variables:
- `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRET`
- `INTERNAL_SERVICE_SECRET`
- `ADMIN_PASSWORD`

## 2. Build & Test Backend
```powershell
foreach ($m in @("Eureka-Server","API-GATEWAY","auth-service","book-service","record-service","bill-service")) {
    Push-Location $m; mvn -B clean verify; Pop-Location
}
```

## 3. Run Services
```powershell
java -jar Eureka-Server\target\Eureka-Server-0.0.1-SNAPSHOT.jar
java -jar auth-service\target\auth-service-0.0.1-SNAPSHOT.jar
java -jar book-service\target\book-service-0.0.1-SNAPSHOT.jar
java -jar record-service\target\record-service-0.0.1-SNAPSHOT.jar
java -jar bill-service\target\bill-service-0.0.1-SNAPSHOT.jar
java -jar API-GATEWAY\target\API-GATEWAY-0.0.1-SNAPSHOT.jar --server.port=8089
```

## 4. Run Frontend & Integration Tests
```powershell
cd Frontend\GaragePro && npm install && npm run dev
cd PrecisionAuto-Integration-Tests && mvn -B test "-Dgateway.url=http://localhost:8089"
```
