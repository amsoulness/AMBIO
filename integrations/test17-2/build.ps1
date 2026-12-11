$ErrorActionPreference='Stop'
$repo=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
Push-Location $repo
try {
  foreach($script in @('integrations/music-overlays/apply.py','integrations/music-final/apply.py','integrations/music-final/test17-ui.py','integrations/test17-1/apply.py','integrations/test17-2/apply.py','integrations/test17-2/apply_matching.py','integrations/test17-2/build200.py')) {
    python $script
    if($LASTEXITCODE -ne 0){throw "Patch failed: $script"}
  }
  $jdk=Get-ChildItem "$env:LOCALAPPDATA/JetBrains/Kotlin/extract.cache" -Filter javac.exe -Recurse | Where-Object FullName -Match 'jdk-21' | Select-Object -First 1
  if(-not $jdk){throw 'JDK 21 not found'}
  $env:JAVA_HOME=$jdk.Directory.Parent.FullName
  $env:ANDROID_HOME=[IO.Path]::GetFullPath((Join-Path $repo '../android-sdk'))
  & ./.ambient-build/synkplay/kotlin.bat build -m shared -p android -v release --project-dir ./.ambient-build/synkplay
  if($LASTEXITCODE -ne 0){throw 'Locked Watch Together entry wrapper build failed'}
  python integrations/original-apps/package-watch.py
  if($LASTEXITCODE -ne 0){throw 'Locked Watch Together Android library packaging failed'}
  $gradleProps='.ambient-build/echo/gradle.properties'
  $props=Get-Content $gradleProps -Raw
  $props=$props -replace 'kotlin\.daemon\.jvmargs=-Xmx\d+g','kotlin.daemon.jvmargs=-Xmx5g'
  Set-Content -Path $gradleProps -Value $props -NoNewline
  & ./.ambient-build/echo/gradlew.bat -p .ambient-build/echo -PAMBIO_MASTER_API_URL=https://ambio-master-control.vercel.app :app:testUniversalFossDebugUnitTest :audio-dsp:testDebugUnitTest :canvas:test :core:testDebugUnitTest :domain:test :dsp-core:test :innertube:testDebugUnitTest :lrclib:testDebugUnitTest :lyrics:testDebugUnitTest :metadata:test :playback:testFossDebugUnitTest :usbaudio:testDebugUnitTest :app:assembleRelease :app:ambientVerifyUiCompatibility --continue --console=plain --max-workers=1
  if($LASTEXITCODE -ne 0){throw 'Test 17.9 verification failed'}
} finally {Pop-Location}
