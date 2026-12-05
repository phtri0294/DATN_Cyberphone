
# Same command convention as V15: cd backend; .\run-backend.ps1
$ErrorActionPreference = 'Stop'
$Root = Split-Path $PSScriptRoot -Parent
$Local = Join-Path $Root 'config\backend.local.env'
if (-not (Test-Path -LiteralPath $Local)) {
    Write-Host 'Configuration is missing. First run .\setup-local.ps1' -ForegroundColor Yellow
    exit 1
}
& (Join-Path $Root 'scripts\start-backend.ps1')
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
