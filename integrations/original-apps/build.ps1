param([string]$AndroidSdk = $env:ANDROID_HOME, [string]$OutputDirectory)
$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
if (-not $AndroidSdk) { throw 'Set ANDROID_HOME or pass -AndroidSdk.' }
$env:ANDROID_HOME = [IO.Path]::GetFullPath($AndroidSdk)
& (Join-Path $PSScriptRoot 'prepare.ps1') -AndroidSdk $env:ANDROID_HOME
if ($LASTEXITCODE -ne 0) { throw 'Source preparation failed.' }
Push-Location $root
try {
    & python (Join-Path $PSScriptRoot 'branding.py')
    if ($LASTEXITCODE -ne 0) { throw 'Ambient branding failed.' }
    & python (Join-Path $PSScriptRoot 'align-ui.py')
    if ($LASTEXITCODE -ne 0) { throw 'UI library alignment failed.' }
    & python (Join-Path $PSScriptRoot 'theme-and-notifications.py')
    if ($LASTEXITCODE -ne 0) { throw 'Theme and notification integration failed.' }
    & python (Join-Path $PSScriptRoot 'playback-notifications.py')
    if ($LASTEXITCODE -ne 0) { throw 'Playback notification integration failed.' }
    & python (Join-Path $PSScriptRoot 'logo-assets.py')
    if ($LASTEXITCODE -ne 0) { throw 'Logo integration failed.' }
    & python (Join-Path $PSScriptRoot 'native-notification.py')
    if ($LASTEXITCODE -ne 0) { throw 'Native playback notification integration failed.' }
    & python (Join-Path $PSScriptRoot 'default-settings.py')
    if ($LASTEXITCODE -ne 0) { throw 'Default settings integration failed.' }
    & python (Join-Path $PSScriptRoot 'ambio-branding.py')
    if ($LASTEXITCODE -ne 0) { throw 'AMBIO branding integration failed.' }
    & python (Join-Path $PSScriptRoot 'ringtone-fix.py')
    if ($LASTEXITCODE -ne 0) { throw 'Ringtone integration failed.' }
    & python (Join-Path $PSScriptRoot 'reported-bugs.py')
    if ($LASTEXITCODE -ne 0) { throw 'Reported bug fixes failed.' }
    & python (Join-Path $PSScriptRoot 'watch-playback-fixes.py')
    if ($LASTEXITCODE -ne 0) { throw 'Watch playback integration failed.' }
    & python (Join-Path $PSScriptRoot 'notification-controls.py')
    if ($LASTEXITCODE -ne 0) { throw 'Notification control integration failed.' }
    & python (Join-Path $PSScriptRoot 'direct-updater.py')
    if ($LASTEXITCODE -ne 0) { throw 'Direct updater integration failed.' }
    & python (Join-Path $PSScriptRoot 'room-browser.py')
    if ($LASTEXITCODE -ne 0) { throw 'Room browser integration failed.' }
    & python (Join-Path $PSScriptRoot 'brand-sweep.py')
    & python (Join-Path $PSScriptRoot 'video-quality.py')
    if ($LASTEXITCODE -ne 0) { throw 'Display name integration failed.' }
    & python (Join-Path $PSScriptRoot 'ringtone-download.py')
    if ($LASTEXITCODE -ne 0) { throw 'Ringtone download integration failed.' }
    & python (Join-Path $PSScriptRoot 'watch-preview9.py')
    if ($LASTEXITCODE -ne 0) { throw 'Watch Preview 9 integration failed.' }
    & python (Join-Path $PSScriptRoot 'watch-hls.py')
    if ($LASTEXITCODE -ne 0) { throw 'HLS quality integration failed.' }
    & python (Join-Path $PSScriptRoot 'updater-install-fix.py')
    if ($LASTEXITCODE -ne 0) { throw 'Watch app version integration failed.' }
    & python (Join-Path $PSScriptRoot 'headset-pause.py')
    if ($LASTEXITCODE -ne 0) { throw 'Headset pause setting integration failed.' }
    & python (Join-Path $PSScriptRoot 'preview12.py')
    if ($LASTEXITCODE -ne 0) { throw 'Preview 12 integration failed.' }
    & python (Join-Path $PSScriptRoot 'public-drive.py')
    if ($LASTEXITCODE -ne 0) { throw 'Public Drive integration failed.' }
    & python (Join-Path $PSScriptRoot 'music-scroll.py')
    if ($LASTEXITCODE -ne 0) { throw 'Music thumbnail optimization failed.' }
    & python (Join-Path $PSScriptRoot 'participant-controls.py')
    if ($LASTEXITCODE -ne 0) { throw 'Participant control integration failed.' }
    & python (Join-Path $PSScriptRoot 'update-storage.py')
    if ($LASTEXITCODE -ne 0) { throw 'Update cleanup integration failed.' }
    & python (Join-Path $PSScriptRoot 'test14.py')
    if ($LASTEXITCODE -ne 0) { throw 'Test 14 integration failed.' }
    & python (Join-Path $PSScriptRoot 'info-motion.py')
    if ($LASTEXITCODE -ne 0) { throw 'Info page motion integration failed.' }
    & python (Join-Path $PSScriptRoot 'lyrics-sync.py')
    if ($LASTEXITCODE -ne 0) { throw 'Synced lyrics selection integration failed.' }
    & python (Join-Path $PSScriptRoot 'full-mochy-lyrics.py')
    if ($LASTEXITCODE -ne 0) { throw 'Mochy lyrics integration failed.' }
    & python (Join-Path $PSScriptRoot 'test15.py')
    if ($LASTEXITCODE -ne 0) { throw 'Test 15 integration failed.' }
    & python (Join-Path $PSScriptRoot 'preview-version.py')
    & '.\.ambient-build\synkplay\kotlin.bat' build -m shared -p android -v release --project-dir '.ambient-build/synkplay'
    if ($LASTEXITCODE -ne 0) { throw 'Original Synkplay library build failed.' }
    & python (Join-Path $PSScriptRoot 'package-watch.py')
    if ($LASTEXITCODE -ne 0) { throw 'Watch library packaging failed.' }
    & python (Join-Path $PSScriptRoot 'isolate-mpv.py')
    if ($LASTEXITCODE -ne 0) { throw 'Native library isolation failed.' }
    & '.\.ambient-build\echo\gradlew.bat' -p '.ambient-build/echo' :app:ambientVerifyUiCompatibility :app:assembleUniversalFossRelease --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Combined Android build failed.' }
    $apk = Get-ChildItem '.ambient-build/echo/app/build/outputs/apk' -Filter '*.apk' -Recurse |
        Where-Object FullName -Match 'universal.*foss.*release' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $apk) { throw 'Build returned success without the expected APK.' }
    & python (Join-Path $PSScriptRoot 'verify-apk.py') $apk.FullName
    if ($LASTEXITCODE -ne 0) { throw 'Combined APK content verification failed.' }
    $buildTools = Get-ChildItem (Join-Path $env:ANDROID_HOME 'build-tools') -Directory |
        Sort-Object Name -Descending | Select-Object -First 1
    & (Join-Path $buildTools.FullName 'apksigner.bat') verify $apk.FullName
    if ($LASTEXITCODE -ne 0) { throw 'APK signature verification failed.' }
    $metadata = (& (Join-Path $buildTools.FullName 'aapt2.exe') dump badging $apk.FullName) -join "`n"
    if ($metadata.Contains('application-debuggable')) { throw 'Expected a non-debuggable release APK.' }
    $manifestTree = (& (Join-Path $buildTools.FullName 'aapt2.exe') dump xmltree --file AndroidManifest.xml $apk.FullName) -join "`n"
    $launcherCount = @($manifestTree -split "`n" | Where-Object { $_ -match 'android.intent.category.LAUNCHER' }).Count
    if ($launcherCount -ne 1) {
        throw 'The APK must have exactly one phone launcher.'
    }
    if ($OutputDirectory) {
        New-Item -ItemType Directory -Path $OutputDirectory -Force | Out-Null
        $destination = Join-Path $OutputDirectory 'AMBIO-by-ASLNS-Android-preview.apk'
        Copy-Item -LiteralPath $apk.FullName -Destination $destination -Force
        (Get-FileHash $destination -Algorithm SHA256).Hash | Set-Content ($destination + '.sha256')
    }
    Write-Output "Built combined original-app APK: $($apk.FullName)"
} finally { Pop-Location }
