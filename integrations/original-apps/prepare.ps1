param(
    [string]$AndroidSdk = $env:ANDROID_HOME,
    [string]$ApplicationId = 'com.aslns.ambio.music',
    [string]$VersionName = '1.0.0',
    [int]$VersionCode = 1
)
$ErrorActionPreference = 'Stop'
$repoRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
if (-not $AndroidSdk) { throw 'Set ANDROID_HOME or pass -AndroidSdk.' }
$generated = Join-Path $repoRoot '.ambient-build'
$echoRoot = Join-Path $generated 'echo'
$utf8 = [Text.UTF8Encoding]::new($false)
function Write-Utf8([string]$path, [string]$content) { [IO.File]::WriteAllText($path, $content, $utf8) }
function Replace-Exactly([string]$path, [string]$before, [string]$after) {
    $content = [IO.File]::ReadAllText($path).Replace("`r`n", "`n")
    if ($content.Contains($after) -and -not $content.Contains($before)) { return }
    if ($before.StartsWith('val hasGoogleServicesConfig') -and $content.Contains('val hasGoogleServicesConfig = false')) { return }
    if (-not $content.Contains($before)) { throw "Integration patch no longer matches: $path" }
    Write-Utf8 $path ($content.Replace($before, $after))
}
New-Item -ItemType Directory -Path $generated -Force | Out-Null
$source = Join-Path $repoRoot 'upstream/echo-android'
New-Item -ItemType Directory -Path $echoRoot -Force | Out-Null
$archive = Join-Path $generated 'echo.zip'
git -C $source archive --format=zip -o $archive HEAD
if ($LASTEXITCODE -ne 0) { throw "Could not export $source" }
[IO.Compression.ZipFile]::ExtractToDirectory($archive, $echoRoot, $true)
Write-Utf8 (Join-Path $echoRoot '.ambient-exported') (git -C $source rev-parse HEAD)
$gradleProperties = Join-Path $echoRoot 'gradle.properties'
$gradlePropertiesText = [IO.File]::ReadAllText($gradleProperties)
$gradlePropertiesText = [regex]::Replace($gradlePropertiesText, '(?m)^kotlin\.daemon\.jvmargs=.*$', 'kotlin.daemon.jvmargs=-Xmx7g')
Write-Utf8 $gradleProperties $gradlePropertiesText
$catalog = Join-Path $echoRoot 'gradle/libs.versions.toml'
Replace-Exactly $catalog 'kotlin = "2.3.10"' 'kotlin = "2.5.0"'
Replace-Exactly $catalog 'androidGradlePlugin = "9.0.0"' 'androidGradlePlugin = "9.5.3"'
$appBuild = Join-Path $echoRoot 'app/build.gradle.kts'
Replace-Exactly $appBuild 'applicationId = vivoIslandPackage ?: "echo.music.iad1tya"' "applicationId = `"$ApplicationId`""
Replace-Exactly $appBuild 'applicationIdSuffix = if (vivoIslandPackage == null) ".debug" else null' 'applicationIdSuffix = null'
Replace-Exactly $appBuild 'val hasGoogleServicesConfig = file("google-services.json").exists() && vivoIslandPackage == null' 'val hasGoogleServicesConfig = false // AMBIO uses a Play Services-free build.'
Replace-Exactly $appBuild '  compileSdk = 37' ('  compileSdk = 37' + [Environment]::NewLine + '  compileSdkMinor = 2')
$appBuildText = [IO.File]::ReadAllText($appBuild)
$appBuildText = [regex]::Replace($appBuildText, '(?m)^(?:\s*compileSdkMinor\s*=\s*2\s*\r?\n)+', '  compileSdkMinor = 2' + [Environment]::NewLine)
$masterApiField = @'
    val ambioMasterApiUrl = project.findProperty("AMBIO_MASTER_API_URL")?.toString()
      ?: localProperties.getProperty("AMBIO_MASTER_API_URL")
      ?: System.getenv("AMBIO_MASTER_API_URL")
      ?: ""
    buildConfigField("String", "AMBIO_MASTER_API_URL", "\"${ambioMasterApiUrl.replace("\\", "\\\\").replace("\"", "\\\"")}\"")

'@
$masterApiAnchor = '    buildConfigField("String", "LASTFM_API_KEY",'
if (-not $appBuildText.Contains('buildConfigField("String", "AMBIO_MASTER_API_URL"')) {
    if (-not $appBuildText.Contains($masterApiAnchor)) { throw 'Could not find the app BuildConfig insertion point for AMBIO_MASTER_API_URL.' }
    $appBuildText = $appBuildText.Replace($masterApiAnchor, $masterApiField + $masterApiAnchor)
}
Write-Utf8 $appBuild $appBuildText
$appBuildText = [IO.File]::ReadAllText($appBuild)
$appBuildText = [regex]::Replace($appBuildText, '(?m)^\s*versionCode\s*=\s*\d+\s*$', "    versionCode = $VersionCode")
$appBuildText = [regex]::Replace($appBuildText, '(?m)^\s*versionName\s*=\s*"[^"]+"\s*$', "    versionName = `"$VersionName`"")
if ($appBuildText.Contains('val keystoreFile = rootProject.file("keystore.jks")') -and -not $appBuildText.Contains('storeType = "PKCS12"')) {
    $appBuildText = $appBuildText.Replace('storeFile = keystoreFile', 'storeFile = keystoreFile' + [Environment]::NewLine + '        storeType = "PKCS12"')
}
Write-Utf8 $appBuild $appBuildText
$compatibility = [IO.File]::ReadAllText((Join-Path $PSScriptRoot 'compatibility.gradle.kts'))
$currentBuild = [IO.File]::ReadAllText($appBuild)
if (-not $currentBuild.Contains('ambientVerifyUiCompatibility')) {
    Add-Content -LiteralPath $appBuild -Value $compatibility
}
$paintFile = Join-Path $echoRoot 'app/src/main/kotlin/com/music/echo/ui/component/backdrop/internal/Paint.kt'
Replace-Exactly $paintFile 'import androidx.compose.ui.graphics.Paint' ('import androidx.compose.ui.graphics.Paint' + [Environment]::NewLine + 'import androidx.compose.ui.graphics.nativePaint')
Replace-Exactly $paintFile '.asFrameworkPaint()' '.nativePaint'
$notificationFile = Join-Path $echoRoot 'app/src/main/kotlin/com/music/echo/echomusic/updater/downloadmanager/EchoNotificationProvider.kt'
$notificationSource = [IO.File]::ReadAllText($notificationFile)
$notificationSource = [regex]::Replace($notificationSource, '(?m)^  override fun getNotificationChannelInfo\(\): MediaNotification\.Provider\.NotificationChannelInfo =\r?\n    defaultProvider\.getNotificationChannelInfo\(\)\r?\n\r?\n', '')
Write-Utf8 $notificationFile $notificationSource
$launcherDirectory = Join-Path $echoRoot 'app/src/main/kotlin/com/aslns/ambientnoise'
New-Item -ItemType Directory -Path $launcherDirectory -Force | Out-Null
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'CombinedLauncherActivity.kt') -Destination $launcherDirectory -Force
$manifestPath = Join-Path $echoRoot 'app/src/main/AndroidManifest.xml'
[xml]$manifest = [IO.File]::ReadAllText($manifestPath)
$android = 'http://schemas.android.com/apk/res/android'
$application = $manifest.manifest.application
foreach ($activity in @($application.activity)) {
    if ($activity.GetAttribute('name', $android) -eq 'com.aslns.ambientnoise.CombinedLauncherActivity') {
        [void]$application.RemoveChild($activity)
        continue
    }
    foreach ($filter in @($activity.'intent-filter')) {
        if ($null -eq $filter) { continue }
        if (@($filter.category | Where-Object { $null -ne $_ -and $_.GetAttribute('name', $android) -eq 'android.intent.category.LAUNCHER' }).Count) { [void]$activity.RemoveChild($filter) }
    }
}
$launcher = $manifest.CreateElement('activity')
$launcher.SetAttribute('name', $android, 'com.aslns.ambientnoise.CombinedLauncherActivity')
$launcher.SetAttribute('exported', $android, 'true')
$launcher.SetAttribute('label', $android, 'AMBIO by ASLNS')
$filter = $manifest.CreateElement('intent-filter')
$action = $manifest.CreateElement('action'); $action.SetAttribute('name', $android, 'android.intent.action.MAIN')
$category = $manifest.CreateElement('category'); $category.SetAttribute('name', $android, 'android.intent.category.LAUNCHER')
[void]$filter.AppendChild($action); [void]$filter.AppendChild($category); [void]$launcher.AppendChild($filter); [void]$application.AppendChild($launcher)
$application.SetAttribute('label', $android, 'AMBIO by ASLNS')
$application.SetAttribute('replace', 'http://schemas.android.com/tools', 'android:label')
$manifest.Save($manifestPath)
$sdkPath = [IO.Path]::GetFullPath($AndroidSdk).Replace('\', '/')
Write-Utf8 (Join-Path $echoRoot 'local.properties') ('sdk.dir=' + $sdkPath + [Environment]::NewLine)
Write-Output "Prepared the AMBIO checkout at $echoRoot."
$global:LASTEXITCODE = 0
