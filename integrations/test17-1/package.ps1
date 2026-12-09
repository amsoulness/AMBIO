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
 $previous=(& "$sdk/apksigner.bat" verify --print-certs $old 2>&1 | Out-String)
 if($LASTEXITCODE -ne 0){throw 'Previous signature invalid'}
 $pattern='certificate SHA-256 digest: ([a-fA-F0-9]+)'
 $fingerprint=[regex]::Match($cert,$pattern).Groups[1].Value
 if(-not $fingerprint -or $fingerprint -ne [regex]::Match($previous,$pattern).Groups[1].Value){throw 'Signing certificate changed'}
 $manifest=(& "$sdk/aapt2.exe" dump badging $source 2>&1 | Out-String)
 if($LASTEXITCODE -ne 0 -or $manifest -notmatch "package: name='com.aslns.ambientnoise' versionCode='193' versionName='0.1.0-test.17.1'"){throw 'Wrong version/package'}
 python integrations/original-apps/verify-apk.py $source
 if($LASTEXITCODE -ne 0){throw 'Combined APK integrity failed'}
 $json=(python integrations/test17-1/verify.py $source | Out-String)
 if($LASTEXITCODE -ne 0){throw 'Regression/integrity gate failed'}
 $proof=$json | ConvertFrom-Json
 $proof | Add-Member -NotePropertyName signingCertificate -NotePropertyValue $fingerprint
 $proof | Add-Member -NotePropertyName signingMatchesTest16 -NotePropertyValue $true
 $proof | Add-Member -NotePropertyName passed -NotePropertyValue $true
 $apk=Join-Path $out 'AMBIO-v0.1.0-test.17.1.apk'
 Copy-Item -LiteralPath $source -Destination $apk -Force
 [IO.File]::WriteAllText($apk+'.sha256',$proof.sha256+'  '+[IO.Path]::GetFileName($apk)+"`n")
 $proof | ConvertTo-Json -Depth 5 | Set-Content (Join-Path $out 'AMBIO-Test17.1-verification.json') -Encoding utf8
 $proof | ConvertTo-Json -Depth 5 | Set-Content (Join-Path $work 'test171-publish-gate.json') -Encoding utf8
 $cert | Set-Content (Join-Path $work 'test171-signing.txt') -Encoding utf8
 $manifest | Set-Content (Join-Path $work 'test171-manifest.txt') -Encoding utf8
 $proof | ConvertTo-Json -Depth 5
} finally {Pop-Location}
