# generate-icons.ps1
# Generates ShieldDNS PNG icon files for the browser extension.
# Run once: .\generate-icons.ps1

Add-Type -AssemblyName System.Drawing

function New-ShieldIcon {
    param([int]$Size, [string]$OutputPath)

    $bmp = New-Object System.Drawing.Bitmap($Size, $Size)
    $g   = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode  = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
    $g.Clear([System.Drawing.Color]::Transparent)

    $m  = [float]($Size * 0.09)
    $cx = [float]($Size * 0.5)

    # --- Shield polygon ---
    $shieldPts = [System.Drawing.PointF[]]@(
        [System.Drawing.PointF]::new($cx,              $m),
        [System.Drawing.PointF]::new($Size - $m,       $m + $Size * 0.145),
        [System.Drawing.PointF]::new($Size - $m,       $m + $Size * 0.50),
        [System.Drawing.PointF]::new($cx,              $Size - $m),
        [System.Drawing.PointF]::new($m,               $m + $Size * 0.50),
        [System.Drawing.PointF]::new($m,               $m + $Size * 0.145)
    )

    # Fill — deep navy background circle
    $bgBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(255, 8, 12, 20))
    $g.FillEllipse($bgBrush, 0, 0, $Size, $Size)

    # Shield fill — emerald teal
    $shieldBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(255, 0, 217, 139))
    $g.FillPolygon($shieldBrush, $shieldPts)

    # --- Checkmark ---
    $pw = [float]($Size * 0.09)
    $pen = New-Object System.Drawing.Pen([System.Drawing.Color]::White, $pw)
    $pen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
    $pen.EndCap   = [System.Drawing.Drawing2D.LineCap]::Round
    $pen.LineJoin = [System.Drawing.Drawing2D.LineJoin]::Round

    $ckPts = [System.Drawing.PointF[]]@(
        [System.Drawing.PointF]::new($cx - $Size * 0.17, $cx + $Size * 0.01),
        [System.Drawing.PointF]::new($cx - $Size * 0.04, $cx + $Size * 0.16),
        [System.Drawing.PointF]::new($cx + $Size * 0.22, $cx - $Size * 0.13)
    )
    $g.DrawLines($pen, $ckPts)

    $pen.Dispose()
    $shieldBrush.Dispose()
    $bgBrush.Dispose()
    $g.Dispose()

    $bmp.Save($OutputPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
    Write-Host "  Created: $(Split-Path $OutputPath -Leaf)  ($Size x $Size)" -ForegroundColor Green
}

Write-Host ""
Write-Host "  ShieldDNS Icon Generator" -ForegroundColor Cyan
Write-Host "  ────────────────────────" -ForegroundColor DarkGray

$dir = Join-Path $PSScriptRoot "icons"
New-ShieldIcon -Size 16  -OutputPath (Join-Path $dir "icon16.png")
New-ShieldIcon -Size 48  -OutputPath (Join-Path $dir "icon48.png")
New-ShieldIcon -Size 128 -OutputPath (Join-Path $dir "icon128.png")

Write-Host ""
Write-Host "  Done - icons saved to: $dir" -ForegroundColor Green
Write-Host ""
