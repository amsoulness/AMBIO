from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2]
base=root/'.ambient-build/echo/app/src/main/kotlin/com/music/echo'
design=root/'.ambient-build/echo/app/src/main/kotlin/echo/music/iad1tya/ui/musicdesign'
here=Path(__file__).parent
out=design;out.mkdir(parents=True,exist_ok=True)
for source in here.glob('Ambio*.kt'):shutil.copyfile(source,out/source.name)
p=base/'ui/component/Dialog.kt';s=p.read_text(encoding='utf-8')
if 'import echo.music.iad1tya.ui.musicdesign.musicOverlayEntrance' not in s:
 s=s.replace('import echo.music.iad1tya.R','import echo.music.iad1tya.ui.musicdesign.musicOverlayEntrance\nimport echo.music.iad1tya.R',1)
 s=s.replace('modifier = Modifier.padding(24.dp),','modifier = Modifier.padding(24.dp).musicOverlayEntrance(),',1)
p.write_text(s,encoding='utf-8')
p=base/'ui/component/Menu.kt';s=p.read_text(encoding='utf-8')
if 'import echo.music.iad1tya.ui.musicdesign.musicOverlayEntrance' not in s:
 s=s.replace('import androidx.compose.runtime.Composable','import echo.music.iad1tya.ui.musicdesign.musicOverlayEntrance\nimport androidx.compose.runtime.Composable',1)
 s=s.replace('Modifier.fillMaxWidth().animateContentSize()', 'Modifier.fillMaxWidth().musicOverlayEntrance((index.coerceAtMost(6)*18).toLong()).animateContentSize()',1)
p.write_text(s,encoding='utf-8')
p=base/'ui/screens/settings/AppearanceSettings.kt';s=p.read_text(encoding='utf-8')
if 'echo.music.iad1tya.ui.musicdesign.MusicAtmosphereSettings()' not in s:
 marker='    Material3SettingsGroup(\n      scrollState = scrollState,\n      title = stringResource(R.string.theme),'
 assert marker in s, 'Appearance anchor changed'
 s=s.replace(marker,'    echo.music.iad1tya.ui.musicdesign.MusicAtmosphereSettings()\n    Spacer(Modifier.height(16.dp))\n\n'+marker,1)
p.write_text(s,encoding='utf-8')
print('Applied Music motion and surface components.')

p=base/'ui/component/BottomSheetMenu.kt';s=p.read_text(encoding='utf-8')
s=s.replace('Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) { state.content(this) }',
 'echo.music.iad1tya.ui.musicdesign.MusicSheetSurface { state.content(this) }')
p.write_text(s,encoding='utf-8')

p=base/'ui/player/Player.kt';s=p.read_text(encoding='utf-8')
if 'import echo.music.iad1tya.ui.musicdesign.musicOverlayDepth' not in s:
 s=s.replace('import echo.music.iad1tya.ui.component.LocalMenuState','import echo.music.iad1tya.ui.musicdesign.musicOverlayDepth\nimport echo.music.iad1tya.ui.component.LocalMenuState',1)
 anchor='  BottomSheet(\n'
 start=s.index(anchor);tail=s[start:]
 tail=tail.replace('modifier = modifier,','modifier = modifier.musicOverlayDepth(menuState.isVisible),',1)
 s=s[:start]+tail
p.write_text(s,encoding='utf-8')

p=base/'ui/screens/settings/AppearanceSettings.kt';s=p.read_text(encoding='utf-8')
if 'echo.music.iad1tya.ui.musicdesign.MusicStylePresets()' not in s:
 s=s.replace('    echo.music.iad1tya.ui.musicdesign.MusicAtmosphereSettings()', '    echo.music.iad1tya.ui.musicdesign.MusicStylePresets()\n    echo.music.iad1tya.ui.musicdesign.MusicAtmosphereSettings()',1)
p.write_text(s,encoding='utf-8')
p=base/'ui/screens/settings/SettingsScreen.kt';s=p.read_text(encoding='utf-8')
s=s.replace('PERSONALIZE("Personalize")','PERSONALIZE("Appearance & Lyrics")').replace('AUDIO("Audio & DSP")','AUDIO("Playback & Audio")').replace('LIBRARY("Library")','LIBRARY("Library & Storage")').replace('SYSTEM("System")','SYSTEM("Backup & About")')
s=s.replace('title = "Personalization & AI"','title = "Appearance, Motion & Lyrics"').replace('title = "Library & Data"','title = "Library & Storage"').replace('title = "System & About"','title = "Backup & About"')
p.write_text(s,encoding='utf-8')
