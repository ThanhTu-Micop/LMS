@echo off
rem Library Management System - local start script (Windows).
rem Double-click this file from the project root to:
rem   1. build the WAR when it is missing or older than the sources;
rem   2. start PostgreSQL when it is not already accepting connections;
rem   3. deploy the WAR and start Tomcat when needed;
rem   4. open the application in the default browser.
rem
rem Optional environment overrides:
rem   PG_BIN, PGDATA, DB_CONFIG, CATALINA_HOME, JAVA_HOME, JRE_HOME
rem   LIB_DB_NAME (default library_db), LIB_DB_USER (default library_app)
rem   LIB_NO_BROWSER=1  do not open the browser
rem   LIB_NO_PAUSE=1    do not pause on errors

setlocal EnableExtensions
title Library Management System - Start
cd /d "%~dp0"

set "PROJECT=%~dp0"
if "%PROJECT:~-1%"=="\" set "PROJECT=%PROJECT:~0,-1%"

call :configure
if errorlevel 1 goto :fail
call :check_requirements
if errorlevel 1 goto :fail
call :ensure_war
if errorlevel 1 goto :fail
call :ensure_postgres
if errorlevel 1 goto :fail
call :ensure_database
if errorlevel 1 goto :fail
call :ensure_tomcat
if errorlevel 1 goto :fail

echo.
echo Library Management System is ready.
echo   %URL%
if not defined LIB_NO_BROWSER start "" "%URL%"
exit /b 0

:fail
echo.
echo Startup failed. Read the messages above.
if not defined LIB_NO_PAUSE pause
exit /b 1

rem ---------------------------------------------------------------
rem Configuration
rem ---------------------------------------------------------------
:configure
if not defined PG_BIN if defined PG_HOME set "PG_BIN=%PG_HOME%\bin"
if not defined PG_BIN set "PG_BIN=%USERPROFILE%\dev\pgsql-16.15\bin"
if not defined PGDATA set "PGDATA=%USERPROFILE%\dev\pgdata-library"
if not defined DB_CONFIG set "DB_CONFIG=%USERPROFILE%\dev\secrets\library_app.password"
if not defined CATALINA_HOME set "CATALINA_HOME=%USERPROFILE%\dev\apache-tomcat-10.1.61"
if not defined JAVA_HOME if exist "%USERPROFILE%\dev\jdk-17\bin\java.exe" set "JAVA_HOME=%USERPROFILE%\dev\jdk-17"
if not defined JRE_HOME if defined JAVA_HOME set "JRE_HOME=%JAVA_HOME%"
if not defined LIB_DB_NAME set "LIB_DB_NAME=library_db"
if not defined LIB_DB_USER set "LIB_DB_USER=library_app"

set "WAR=%PROJECT%\target\library-management-system.war"
set "URL=http://127.0.0.1:8080/library-management-system/dashboard"
set "PG_CTL=%PG_BIN%\pg_ctl.exe"
set "PG_ISREADY=%PG_BIN%\pg_isready.exe"
set "PSQL=%PG_BIN%\psql.exe"
set "DEPLOYED_WAR=%CATALINA_HOME%\webapps\library-management-system.war"
set "APP_DIR=%CATALINA_HOME%\webapps\library-management-system"
set "WORK_DIR=%CATALINA_HOME%\work\Catalina\localhost\library-management-system"
set "LOG_DIR=%PROJECT%\build\logs"
set "PG_LOG=%LOG_DIR%\postgres.log"
exit /b 0

rem ---------------------------------------------------------------
rem Prerequisites
rem ---------------------------------------------------------------
:check_requirements
echo [check] Verifying local prerequisites...
set "MISSING="
if not exist "%PROJECT%\pom.xml" call :missing "pom.xml"
if not exist "%PROJECT%\mvnw.cmd" call :missing "mvnw.cmd"
if not exist "%PROJECT%\src" call :missing "src"
if not exist "%PG_CTL%" call :missing "pg_ctl.exe (%PG_CTL%)"
if not exist "%PG_ISREADY%" call :missing "pg_isready.exe (%PG_ISREADY%)"
if not exist "%PSQL%" call :missing "psql.exe (%PSQL%)"
if not exist "%PGDATA%\PG_VERSION" call :missing "PostgreSQL data directory (%PGDATA%)"
if not exist "%DB_CONFIG%" call :missing "database password file (%DB_CONFIG%)"
for %%F in ("%DB_CONFIG%") do if %%~zF==0 call :missing "database password file is empty (%DB_CONFIG%)"
if not exist "%CATALINA_HOME%\bin\startup.bat" call :missing "Tomcat startup.bat (%CATALINA_HOME%)"
if not exist "%CATALINA_HOME%\webapps" call :missing "Tomcat webapps directory (%CATALINA_HOME%)"
if defined JAVA_HOME if not exist "%JAVA_HOME%\bin\java.exe" call :missing "Java (%JAVA_HOME%)"
if not defined JAVA_HOME if not defined JRE_HOME call :missing "Java (set JAVA_HOME or JRE_HOME)"
if defined MISSING (
    echo.
    echo ERROR: Required local prerequisites are missing.
    exit /b 1
)
if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"
echo [check] Prerequisites look good.
exit /b 0

:missing
echo   - missing: %~1
set "MISSING=1"
exit /b 0

rem ---------------------------------------------------------------
rem Build only when needed
rem ---------------------------------------------------------------
:ensure_war
echo [build] Checking the application WAR...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$war=Join-Path $env:PROJECT 'target\library-management-system.war'; if (-not (Test-Path -LiteralPath $war)) { exit 10 }; $warTime=(Get-Item -LiteralPath $war).LastWriteTimeUtc; $paths=@((Join-Path $env:PROJECT 'src'), (Join-Path $env:PROJECT 'pom.xml')); $newer=Get-ChildItem -LiteralPath $paths -Recurse -File -ErrorAction SilentlyContinue | Where-Object { $_.LastWriteTimeUtc -gt $warTime } | Select-Object -First 1; if ($newer) { exit 11 }; exit 0"
set "WAR_STATE=%ERRORLEVEL%"
if "%WAR_STATE%"=="0" (
    echo [build] WAR is up to date.
    exit /b 0
)
if "%WAR_STATE%"=="10" goto :war_build
if "%WAR_STATE%"=="11" goto :war_build
echo ERROR: Could not inspect the WAR state.
exit /b 1

:war_build
if "%WAR_STATE%"=="10" echo [build] WAR not found; building...
if "%WAR_STATE%"=="11" echo [build] Sources are newer than the WAR; rebuilding...
call "%PROJECT%\mvnw.cmd" clean package
if errorlevel 1 (
    echo ERROR: Maven build failed.
    exit /b 1
)
if not exist "%WAR%" (
    echo ERROR: Maven did not produce %WAR%.
    exit /b 1
)
echo [build] Build completed.
exit /b 0

rem ---------------------------------------------------------------
rem PostgreSQL
rem ---------------------------------------------------------------
:ensure_postgres
echo [db] Checking PostgreSQL...
"%PG_ISREADY%" -h 127.0.0.1 -p 5432 >nul 2>&1
if not errorlevel 1 (
    echo [db] PostgreSQL is already running.
    exit /b 0
)
if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"
echo [db] Starting PostgreSQL...
"%PG_CTL%" start -D "%PGDATA%" -l "%PG_LOG%" -w
if errorlevel 1 (
    echo ERROR: PostgreSQL failed to start.
    call :show_tail "%PG_LOG%"
    exit /b 1
)
"%PG_ISREADY%" -h 127.0.0.1 -p 5432 >nul 2>&1
if errorlevel 1 (
    echo ERROR: PostgreSQL is not accepting connections.
    call :show_tail "%PG_LOG%"
    exit /b 1
)
echo [db] PostgreSQL is ready.
exit /b 0

:ensure_database
echo [db] Verifying database access...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$env:PGPASSWORD=(Get-Content -LiteralPath $env:DB_CONFIG -TotalCount 1).Trim(); $out = & $env:PSQL -h 127.0.0.1 -p 5432 -U $env:LIB_DB_USER -d $env:LIB_DB_NAME -w -tAc 'SELECT to_regclass(''public.books'')' 2>$null; if ($LASTEXITCODE -ne 0) { exit 1 }; $text = (@($out) -join '').Trim(); if (-not $text) { exit 10 }; exit 0"
set "DB_STATE=%ERRORLEVEL%"
if "%DB_STATE%"=="0" (
    echo [db] Database schema found.
    exit /b 0
)
if "%DB_STATE%"=="10" goto :db_schema_missing
echo ERROR: Cannot connect to %LIB_DB_NAME% as %LIB_DB_USER%.
echo        Check DB_CONFIG and the PostgreSQL log.
call :show_tail "%PG_LOG%"
exit /b 1

:db_schema_missing
echo WARNING: The database is reachable but the schema is missing.
echo          Apply the schema once, then run this script again:
echo            "%PSQL%" -h 127.0.0.1 -U %LIB_DB_USER% -d %LIB_DB_NAME% -f src\main\resources\db\schema.sql
echo          Optional demo data ^(resets data^):
echo            "%PSQL%" -h 127.0.0.1 -U %LIB_DB_USER% -d %LIB_DB_NAME% -f src\main\resources\db\seed.sql
exit /b 1

rem ---------------------------------------------------------------
rem Tomcat
rem ---------------------------------------------------------------
:ensure_tomcat
echo [web] Checking Tomcat...
call :is_app_ready
if errorlevel 1 goto :tomcat_not_ready
call :is_war_deployed
if errorlevel 1 goto :tomcat_restart
echo [web] Application is already running.
exit /b 0

:tomcat_restart
echo [web] A newer WAR is ready; restarting Tomcat...
call :stop_tomcat
if errorlevel 1 exit /b 1
goto :tomcat_deploy

:tomcat_not_ready
call :is_port_8080_in_use
if errorlevel 1 goto :tomcat_deploy
echo ERROR: Port 8080 is in use but the application is not responding.
echo        Run stop-local.cmd, or stop the other application using port 8080.
exit /b 1

:tomcat_deploy
call :deploy_war
if errorlevel 1 exit /b 1
call :start_tomcat
if errorlevel 1 exit /b 1
call :wait_for_app 90
if errorlevel 1 goto :tomcat_timeout
echo [web] Application is ready.
exit /b 0

:tomcat_timeout
echo ERROR: The application did not become ready within 90 seconds.
echo        Tomcat logs: %CATALINA_HOME%\logs
call :show_tomcat_log
exit /b 1

:is_app_ready
powershell -NoProfile -ExecutionPolicy Bypass -Command "try { $r=Invoke-WebRequest -Uri $env:URL -UseBasicParsing -TimeoutSec 3; if ($r.StatusCode -eq 200) { exit 0 } } catch {}; exit 1"
if errorlevel 1 exit /b 1
exit /b 0

:is_war_deployed
if not exist "%DEPLOYED_WAR%" exit /b 1
fc /b "%WAR%" "%DEPLOYED_WAR%" >nul 2>&1
if errorlevel 1 exit /b 1
exit /b 0

:is_port_8080_in_use
powershell -NoProfile -ExecutionPolicy Bypass -Command "if (Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue) { exit 0 } else { exit 1 }"
if errorlevel 1 exit /b 1
exit /b 0

:stop_tomcat
echo [web] Stopping Tomcat...
call "%CATALINA_HOME%\bin\shutdown.bat"
call :wait_for_port_closed 25
if errorlevel 1 (
    echo ERROR: Tomcat did not stop within 25 seconds.
    echo        Close the Tomcat window and run start-local.cmd again.
    exit /b 1
)
echo [web] Tomcat stopped.
exit /b 0

:deploy_war
echo [web] Deploying the WAR...
copy /Y "%WAR%" "%DEPLOYED_WAR%" >nul
if errorlevel 1 (
    echo ERROR: Could not copy the WAR into %CATALINA_HOME%\webapps.
    exit /b 1
)
if exist "%APP_DIR%" rmdir /S /Q "%APP_DIR%"
if exist "%APP_DIR%" (
    echo ERROR: Could not remove the old exploded application directory.
    exit /b 1
)
if exist "%WORK_DIR%" rmdir /S /Q "%WORK_DIR%"
echo [web] WAR deployed.
exit /b 0

:start_tomcat
echo [web] Starting Tomcat...
call "%CATALINA_HOME%\bin\startup.bat"
if errorlevel 1 (
    echo ERROR: Tomcat startup script failed.
    exit /b 1
)
exit /b 0

:wait_for_app
powershell -NoProfile -ExecutionPolicy Bypass -Command "$deadline=(Get-Date).AddSeconds(%1); while ((Get-Date) -lt $deadline) { try { $r=Invoke-WebRequest -Uri $env:URL -UseBasicParsing -TimeoutSec 3; if ($r.StatusCode -eq 200) { exit 0 } } catch {}; Start-Sleep -Seconds 1 }; exit 1"
if errorlevel 1 exit /b 1
exit /b 0

:wait_for_port_closed
powershell -NoProfile -ExecutionPolicy Bypass -Command "$deadline=(Get-Date).AddSeconds(%1); while ((Get-Date) -lt $deadline) { if (-not (Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue)) { exit 0 }; Start-Sleep -Seconds 1 }; exit 1"
if errorlevel 1 exit /b 1
exit /b 0

:show_tomcat_log
powershell -NoProfile -Command "$dir=Join-Path $env:CATALINA_HOME 'logs'; $logs=@(); $logs += @(Get-ChildItem -LiteralPath $dir -Filter 'catalina*.log' -File -ErrorAction SilentlyContinue); $logs += @(Get-ChildItem -LiteralPath $dir -Filter 'localhost*.log' -File -ErrorAction SilentlyContinue); $logs | Sort-Object LastWriteTime -Descending | Select-Object -First 2 | ForEach-Object { Write-Host ('----- ' + $_.Name + ' -----'); Get-Content -LiteralPath $_.FullName -Tail 20 -ErrorAction SilentlyContinue }"
exit /b 0

:show_tail
if not exist "%~1" exit /b 0
set "TAIL_FILE=%~1"
echo ----- last 30 lines: %~1 -----
powershell -NoProfile -Command "Get-Content -LiteralPath $env:TAIL_FILE -Tail 30 -ErrorAction SilentlyContinue"
echo ------------------------------------------------
exit /b 0
