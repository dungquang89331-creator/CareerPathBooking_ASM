$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$images = Join-Path $root 'src/main/resources/static/images'
$css = Join-Path $root 'src/main/resources/static/css/galaxy-glass.css'
$url = 'https://upload.wikimedia.org/wikipedia/commons/e/ee/Quy_Nhon_city_from_above.jpg'
$tmp = Join-Path $images 'quy-nhon-download.tmp'
$dest = Join-Path $images 'quy-nhon-background.jpg'
try {
  Invoke-WebRequest -Uri $url -OutFile $tmp -UseBasicParsing -UserAgent 'CareerPathBooking-LocalAssetInstaller/1.0' -TimeoutSec 60
  Add-Type -AssemblyName System.Drawing
  $photo = [System.Drawing.Image]::FromFile($tmp)
  try {
    if ($photo.Width -lt 3840 -or $photo.Height -lt 2160) { throw 'Original 4K dimensions were not found.' }
    $width = $photo.Width; $height = $photo.Height
  } finally { $photo.Dispose() }
  Move-Item -Path $tmp -Destination $dest -Force
  $utf8 = New-Object System.Text.UTF8Encoding($false)
  $source = [System.IO.File]::ReadAllText($css)
  $updated = [regex]::Replace($source, '(?m)^\s*--gg-photo:.*$', "  --gg-photo: url('../images/quy-nhon-background.jpg');")
  [System.IO.File]::WriteAllText($css, $updated, $utf8)
  Write-Host "Installed local Quy Nhon background: ${width}x${height}. Restart Spring Boot and Ctrl+F5."
  Write-Host 'Photo: Pulencio, CC BY 2.0. See PHOTO-CREDITS.md.'
} finally { if (Test-Path $tmp) { Remove-Item $tmp -Force } }
