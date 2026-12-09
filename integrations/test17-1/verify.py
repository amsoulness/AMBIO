"""Verify Phase1 source boundaries, regression results and final APK contents."""
from pathlib import Path
import hashlib,json,sys,zipfile,xml.etree.ElementTree as E
root=Path(__file__).resolve().parents[2]
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()
baseline=json.loads((root/'integrations/music-overlays/frozen-watch-shared.sha256.json').read_text(encoding='utf-8'))
allowed={'.ambient-build/echo/app/build.gradle.kts','.ambient-build/echo/app/src/main/kotlin/com/music/echo/MainActivity.kt','integrations/original-apps/CombinedLauncherActivity.kt','integrations/original-apps/brand/AmbientUpdateActivity.kt'}
changed=[]
for raw,value in baseline.items():
 name=raw.replace('\\','/')
 if not (root/name).is_file() or digest(root/name)!=value:
  assert name in allowed, f'Unexpected Watch/core change: {name}'
  changed.append(name)
assert not any(n.startswith('shared/') for n in changed)
counts={k:0 for k in ['tests','failures','errors','skipped']}
for p in (root/'.ambient-build/echo').glob('*/build/test-results/*/TEST-*.xml'):
 if 'Release' in p.parent.name:continue
 a=E.parse(p).getroot().attrib
 for k in counts:counts[k]+=int(a.get(k,0))
assert counts['tests']>=437 and counts['failures']==counts['errors']==counts['skipped']==0,counts
apk=Path(sys.argv[1]);old=root.parent.parent/'outputs/AMBIO-v0.1.0-test.16.apk'
with zipfile.ZipFile(apk) as z,zipfile.ZipFile(old) as previous:
 native=[n for n in previous.namelist() if n.startswith('lib/') and (n.endswith('.so'))]
 assert all(z.read(n)==previous.read(n) for n in native),'Native ABI bytes changed'
 watch=[n for n in previous.namelist() if 'composeResources/syncplaymobile.shared.generated.resources/' in n]
 assert all(z.read(n)==previous.read(n) for n in watch),'Watch resources changed'
 assets=list((root/'integrations/music-final/assets').glob('ambio_anime_*.webp'));assert len(assets)==6
 bundled=[z.read(n) for n in z.namelist() if n.startswith('res/') and n.endswith('.webp')]
 assert all(p.read_bytes() in bundled for p in assets),'Anime bytes changed'
proof={**counts,'versionName':'0.1.0-test.17.1','versionCode':193,'bytes':apk.stat().st_size,'deltaFromTest16':apk.stat().st_size-264652069,'sha256':digest(apk),'assetCount':6,'watchCoreChanges':0,'nativeFilesVerified':len(native),'watchResourcesVerified':len(watch),'authorizedOriginalFileChanges':changed,'deviceInstallTested':False,'frameProfilingPerformed':False}
print(json.dumps(proof,indent=2))
