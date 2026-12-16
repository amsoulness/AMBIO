param(
    [string]$AndroidSdk = $env:ANDROID_HOME,
    [string]$OutputDirectory,
    [string]$MasterApiUrl = 'https://ambio-master-control-v1.vercel.app',
    [string]$ApplicationId = 'com.aslns.ambio.music',
    [string]$VersionName = '1.0.0',
    [int]$VersionCode = 1,
    [string]$SigningKeyStore = $env:AMBIO_SIGNING_KEYSTORE
)
$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
if (-not $AndroidSdk) { throw 'Set ANDROID_HOME or pass -AndroidSdk.' }
$env:ANDROID_HOME = [IO.Path]::GetFullPath($AndroidSdk)
& (Join-Path $PSScriptRoot 'prepare.ps1') -AndroidSdk $env:ANDROID_HOME -ApplicationId $ApplicationId -VersionName $VersionName -VersionCode $VersionCode
if ($LASTEXITCODE -ne 0) { throw 'Source preparation failed.' }
Push-Location $root
try {
    $env:AMBIO_VERSION_NAME = $VersionName
    $env:AMBIO_VERSION_CODE = "$VersionCode"
    $env:AMBIO_APPLICATION_ID = $ApplicationId
    if ($SigningKeyStore) {
        if (-not (Test-Path -LiteralPath $SigningKeyStore -PathType Leaf)) { throw 'The configured AMBIO signing keystore does not exist.' }
        Copy-Item -LiteralPath $SigningKeyStore -Destination '.ambient-build/echo/keystore.jks' -Force
        foreach ($name in @('STORE_PASSWORD','KEY_ALIAS','KEY_PASSWORD')) {
            if (-not [Environment]::GetEnvironmentVariable($name)) { throw "Set $name in the current process before building a fresh-signed release." }
        }
    }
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
    & python (Join-Path $PSScriptRoot 'notification-controls.py')
    if ($LASTEXITCODE -ne 0) { throw 'Notification control integration failed.' }
    & python (Join-Path $PSScriptRoot 'direct-updater.py')
    if ($LASTEXITCODE -ne 0) { throw 'Direct updater integration failed.' }
    & python (Join-Path $PSScriptRoot 'brand-sweep.py')
    & python (Join-Path $PSScriptRoot 'ringtone-download.py')
    if ($LASTEXITCODE -ne 0) { throw 'Ringtone download integration failed.' }
    & python (Join-Path $PSScriptRoot 'headset-pause.py')
    if ($LASTEXITCODE -ne 0) { throw 'Headset pause setting integration failed.' }
    & python (Join-Path $PSScriptRoot 'preview12.py')
    if ($LASTEXITCODE -ne 0) { throw 'Preview 12 integration failed.' }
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
    & python (Join-Path $PSScriptRoot 'release-compat.py')
    if ($LASTEXITCODE -ne 0) { throw 'Release compatibility integration failed.' }
    & python (Join-Path $root 'integrations/test17-2/release204.py')
    if ($LASTEXITCODE -ne 0) { throw 'Music video recovery integration failed.' }
    & python (Join-Path $root 'integrations/music-ui/apply.py')
    if ($LASTEXITCODE -ne 0) { throw 'Music UI integration failed.' }
    & python (Join-Path $root 'integrations/music-final/apply.py')
    if ($LASTEXITCODE -ne 0) { throw 'Music feature integration failed.' }
    foreach ($name in @('ManualSourcePicker.kt','ManualSourcePickerTest.kt')) {
        $destination = if ($name.EndsWith('Test.kt')) { '.ambient-build/echo/app/src/test/kotlin/echo/music/iad1tya/ui/musicdesign' } else { '.ambient-build/echo/app/src/main/kotlin/echo/music/iad1tya/ui/musicdesign' }
        New-Item -ItemType Directory -Path $destination -Force | Out-Null
        Copy-Item -LiteralPath (Join-Path $root ('integrations/test17-2/' + $name)) -Destination $destination -Force
    }
    $serverTest = '.ambient-build/echo/app/src/test/kotlin/echo/music/iad1tya/listentogether/ListenTogetherServersTest.kt'
    $serverTestText = [IO.File]::ReadAllText($serverTest)
    $serverTestText = $serverTestText.Replace('"wss://metroserverx.meowery.eu/ws"', 'ListenTogetherServers.FALLBACK_SERVERS.first().url')
    [IO.File]::WriteAllText($serverTest, $serverTestText, [Text.UTF8Encoding]::new($false))
    & python (Join-Path $PSScriptRoot 'video-stability.py')
    if ($LASTEXITCODE -ne 0) { throw 'Native video stall recovery integration failed.' }
    & python (Join-Path $PSScriptRoot 'preview-version.py')
    & python (Join-Path $PSScriptRoot 'version-identity.py')
    if ($LASTEXITCODE -ne 0) { throw 'Installed-package version identity integration failed.' }
    & python (Join-Path $PSScriptRoot 'head-office-startup.py')
    if ($LASTEXITCODE -ne 0) { throw 'Master Control public config startup integration failed.' }
    Remove-Item -LiteralPath '.ambient-build/echo/app/src/main/kotlin/com/music/echo/ui/screens/settings/AboutScreen.kt' -Force -ErrorAction SilentlyContinue
    Remove-Item -LiteralPath '.ambient-build/echo/app/src/main/kotlin/com/music/echo/ui/musicdesign' -Recurse -Force -ErrorAction SilentlyContinue
    & python (Join-Path $PSScriptRoot 'music-prune.py')
    if ($LASTEXITCODE -ne 0) { throw 'Music package pruning failed.' }
    & '.\.ambient-build\echo\gradlew.bat' -p '.ambient-build/echo' "-PAMBIO_MASTER_API_URL=$MasterApiUrl" :app:ambientVerifyUiCompatibility :app:testUniversalFossDebugUnitTest :app:assembleUniversalFossRelease --console=plain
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
        $versionMatch = [regex]::Match([IO.File]::ReadAllText((Join-Path $root '.ambient-build/echo/app/build.gradle.kts')), 'versionName\s*=\s*"([^"]+)"')
        if (-not $versionMatch.Success) { throw 'Could not read the configured AMBIO version name.' }
        $destination = Join-Path $OutputDirectory ('AMBIO-v' + $versionMatch.Groups[1].Value + '.apk')
        Copy-Item -LiteralPath $apk.FullName -Destination $destination -Force
        (Get-FileHash $destination -Algorithm SHA256).Hash | Set-Content ($destination + '.sha256')
    }
    Write-Output "Built AMBIO APK: $($apk.FullName)"
} finally { Pop-Location }
