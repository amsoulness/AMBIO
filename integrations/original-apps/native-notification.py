from pathlib import Path
import re,shutil
root=Path(__file__).resolve().parents[2]
here=Path(__file__).parent
echo=root/'.ambient-build/echo'
base=echo/'app/src/main/kotlin/com/music/echo/playback'
shutil.copyfile(here/'brand/AmbientPlaybackNotification.kt',base/'AmbientPlaybackNotification.kt')
p=base/'MusicService.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('const val CHANNEL_ID = "ambient_music_03"', 'const val CHANNEL_ID = "ambient_playback_06"')
s=s.replace('NotificationManager.IMPORTANCE_HIGH,', 'NotificationManager.IMPORTANCE_LOW,')
if 'private val ambientNotification' not in s:
 anchor='  override fun onCreate() {'
 assert anchor in s
 s=s.replace(anchor,'''  private val ambientNotification by lazy { AmbientPlaybackNotification(this, NOTIFICATION_ID, sessionBitmapLoader) }

  override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
    if (::player.isInitialized && !isSessionReleased) ambientNotification.update(session, player)
  }

'''+anchor,1)
s=s.replace('      triggerNotificationUpdate()','      ambientNotification.update(mediaSession, player)',1)
# Custom notification ownership also owns foreground state; the base class only knows its own provider.
s=s.replace('    super.onTaskRemoved(rootIntent)','    // Ambient owns notification/foreground state; preserve the existing task-removal preference.',1)
anchor='  override fun onDestroy() {'
assert anchor in s
if 'ambientNotification.close()' not in s:s=s.replace(anchor,anchor+'\n    ambientNotification.close()',1)
p.write_text(s,encoding='utf-8')
p=base/'MediaLibrarySessionCallback.kt';s=p.read_text(encoding='utf-8-sig')
if '    // The platform session (read by Android Auto)' in s:
 a=s.index('    // The platform session (read by Android Auto)')
 b=s.index('\n    return MediaSession.ConnectionResult.accept(',a)
 s=s[:a]+'''    // Android's media card needs the current item, timeline, metadata and transport commands.
    // Preserve the player's negotiated commands for the trusted notification controller.
    val availablePlayerCommands = connectionResult.availablePlayerCommands
'''+s[b:]
p.write_text(s,encoding='utf-8')
p=echo/'app/build.gradle.kts';s=p.read_text(encoding='utf-8-sig');s=re.sub(r'versionName = "[^"]+"','versionName = "0.1.0-preview.6"',s);s=re.sub(r'versionCode = \d+','versionCode = 177',s);p.write_text(s,encoding='utf-8')
print('Native MediaStyle notification publishing and full system transport commands applied.')
