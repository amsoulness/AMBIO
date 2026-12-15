"""Strip Watch Together surfaces and runtime components from the AMBIO APK."""
from pathlib import Path
import re
import shutil
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[2]
echo = root / '.ambient-build/echo'
app = echo / 'app'
android = 'http://schemas.android.com/apk/res/android'
ET.register_namespace('android', android)
ET.register_namespace('tools', 'http://schemas.android.com/tools')

# Reapply the checked-in Music-only launcher and Hub after all legacy overlays.
hub = app / 'src/main/kotlin/com/music/echo/ui/musicdesign/AmbioGlassHub.kt'
shutil.copyfile(root / 'integrations/music-final/AmbioGlassHub.kt', hub)
launcher = app / 'src/main/kotlin/com/aslns/ambientnoise/CombinedLauncherActivity.kt'
shutil.copyfile(root / 'integrations/original-apps/CombinedLauncherActivity.kt', launcher)
welcome = app / 'src/main/kotlin/com/music/echo/ui/screens/WelcomeDialog.kt'
shutil.copyfile(root / 'integrations/original-apps/brand/WelcomeDialog.kt', welcome)

# The room browser existed only as a Watch Together companion surface.
for relative in (
    'src/main/kotlin/com/aslns/ambientnoise/WatchBrowserActivity.kt',
    'src/main/kotlin/com/aslns/ambientnoise/BrowserSyncTiming.kt',
    'src/main/kotlin/com/aslns/ambientnoise/WatchFileProvider.kt',
    'src/main/res/xml/ambient_watch_provider_paths.xml',
    'src/main/res/values/ambient_watch_theme.xml',
    'src/test/kotlin/com/aslns/ambientnoise/BrowserSyncTiming.kt',
    'src/test/kotlin/com/aslns/ambientnoise/BrowserSyncTimingTest.kt',
    '../core/src/test/kotlin/app/browser/BrowserRoomBridge.kt',
    '../core/src/test/kotlin/app/browser/BrowserRoomBridgeTest.kt',
):
    (app / relative).unlink(missing_ok=True)

# Remove generated Watch Together presentation sources from older local exports too.
for relative in (
    'src/main/kotlin/com/music/echo/ui/musicdesign/WatchConstructionCycle.kt',
    'src/test/kotlin/echo/music/iad1tya/ui/musicdesign/WatchConstructionCycleTest.kt',
    '../core/src/test/kotlin/com/aslns/ambientnoise/BrowserSyncTiming.kt',
    '../core/src/test/kotlin/com/aslns/ambientnoise/BrowserSyncTimingTest.kt',
):
    (app / relative).unlink(missing_ok=True)

build = app / 'build.gradle.kts'
source = build.read_text(encoding='utf-8-sig')
source = re.sub(r'^\s*implementation\("com\.aslns\.ambientnoise:synkplay-android:[^\"]+"\)\s*$', '', source, flags=re.M)
build.write_text(source, encoding='utf-8')

manifest_path = app / 'src/main/AndroidManifest.xml'
tree = ET.parse(manifest_path)
manifest = tree.getroot()
application = manifest.find('application')
blocked = {
    'app.SyncplayActivity', 'app.watch.jellyfin.JellyfinWatchActivity',
    'app.watch.jellyfin.JellyfinWatchServerService', 'app.server.SyncplayServerService',
    'app.player.SyncplayMediaSessionService', 'com.aslns.ambientnoise.WatchBrowserActivity',
    'com.aslns.ambientnoise.WatchFileProvider',
}
for child in list(application):
    name = child.get(f'{{{android}}}name', '')
    if name in blocked:
        application.remove(child)
        continue
    for intent in list(child.findall('intent-filter')):
        if any(data.get(f'{{{android}}}scheme') == 'synkplay' for data in intent.findall('data')):
            child.remove(intent)

# These permissions existed solely for Watch Together's local Syncplay server.
watch_permissions = {
    'android.permission.CHANGE_WIFI_MULTICAST_STATE',
    'android.permission.FOREGROUND_SERVICE_SPECIAL_USE',
}
for child in list(manifest):
    if child.tag == 'uses-permission' and child.get(f'{{{android}}}name') in watch_permissions:
        manifest.remove(child)
tree.write(manifest_path, encoding='utf-8', xml_declaration=True)

# No remaining first-party app source may route to the removed feature.
source_roots = (app / 'src/main/kotlin', app / 'src/main/res')
for directory in source_roots:
    for path in directory.rglob('*'):
        if not path.is_file() or path.suffix not in ('.kt', '.xml'):
            continue
        try:
            text = path.read_text(encoding='utf-8-sig')
        except UnicodeDecodeError:
            continue
        for forbidden in ('Watch Together', 'Watch together', 'app.SyncplayActivity', 'JellyfinWatchActivity'):
            text = text.replace(forbidden, 'Music')
        if 'fun pauseForAmbientWatch()' in text:
            text = re.sub(r'    fun pauseForAmbientWatch\(\) \{.*?\n    \}\n\n', '', text, flags=re.S)
        path.write_text(text, encoding='utf-8')

# Remove stale upstream telemetry/config hooks and documentation that referred to
# Watch Together. Listen Together telemetry remains supported.
head_office = app / 'src/main/kotlin/com/music/echo/AmbioHeadOfficeClient.kt'
if head_office.exists():
    text = head_office.read_text(encoding='utf-8')
    text = text.replace('  @Volatile private var watchRoom = ""\n', '')
    text = text.replace('    if (kind == "watch") watchRoom = fingerprint\n', '')
    text = text.replace('      .put("inWatchRoom", watchRoom.isNotEmpty())\n', '')
    text = text.replace('      .put("watchRoomKey", watchRoom)\n', '')
    text = text.replace('    prefs.edit().putBoolean("watchTogetherEnabled", flags.optBoolean("watchTogetherEnabled", true)).apply()\n', '')
    text = re.sub(r'^\s*activity\.javaClass\.name\.contains\("Syncplay", true\) -> "watch_together"\n', '', text, flags=re.M)
    text = re.sub(r'    if \(surface == "watch_together"\) \{.*?\n    \} else setRoom\("watch", null\)\n', '', text, flags=re.S)
    head_office.write_text(text, encoding='utf-8')

listen_client = app / 'src/main/kotlin/com/music/echo/listentogether/ListenTogetherClient.kt'
if listen_client.exists():
    text = listen_client.read_text(encoding='utf-8').replace('AmbioHeadOfficeClient.setRoom("listen", ', 'AmbioHeadOfficeClient.setRoom("listen", ')
    listen_client.write_text(text, encoding='utf-8')

creator_hub = app / 'src/main/kotlin/com/music/echo/ui/musicdesign/AmbioCreatorHub.kt'
if creator_hub.exists():
    text = creator_hub.read_text(encoding='utf-8')
    text = re.sub(r'^\s*CreatorLink\([^\n]*(?:watch-together|syncplay-mobile)[^\n]*\),?\s*\n', '', text, flags=re.I | re.M)
    creator_hub.write_text(text, encoding='utf-8')

# ProGuard keep rules must not resurrect retired Watch Together classes.
proguard = app / 'proguard-rules.pro'
if proguard.exists():
    text = proguard.read_text(encoding='utf-8')
    text = re.sub(r'(?im)^.*(?:WatchBrowser|BrowserRoomBridge|Syncplay|RoomMediaSessionHolder|JellyfinWatch).*\r?\n', '', text)
    proguard.write_text(text, encoding='utf-8')

# Remove obsolete Syncplay-generated assets if present in source exports.
for directory in (app / 'src/main/composeResources', app / 'src/main/res'):
    if directory.exists():
        for path in directory.rglob('*'):
            if path.is_file() and re.search(r'(?:syncplay|synkplay|watch.?together)', path.name, re.I):
                path.unlink()

# Remove stale upstream telemetry/config hooks and documentation that referred to
# Watch Together. Listen Together telemetry remains supported.
head_office = app / 'src/main/kotlin/com/music/echo/AmbioHeadOfficeClient.kt'
if head_office.exists():
    text = head_office.read_text(encoding='utf-8')
    text = text.replace('  @Volatile private var watchRoom = ""\n', '')
    text = text.replace('    if (kind == "watch") watchRoom = fingerprint\n', '')
    text = text.replace('      .put("inWatchRoom", watchRoom.isNotEmpty())\n', '')
    text = text.replace('      .put("watchRoomKey", watchRoom)\n', '')
    text = text.replace('    prefs.edit().putBoolean("watchTogetherEnabled", flags.optBoolean("watchTogetherEnabled", true)).apply()\n', '')
    text = re.sub(r'^\s*activity\.javaClass\.name\.contains\("Syncplay", true\) -> "watch_together"\n', '', text, flags=re.M)
    text = re.sub(r'    if \(surface == "watch_together"\) \{.*?\n    \} else setRoom\("watch", null\)\n', '', text, flags=re.S)
    head_office.write_text(text, encoding='utf-8')

creator_hub = app / 'src/main/kotlin/com/music/echo/ui/musicdesign/AmbioCreatorHub.kt'
if creator_hub.exists():
    text = creator_hub.read_text(encoding='utf-8')
    text = re.sub(r'^\s*CreatorLink\([^\n]*(?:watch-together|syncplay-mobile)[^\n]*\),?\s*\n', '', text, flags=re.I | re.M)
    creator_hub.write_text(text, encoding='utf-8')

# Retired feature keep rules can force removed activities and services back into DEX.
proguard = app / 'proguard-rules.pro'
if proguard.exists():
    text = proguard.read_text(encoding='utf-8')
    text = re.sub(r'(?im)^.*(?:WatchBrowser|BrowserRoomBridge|Syncplay|RoomMediaSessionHolder|JellyfinWatch).*\r?\n', '', text)
    proguard.write_text(text, encoding='utf-8')

# Remove stale generated feature assets if this export contains them.
for directory in (app / 'src/main/composeResources', app / 'src/main/res'):
    if directory.exists():
        for path in directory.rglob('*'):
            if path.is_file() and re.search(r'(?:syncplay|synkplay|watch.?together)', path.name, re.I):
                path.unlink()

remaining = []
for directory in source_roots:
    for path in directory.rglob('*'):
        if path.is_file() and path.suffix in ('.kt', '.xml'):
            text = path.read_text(encoding='utf-8', errors='ignore')
            if re.search(r'watch_together|Syncplay|Synkplay|watchTogetherEnabled|inWatchRoom|watchRoomKey|Watch Together', text):
                remaining.append(str(path.relative_to(app)))
if remaining:
    raise RuntimeError('Watch Together source references remain: ' + ', '.join(remaining[:10]))

print('Watch Together UI, route, manifest components, telemetry, assets, and keep rules removed from AMBIO.')
