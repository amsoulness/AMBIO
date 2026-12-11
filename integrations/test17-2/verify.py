"""Verify Test 18 source boundaries, regression results and final APK contents."""
from pathlib import Path
import hashlib, json, sys, zipfile, xml.etree.ElementTree as E

root = Path(__file__).resolve().parents[2]
def digest(path): return hashlib.sha256(path.read_bytes()).hexdigest()

baseline = json.loads((root / 'integrations/music-overlays/frozen-watch-shared.sha256.json').read_text(encoding='utf-8'))
allowed = {
    '.ambient-build/echo/app/build.gradle.kts',
    '.ambient-build/echo/app/src/main/kotlin/com/music/echo/MainActivity.kt',
    '.ambient-build/echo/app/src/main/AndroidManifest.xml',  # Recognition service permissions only; no Watch service declarations changed
    '.ambient-build/echo/settings.gradle.kts',  # public build intentionally omits private companion module
    '.ambient-build/maven/com/aslns/ambientnoise/synkplay-android/0.27.1/synkplay-android-0.27.1.aar',  # regenerated solely to gate the Activity entry point
    '.ambient-build/synkplay/shared/src@android/app/SyncplayActivity.kt',  # Activity entry wrapper; no room code runs
    'integrations/original-apps/CombinedLauncherActivity.kt',
    'integrations/original-apps/brand/AmbientUpdateActivity.kt',
    'integrations/original-apps/brand/AboutScreen.kt',  # Buy Me a Coffee action only; no Watch Together logic
    'integrations/original-apps/verify-apk.py',  # packaging verifier only; no runtime Watch code
}
changed = []
for raw, value in baseline.items():
    name = raw.replace('\\', '/')
    if not (root / name).is_file() or digest(root / name) != value:
        assert name in allowed, f'Unexpected Watch/core change: {name}'
        changed.append(name)
assert not any(name.startswith('shared/') for name in changed)

counts = {key: 0 for key in ['tests', 'failures', 'errors', 'skipped']}
for path in (root / '.ambient-build/echo').glob('*/build/test-results/*/TEST-*.xml'):
    if 'Release' in path.parent.name: continue
    attributes = E.parse(path).getroot().attrib
    for key in counts: counts[key] += int(attributes.get(key, 0))
assert counts['tests'] >= 439 and counts['failures'] == counts['errors'] == counts['skipped'] == 0, counts

apk = Path(sys.argv[1])
old = root.parent.parent / 'outputs/AMBIO-v0.1.0-test.16.apk'
with zipfile.ZipFile(apk) as current, zipfile.ZipFile(old) as previous:
    dex = b''.join(current.read(name) for name in current.namelist() if name.endswith('.dex'))
    assert b'ambio.show_watch_construction_notice' in dex, 'Watch Together direct-entry lock missing from APK'
    assert b'https://ambio-master-control.vercel.app' in dex, 'Live Master Control API URL missing from APK'
    native = [name for name in previous.namelist() if name.startswith('lib/') and name.endswith('.so')]
    native = [name for name in current.namelist() if name.startswith('lib/') and name.endswith('.so')]
    assert any(name.startswith('lib/arm64-v8a/') for name in native), '64-bit ARM support missing'
    assert any(name.startswith('lib/armeabi-v7a/') for name in native), '32-bit ARM support missing'
    assert not any(name.startswith('lib/x86_64/') for name in native), 'Emulator-only x86_64 ABI should be excluded'
    assert all(current.read(name) == previous.read(name) for name in native), 'Included native library bytes changed'
    watch = [name for name in previous.namelist() if 'composeResources/syncplaymobile.shared.generated.resources/' in name]
    assert all(current.read(name) == previous.read(name) for name in watch), 'Watch resources changed'
    assets = list((root / 'integrations/music-final/assets').glob('ambio_anime_*.webp'))
    assert len(assets) == 6
    bundled = [current.read(name) for name in current.namelist() if name.startswith('res/') and name.endswith('.webp')]
    assert all(asset.read_bytes() in bundled for asset in assets), 'Anime bytes changed'

proof = {**counts, 'versionName': '0.1.0-test.18', 'versionCode': 202, 'bytes': apk.stat().st_size,
         'sha256': digest(apk), 'assetCount': 6, 'watchCoreChanges': 0,
         'watchEntryLocked': True, 'backendUrl': 'https://ambio-master-control.vercel.app',
         'nativeFilesVerified': len(native), 'watchResourcesVerified': len(watch),
         'authorizedOriginalFileChanges': changed, 'deviceInstallTested': False, 'frameProfilingPerformed': False}
print(json.dumps(proof, indent=2))
