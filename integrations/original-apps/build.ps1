param([string]$AndroidSdk = $env:ANDROID_HOME, [string]$OutputDirectory)
$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
if (-not $AndroidSdk) { throw 'Set ANDROID_HOME or pass -AndroidSdk.' }
$env:ANDROID_HOME = [IO.Path]::GetFullPath($AndroidSdk)
& (Join-Path $PSScriptRoot 'prepare.ps1') -AndroidSdk $env:ANDROID_HOME
if ($LASTEXITCODE -ne 0) { throw 'Source preparation failed.' }
Push-Location $root
try {
    & '.\.ambient-build\synkplay\kotlin.bat' build -m shared -p android --project-dir '.ambient-build/synkplay'
    if ($LASTEXITCODE -ne 0) { throw 'Original Synkplay library build failed.' }
    & python (Join-Path $PSScriptRoot 'package-watch.py')
    if ($LASTEXITCODE -ne 0) { throw 'Watch library packaging failed.' }
    & python (Join-Path $PSScriptRoot 'isolate-mpv.py')
    if ($LASTEXITCODE -ne 0) { throw 'Native library isolation failed.' }
    & '.\.ambient-build\echo\gradlew.bat' -p '.ambient-build/echo' :app:assembleUniversalFossDebug --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Combined Android build failed.' }
    $apk = Get-ChildItem '.ambient-build/echo/app/build/outputs/apk' -Filter '*.apk' -Recurse |
        Where-Object FullName -Match 'universal.*foss.*debug' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $apk) { throw 'Build returned success without the expected APK.' }
    & python (Join-Path $PSScriptRoot 'verify-apk.py') $apk.FullName
    if ($LASTEXITCODE -ne 0) { throw 'Combined APK content verification failed.' }
    if ($OutputDirectory) {
        New-Item -ItemType Directory -Path $OutputDirectory -Force | Out-Null
        $destination = Join-Path $OutputDirectory 'Ambient-Noise-by-Aslns-Android-preview.apk'
        Copy-Item -LiteralPath $apk.FullName -Destination $destination -Force
        (Get-FileHash $destination -Algorithm SHA256).Hash | Set-Content ($destination + '.sha256')
    }
    Write-Output "Built combined original-app APK: $($apk.FullName)"
} finally { Pop-Location }
