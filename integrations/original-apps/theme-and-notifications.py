"""Apply the requested black/yellow/red identity and notification corrections."""
from pathlib import Path
import shutil,re
root=Path(__file__).resolve().parents[2]
here=Path(__file__).parent
echo=root/'.ambient-build/echo'
def edit(path, fn):
    if not path.exists():
        return
    s=path.read_text(encoding='utf-8-sig'); n=fn(s)
    if n!=s:path.write_text(n,encoding='utf-8')
owned=echo/'app/src/main/kotlin/com/aslns/ambientnoise'
for name in ('AmbientPalette.kt','AmbientAppearance.kt'):
    shutil.copyfile(here/'brand'/name,owned/name)
shutil.copyfile(here/'CombinedLauncherActivity.kt',owned/'CombinedLauncherActivity.kt')
theme=echo/'app/src/main/kotlin/com/music/echo/ui/theme/Theme.kt'
def music_theme(s):
    s=s.replace('Color(0xFFED5564)','Color(0xFFF2C94C)')
    s=re.sub(r'  val useSystemDynamicColor =\n.*?(?=\n  val baseColorScheme)', '  val useSystemDynamicColor = false\n',s,flags=re.S)
    if 'import com.aslns.ambientnoise.ambientNight' not in s:s=s.replace('\nimport ', '\nimport com.aslns.ambientnoise.ambientNight\nimport ',1)
    return s.replace('    colorScheme = colorScheme,','    colorScheme = if (darkTheme && !pureBlack && !isMonochrome && themeColor == DefaultThemeColor) colorScheme.ambientNight() else colorScheme,')
edit(theme,music_theme)
app=echo/'app/src/main/kotlin/com/music/echo/App.kt'
edit(app,lambda s:s if 'AmbientAppearance.apply(this)' in s else s.replace('  private suspend fun initializeSettings() {','  private suspend fun initializeSettings() {\n    com.aslns.ambientnoise.AmbientAppearance.apply(this)'))
res=echo/'app/src/main/res'
shutil.copyfile(here/'brand/ambient_logo.xml',res/'drawable/ambient_logo.xml')
shutil.copyfile(here/'brand/ambient_logo.xml',res/'mipmap-anydpi/ambient_launcher.xml')
mono=(here/'brand/ambient_logo.xml').read_text().replace('<path android:fillColor="#0C0B0B" android:pathData="M0,0h108v108h-108z" />','').replace('#F2C94C','#FFFFFF').replace('#E36060','#FFFFFF')
(res/'drawable/ambient_monochrome.xml').write_text(mono,encoding='utf-8')
(res/'values/ambient_colors.xml').write_text('<resources><color name="ambient_icon_background">#0C0B0B</color></resources>',encoding='utf-8')
for style_file in res.glob('values*/styles.xml'):
    edit(style_file,lambda s:s.replace('>#ffffff<','>#0C0B0B<').replace('>#FFFFFF<','>#0C0B0B<'))
service=echo/'app/src/main/kotlin/com/music/echo/playback/MusicService.kt'
edit(service,lambda s:s.replace('setSmallIcon(R.drawable.ambient_logo)','setSmallIcon(R.drawable.ambient_monochrome)')
    .replace('const val CHANNEL_ID = "music_channel_01"','const val CHANNEL_ID = "ambient_music_03"')
    .replace('          NotificationManager.IMPORTANCE_LOW,\n        ),','          NotificationManager.IMPORTANCE_HIGH,\n        ).apply { setSound(null, null); enableVibration(false) },'))
provider=echo/'app/src/main/kotlin/com/music/echo/echomusic/updater/downloadmanager/EchoNotificationProvider.kt'
edit(provider,lambda s:s if 'notification.visibility = Notification.VISIBILITY_PUBLIC' in s else s.replace('    val notification = mediaNotification.notification', '    val notification = mediaNotification.notification\n    notification.visibility = Notification.VISIBILITY_PUBLIC\n    notification.flags = notification.flags or Notification.FLAG_ONLY_ALERT_ONCE'))
for path in (echo/'app/src/main/kotlin').rglob('*.kt'):
    edit(path,lambda s:s.replace('Desktop Client is Out','AMBIO releases').replace('AMBIO for your desktop','Android builds by ASLNS'))
    if path.name!='ListenTogetherServers.kt':
        def owned_links(s):
            for old, target in {
                'https://github.com/EchoMusicApp/Echo-Music':'https://github.com/amsoulness/AMBIO',
                'https://github.com/EchoMusicApp/lossless-extension':'https://github.com/amsoulness/AMBIO/blob/main/docs/EXTENSIONS.md',
                'https://github.com/EchoMusicApp/320kbs-extension':'https://github.com/amsoulness/AMBIO/blob/main/docs/EXTENSIONS.md',
                'https://github.com/EchoMusicApp/saavn-extension':'https://github.com/amsoulness/AMBIO/blob/main/docs/EXTENSIONS.md',
                'https://github.com/EchoMusicApp/Desktop':'https://github.com/amsoulness/AMBIO/releases',
                'https://github.com/iad1tya':'https://github.com/amsoulness',
            }.items():s=s.replace(old,target)
            return s.replace('https://github.com/amsoulness/AMBIO/tree/main/upstream/320kbps-extension','https://github.com/amsoulness/AMBIO/blob/main/docs/EXTENSIONS.md')
        edit(path,owned_links)
servers=echo/'app/src/main/kotlin/com/music/echo/listentogether/ListenTogetherServers.kt'
edit(servers,lambda s:s.replace('https://raw.githubusercontent.com/EchoMusicApp/Echo-Music/refs/heads/main/app/server.json',
    'https://raw.githubusercontent.com/amsoulness/AMBIO/refs/heads/main/integrations/config/listen-together-server.json')
    .replace('ListenTogetherServerStore(fetcher = { fetchServer() })',
        'ListenTogetherServerStore(fetcher = { ListenTogetherServer("Community music room", "wss://metroserverx.meowery.eu/ws", "Poland", "Community-hosted") })')
    .replace('name = "Metrolist Server"','name = "Community music room"').replace('operator = "Metrolist"','operator = "Community-hosted"'))
print('Applied black/yellow/red palette, theme migration, branded links and media notification changes.')
