@echo off
rem Library Management System - local stop script (Windows).
rem Double-click this file from the project root to stop the local Tomcat and
rem PostgreSQL instances started by start-local.cmd.
rem
rem Optional environment overrides:
rem   PG_BIN, PGDATA, CATALINA_HOME
rem   LIB_NO_PAUSE=1  do not pause before closing

setlocal EnableExtensions
title Library Management System - Stop
cd /d "%~dp0"

set "PROJECT=%~dp0"
if "%PROJECT:~-1%"=="\" set "PROJECT=%PROJECT:~0,-1%"

call :configure
if errorlevel 1 goto :fail
call :stop_tomcat
if errorlevel 1 goto :fail
call :stop_postgres
if errorlevel 1 goto :fail
call :report

echo.
echo Local services stopped.
if not defined LIB_NO_PAUSE pause
exit /b 0

:fail
echo.
echo Stop completed with errors. Read the messages above.
if not defined LIB_NO_PAUSE pause
exit /b 1

rem ---------------------------------------------------------------
rem Configuration
rem ---------------------------------------------------------------
:configure
if not defined PG_BIN if defined PG_HOME set "PG_BIN=%PG_HOME%\bin"
if not defined PG_BIN set "PG_BIN=%USERPROFILE%\dev\pgsql-16.15\bin"
if not defined PGDATA set "PGDATA=%USERPROFILE%\dev\pgdata-library"
if not defined CATALINA_HOME set "CATALINA_HOME=%USERPROFILE%\dev\apache-tomcat-10.1.61"

set "PG_CTL=%PG_BIN%\pg_ctl.exe"
set "SHUTDOWN=%CATALINA_HOME%\bin\shutdown.bat"

if not exist "%PG_CTL%" (
    echo ERROR: pg_ctl.exe not found: %PG_CTL%
    exit /b 1
)
if not exist "%PGDATA%\PG_VERSION" (
    echo ERROR: PostgreSQL data directory not found: %PGDATA%
    exit /b 1
)
if not exist "%SHUTDOWN%" (
    echo ERROR: Tomcat shutdown.bat not found: %SHUTDOWN%
    exit /b 1
)
exit /b 0

rem ---------------------------------------------------------------
rem Tomcat
rem ---------------------------------------------------------------
:stop_tomcat
echo [web] Checking Tomcat on port 8080...
call :is_port_8080_in_use
if errorlevel 1 (
    echo [web] Port 8080 is not in use. Nothing to stop.
    exit /b 0
)
echo [web] Stopping Tomcat...
call "%SHUTDOWN%"
if errorlevel 1 (
    echo ERROR: Tomcat shutdown.bat failed.
    exit /b 1
)
call :wait_for_port_closed 25
if not errorlevel 1 (
    echo [web] Tomcat stopped.
    exit /b 0
)

echo WARNING: Tomcat did not stop gracefully; terminating the project Tomcat...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$home=$env:CATALINA_HOME.TrimEnd('\'); $conn=Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1; if (-not $conn) { exit 10 }; $p=Get-CimInstance Win32_Process -Filter ('ProcessId=' + $conn.OwningProcess) -ErrorAction SilentlyContinue; if ($p -and $p.Name -eq 'java.exe' -and $p.CommandLine -match [regex]::Escape($home)) { Stop-Process -Id $p.ProcessId -Force; exit 0 }; exit 1"
set "KILL_STATE=%ERRORLEVEL%"
if "%KILL_STATE%"=="10" (
    echo [web] Tomcat stopped.
    exit /b 0
)
if not "%KILL_STATE%"=="0" (
    echo ERROR: Port 8080 is used by a process that is not the project Tomcat.
    echo        Stop that process manually, then run this script again.
    exit /b 1
)
call :wait_for_port_closed 10
if errorlevel 1 (
    echo ERROR: Tomcat is still listening on port 8080.
    exit /b 1
)
echo [web] Tomcat stopped.
exit /b 0

:is_port_8080_in_use
powershell -NoProfile -ExecutionPolicy Bypass -Command "if (Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue) { exit 0 } else { exit 1 }"
if errorlevel 1 exit /b 1
exit /b 0

:wait_for_port_closed
powershell -NoProfile -ExecutionPolicy Bypass -Command "$deadline=(Get-Date).AddSeconds(%1); while ((Get-Date) -lt $deadline) { if (-not (Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue)) { exit 0 }; Start-Sleep -Seconds 1 }; exit 1"
if errorlevel 1 exit /b 1
exit /b 0

rem ---------------------------------------------------------------
rem PostgreSQL
rem ---------------------------------------------------------------
:stop_postgres
echo [db] Checking PostgreSQL...
"%PG_CTL%" status -D "%PGDATA%" >nul 2>&1
if errorlevel 1 (
    echo [db] PostgreSQL is not running. Nothing to stop.
    exit /b 0
)
echo [db] Stopping PostgreSQL...
"%PG_CTL%" stop -D "%PGDATA%" -m fast -w
if errorlevel 1 (
    echo ERROR: PostgreSQL failed to stop.
    echo        Check the server log in %PROJECT%\build\logs.
    exit /b 1
)
echo [db] PostgreSQL stopped.
exit /b 0

rem ---------------------------------------------------------------
rem Final status
rem ---------------------------------------------------------------
:report
echo.
echo Final status:
powershell -NoProfile -ExecutionPolicy Bypass -Command "$web=[bool](Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue); $db=[bool](Get-NetTCPConnection -LocalPort 5432 -State Listen -ErrorAction SilentlyContinue); Write-Host ('  Tomcat 8080  : ' + $(if ($web) { 'still running' } else { 'stopped' })); Write-Host ('  PostgreSQL 5432: ' + $(if ($db) { 'still running' } else { 'stopped' }))"
exit /b 0
