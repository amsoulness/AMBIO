"""Apply the requested black/yellow/red identity and notification corrections."""
from pathlib import Path
import shutil,re
root=Path(__file__).resolve().parents[2]
here=Path(__file__).parent
echo=root/'.ambient-build/echo'
watch=root/'.ambient-build/synkplay'
def edit(path, fn):
    s=path.read_text(encoding='utf-8-sig'); n=fn(s)
    if n!=s:path.write_text(n,encoding='utf-8')
owned=echo/'app/src/main/kotlin/com/aslns/ambientnoise'
for name in ('AmbientPalette.kt','AmbientAppearance.kt'):
    shutil.copyfile(here/'brand'/name,owned/name)
shutil.copyfile(here/'CombinedLauncherActivity.kt',owned/'CombinedLauncherActivity.kt')
shutil.copyfile(here/'WatchInitializer.kt',watch/'shared/src@android/app/AmbientWatchInitializer.kt')
shutil.copyfile(here/'brand/SynkplayLogo.kt',watch/'shared/src/app/uicomponents/SynkplayLogo.kt')
(watch/'shared/src/app/theme/AmbientPalette.kt').write_text((here/'brand/AmbientPalette.kt').read_text().replace('package com.aslns.ambientnoise','package app.theme'),encoding='utf-8')
theme=echo/'app/src/main/kotlin/com/music/echo/ui/theme/Theme.kt'
def music_theme(s):
    s=s.replace('Color(0xFFED5564)','Color(0xFFF2C94C)')
    s=re.sub(r'  val useSystemDynamicColor =\n.*?(?=\n  val baseColorScheme)', '  val useSystemDynamicColor = false\n',s,flags=re.S)
    if 'import com.aslns.ambientnoise.ambientNight' not in s:s=s.replace('\nimport ', '\nimport com.aslns.ambientnoise.ambientNight\nimport ',1)
    return s.replace('    colorScheme = colorScheme,','    colorScheme = if (darkTheme && !pureBlack && !isMonochrome && themeColor == DefaultThemeColor) colorScheme.ambientNight() else colorScheme,')
edit(theme,music_theme)
app=echo/'app/src/main/kotlin/com/music/echo/App.kt'
edit(app,lambda s:s if 'AmbientAppearance.apply(this)' in s else s.replace('  private suspend fun initializeSettings() {','  private suspend fun initializeSettings() {\n    com.aslns.ambientnoise.AmbientAppearance.apply(this)'))
builtin=watch/'shared/src/app/theme/BuiltinThemes.kt'
def watch_theme(s):
    s=s.replace('get() = TRINITY','get() = AMBIENT_EMBER')
    if 'val AMBIENT_EMBER =' not in s:
        s=s.replace('val defaultTheme:', '''val AMBIENT_EMBER = SaveableTheme(
    name = "Ambient Ember", primaryColor = Color(0xFFF2C94C).toArgb(),
    secondaryColor = Color(0xFFE36060).toArgb(), tertiaryColor = Color(0xFFDCA36B).toArgb(),
    neutralColor = Color(0xFF0C0B0B).toArgb(), neutralVariantColor = Color(0xFF342624).toArgb(),
    isDark = true, isAMOLED = false, style = PaletteStyle.TonalSpot, syncplayGradients = true
)

val defaultTheme:''')
    return s
edit(builtin,watch_theme)
edit(watch/'shared/src/app/theme/SaveableTheme.kt',lambda s:s.replace('            style = style\n        )','            style = style\n        ).let { if (name == "Ambient Ember") it.ambientNight() else it }'))
edit(watch/'shared/module.yaml',lambda s:re.sub(r'trinityColors: \[[^\n]+\]', 'trinityColors: [ "#FFF2C94C", "#FFE36060", "#FFDCA36B" ]',s))
res=echo/'app/src/main/res'
shutil.copyfile(here/'brand/ambient_logo.xml',res/'drawable/ambient_logo.xml')
shutil.copyfile(here/'brand/ambient_logo.xml',res/'mipmap-anydpi/ambient_launcher.xml')
mono=(here/'brand/ambient_logo.xml').read_text().replace('<path android:fillColor="#0C0B0B" android:pathData="M0,0h108v108h-108z" />','').replace('#F2C94C','#FFFFFF').replace('#E36060','#FFFFFF')
(res/'drawable/ambient_monochrome.xml').write_text(mono,encoding='utf-8')
(res/'values/ambient_colors.xml').write_text('<resources><color name="ambient_icon_background">#0C0B0B</color></resources>',encoding='utf-8')
for style_file in res.glob('values*/styles.xml'):
    edit(style_file,lambda s:s.replace('>#ffffff<','>#0C0B0B<').replace('>#FFFFFF<','>#0C0B0B<'))
edit(res/'values/ambient_watch_theme.xml',lambda s:s.replace('#17131B','#0C0B0B'))
service=echo/'app/src/main/kotlin/com/music/echo/playback/MusicService.kt'
edit(service,lambda s:s.replace('setSmallIcon(R.drawable.ambient_logo)','setSmallIcon(R.drawable.ambient_monochrome)')
    .replace('const val CHANNEL_ID = "music_channel_01"','const val CHANNEL_ID = "ambient_music_03"')
    .replace('          NotificationManager.IMPORTANCE_LOW,\n        ),','          NotificationManager.IMPORTANCE_HIGH,\n        ).apply { setSound(null, null); enableVibration(false) },'))
provider=echo/'app/src/main/kotlin/com/music/echo/echomusic/updater/downloadmanager/EchoNotificationProvider.kt'
edit(provider,lambda s:s if 'notification.visibility = Notification.VISIBILITY_PUBLIC' in s else s.replace('    val notification = mediaNotification.notification', '    val notification = mediaNotification.notification\n    notification.visibility = Notification.VISIBILITY_PUBLIC\n    notification.flags = notification.flags or Notification.FLAG_ONLY_ALERT_ONCE'))
for path in (echo/'app/src/main/kotlin').rglob('*.kt'):
    edit(path,lambda s:s.replace('Desktop Client is Out','Ambient Noise releases').replace('Ambient Noise for your desktop','Android builds by Aslns'))
    if path.name!='ListenTogetherServers.kt':
        def owned_links(s):
            for old, target in {
                'https://github.com/EchoMusicApp/Echo-Music':'https://github.com/amsoulness/Ambient-Noise',
                'https://github.com/EchoMusicApp/lossless-extension':'https://github.com/amsoulness/Ambient-Noise/blob/main/docs/EXTENSIONS.md',
                'https://github.com/EchoMusicApp/320kbs-extension':'https://github.com/amsoulness/Ambient-Noise/blob/main/docs/EXTENSIONS.md',
                'https://github.com/EchoMusicApp/saavn-extension':'https://github.com/amsoulness/Ambient-Noise/blob/main/docs/EXTENSIONS.md',
                'https://github.com/EchoMusicApp/Desktop':'https://github.com/amsoulness/Ambient-Noise/releases',
                'https://github.com/iad1tya':'https://github.com/amsoulness',
            }.items():s=s.replace(old,target)
            return s.replace('https://github.com/amsoulness/Ambient-Noise/tree/main/upstream/320kbps-extension','https://github.com/amsoulness/Ambient-Noise/blob/main/docs/EXTENSIONS.md')
        edit(path,owned_links)
for path in (watch/'shared').rglob('*.kt'):
    if not path.parent.name.startswith('test'):
        edit(path,lambda s:s.replace('https://www.github.com/yuroyami/syncplay-mobile','https://github.com/amsoulness/Ambient-Noise')
            .replace('https://github.com/yuroyami/syncplay-mobile','https://github.com/amsoulness/Ambient-Noise')
            .replace('https://yuroyami.github.io/syncplay-mobile','https://github.com/amsoulness/Ambient-Noise'))
servers=echo/'app/src/main/kotlin/com/music/echo/listentogether/ListenTogetherServers.kt'
edit(servers,lambda s:s.replace('https://raw.githubusercontent.com/EchoMusicApp/Echo-Music/refs/heads/main/app/server.json',
    'https://raw.githubusercontent.com/amsoulness/Ambient-Noise/refs/heads/main/integrations/config/listen-together-server.json')
    .replace('ListenTogetherServerStore(fetcher = { fetchServer() })',
        'ListenTogetherServerStore(fetcher = { ListenTogetherServer("Community music room", "wss://metroserverx.meowery.eu/ws", "Poland", "Community-hosted") })')
    .replace('name = "Metrolist Server"','name = "Community music room"').replace('operator = "Metrolist"','operator = "Community-hosted"'))
print('Applied black/yellow/red palette, theme migration, branded links and media notification changes.')
