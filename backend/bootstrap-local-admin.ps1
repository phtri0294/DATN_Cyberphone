# Explicit one-time ADMIN bootstrap for fresh LOCAL Cyberphone_DATN_CODE0083 only.
# No default credentials and no password saved to ZIP, env file, Git or terminal history.
$ErrorActionPreference='Stop'
$User=Read-Host 'New LOCAL admin username (3..60)' 
$Email=Read-Host 'New LOCAL admin email'
$Secure=Read-Host 'New LOCAL admin password (at least 12 characters)' -AsSecureString
$ptr=[IntPtr]::Zero
try {
    $ptr=[Runtime.InteropServices.Marshal]::SecureStringToBSTR($Secure)
    $password=[Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
} finally {if($ptr -ne [IntPtr]::Zero){[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)}}
if([string]::IsNullOrWhiteSpace($password) -or $password.Length -lt 12){throw 'Admin password must be at least 12 characters'}
$env:CYBERPHONE_DEV_BOOTSTRAP_ADMIN='true'
$env:CYBERPHONE_DEV_ADMIN_USERNAME=$User
$env:CYBERPHONE_DEV_ADMIN_EMAIL=$Email
$env:CYBERPHONE_DEV_ADMIN_PASSWORD=$password
$password=$null
try {
    Write-Host 'One-shot local bootstrap enabled. Stop this Spring process (Ctrl+C) after startup, then run run-backend.ps1 normally.'
    & (Join-Path $PSScriptRoot 'run-backend.ps1')
} finally {
    Remove-Item Env:\CYBERPHONE_DEV_BOOTSTRAP_ADMIN,Env:\CYBERPHONE_DEV_ADMIN_USERNAME,Env:\CYBERPHONE_DEV_ADMIN_EMAIL,Env:\CYBERPHONE_DEV_ADMIN_PASSWORD -ErrorAction SilentlyContinue
}
