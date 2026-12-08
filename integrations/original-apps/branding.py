"""Apply Ambient Noise identity and combined-app startup changes to generated sources."""
from pathlib import Path
import re
import shutil
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[2]
brand = Path(__file__).with_name('brand')
echo = root / '.ambient-build/echo'
watch = root / '.ambient-build/synkplay'
android = 'http://schemas.android.com/apk/res/android'
ET.register_namespace('android', android)
ET.register_namespace('tools', 'http://schemas.android.com/tools')

def edit(path, transform):
    text = path.read_text(encoding='utf-8-sig')
    changed = transform(text)
    if changed != text:
        path.write_text(changed, encoding='utf-8')

def copy(source, target):
    target.parent.mkdir(parents=True, exist_ok=True)
    if not target.exists() or target.read_bytes() != source.read_bytes():
        shutil.copyfile(source, target)

screens = echo / 'app/src/main/kotlin/com/music/echo/ui/screens'
copy(brand / 'WelcomeDialog.kt', screens / 'WelcomeDialog.kt')
copy(brand / 'AboutScreen.kt', screens / 'settings/AboutScreen.kt')
copy(brand / 'UpdateSettings.kt', screens / 'settings/UpdateSettings.kt')
copy(brand / 'AppIconSettingsScreen.kt', screens / 'settings/AppIconSettingsScreen.kt')
copy(brand / 'CrashActivity.kt', screens / 'CrashActivity.kt')
copy(Path(__file__).with_name('CombinedLauncherActivity.kt'), echo / 'app/src/main/kotlin/com/aslns/ambientnoise/CombinedLauncherActivity.kt')
res = echo / 'app/src/main/res'
copy(brand / 'ambient_logo.xml', res / 'drawable/ambient_logo.xml')
copy(brand / 'ambient_logo.xml', res / 'mipmap-anydpi/ambient_launcher.xml')
adaptive = res / 'mipmap-anydpi-v26/ambient_launcher.xml'
adaptive.parent.mkdir(parents=True, exist_ok=True)
adaptive.write_text('''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
<background android:drawable="@color/ambient_icon_background"/><foreground android:drawable="@drawable/ambient_logo"/>
<monochrome android:drawable="@drawable/ambient_monochrome"/></adaptive-icon>''', encoding='utf-8')
(res / 'values/ambient_colors.xml').write_text('<resources><color name="ambient_icon_background">#171322</color></resources>', encoding='utf-8')
mono = (brand / 'ambient_logo.xml').read_text().replace('<path android:fillColor="#171322" android:pathData="M0,0h108v108h-108z" />', '')
mono = mono.replace('#B5A0FF', '#FFFFFF').replace('#71E3D5', '#FFFFFF')
(res / 'drawable/ambient_monochrome.xml').write_text(mono, encoding='utf-8')

# User-facing text and imagery; keep package names and original license headers intact.
for path in (echo / 'app/src').rglob('*.kt'):
    if path.name == 'AboutScreen.kt':
        continue  # Original authors' names belong in the acknowledgements.
    edit(path, lambda s: re.sub(r'R\.mipmap\.ic_launcher\w*', 'R.drawable.ambient_logo',
        re.sub(r'R\.drawable\.ic_launcher(?:_nobg|_foreground)?\b', 'R.drawable.ambient_logo',
        s.replace('Echo Music', 'Ambient Noise').replace('Developed by Aditya', 'by Aslns')
         .replace('Echo Brain', 'Ambient Brain').replace('Echo Connect', 'Ambient Connect')
         .replace('Echo Wrapped', 'Ambient Wrapped').replace('"Echo"', '"Ambient Noise"'))))
    if '/ui/' in path.as_posix():
        edit(path, lambda s: re.sub(r'"([^"\n]*)"',
            lambda m: '"' + (re.sub(r'\bEcho\b', 'Ambient', m[1]) if '://' not in m[1] else m[1]) + '"', s))
for path in res.rglob('*.xml'):
    if path.name in ('ambient_logo.xml', 'ambient_monochrome.xml', 'ambient_launcher.xml'):
        continue
    edit(path, lambda s: re.sub(r'@mipmap/ic_launcher\w*', '@mipmap/ambient_launcher',
        re.sub(r'(<string\b[^>]*>)(.*?)(</string>)',
            lambda m: m[1] + re.sub(r'\bEcho\b', 'Ambient', m[2].replace('Echo Music', 'Ambient Noise')) + m[3],
            s, flags=re.S)))

manifest = echo / 'app/src/main/AndroidManifest.xml'
tree = ET.parse(manifest)
app = tree.getroot().find('application')
app.set(f'{{{android}}}icon', '@mipmap/ambient_launcher')
app.set(f'{{{android}}}roundIcon', '@mipmap/ambient_launcher')
for service in app.findall('service'):
    if service.get(f'{{{android}}}icon') == '@drawable/ic_qs_echo_logo':
        service.set(f'{{{android}}}icon', '@drawable/ambient_monochrome')
for component in list(app):
    if component.tag not in ('activity', 'activity-alias'):
        continue
    name = component.get(f'{{{android}}}name', '')
    combined = name == 'com.aslns.ambientnoise.CombinedLauncherActivity'
    if component.tag == 'activity-alias':
        component.set(f'{{{android}}}enabled', 'false')
        component.set(f'{{{android}}}icon', '@mipmap/ambient_launcher')
        component.set(f'{{{android}}}roundIcon', '@mipmap/ambient_launcher')
    for intent in list(component.findall('intent-filter')):
        categories = [c.get(f'{{{android}}}name') for c in intent.findall('category')]
        if not combined and any(c in ('android.intent.category.LAUNCHER', 'android.intent.category.LEANBACK_LAUNCHER') for c in categories):
            component.remove(intent)
tree.write(manifest, encoding='utf-8', xml_declaration=True)
# Remove the alternate icon switch's launcher component mutations. They cause extra icons.
icon_utils = echo / 'app/src/main/kotlin/com/music/echo/utils/IconUtils.kt'
edit(icon_utils, lambda s: s[:s.index('object IconUtils {')] + '''object IconUtils {
  fun setIcon(context: Context, iconType: AppIconType) {
    // Ambient Noise has one launcher; section activities are opened from it.
  }
}
''')

build = echo / 'app/build.gradle.kts'
edit(build, lambda s: re.sub(r'versionName = "[^"]+"', 'versionName = "0.1.0-preview.3"',
    re.sub(r'versionCode = \d+', 'versionCode = 174', s))
    .replace('isMinifyEnabled = true', 'isMinifyEnabled = false')
    .replace('isShrinkResources = true', 'isShrinkResources = false'))
rules = echo / 'app/ambient-watch-proguard.pro'
copy(watch / 'androidApp/proguard-rules.pro', rules)
edit(build, lambda s: s if 'ambient-watch-proguard.pro' in s else s + '\nandroid.buildTypes.getByName("release").proguardFiles("ambient-watch-proguard.pro")\n')

# Don't initialize the complete watch stack when the user only opens Music.
edit(echo / 'app/src/main/kotlin/com/music/echo/App.kt', lambda s: s.replace('    app.AmbientWatchInitializer.initialize(this)\n', ''))
service = echo / 'app/src/main/kotlin/com/music/echo/playback/MusicService.kt'
edit(service, lambda s: s if 'fun pauseForAmbientWatch()' in s else s.replace(
    '    fun canHandleMediaButton(): Boolean {',
    '    fun pauseForAmbientWatch() {\n      val service = instanceRef?.get() ?: return\n      runCatching { service.player.pause() }\n    }\n\n    fun canHandleMediaButton(): Boolean {'))
activity = watch / 'shared/src@android/app/SyncplayActivity.kt'
edit(activity, lambda s: s if 'AmbientWatchInitializer.initialize(application)' in s else s.replace(
    'override fun onCreate(savedInstanceState: Bundle?) {',
    'override fun onCreate(savedInstanceState: Bundle?) {\n        AmbientWatchInitializer.initialize(application)'))

# Old update clients must never offer the original app as an Ambient Noise update.
updater = echo / 'app/src/main/kotlin/com/music/echo/echomusic/updater/echomusicupdater.kt'
edit(updater, lambda s: re.sub(r'fun getAutoUpdateCheckSetting\(context: Context\): Boolean \{.*?\n\}',
    'fun getAutoUpdateCheckSetting(context: Context): Boolean = false', s, flags=re.S))
for path in (echo / 'app/src/main/kotlin').rglob('*.kt'):
    # Leave the upstream room server-list source alone: it is a service dependency.
    if path.name == 'ListenTogetherServers.kt':
        continue
    edit(path, lambda s: s.replace('api.github.com/repos/EchoMusicApp/Echo-Music', 'api.github.com/repos/amsoulness/Ambient-Noise')
        .replace('github.com/EchoMusicApp/Echo-Music', 'github.com/amsoulness/Ambient-Noise'))

copy(brand / 'SynkplayLogo.kt', watch / 'shared/src/app/uicomponents/SynkplayLogo.kt')
edit(watch / 'shared/module.yaml', lambda s: s.replace('appName: Synkplay', 'appName: Ambient Noise'))
for path in (watch / 'shared/composeResources').rglob('*.xml'):
    def watch_text(s):
        s = s.replace('Synkplay', 'Ambient Noise')
        for key, value in {'about_author': 'by Aslns', 'about_website': 'github.com/amsoulness',
            'about_blurb': 'Music and watch-together by Aslns. Play videos in sync with friends.',
            'about_independent': 'Built with the open-source Echo Music and Synkplay projects. Original authors are credited in Licenses.'}.items():
            s = re.sub(r'(<string name="' + key + r'">).*?(</string>)', lambda m: m[1] + value + m[2], s, flags=re.S)
        return s
    edit(path, watch_text)
popup = watch / 'shared/src/app/home/components/PopupAPropos.kt'
edit(popup, lambda s: s.replace('https://www.github.com/yuroyami/syncplay-mobile', 'https://github.com/amsoulness/Ambient-Noise')
    .replace('https://github.com/yuroyami/syncplay-mobile/issues/new', 'https://github.com/amsoulness/Ambient-Noise/issues/new')
    .replace('https://github.com/yuroyami/syncplay-mobile/blob/master/PRIVACY_POLICY.md', 'https://github.com/amsoulness/Ambient-Noise/blob/main/PRIVACY_POLICY.md')
    .replace('strings.aboutVersionValue(KiteBuildConfig.APP_VERSION)', 'strings.aboutVersionValue("0.1.0-preview.3")')
    .replace('0.1.0-preview.2', '0.1.0-preview.3'))
header = watch / 'shared/src/app/home/components/HomeTopBar.kt'
edit(header, lambda s: s.replace('Row {\n                    SyncplayishText', 'Column {\n                    SyncplayishText')
    .replace('size = 20f, modifier = Modifier.alignByBaseline()', 'size = 18f')
    .replace('Text("v" + KiteBuildConfig.APP_VERSION,', 'Text("by Aslns",')
    .replace(', modifier = Modifier.alignByBaseline()', '').replace('                Column {', '                Column(Modifier.weight(1f)) {').replace('.clip(Radius.controlShape)', '.weight(1f).clip(Radius.controlShape)') if '.weight(1f).clip' not in s else s)
wordmark = watch / 'shared/src/app/uicomponents/Wordmark.kt'
edit(wordmark, lambda s: s.replace('maxLines = 1,', 'maxLines = 1,\n        autoSize = app.uicomponents.controls.FontSizeRange(max = fontSize, min = 12.sp),')
    .replace('import androidx.compose.ui.unit.dp', 'import androidx.compose.ui.unit.dp\nimport androidx.compose.ui.unit.sp') if 'autoSize =' not in s else s)
release_check = watch / 'shared/src@nonIos/app/home/components/GitHubReleases.kt'
edit(release_check, lambda s: s.replace('api.github.com/repos/yuroyami/syncplay-mobile', 'api.github.com/repos/amsoulness/Ambient-Noise'))
# Lower the render target cost of optional glass effects, preserving the same controls.
glass = echo / 'app/src/main/kotlin/com/music/echo/ui/component/GlassEffect.kt'
edit(glass, lambda s: s.replace('MIN_GLASS_RESOLUTION_SCALE = 0.33f', 'MIN_GLASS_RESOLUTION_SCALE = 0.25f')
    .replace('MAX_GLASS_RESOLUTION_SCALE = 0.5f', 'MAX_GLASS_RESOLUTION_SCALE = 0.4f'))
home = echo / 'app/src/main/kotlin/com/music/echo/ui/screens/HomeScreen.kt'
edit(home, lambda s: s.replace('if (size > 1 && !carouselState.isScrollInProgress)',
    'if (size > 1 && !carouselState.isScrollInProgress && !lazylistState.isScrollInProgress)')
    .replace('.animateItem()', '.animateItem(fadeInSpec = null, fadeOutSpec = null)')
    .replace('database.song(originalSong.id).collectAsState(',
             'remember(database, originalSong.id) { database.song(originalSong.id) }.collectAsState('))
# Upstream excludes full protobuf globally, which also removes a dependency of the lint tool.
# Keep that app dependency rule, but let lint resolve its own complete runtime.
root_build = echo / 'build.gradle.kts'
edit(root_build, lambda s: s if 'val ambientLint' in s else s.replace(
    '    configurations.all {\n        resolutionStrategy {\n            force("com.google.protobuf:protobuf-javalite:4.36.2")',
    '    configurations.all {\n        val ambientLint = name.contains("lint", ignoreCase = true)\n        resolutionStrategy {\n            if (!ambientLint) force("com.google.protobuf:protobuf-javalite:4.36.2")')
    .replace('        exclude(group = "com.google.protobuf", module = "protobuf-java")',
             '        if (!ambientLint) exclude(group = "com.google.protobuf", module = "protobuf-java")'))
edit(echo / 'gradle.properties', lambda s: s.replace('-Xmx4g -XX:MaxMetaspaceSize=768m', '-Xmx6g -XX:MaxMetaspaceSize=1536m'))
crash_handler = echo / 'app/src/main/kotlin/com/music/echo/utils/CrashHandler.kt'
edit(crash_handler, lambda s: s.replace('echomusic Crash Report', 'Ambient Noise by Aslns Crash Report')
    .replace('      val crashLog = buildCrashLog(throwable)',
        '      val crashLog = buildCrashLog(throwable)\n      runCatching { java.io.File(applicationContext.filesDir, "ambient_last_crash.txt").writeText(crashLog) }')
    if 'ambient_last_crash.txt' not in s else s)
for path in (echo / 'app/src/main/kotlin').rglob('*.kt'):
    edit(path, lambda s: s.replace('https://desktop.echomusic.fun/', 'https://github.com/amsoulness/Ambient-Noise/releases')
        .replace('https://echomusic.fun', 'https://github.com/amsoulness/Ambient-Noise')
        .replace('https://share.echomusic.fun/', 'https://music.youtube.com/')
        .replace('Visit 320kbps.echomusic.fun for setup guide', 'Open the Ambient Noise extension setup guide')
        .replace('https://320kbps.echomusic.fun/', 'https://github.com/amsoulness/Ambient-Noise/tree/main/upstream/320kbps-extension')
        .replace('Saved to Pictures/echomusic', 'Image saved to Pictures'))

launchers = []
for component in app:
    for intent in component.findall('intent-filter'):
        if any(c.get(f'{{{android}}}name') == 'android.intent.category.LAUNCHER' for c in intent.findall('category')):
            launchers.append(component.get(f'{{{android}}}name'))
assert launchers == ['com.aslns.ambientnoise.CombinedLauncherActivity'], launchers
print('Applied Ambient Noise branding, one launcher, deferred watch startup and lighter glass rendering.')
