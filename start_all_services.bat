@echo off
setlocal
echo ======================================================================
echo    PrecisionAuto - Microservices SOA Launch Script
echo ======================================================================
echo.

set "ROOT=%~dp0"

echo 1. Checking Port 8080...
sc query PEMHTTPD-x64 2>nul | findstr /i "RUNNING" >nul 2>&1
if %errorlevel% EQU 0 (
    echo [WARNING] Detected PEMHTTPD-x64 (Postgres Apache) occupying port 8080!
    echo Attempting to free Port 8080 via stop_pem_httpd.bat...
    call "%ROOT%stop_pem_httpd.bat"
)

netstat -aon | findstr /r ":8080 " | findstr "LISTENING" >nul 2>&1
if %errorlevel% EQU 0 (
    echo [WARNING] Port 8080 is still occupied!
    echo If API-Gateway fails to start, double-click 'stop_pem_httpd.bat' directly.
    echo.
)

echo 2. Starting Eureka Server (Port 8761)...
start "Eureka Server [8761]" cmd /k "cd /d "%ROOT%Eureka-Server" && mvn spring-boot:run"

echo Waiting 10 seconds for Eureka Server to initialize...
timeout /t 10 /nobreak >nul

echo 3. Starting Auth Service (Port 2004)...
start "Auth Service [2004]" cmd /k "cd /d "%ROOT%auth-service" && mvn spring-boot:run"

echo 4. Starting Book Service (Port 2005)...
start "Book Service [2005]" cmd /k "cd /d "%ROOT%book-service" && mvn spring-boot:run"

echo 5. Starting Record Service (Port 2006)...
start "Record Service [2006]" cmd /k "cd /d "%ROOT%record-service" && mvn spring-boot:run"

echo 6. Starting Billing Service (Port 2007)...
start "Billing Service [2007]" cmd /k "cd /d "%ROOT%bill-service" && mvn spring-boot:run"

echo Waiting 5 seconds before starting API Gateway...
timeout /t 5 /nobreak >nul

echo 7. Starting API Gateway (Port 8080)...
start "API Gateway [8080]" cmd /k "cd /d "%ROOT%API-GATEWAY" && mvn spring-boot:run"

echo.
echo ======================================================================
echo All microservices have been launched in separate console windows!
echo - Eureka Registry: http://localhost:8761
echo - API Gateway:     http://localhost:8080
echo.
echo To run the Frontend:
echo   cd Frontend\GaragePro && npm run dev
echo ======================================================================
echo.
pause
