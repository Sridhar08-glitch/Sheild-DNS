# build-installer.ps1 — Builds ShieldDNS and compiles the Inno Setup installer.
# Usage:  .\build-installer.ps1
# Requires: .NET 10 SDK, Inno Setup 6 (https://jrsoftware.org/isinfo.php)

param(
    [string]$InnoSetup = "C:\Program Files (x86)\Inno Setup 6\ISCC.exe"
)

$ErrorActionPreference = "Stop"

Write-Host ""
Write-Host "  ShieldDNS Installer Builder" -ForegroundColor Cyan
Write-Host "  ───────────────────────────" -ForegroundColor DarkGray
Write-Host ""

# 1. Self-contained publish (win-x64, no .NET required on target machine)
Write-Host "[1/2] Building self-contained release..." -ForegroundColor Yellow
dotnet publish ShieldDNS\ShieldDNS.csproj `
    -c Release `
    -r win-x64 `
    --self-contained true `
    -p:PublishSingleFile=false `
    -o ShieldDNS\publish-sc

if ($LASTEXITCODE -ne 0) { Write-Error "dotnet publish failed."; exit 1 }

Write-Host "      Build OK." -ForegroundColor Green

# 2. Compile installer
Write-Host "[2/2] Compiling installer with Inno Setup..." -ForegroundColor Yellow

if (-not (Test-Path $InnoSetup)) {
    Write-Host ""
    Write-Host "  Inno Setup not found at: $InnoSetup" -ForegroundColor Red
    Write-Host "  Download it from https://jrsoftware.org/isinfo.php and re-run," -ForegroundColor Red
    Write-Host "  or pass -InnoSetup <path\to\ISCC.exe>" -ForegroundColor Red
    exit 1
}

& $InnoSetup setup.iss

if ($LASTEXITCODE -ne 0) { Write-Error "Inno Setup compilation failed."; exit 1 }

Write-Host ""
Write-Host "  Done!  Installer: ShieldDNS-Setup.exe" -ForegroundColor Green
Write-Host ""
