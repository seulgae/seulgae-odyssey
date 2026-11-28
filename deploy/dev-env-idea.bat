@echo off

set "SPRING_PROFILES_ACTIVE=local"

set "DB_URL=jdbc:postgresql://192.168.250.10:5432/odyssey?currentSchema=odyssey"

set "DB_USERNAME=odyssey_app"
set "DB_PASSWORD="
set /p "DB_PASSWORD="<"%USERPROFILE%\.config\seulgae-odyssey\odyssey_app.password"

set "DB_MIGRATOR_USERNAME=odyssey_migrator"
set "DB_MIGRATOR_PASSWORD="
set /p "DB_MIGRATOR_PASSWORD="<"%USERPROFILE%\.config\seulgae-odyssey\odyssey_migrator.password"

if not defined DB_PASSWORD exit /b 1
if not defined DB_MIGRATOR_PASSWORD exit /b 1
