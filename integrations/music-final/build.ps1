$ErrorActionPreference = 'Stop'
$build = Join-Path $PSScriptRoot '../original-apps/build.ps1'
& $build @args
if ($LASTEXITCODE -ne 0) { throw 'Music-only AMBIO build failed.' }
