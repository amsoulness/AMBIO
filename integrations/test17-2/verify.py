"""Verify Test 17.2 source boundaries, regression results and final APK contents."""
from pathlib import Path
import hashlib, json, sys, zipfile, xml.etree.ElementTree as E

root = Path(__file__).resolve().parents[2]
def digest(path): return hashlib.sha256(path.read_bytes()).hexdigest()

baseline = json.loads((root / 'integrations/music-overlays/frozen-watch-shared.sha256.json').read_text(encoding='utf-8'))
allowed = {
    '.ambient-build/echo/app/build.gradle.kts',
    '.ambient-build/echo/app/src/main/kotlin/com/music/echo/MainActivity.kt',
    '.ambient-build/echo/settings.gradle.kts',  # public build intentionally omits private companion module
    'integrations/original-apps/CombinedLauncherActivity.kt',
    'integrations/original-apps/brand/AmbientUpdateActivity.kt',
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
assert counts['tests'] >= 437 and counts['failures'] == counts['errors'] == counts['skipped'] == 0, counts

apk = Path(sys.argv[1])
old = root.parent.parent / 'outputs/AMBIO-v0.1.0-test.16.apk'
with zipfile.ZipFile(apk) as current, zipfile.ZipFile(old) as previous:
    native = [name for name in previous.namelist() if name.startswith('lib/') and name.endswith('.so')]
    assert all(current.read(name) == previous.read(name) for name in native), 'Native ABI bytes changed'
    watch = [name for name in previous.namelist() if 'composeResources/syncplaymobile.shared.generated.resources/' in name]
    assert all(current.read(name) == previous.read(name) for name in watch), 'Watch resources changed'
    assets = list((root / 'integrations/music-final/assets').glob('ambio_anime_*.webp'))
    assert len(assets) == 6
    bundled = [current.read(name) for name in current.namelist() if name.startswith('res/') and name.endswith('.webp')]
    assert all(asset.read_bytes() in bundled for asset in assets), 'Anime bytes changed'

proof = {**counts, 'versionName': '0.1.0-test.17.2', 'versionCode': 194, 'bytes': apk.stat().st_size,
         'sha256': digest(apk), 'assetCount': 6, 'watchCoreChanges': 0,
         'nativeFilesVerified': len(native), 'watchResourcesVerified': len(watch),
         'authorizedOriginalFileChanges': changed, 'deviceInstallTested': False, 'frameProfilingPerformed': False}
print(json.dumps(proof, indent=2))
