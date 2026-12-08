param([string]$AndroidSdk)
$ErrorActionPreference = 'Stop'
$repoRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$generated = Join-Path $repoRoot '.ambient-build'
$nl = [string][char]10
$utf8 = [Text.UTF8Encoding]::new($false)
New-Item -ItemType Directory -Path $generated -Force | Out-Null
function Write-Utf8([string]$path, [string]$content) { [IO.File]::WriteAllText($path, $content, $utf8) }
function Replace-Exactly([string]$path, [string]$before, [string]$after) {
    $content = [IO.File]::ReadAllText($path).Replace("`r`n", "`n")
    if ($content.Contains($after)) { return }
    if (-not $content.Contains($before)) { throw "Integration patch no longer matches: $path" }
    Write-Utf8 $path ($content.Replace($before, $after))
}
foreach ($item in @(@('synkplay', 'synkplay'), @('echo-android', 'echo'))) {
    $source = Join-Path $repoRoot "upstream/$($item[0])"
    $destination = Join-Path $generated $item[1]
    if (-not (Test-Path (Join-Path $destination '.ambient-exported'))) {
        New-Item -ItemType Directory -Path $destination -Force | Out-Null
        $archive = Join-Path $generated "$($item[1]).zip"
        git -C $source archive --format=zip -o $archive HEAD
        if ($LASTEXITCODE -ne 0) { throw "Could not export $source" }
        [IO.Compression.ZipFile]::ExtractToDirectory($archive, $destination, $true)
        Write-Utf8 (Join-Path $destination '.ambient-exported') (git -C $source rev-parse HEAD)
    }
}
$watchRoot = Join-Path $generated 'synkplay'
$echoRoot = Join-Path $generated 'echo'
$marker = Join-Path $generated '.ambient-prepared'
if (Test-Path $marker) { Write-Output 'Original-app source trees are already prepared.'; exit 0 }

# Keep Synkplay's original platform hierarchy: its generators use the full project model.
# Build only the Android target; package-watch.py writes a local Android-only Maven artifact.
$mavenPath = [Uri]::new((Join-Path $generated 'maven') + [IO.Path]::DirectorySeparatorChar).AbsoluteUri
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'WatchInitializer.kt') -Destination (Join-Path $watchRoot 'shared/src@android/app/AmbientWatchInitializer.kt') -Force

$catalog = Join-Path $echoRoot 'gradle/libs.versions.toml'
Replace-Exactly $catalog 'kotlin = "2.3.10"' 'kotlin = "2.5.0"'
Replace-Exactly $catalog 'androidGradlePlugin = "9.0.0"' 'androidGradlePlugin = "9.5.3"'
$settingsFile = Join-Path $echoRoot 'settings.gradle.kts'
$repositories = '        maven { url = uri("' + $mavenPath + '") }' + $nl + '        maven { url = uri("https://yuroyami.github.io/maven") }' + $nl + '        google()'
Replace-Exactly $settingsFile '        google()' $repositories
$appBuild = Join-Path $echoRoot 'app/build.gradle.kts'
Replace-Exactly $appBuild 'applicationId = vivoIslandPackage ?: "echo.music.iad1tya"' 'applicationId = "com.aslns.ambientnoise"'
Replace-Exactly $appBuild 'applicationIdSuffix = if (vivoIslandPackage == null) ".debug" else null' 'applicationIdSuffix = null'
Replace-Exactly $appBuild 'val hasGoogleServicesConfig = file("google-services.json").exists() && vivoIslandPackage == null' 'val hasGoogleServicesConfig = false // Ambient FOSS builds do not use the upstream Firebase project.'
Replace-Exactly $appBuild ('create("universal") {' + $nl) ('create("universal") {' + $nl + '      ndk { abiFilters.addAll(listOf("arm64-v8a", "armeabi-v7a", "x86_64")) }' + $nl)
Replace-Exactly $appBuild '  compileSdk = 37' ('  compileSdk = 37' + $nl + '  compileSdkMinor = 2')
$content = [IO.File]::ReadAllText($appBuild)
if (-not $content.Contains('com.aslns.ambientnoise:synkplay-android')) {
    $content += $nl + 'dependencies {' + $nl + '  implementation("com.aslns.ambientnoise:synkplay-android:0.27.1")' + $nl + '}' + $nl
}
Write-Utf8 $appBuild $content
$compatibility = [IO.File]::ReadAllText((Join-Path $PSScriptRoot 'compatibility.gradle.kts'))
Add-Content -LiteralPath $appBuild -Value $compatibility
$paintFile = Join-Path $echoRoot 'app/src/main/kotlin/com/music/echo/ui/component/backdrop/internal/Paint.kt'
Replace-Exactly $paintFile 'import androidx.compose.ui.graphics.Paint' ('import androidx.compose.ui.graphics.Paint' + $nl + 'import androidx.compose.ui.graphics.nativePaint')
Replace-Exactly $paintFile '.asFrameworkPaint()' '.nativePaint'
$notificationFile = Join-Path $echoRoot 'app/src/main/kotlin/com/music/echo/echomusic/updater/downloadmanager/EchoNotificationProvider.kt'
Replace-Exactly $notificationFile '  override fun createNotification(' ('  override fun getNotificationChannelInfo(): MediaNotification.Provider.NotificationChannelInfo =' + $nl + '    defaultProvider.getNotificationChannelInfo()' + $nl + $nl + '  override fun createNotification(')
$appFile = Join-Path $echoRoot 'app/src/main/kotlin/com/music/echo/App.kt'
Replace-Exactly $appFile '    AppContextHolder.initialize(this)' ('    app.AmbientWatchInitializer.initialize(this)' + $nl + '    AppContextHolder.initialize(this)')
$launcherDirectory = Join-Path $echoRoot 'app/src/main/kotlin/com/aslns/ambientnoise'
New-Item -ItemType Directory -Path $launcherDirectory -Force | Out-Null
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'CombinedLauncherActivity.kt') -Destination $launcherDirectory -Force
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'WatchFileProvider.kt') -Destination $launcherDirectory -Force

$resourceRoot = Join-Path $echoRoot 'app/src/main/res'
foreach ($folder in @('layout', 'raw')) {
    $source = Join-Path $watchRoot "androidApp/res/$folder"
    if (Test-Path $source) {
        $target = Join-Path $resourceRoot $folder
        New-Item -ItemType Directory -Path $target -Force | Out-Null
        Get-ChildItem $source -File | ForEach-Object {
            $targetFile = Join-Path $target $_.Name
            if ((Test-Path $targetFile) -and ((Get-FileHash $targetFile).Hash -ne (Get-FileHash $_.FullName).Hash)) {
                throw "Resource collision requires review: $targetFile"
            }
            Copy-Item -LiteralPath $_.FullName -Destination $targetFile -Force
        }
    }
}
$xmlRoot = Join-Path $resourceRoot 'xml'
New-Item -ItemType Directory -Path $xmlRoot -Force | Out-Null
Copy-Item -LiteralPath (Join-Path $watchRoot 'androidApp/res/xml/provider_paths.xml') -Destination (Join-Path $xmlRoot 'ambient_watch_provider_paths.xml') -Force
$watchTheme = @'
<resources>
  <style name="AmbientWatchSplashTheme" parent="Theme.SplashScreen.IconBackground">
    <item name="windowSplashScreenAnimatedIcon">@mipmap/ic_launcher</item>
    <item name="windowSplashScreenBackground">#17131B</item>
    <item name="postSplashScreenTheme">@style/Theme.AppCompat.DayNight.NoActionBar</item>
  </style>
</resources>
'@
Write-Utf8 (Join-Path $resourceRoot 'values/ambient_watch_theme.xml') $watchTheme

$manifestPath = Join-Path $echoRoot 'app/src/main/AndroidManifest.xml'
[xml]$manifest = [IO.File]::ReadAllText($manifestPath)
[xml]$watchManifest = [IO.File]::ReadAllText((Join-Path $watchRoot 'androidApp/src/AndroidManifest.xml'))
$android = 'http://schemas.android.com/apk/res/android'
$application = $manifest.manifest.application
foreach ($permission in $watchManifest.manifest.'uses-permission') {
    $name = $permission.GetAttribute('name', $android)
    if (-not @($manifest.manifest.'uses-permission' | Where-Object { $_.GetAttribute('name', $android) -eq $name }).Count) {
        [void]$manifest.manifest.InsertBefore($manifest.ImportNode($permission, $true), $application)
    }
}
foreach ($component in $watchManifest.manifest.application.ChildNodes) {
    if ($component.NodeType -ne [Xml.XmlNodeType]::Element) { continue }
    $node = $manifest.ImportNode($component, $true)
    $name = $node.GetAttribute('name', $android)
    if ($name -eq 'androidx.core.content.FileProvider') {
        $node.SetAttribute('name', $android, 'com.aslns.ambientnoise.WatchFileProvider')
        $node.'meta-data'.SetAttribute('resource', $android, '@xml/ambient_watch_provider_paths')
    }
    if ($name -eq 'app.SyncplayActivity') {
        foreach ($filter in @($node.'intent-filter')) {
            if (@($filter.category | Where-Object { $null -ne $_ -and $_.GetAttribute('name', $android) -match 'LAUNCHER$' }).Count) { [void]$node.RemoveChild($filter) }
        }
        $node.SetAttribute('theme', $android, '@style/AmbientWatchSplashTheme')
    }
    $effectiveName = $node.GetAttribute('name', $android)
    if (-not @($application.ChildNodes | Where-Object { $_.NodeType -eq [Xml.XmlNodeType]::Element -and $_.GetAttribute('name', $android) -eq $effectiveName }).Count) {
        [void]$application.AppendChild($node)
    }
}
foreach ($activity in @($application.activity)) {
    foreach ($filter in @($activity.'intent-filter')) {
        if ($null -eq $filter) { continue }
        if (@($filter.category | Where-Object { $null -ne $_ -and $_.GetAttribute('name', $android) -eq 'android.intent.category.LAUNCHER' }).Count) { [void]$activity.RemoveChild($filter) }
    }
}
$launcher = $manifest.CreateElement('activity')
$launcher.SetAttribute('name', $android, 'com.aslns.ambientnoise.CombinedLauncherActivity')
$launcher.SetAttribute('exported', $android, 'true')
$launcher.SetAttribute('label', $android, 'Ambient Noise by Aslns')
$filter = $manifest.CreateElement('intent-filter')
$action = $manifest.CreateElement('action'); $action.SetAttribute('name', $android, 'android.intent.action.MAIN')
$category = $manifest.CreateElement('category'); $category.SetAttribute('name', $android, 'android.intent.category.LAUNCHER')
[void]$filter.AppendChild($action); [void]$filter.AppendChild($category)
[void]$launcher.AppendChild($filter); [void]$application.AppendChild($launcher)
$application.SetAttribute('label', $android, 'Ambient Noise by Aslns')
$toolsNs = 'http://schemas.android.com/tools'
$existing = $application.GetAttribute('replace', $toolsNs)
$merged = (@($existing.Split(',') | Where-Object { $_ }) + 'android:label' | Select-Object -Unique) -join ','
[void]$application.SetAttribute('replace', $toolsNs, $merged)
$manifest.Save($manifestPath)
if ($AndroidSdk) {
    $sdkPath = [IO.Path]::GetFullPath($AndroidSdk).Replace('\', '/')
    Write-Utf8 (Join-Path $echoRoot 'local.properties') ('sdk.dir=' + $sdkPath + $nl)
}
Write-Utf8 $marker 'Original-app integration source prepared. Build verification pending.'
Write-Output "Prepared original applications under $generated"
