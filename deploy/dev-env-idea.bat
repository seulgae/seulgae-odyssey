@echo off

set "SPRING_PROFILES_ACTIVE=local"

set "DB_URL=jdbc:postgresql://localhost:5432/odyssey?currentSchema=odyssey"
rem Server PostgreSQL listens on 127.0.0.1 only. Start the SSH tunnel first: ssh -N -L 5432:127.0.0.1:5432 prd

set "DB_USERNAME=odyssey_app"
set "DB_PASSWORD="
set /p "DB_PASSWORD="<"%USERPROFILE%\.config\seulgae-odyssey\odyssey_app.password"

set "DB_MIGRATOR_USERNAME=odyssey_migrator"
set "DB_MIGRATOR_PASSWORD="
set /p "DB_MIGRATOR_PASSWORD="<"%USERPROFILE%\.config\seulgae-odyssey\odyssey_migrator.password"

if not defined DB_PASSWORD exit /b 1
if not defined DB_MIGRATOR_PASSWORD exit /b 1
