$ErrorActionPreference = 'Stop'

$adb = 'D:\Android\sdk\platform-tools\adb.exe'
$outDir = 'D:\NoScroll\fixtures'
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$remote = '/sdcard/noscroll-window.xml'
& $adb shell uiautomator dump $remote | Out-Null
& $adb pull $remote "$outDir\window-$stamp.xml" | Out-Null
& $adb shell rm $remote | Out-Null

Write-Host "Dump: $outDir\window-$stamp.xml"
Write-Host 'Ripeti su: Home, Shorts player, video lungo, ricerca, canale, transizione.'
