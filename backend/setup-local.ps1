# CyberPhone_DATN - interactive one-time DEV setup (Windows PowerShell 5.1/7).
# Run: cd backend; Set-ExecutionPolicy -Scope Process Bypass; .\setup-local.ps1
# Does not create SQL logins or change server settings. Never displays passwords.
[CmdletBinding()]
param([switch]$Reconfigure)
$ErrorActionPreference = 'Stop'
$Root = Split-Path $PSScriptRoot -Parent
$Local = Join-Path $Root 'config\backend.local.env'
$KeyDir = Join-Path $Root '.local'
$Generator = Join-Path $PSScriptRoot 'tools\GenerateDevRsaKeys.java'

function Read-Value([string]$Prompt, [string]$Default) {
    $inputValue = Read-Host "$Prompt [$Default]"
    if ([string]::IsNullOrWhiteSpace($inputValue)) { return $Default }
    return $inputValue.Trim()
}
function Is-Yes([string]$Prompt, [bool]$DefaultYes) {
    $suffix = if ($DefaultYes) { '[Y/n]' } else { '[y/N]' }
    $value = Read-Host "$Prompt $suffix"
    if ([string]::IsNullOrWhiteSpace($value)) { return $DefaultYes }
    return $value.Trim().ToLowerInvariant() -in @('y','yes','c','co')
}
function Check-SingleLine([string]$Field, [string]$Value) {
    if ($null -eq $Value -or $Value.Contains("`r") -or $Value.Contains("`n")) {
        throw "Invalid value for $Field (multiple lines are forbidden)"
    }
}
function Read-Existing([string]$Path) {
    $entries = @{}
    if (-not (Test-Path -LiteralPath $Path)) { return $entries }
    foreach ($ln in [System.IO.File]::ReadAllLines($Path)) {
        if ($ln.Trim().Length -eq 0 -or $ln.TrimStart().StartsWith('#')) { continue }
        $eq = $ln.IndexOf('=')
        if ($eq -gt 0) { $entries[$ln.Substring(0,$eq).Trim()] = $ln.Substring($eq+1) }
    }
    return $entries
}
if (Test-Path -LiteralPath $Local) {
    $existing = Read-Existing $Local
    $required = @('CYBERPHONE_V36_DB_URL','CYBERPHONE_V36_DB_NAME_EXPECTED','CYBERPHONE_V36_DB_USER',
       'CYBERPHONE_V36_DB_PASSWORD','CYBERPHONE_V36_JWT_ISSUER','CYBERPHONE_V36_JWT_AUDIENCE',
       'CYBERPHONE_V36_ACCESS_PUBKEY_ABSOLUTE_PATH','CYBERPHONE_V36_REFRESH_PUBKEY_ABSOLUTE_PATH')
    $complete = $true
    foreach ($name in $required) {
        if (-not $existing.ContainsKey($name) -or [string]::IsNullOrWhiteSpace($existing[$name])) { $complete=$false }
    }
    if ($complete -and -not $Reconfigure) {
        Write-Host 'Local config already has required values. No changes were made.' -ForegroundColor Green
        Write-Host 'Use .\setup-local.ps1 -Reconfigure to enter replacement values (with confirmation).'
        exit 0
    }
    if (-not (Is-Yes 'Existing config was found. Enter values again? (old file will be backed up locally)' $true)) {
        Write-Host 'Cancelled. Existing local config was not changed.'; exit 0
    }
}
Write-Host '=== CyberPhone_DATN: local database and RSA verification keys ===' -ForegroundColor Cyan
Write-Host 'Enter SQL Server Authentication credentials (this does NOT create a SQL Server user).'
Write-Host 'Your SSMS currently shows a default instance. Check its TCP/IP port in SQL Server Configuration Manager.'
$HostName = Read-Value 'SQL Server host' 'localhost'
$PortString = Read-Value 'SQL Server TCP port' '1433'
$Port = 0
if (-not [int]::TryParse($PortString, [ref]$Port) -or $Port -lt 1 -or $Port -gt 65535) { throw 'Invalid TCP port (1..65535).' }
if ($HostName -notmatch '^[a-zA-Z0-9_.-]+$') { throw 'Invalid SQL host. Use an IP or hostname (no URL or semicolons).' }
$User = Read-Value 'SQL Server username (SQL Authentication)' 'sa'
if ($User -match '[\r\n]') { throw 'Invalid username' }
$Secret = Read-Host 'SQL Server password (hidden)' -AsSecureString
$ptr = [IntPtr]::Zero
try {
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($Secret)
    $Password = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
} finally {
    if ($ptr -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
}
if ([string]::IsNullOrWhiteSpace($Password)) { throw 'SQL Server password cannot be blank.' }
$Issuer = Read-Value 'JWT issuer' 'cyberphone-datn-local'
$Audience = Read-Value 'JWT audience' 'cyberphone-datn-api'
$AccessKid = 'local-access'
$RefreshKid = 'local-refresh'

$AccessKey = Join-Path $KeyDir 'access-public.pem'
$RefreshKey = Join-Path $KeyDir 'refresh-public.pem'
$PrivateA = Join-Path $KeyDir 'access-private.pem'
$PrivateR = Join-Path $KeyDir 'refresh-private.pem'
$keysExist = (Test-Path -LiteralPath $AccessKey) -and (Test-Path -LiteralPath $RefreshKey) -and
             (Test-Path -LiteralPath $PrivateA) -and (Test-Path -LiteralPath $PrivateR)
if ($keysExist) {
    Write-Host 'Existing DEV RSA key pairs in .local/ will be reused; no overwrite.'
} elseif (Is-Yes 'Generate TWO RSA-3072 DEV key pairs using JDK 21? (private keys stay in .local/)' $true) {
    $Java = Get-Command 'java.exe' -ErrorAction SilentlyContinue
    if ($null -eq $Java) { throw 'Java JDK 21 is required to generate local RSA keys.' }
    & $Java.Source $Generator $KeyDir
    if ($LASTEXITCODE -ne 0) { throw 'DEV key generation failed; no env was written.' }
} else {
    $AccessKey = Read-Host 'ABSOLUTE path of ACCESS RSA public key (PEM)'
    $RefreshKey = Read-Host 'ABSOLUTE path of REFRESH RSA public key (PEM)'
}
if (-not [System.IO.Path]::IsPathRooted($AccessKey) -or -not (Test-Path -LiteralPath $AccessKey -PathType Leaf)) {
    throw 'ACCESS PUBLIC RSA key must be an existing absolute file. No env was written.'
}
if (-not [System.IO.Path]::IsPathRooted($RefreshKey) -or -not (Test-Path -LiteralPath $RefreshKey -PathType Leaf)) {
    throw 'REFRESH PUBLIC RSA key must be an existing absolute file. No env was written.'
}
if ([System.IO.Path]::GetFullPath($AccessKey).Equals([System.IO.Path]::GetFullPath($RefreshKey),[StringComparison]::OrdinalIgnoreCase)) {
    throw 'Access and Refresh public keys must use two different files.'
}
# Developer convenience matching V15: accept SQL Server's local/self-signed TLS certificate
# ONLY on the local machine; keep strict certificate validation for other hosts.
$IsLoopback = $HostName.ToLowerInvariant() -in @('localhost','127.0.0.1')
$TrustCert = if ($IsLoopback) { 'true' } else { 'false' }
if ($IsLoopback) {
    Write-Host 'LOCAL DEV: TLS encryption stays enabled, SQL Server certificate validation is skipped for localhost only.' -ForegroundColor Yellow
}
$props = [ordered]@{
 'CYBERPHONE_V36_DB_URL' = "jdbc:sqlserver://$($HostName):$($Port);databaseName=Cyberphone_DATN_CODE0083;encrypt=true;trustServerCertificate=$TrustCert"
 'CYBERPHONE_V36_DB_NAME_EXPECTED' = 'Cyberphone_DATN_CODE0083'
 'CYBERPHONE_V36_DB_USER' = $User
 'CYBERPHONE_V36_DB_PASSWORD' = $Password
 'CYBERPHONE_V36_JWT_ISSUER' = $Issuer
 'CYBERPHONE_V36_JWT_AUDIENCE' = $Audience
 'CYBERPHONE_V36_ACCESS_KID' = $AccessKid
 'CYBERPHONE_V36_REFRESH_KID' = $RefreshKid
 'CYBERPHONE_V36_ACCESS_PUBKEY_ABSOLUTE_PATH' = [System.IO.Path]::GetFullPath($AccessKey)
 'CYBERPHONE_V36_REFRESH_PUBKEY_ABSOLUTE_PATH' = [System.IO.Path]::GetFullPath($RefreshKey)
 'CYBERPHONE_V36_ACCESS_PRIVATEKEY_ABSOLUTE_PATH' = [System.IO.Path]::GetFullPath($PrivateA)
 'CYBERPHONE_V36_REFRESH_PRIVATEKEY_ABSOLUTE_PATH' = [System.IO.Path]::GetFullPath($PrivateR)
 'CYBERPHONE_V36_TRUSTED_IMAGE_HOSTS' = ''
}
$lines = @('# CyberPhone_DATN - PRIVATE local config, generated by backend/setup-local.ps1.',
 '# Do not commit, email, screenshot or upload this file. JWT public keys only.')
foreach ($entry in $props.GetEnumerator()) {
    Check-SingleLine $entry.Key ([string]$entry.Value)
    $lines += ($entry.Key + '=' + [string]$entry.Value)
}
$parent = Split-Path $Local -Parent
[void](New-Item -ItemType Directory -Force -Path $parent)
if (Test-Path -LiteralPath $Local) {
    $backup = $Local + '.backup-' + (Get-Date -Format 'yyyyMMdd-HHmmss')
    Move-Item -LiteralPath $Local -Destination $backup
    Write-Host 'A local backup of your old configuration was created (contains secrets; keep private).'
}
[System.IO.File]::WriteAllLines($Local, $lines, [System.Text.UTF8Encoding]::new($false))
$Password = $null
Write-Host 'Created config/backend.local.env. Password and private keys were NOT printed.' -ForegroundColor Green
Write-Host 'NEXT: Run database/sqlserver/00_CODE0083_SETUP_DEV.sql and 01_CODE0083_SEED_CATALOG_DEV.sql in SSMS; then cd backend; mvn clean compile; .\run-backend.ps1'
Write-Host 'Note: Localhost uses encrypt=true with trustServerCertificate=true for DEV convenience only. Remote SQL hosts require valid TLS certificates.'
