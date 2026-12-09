$ErrorActionPreference='Stop'
$repo=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
Push-Location $repo
try {
 foreach($script in @('integrations/music-overlays/apply.py','integrations/music-final/apply.py','integrations/music-final/test17-ui.py','integrations/test17-1/apply.py')) {
  python $script
  if($LASTEXITCODE -ne 0){throw "Patch failed: $script"}
 }
 & ./.ambient-build/echo/gradlew.bat -p .ambient-build/echo :app:testUniversalFossDebugUnitTest :audio-dsp:testDebugUnitTest :canvas:test :core:testDebugUnitTest :domain:test :dsp-core:test :innertube:testDebugUnitTest :lrclib:testDebugUnitTest :lyrics:testDebugUnitTest :metadata:test :playback:testFossDebugUnitTest :usbaudio:testDebugUnitTest :app:assembleRelease :app:ambientVerifyUiCompatibility --continue --console=plain --max-workers=2
 if($LASTEXITCODE -ne 0){throw 'Test17.1 verification failed'}
} finally {Pop-Location}
