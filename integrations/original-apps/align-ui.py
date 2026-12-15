"""Migrate Echo UI call sites to the Material3 release used by Compose 1.13."""
from pathlib import Path
import shutil

root = Path(__file__).resolve().parents[2]
echo = root / '.ambient-build/echo'
base = echo / 'app/src/main/kotlin/com/music/echo'
def write_if_changed(path, text):
    if path.read_text(encoding='utf-8-sig') != text:
        path.write_text(text, encoding='utf-8')

catalog = echo / 'gradle/libs.versions.toml'
for module in echo.glob('*/build.gradle.kts'):
    text = module.read_text(encoding='utf-8-sig')
    if 'compileSdk = 37' in text and 'compileSdkMinor' not in text:
        write_if_changed(module, text.replace('compileSdk = 37', 'compileSdk = 37\n  compileSdkMinor = 2'))
write_if_changed(catalog, catalog.read_text(encoding='utf-8-sig')
    .replace('compose = "1.10.2"', 'compose = "1.13.0"')
    .replace('material3 = "1.5.0-alpha18"', 'material3 = "1.5.0"'))
build = echo / 'app/build.gradle.kts'
write_if_changed(build, build.read_text(encoding='utf-8-sig')
    .replace('androidx.compose.material3:material3:1.5.0-alpha18', 'androidx.compose.material3:material3:1.5.0')
    .replace('androidx.compose.material3:material3-android:1.5.0-alpha18', 'androidx.compose.material3:material3-android:1.5.0'))
build_text = build.read_text(encoding='utf-8-sig')
marker = '// Checks the actual resolved binaries'
if marker in build_text:
    build_text = build_text.split(marker)[0]
for imp in ('import java.util.zip.ZipFile as AmbientZipFile', 'import java.util.jar.JarInputStream as AmbientJarInputStream'):
    if imp not in build_text:
        build_text = imp + '\n' + build_text
write_if_changed(build, build_text + '\n' + Path(__file__).with_name('ui-abi-check.gradle.kts').read_text(encoding='utf-8'))
shutil.copyfile(Path(__file__).with_name('brand') / 'AmbientSlider.kt', base / 'ui/component/AmbientSlider.kt')
for path in base.rglob('*.kt'):
    if path.name == 'AmbientSlider.kt':
        continue
    try:
        s = path.read_text(encoding='utf-8-sig')
    except UnicodeDecodeError:
        s = path.read_text(encoding='cp1252')
    s = s.replace('ToggleButtonDefaults.toggleButtonColors(', 'ToggleButtonDefaults.colors(')
    s = s.replace('sliderState.valueRange', 'sliderState.trackRange')
    s = s.replace('maxItemWidth = heroWidth', 'preferredItemWidth = heroWidth')
    if 'Slider(' in s:
        if 'import androidx.compose.material3.Slider\n' in s:
            s = s.replace('import androidx.compose.material3.Slider\n', 'import echo.music.iad1tya.ui.component.AmbientSlider as Slider\n')
        elif 'import echo.music.iad1tya.ui.component.AmbientSlider as Slider' not in s:
            s = s.replace('\nimport ', '\nimport echo.music.iad1tya.ui.component.AmbientSlider as Slider\nimport ', 1)
    if path.name == 'ContentSettings.kt' and 'import androidx.compose.material3.ExposedDropdownMenu\n' not in s:
        s = s.replace('import androidx.compose.material3.ExposedDropdownMenuBox',
            'import androidx.compose.material3.ExposedDropdownMenu\nimport androidx.compose.material3.ExposedDropdownMenuBox')
    if path.name == 'AudioDeviceBottomSheet.kt' and '  val sliderState =' in s:
        start = s.index('  val sliderState =', s.index('fun VolumeControlRow('))
        end = s.index('  val interactionSource =', start)
        # This row already implements its own tap/drag gestures; the old SliderState callbacks
        # were never attached to any actual Slider. Retain those gestures and external updates.
        s = s[:start] + '  var currentValue by rememberSaveable { mutableFloatStateOf(volume) }\n  LaunchedEffect(volume) { currentValue = volume }\n\n' + s[end:]
    write_if_changed(path, s)
print('Aligned Compose 1.13 / Material3 1.5.0 and migrated control APIs.')
