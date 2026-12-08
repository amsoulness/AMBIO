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
import shutil
shape_file=echo/'app/src/main/kotlin/com/music/echo/ui/component/AmbientPlayShape.kt'
shutil.copyfile(Path(__file__).with_name('brand')/'AmbientPlayShape.kt',shape_file)
player_file=echo/'app/src/main/kotlin/com/music/echo/ui/player/Player.kt'
s=player_file.read_text(encoding='utf-8-sig')
s=s.replace('if (wavyPlayPause && cookieIndent > 0f) WavyShape(9, cookieIndent, rotation)\n                  else mainButtonSquircle',
    'echo.music.iad1tya.ui.component.AmbientPlayShape(if (effectiveIsPlaying) rotation else 0f)')
if 'import androidx.compose.ui.draw.drawBehind' not in s:
    s=s.replace('\nimport ', '\nimport androidx.compose.ui.draw.drawBehind\nimport ', 1)
glow='''Modifier.size(mainButtonSize).drawBehind {
                    val glowRadius = size.minDimension * 0.75f
                    drawCircle(
                      brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(androidx.compose.ui.graphics.Color(0xFFF2C94C).copy(alpha = 0.28f),
                          androidx.compose.ui.graphics.Color(0xFFE36060).copy(alpha = 0.10f),
                          androidx.compose.ui.graphics.Color.Transparent),
                        center = center, radius = glowRadius),
                      radius = glowRadius, center = center)
                  }.graphicsLayer {'''
if 'val glowRadius =' not in s:
    s=s.replace('Modifier.size(mainButtonSize).graphicsLayer {',glow,1)
player_file.write_text(s,encoding='utf-8')
preview=echo/'app/src/main/kotlin/com/music/echo/ui/component/AppearancePreviewCard.kt'
s=preview.read_text(encoding='utf-8-sig')
s=re.sub(r'  val playPauseShape =\n    if \(wavyPlayPause\) \{.*?\n    \} else \{.*?\n    \}',
    '  val playPauseShape = AmbientPlayShape(0f)',s,flags=re.S)
s=s.replace('AmbientPlayShape(0f) else {\n      CircleShape\n    }','AmbientPlayShape(0f)')
preview.write_text(s,encoding='utf-8')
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
