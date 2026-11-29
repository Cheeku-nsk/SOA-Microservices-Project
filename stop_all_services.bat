@echo off
setlocal
echo ======================================================================
echo    PrecisionAuto - Stop All Running Microservice Processes
echo ======================================================================
echo.

echo Terminating running java processes for microservices on ports 8761, 8080, 2004, 2005, 2006, 2007...

for %%P in (8761 8080 2004 2005 2006 2007) do (
    for /f "tokens=5" %%a in ('netstat -aon ^| findstr /r ":%%P "') do (
        if not "%%a"=="0" (
            echo Terminating process PID %%a listening on port %%P...
            taskkill /F /PID %%a >nul 2>&1
        )
    )
)

echo.
echo [SUCCESS] Microservices stopped.
echo.
pause
