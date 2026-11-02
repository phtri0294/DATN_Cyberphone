#Requires -Version 5.1
<#
CyberPhone Sprint 2 - Local development launcher (Windows PowerShell / PowerShell 7)

Place this file at: CyberPhone_Sprint2/backend/run-backend.ps1
Run from the backend directory: .\run-backend.ps1

- Prompts securely for the SQL password at every launch.
- Uses an existing JWT_SECRET_BASE64 if valid, or creates a new dev-only key.
- Does not write credentials or JWT keys to files.
- Explicitly selects the Spring Boot main class for this project.
#>

param(
    [string]$DbUser = 'cyberphone_app',
    [string]$DbUrl = 'jdbc:sqlserver://localhost:1433;databaseName=CyberPhoneDB;encrypt=true;trustServerCertificate=true'
)

$ErrorActionPreference = 'Stop'

if (-not (Test-Path -LiteralPath (Join-Path $PSScriptRoot 'pom.xml') -PathType Leaf)) {
    throw 'Cannot find backend/pom.xml next to run-backend.ps1. Place the script inside the backend folder.'
}

if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    throw 'Maven (mvn) was not found. Install Maven and reopen PowerShell.'
}

$env:DB_URL = $DbUrl
$env:DB_USER = $DbUser
$env:CORS_ORIGIN = 'http://localhost:5173'

Write-Host ''
Write-Host '=== CyberPhone Sprint 2 - Start Backend ===' -ForegroundColor Cyan
Write-Host "Database login: $DbUser"
Write-Host 'Please enter the SQL Server password (input is hidden).'

$securePassword = $null
try {
    $securePassword = Read-Host 'SQL password' -AsSecureString
    $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $securePassword).Password
    if ([string]::IsNullOrEmpty($env:DB_PASSWORD)) {
        throw 'SQL password is empty. Run the script again and enter the actual password.'
    }
}
finally {
    if ($null -ne $securePassword) {
        $securePassword.Dispose()
    }
}

try {
    if ([string]::IsNullOrWhiteSpace($env:JWT_SECRET_BASE64)) {
        $jwtBytes = New-Object byte[] 32
        $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
        try {
            $rng.GetBytes($jwtBytes)
            $env:JWT_SECRET_BASE64 = [Convert]::ToBase64String($jwtBytes)
        }
        finally {
            $rng.Dispose()
            [Array]::Clear($jwtBytes, 0, $jwtBytes.Length)
        }
        Write-Host 'Generated a temporary JWT key for local development.' -ForegroundColor Yellow
    }
    else {
        $decodedKey = $null
        try {
            $decodedKey = [Convert]::FromBase64String($env:JWT_SECRET_BASE64)
            if ($decodedKey.Length -lt 32) {
                throw 'JWT secret must contain at least 32 bytes.'
            }
        }
        catch {
            throw 'JWT_SECRET_BASE64 already exists but is invalid. Fix/remove it and run again.'
        }
        finally {
            if ($null -ne $decodedKey) {
                [Array]::Clear($decodedKey, 0, $decodedKey.Length)
            }
        }
        Write-Host 'Using the JWT key already configured in this terminal.'
    }

    Write-Host "DB password configured: $(-not [string]::IsNullOrEmpty($env:DB_PASSWORD))"
    Write-Host "JWT key length: $($env:JWT_SECRET_BASE64.Length)"
    Write-Host 'Starting Spring Boot at http://localhost:8080 ...' -ForegroundColor Green
    Write-Host 'Press Ctrl+C to stop the backend.'
    Write-Host ''

    Push-Location -LiteralPath $PSScriptRoot
    try {
        & mvn 'spring-boot:run' '-Dspring-boot.run.main-class=vn.cyberphone.CyberPhoneApplication'
        if ($LASTEXITCODE -ne 0) {
            Write-Warning "Maven exited with code $LASTEXITCODE. Review the error above."
        }
    }
    finally {
        Pop-Location
    }
}
finally {
    Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
    Write-Host 'Backend process ended; DB_PASSWORD removed from this PowerShell session.'
}
