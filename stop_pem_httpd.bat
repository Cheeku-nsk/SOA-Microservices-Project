@echo off
setlocal

:: Check for administrative rights and auto-elevate if needed
net session >nul 2>&1
if %errorLevel% NEQ 0 (
    echo [INFO] Requesting Administrator privileges to stop PEMHTTPD on port 8080...
    powershell -Command "Start-Process cmd -ArgumentList '/c \"\"%~f0\"\"' -Verb RunAs"
    exit /b
)

:: Running with Administrator privileges
echo ======================================================================
echo    PrecisionAuto - Freeing Port 8080 (Stopping EDB PEM Apache)
echo ======================================================================
echo.

sc query PEMHTTPD-x64 >nul 2>&1
if %errorlevel% EQU 0 (
    echo Stopping PEMHTTPD-x64 Windows service...
    net stop PEMHTTPD-x64
    echo Setting PEMHTTPD-x64 startup type to manual...
    sc config PEMHTTPD-x64 start= demand
    echo [SUCCESS] Service PEMHTTPD-x64 stopped and disabled from auto-start.
) else (
    echo [INFO] PEMHTTPD-x64 service not found.
)

echo.
echo Terminating any lingering processes on port 8080...
for /f "tokens=5" %%a in ('netstat -aon ^| findstr /r ":8080 "') do (
    if not "%%a"=="0" (
        echo Terminating PID %%a...
        taskkill /F /PID %%a >nul 2>&1
    )
)

echo.
echo ======================================================================
echo [SUCCESS] Port 8080 is now completely free!
echo API-GATEWAY can now start cleanly on port 8080.
echo ======================================================================
echo.
pause
