"""Give mpv's FFmpeg libraries distinct ELF names so Echo's FFmpegKit can coexist."""
from pathlib import Path
import os
import tempfile
import zipfile
import lief

root = Path(__file__).resolve().parents[2]
cache = Path(os.environ.get('GRADLE_USER_HOME', str(Path.home() / '.gradle')))
sources = list((cache / 'caches/modules-2/files-2.1/io.github.yuroyami/libmpvkt-native-android/0.3.0').rglob('*.aar'))
if not sources:
    kotlin_cache = Path(os.environ['LOCALAPPDATA']) / 'JetBrains/Kotlin/.m2.cache'
    sources = list((kotlin_cache / 'io/github/yuroyami/libmpvkt-native-android/0.3.0').glob('*.aar'))
if len(sources) != 1:
    raise SystemExit('Resolve libmpvkt-native-android:0.3.0 before packaging its isolated native libraries.')
target = root / '.ambient-build/maven/com/aslns/ambientnoise/mpv-native/0.3.0'
target.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory(dir=root / '.ambient-build') as temp:
    temp = Path(temp)
    with zipfile.ZipFile(sources[0]) as src, zipfile.ZipFile(target / 'mpv-native-0.3.0.aar', 'w', zipfile.ZIP_DEFLATED) as out:
        renames = {Path(n).name: Path(n).name.replace('lib', 'libambient_', 1)
                   for n in src.namelist() if n.endswith('.so') and Path(n).name.startswith(('libav', 'libsw', 'libpostproc', 'libc++_shared'))}
        count = 0
        for name in src.namelist():
            data = src.read(name)
            if name.endswith('.so'):
                file = temp / 'library.so'
                file.write_bytes(data)
                binary = lief.ELF.parse(str(file))
                for entry in binary.dynamic_entries:
                    if isinstance(entry, (lief.ELF.DynamicEntryLibrary, lief.ELF.DynamicSharedObject)) and entry.name in renames:
                        entry.name = renames[entry.name]
                binary.write(str(temp / 'patched.so'))
                data = (temp / 'patched.so').read_bytes()
                # Verify the output no longer depends on the conflicting FFmpeg names.
                verified = lief.ELF.parse(list(data))
                assert not set(verified.libraries) & set(renames)
                name = str(Path(name).with_name(renames.get(Path(name).name, Path(name).name))).replace('\\', '/')
                count += 1
            out.writestr(name, data)
(target / 'mpv-native-0.3.0.pom').write_text('''<project xmlns="http://maven.apache.org/POM/4.0.0">
<modelVersion>4.0.0</modelVersion><groupId>com.aslns.ambientnoise</groupId>
<artifactId>mpv-native</artifactId><version>0.3.0</version><packaging>aar</packaging></project>''')
print(f'Isolated mpv FFmpeg dependencies across {count} native libraries.')
