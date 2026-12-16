$ErrorActionPreference = 'Stop'

$credentialDirectory = Join-Path $env:USERPROFILE '.config\seulgae-odyssey'

$env:SPRING_PROFILES_ACTIVE = 'local'

$env:DB_URL = 'jdbc:postgresql://localhost:5432/odyssey?currentSchema=odyssey'
# Server PostgreSQL listens on 127.0.0.1 only. Start the SSH tunnel first: ssh -N -L 5432:127.0.0.1:5432 prd

$env:DB_USERNAME = 'odyssey_app'
$env:DB_PASSWORD = [IO.File]::ReadAllText(
    (Join-Path $credentialDirectory 'odyssey_app.password')
).Trim()

$env:DB_MIGRATOR_USERNAME = 'odyssey_migrator'
$env:DB_MIGRATOR_PASSWORD = [IO.File]::ReadAllText(
    (Join-Path $credentialDirectory 'odyssey_migrator.password')
).Trim()

Write-Host "Odyssey local environment loaded. Passwords are not printed."
