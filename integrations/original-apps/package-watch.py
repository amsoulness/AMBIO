"""Publish the Android AAR with its original direct dependencies to a project-local repository."""
from pathlib import Path
import re
import shutil
import tomllib
import xml.etree.ElementTree as ET
import io
import zipfile

root = Path(__file__).resolve().parents[2]
watch = root / '.ambient-build/synkplay'
catalog = tomllib.loads((watch / 'libs.versions.toml').read_text(encoding='utf-8-sig'))
module = (watch / 'shared/module.yaml').read_text(encoding='utf-8-sig')
dependencies = []
compose = {
    'runtime': 'org.jetbrains.compose.runtime:runtime',
    'foundation': 'org.jetbrains.compose.foundation:foundation',
    'ui': 'org.jetbrains.compose.ui:ui',
    'components.resources': 'org.jetbrains.compose.components:components-resources',
}
for match in re.finditer(r'^dependencies(?:@([^:]+))?:\s*\n(.*?)(?=^[a-zA-Z]|\Z)', module, re.M | re.S):
    if match[1] not in (None, 'android', 'nonWeb', 'jvmShared', 'nonIos'):
        continue
    for kind, alias in re.findall(r'^\s+- \$(libs|compose)\.([\w.]+)', match[2], re.M):
        if kind == 'compose':
            coordinate = compose[alias]
            version = catalog['versions']['compose-multiplatform']
        else:
            entry = catalog['libraries'][alias.replace('.', '-')]
            coordinate = entry['module']
            version = entry['version']
            if isinstance(version, dict):
                version = catalog['versions'][version['ref']]
        dependencies.append((*coordinate.split(':'), version))
dependencies.append(('org.jetbrains.kotlin', 'kotlin-stdlib', catalog['versions']['kotlin']))
aars = list((watch / 'build').rglob('*.aar'))
aars = [p for p in aars if 'shared' in str(p)]
if not aars:
    raise SystemExit('Build the original Synkplay shared Android library first; no AAR found.')
aar = max(aars, key=lambda p: p.stat().st_mtime)
with zipfile.ZipFile(aar) as archive:
    classes = set()
    for name in archive.namelist():
        if name.endswith('.jar'):
            with zipfile.ZipFile(io.BytesIO(archive.read(name))) as jar:
                classes.update(jar.namelist())
                for branded in ('app/utils/CommonUtilsKt.class', 'syncplaymobile/shared/KiteBuildConfig.class'):
                    if branded in jar.namelist():
                        data = jar.read(branded)
                        assert b'AMBIO' in data and b'Ambient Noise' not in data, f'Outdated compiled Watch name in {branded}'

    for required in ('app/SyncplayActivity.class', 'app/AmbientWatchInitializer.class',
                     'app/server/SyncplayServerService.class', 'app/player/SyncplayMediaSessionService.class'):
        if required not in classes:
            raise SystemExit(f'Incomplete watch library: missing {required}')
target = root / '.ambient-build/maven/com/aslns/ambientnoise/synkplay-android/0.27.1'
target.mkdir(parents=True, exist_ok=True)
# Brand artwork is a runtime resource: overlay the selected master without
# changing compiled library classes or resource identifiers.
master = root / 'assets/brand/ambio-logo.png'
logo_names = {'ambient_logo_v2.png', 'synkplay_fg.png', 'synkplay_bg.png'}
replaced = set()
with zipfile.ZipFile(aar) as source, zipfile.ZipFile(target / 'synkplay-android-0.27.1.aar', 'w') as output:
    for entry in source.infolist():
        if '/composeResources/' in entry.filename and Path(entry.filename).name in logo_names:
            output.writestr(entry, master.read_bytes())
            replaced.add(Path(entry.filename).name)
        else:
            output.writestr(entry, source.read(entry.filename))
assert replaced == logo_names, f'Missing watch logo resources: {logo_names - replaced}'
project = ET.Element('project', xmlns='http://maven.apache.org/POM/4.0.0')
for key, value in [('modelVersion', '4.0.0'), ('groupId', 'com.aslns.ambientnoise'), ('artifactId', 'synkplay-android'), ('version', '0.27.1'), ('packaging', 'aar')]:
    ET.SubElement(project, key).text = value
deps = ET.SubElement(project, 'dependencies')
for group, artifact, version in sorted(set(dependencies)):
    dep = ET.SubElement(deps, 'dependency')
    for key, value in [('groupId', group), ('artifactId', artifact), ('version', version), ('scope', 'compile')]:
        ET.SubElement(dep, key).text = value
ET.indent(project)
ET.ElementTree(project).write(target / 'synkplay-android-0.27.1.pom', encoding='utf-8', xml_declaration=True)
print(f'Packaged {aar.name} with {len(set(dependencies))} direct dependencies.')
