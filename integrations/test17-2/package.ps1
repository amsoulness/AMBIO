$ErrorActionPreference='Stop'
$repo=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$work=Split-Path $repo
$out=[IO.Path]::GetFullPath((Join-Path $work '../outputs'))
Push-Location $repo
try {
  $jdk=Get-ChildItem "$env:LOCALAPPDATA/JetBrains/Kotlin/extract.cache" -Filter javac.exe -Recurse | Where-Object FullName -Match 'jdk-21' | Select-Object -First 1
  $env:JAVA_HOME=$jdk.Directory.Parent.FullName
  $sdk=Join-Path $work 'android-sdk/build-tools/37.0.0'
  $source=Join-Path $repo '.ambient-build/echo/app/build/outputs/apk/universalFoss/release/app-universal-foss-release.apk'
  $old=Join-Path $out 'AMBIO-v0.1.0-test.16.apk'
  $cert=(& "$sdk/apksigner.bat" verify --print-certs $source 2>&1 | Out-String)
  if($LASTEXITCODE -ne 0){throw 'APK signature invalid'}
  $signature=(& "$sdk/apksigner.bat" verify --verbose $source 2>&1 | Out-String)
  if($LASTEXITCODE -ne 0 -or $signature -notmatch 'Verified using v2 scheme \(APK Signature Scheme v2\): true' -or $signature -notmatch 'Verified using v3 scheme \(APK Signature Scheme v3\): true'){throw 'APK must verify with both v2 and v3 signatures'}
  $previous=(& "$sdk/apksigner.bat" verify --print-certs $old 2>&1 | Out-String)
  if($LASTEXITCODE -ne 0){throw 'Previous signature invalid'}
  $pattern='certificate SHA-256 digest: ([a-fA-F0-9]+)'
  $fingerprint=[regex]::Match($cert,$pattern).Groups[1].Value
  if(-not $fingerprint -or $fingerprint -ne [regex]::Match($previous,$pattern).Groups[1].Value){throw 'Signing certificate changed from Test 16'}
  $manifest=(& "$sdk/aapt2.exe" dump badging $source 2>&1 | Out-String)
  if($LASTEXITCODE -ne 0 -or $manifest -notmatch "package: name='com.aslns.ambientnoise' versionCode='199' versionName='0.1.0-test.17.7'"){throw 'Wrong version/package'}
  if($manifest -match "testOnly='true'"){throw 'Release APK is marked testOnly'}
  python integrations/original-apps/verify-apk.py $source
  if($LASTEXITCODE -ne 0){throw 'Combined APK integrity failed'}
  $json=(python integrations/test17-2/verify.py $source | Out-String)
  if($LASTEXITCODE -ne 0){throw 'Regression/integrity gate failed'}
  $proof=$json | ConvertFrom-Json
  $proof | Add-Member -NotePropertyName signingCertificate -NotePropertyValue $fingerprint
  $proof | Add-Member -NotePropertyName signingMatchesTest16 -NotePropertyValue $true
  $proof | Add-Member -NotePropertyName passed -NotePropertyValue $true
  New-Item -ItemType Directory -Path $out -Force | Out-Null
  $apk=Join-Path $out 'AMBIO-v0.1.0-test.17.7.apk'
  Copy-Item -LiteralPath $source -Destination $apk -Force
  $hash=(Get-FileHash -Algorithm SHA256 -LiteralPath $apk).Hash.ToLowerInvariant()
  [IO.File]::WriteAllText($apk+'.sha256',$hash+'  '+[IO.Path]::GetFileName($apk)+"`n")
  $proof | Add-Member -NotePropertyName sha256 -NotePropertyValue $hash -Force
  $proof | ConvertTo-Json -Depth 6 | Set-Content (Join-Path $out 'AMBIO-Test17.7-verification.json') -Encoding utf8
  $proof | ConvertTo-Json -Depth 6 | Set-Content (Join-Path $work 'test177-publish-gate.json') -Encoding utf8
  $cert | Set-Content (Join-Path $work 'test177-signing.txt') -Encoding utf8
  $manifest | Set-Content (Join-Path $work 'test177-manifest.txt') -Encoding utf8
  $proof | ConvertTo-Json -Depth 6
} finally {Pop-Location}
