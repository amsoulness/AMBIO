$ErrorActionPreference = 'Stop'
$repo = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
Push-Location $repo
try {
    python integrations/music-overlays/apply.py
    if ($LASTEXITCODE -ne 0) { throw 'Music patch failed' }
    python integrations/music-final/apply.py
    if ($LASTEXITCODE -ne 0) { throw 'Expanded Music patch failed' }
    python integrations/music-final/test17-ui.py
    if ($LASTEXITCODE -ne 0) { throw 'Test17 UI patch failed' }
    python integrations/music-overlays/verify.py
    if ($LASTEXITCODE -ne 0) { throw 'Frozen-file check failed' }
    $init = (Resolve-Path integrations/music-overlays/test17.init.gradle).Path
    & ./.ambient-build/echo/gradlew.bat -p .ambient-build/echo -I $init :app:testUniversalFossDebugUnitTest :audio-dsp:testDebugUnitTest :canvas:test :core:testDebugUnitTest :domain:test :dsp-core:test :innertube:testDebugUnitTest :lrclib:testDebugUnitTest :lyrics:testDebugUnitTest :metadata:test :playback:testFossDebugUnitTest :usbaudio:testDebugUnitTest --continue --console=plain --max-workers=2
    if ($LASTEXITCODE -ne 0) { throw 'Music tests failed' }
    & ./.ambient-build/echo/gradlew.bat -p .ambient-build/echo -I $init :app:assembleRelease :app:ambientVerifyUiCompatibility --console=plain --max-workers=2
    if ($LASTEXITCODE -ne 0) { throw 'Music release failed' }
    python integrations/music-overlays/verify.py
    if ($LASTEXITCODE -ne 0) { throw 'Final frozen-file check failed' }
} finally { Pop-Location }
