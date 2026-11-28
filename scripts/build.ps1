$ErrorActionPreference = 'Stop'

$env:JAVA_HOME = 'D:\Android\jdk-21\jdk-21.0.13.1+2'
$env:ANDROID_HOME = 'D:\Android\sdk'
$env:ANDROID_SDK_ROOT = 'D:\Android\sdk'
$env:GRADLE_USER_HOME = 'D:\Android\gradle-home'

Set-Location 'D:\NoScroll'

& .\gradlew.bat :app:assembleRelease
if ($LASTEXITCODE -ne 0) { throw 'Build failed' }

New-Item -ItemType Directory -Force -Path 'D:\NoScroll\dist' | Out-Null
Copy-Item 'D:\NoScroll\app\build\outputs\apk\release\app-release.apk' `
    'D:\NoScroll\dist\NoScroll-1.0.1.apk' -Force

$apk = Get-Item 'D:\NoScroll\dist\NoScroll-1.0.1.apk'
Write-Host "APK: $($apk.FullName) ($([math]::Round($apk.Length / 1MB, 2)) MB)"
