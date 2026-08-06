# create-shortcuts.ps1
# Creates Start Menu and Desktop shortcuts for the ShieldDNS EXE in the publish folder.
# Run as Administrator (the app itself needs admin rights to work).

$exePath = Join-Path $PSScriptRoot "ShieldDNS\publish\ShieldDNS.exe"

if (-not (Test-Path $exePath)) {
    Write-Host "ShieldDNS.exe not found at: $exePath" -ForegroundColor Red
    Write-Host "Build the project first (dotnet publish) or run build-installer.ps1." -ForegroundColor Red
    exit 1
}

$shell = New-Object -ComObject WScript.Shell

function New-Shortcut([string]$destination) {
    $lnk = $shell.CreateShortcut($destination)
    $lnk.TargetPath       = $exePath
    $lnk.WorkingDirectory = Split-Path $exePath
    $lnk.Description      = "ShieldDNS — DNS ad and tracker blocker"
    $lnk.Save()
    Write-Host "  Created: $destination" -ForegroundColor Green
}

# Desktop shortcut
$desktop = [Environment]::GetFolderPath("Desktop")
New-Shortcut (Join-Path $desktop "ShieldDNS.lnk")

# Start Menu shortcut
$startMenu = Join-Path ([Environment]::GetFolderPath("StartMenu")) "Programs\ShieldDNS"
New-Item -ItemType Directory -Force -Path $startMenu | Out-Null
New-Shortcut (Join-Path $startMenu "ShieldDNS.lnk")

Write-Host ""
Write-Host "Shortcuts created. You can now find ShieldDNS in the Start Menu and on your Desktop." -ForegroundColor Cyan
