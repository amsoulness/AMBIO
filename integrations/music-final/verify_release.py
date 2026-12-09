from pathlib import Path
import subprocess,json,hashlib,zipfile,shutil,re
root=Path(__file__).resolve().parents[2];work=root.parent;out=root.parent.parent/'outputs';apk=root/'.ambient-build/echo/app/build/outputs/apk/universalFoss/release/app-universal-foss-release.apk'
sdk=work/'android-sdk/build-tools/37.0.0'
manifest=subprocess.check_output([str(sdk/'aapt2.exe'),'dump','badging',str(apk)],text=True,encoding='utf-8')
assert "versionCode='191'" in manifest and "versionName='0.1.0-test.16'" in manifest
resources=subprocess.check_output([str(sdk/'aapt2.exe'),'dump','resources',str(apk)],text=True,encoding='utf-8')
assets=json.loads((root/'integrations/music-final/asset-manifest.json').read_text(encoding='utf-8'))
with zipfile.ZipFile(apk) as z:
 for name,row in assets.items():
  alias=Path(name).stem
  match=re.search(r'resource 0x[0-9a-f]+ drawable/'+alias+r'\s+\(nodpi\) \(file\) (\S+)',resources)
  assert match,alias
  data=z.read(match.group(1));assert len(data)==row['bytes'] and hashlib.sha256(data).hexdigest()==row['webp_sha256'],name
  row['apk_entry']=match.group(1)
results=json.loads((work/'music-expanded-test-results.json').read_text(encoding='utf-8'))
assert sum(x['tests'] for x in results.values())==394
assert all(x['failures']==x['errors']==x['skipped']==0 for x in results.values())
log=(work/'music-expanded-full-verification.log').read_text(encoding='utf-8')
assert log.count('BUILD SUCCESSFUL')==2 and '> Task :app:assembleRelease' in log
boundary=subprocess.check_output(['python',str(root/'integrations/music-overlays/verify.py')],text=True,encoding='utf-8')
assert json.loads(boundary)['frozen_changes']==0
size=apk.stat().st_size;assert size-264188475<1000000
final=out/'AMBIO-v0.1.0-test.16.apk';shutil.copyfile(apk,final)
with final.open('rb') as f:sha=hashlib.file_digest(f,'sha256').hexdigest()
final.with_suffix('.apk.sha256').write_text(sha+'  '+final.name+'\n',encoding='utf-8')
proof={'passed':True,'tests':394,'frozenChanges':0,'assetCount':6,'assetBytes':sum(x['bytes'] for x in assets.values()),'versionCode':191,'versionName':'0.1.0-test.16','bytes':size,'sha256':sha,'delta':size-264188475}
(work/'test16-publish-gate.json').write_text(json.dumps(proof,indent=2),encoding='utf-8')
(out/'AMBIO-Test16-asset-verification.json').write_text(json.dumps(assets,indent=2),encoding='utf-8')
p=root/'docs/TEST_16.md';s=p.read_text(encoding='utf-8')
if '\n## Verification\n' in s:s=s[:s.index('\n## Verification\n')]
s+=f'''
## Verification

- 394 tests passed across 12 Music modules, including seven new regressions; no failures/errors/skips.
- `:app:assembleRelease`, Compose compatibility, APK integrity, both original activities and three native ABIs passed.
- Same signing certificate as the earlier Test 16 review; manifest is 0.1.0-test.16 / 191.
- All 1,563 frozen files match; 0 Watch Together/shared changes. Frozen MainActivity retains its three approved legacy calls.
- Six real WebPs verified byte-for-byte inside the APK: 391,204 bytes total.
- APK: {size:,} bytes; delta versus 264,188,475-byte checkpoint: {size-264188475:+,} bytes.
- SHA-256: `{sha}`

[Download APK](https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-test.16/AMBIO-v0.1.0-test.16.apk) · [Checksum](https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-test.16/AMBIO-v0.1.0-test.16.apk.sha256)
'''
p.write_text(s,encoding='utf-8')
rows='\n'.join(f'| {name} | {row["bytes"]:,} | `{row["apk_entry"]}` |' for name,row in assets.items())
report=f'''# AMBIO Test 16 final verification

Implementation modules 1–6 are included: artwork repair; lyrics source/provider and translation controls; playback transitions; Music notices/overlays/live lyrics; anime theme; Creator Hub. This is a testing prerelease, not a claim of measured 120 Hz or production stability.

## Artwork defect and repair

The actual image previously depended on caller-managed shared visibility. An inactive or mismatched endpoint could hide the painter independently of image loading. The full-player URL state was also remembered by a nullable URI, discarding the loaded image during a transient metadata emission.

Fixed in MusicArtworkTransition.kt, StableMusicArtwork.kt, ArtworkRetention.kt and generated Music Thumbnail.kt, MiniPlayer.kt and FloatingMiniPlayer.kt: the real image stays mounted; only a separate copy participates in shared animation; the base is visible whenever shared animation is inactive or unmatched; last URI/successful painter is retained; requests are remembered by canonical MediaItem ID and URI; animation anchor requires positive measured dimensions. YouTube high-resolution errors retry an HQ cover.

Regression tests verify retention through empty metadata, settled visibility, track changes and nonzero target eligibility. No connected phone was available to verify actual rendered frames; retest this APK on-device.

## Gates

394 tests, zero failures/errors/skips. Release assembly, signing, manifest and APK integrity passed. Same certificate as earlier device-tested Test 16; package com.aslns.ambientnoise, version 0.1.0-test.16 / 191.

All 1,563 frozen hashes match; zero Watch Together/shared modifications. Exactly 1 Toast, 1 AlertDialog and 1 SnackbarHost remain in frozen MainActivity as explicitly required. Source changes are Music integration components and documentation. No live updater feed changed.

## Assets

| WebP | Bytes | Optimized APK entry |
| --- | ---: | --- |
{rows}

Total: 391,204 bytes. Each WebP's hash and size matches the ZIP entry referenced by its named Android drawable. Alpha retained on all four supplied stickers.

APK: {final}

Size: {size:,} bytes. Delta versus 264,188,475 bytes: {size-264188475:+,} bytes (under 1 MB).

SHA-256: `{sha}`

Network services remain external and may fail/rate-limit; failed translations are not cached. Device frame profiling and user regression remain necessary.
'''
(out/'AMBIO-Test16-final-verification.md').write_text(report,encoding='utf-8')
shutil.copyfile(work/'music-expanded-test-results.json',out/'AMBIO-Test16-full-test-results.json')
print(json.dumps(proof,indent=2))
