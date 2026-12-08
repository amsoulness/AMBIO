"""Register the Music session directly and refresh its Android media notification."""
from pathlib import Path
import re
root=Path(__file__).resolve().parents[2]
echo=root/'.ambient-build/echo'
service=echo/'app/src/main/kotlin/com/music/echo/playback/MusicService.kt'
s=service.read_text(encoding='utf-8-sig')
if '.setId("ambient.music")' not in s:
    s=s.replace('        .setSessionActivity(', '        .setId("ambient.music")\n        .setSessionActivity(', 1)
anchor='        .setCommandButtonsForMediaItems(automotiveItemActions())\n        .build()'
if 'addSession(mediaSession) // Ambient' not in s:
    if anchor not in s:raise SystemExit('Session registration patch no longer matches source')
    s=s.replace(anchor,anchor+'\n    addSession(mediaSession) // Ambient: register even before a controller binds.')
anchor='  override fun onEvents(\n    player: Player,\n    events: Player.Events,\n  ) {'
if 'Ambient: keep system playback controls' not in s:
    if anchor not in s:raise SystemExit('Playback event patch no longer matches source')
    s=s.replace(anchor,anchor+'''
    // Ambient: keep system playback controls in step with the actual music player.
    if (::mediaSession.isInitialized && !isSessionReleased && events.containsAny(
        Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_PLAY_WHEN_READY_CHANGED,
        Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_MEDIA_METADATA_CHANGED,
        Player.EVENT_TIMELINE_CHANGED, Player.EVENT_AVAILABLE_COMMANDS_CHANGED)) {
      triggerNotificationUpdate()
    }
''')
service.write_text(s,encoding='utf-8')
watch=root/'.ambient-build/synkplay/shared/src@android/app/AndroidPlatformCallback.kt'
s=watch.read_text(encoding='utf-8-sig')
s=s.replace('MediaSession.Builder(appContext, player).setSessionActivity(openRoom)',
    'MediaSession.Builder(appContext, player).setId("ambient.watch").setSessionActivity(openRoom)')
watch.write_text(s,encoding='utf-8')
assert 'setId("ambient.music")' in service.read_text(encoding='utf-8')
assert 'setId("ambient.watch")' in watch.read_text(encoding='utf-8')
build=echo/'app/build.gradle.kts'
s=build.read_text(encoding='utf-8-sig')
s=re.sub(r'versionName = "[^"]+"','versionName = "0.1.0-preview.4"',s)
s=re.sub(r'versionCode = \d+','versionCode = 175',s)
build.write_text(s,encoding='utf-8')
print('Registered Music media session directly and added playback notification refreshes.')
