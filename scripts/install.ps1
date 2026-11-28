$ErrorActionPreference = 'Stop'

$adb = 'D:\Android\sdk\platform-tools\adb.exe'
$apk = 'D:\NoScroll\dist\NoScroll-1.0.1.apk'

$devices = & $adb devices
if ($devices -notmatch 'device$') {
    throw 'Nessun telefono collegato. Abilita Debug USB e autorizza il PC.'
}

& $adb install -r $apk
& $adb shell am start -n com.noscroll.app/.MainActivity
Write-Host 'NoScroll installato e avviato.'
