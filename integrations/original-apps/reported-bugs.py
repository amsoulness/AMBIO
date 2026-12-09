from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2];echo=root/'.ambient-build/echo';watch=root/'.ambient-build/synkplay'
p=echo/'app/src/main/kotlin/com/music/echo/ui/component/RingtoneTrimmerDialog.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('max(1f, duration.toFloat())','max(1f, duration.toFloat() / 1000f)')
s=s.replace('    val totalDurationSec = remember(duration) {\n        max(1f, duration.toFloat() / 1000f)\n    }', '    var totalDurationSec by remember(songId) {\n        mutableFloatStateOf(max(1f, duration.toFloat() / 1000f))\n    }')
if 'fun readLoadedDuration()' not in s:
 s=s.replace('        val listener = object : Player.Listener {', '        fun readLoadedDuration() {\n            val actual = exoPlayer.duration\n            if (actual > 1000 && actual != androidx.media3.common.C.TIME_UNSET) {\n                val seconds = actual / 1000f\n                if (kotlin.math.abs(totalDurationSec - seconds) > 0.5f) {\n                    totalDurationSec = seconds\n                    rangeSec = 0f..min(30f, seconds)\n                }\n            }\n        }\n        val listener = object : Player.Listener {\n            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {\n                readLoadedDuration()\n            }\n',1)
 s=s.replace('                if (playbackState == Player.STATE_ENDED) {', '                if (playbackState == Player.STATE_READY) {\n                    readLoadedDuration()\n                    isLoading = false\n                    if (totalDurationSec <= 1f) loadError = "Audio duration is unavailable. Try loading the song again."\n                }\n                if (playbackState == Player.STATE_ENDED) {',1)
 s=s.replace('            exoPlayer.prepare()\n            isLoading = false', '            exoPlayer.prepare()')
s=s.replace('enabled = !isLoading,','enabled = !isLoading && loadError == null && streamUrl != null && endMs > startMs,')
anchor='            override fun onPlaybackStateChanged(playbackState: Int) {'
if 'override fun onPlayerError' not in s:s=s.replace(anchor,'''            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                isPlaying = false
                isLoading = false
                loadError = "Unable to play this audio. Close and try again."
            }

'''+anchor,1)
p.write_text(s,encoding='utf-8')
# Picture-in-Picture controls use these resource names at runtime.
for name in ('ic_play.xml','ic_pause.xml'):
 shutil.copyfile(watch/'androidApp/res/drawable'/name,echo/'app/src/main/res/drawable'/name)
(echo/'app/src/main/res/drawable/ic_launcher_foreground.png').unlink(missing_ok=True)
shutil.copyfile(echo/'app/src/main/res/drawable/ambient_monochrome.xml',echo/'app/src/main/res/drawable/ic_launcher_foreground.xml')
cert=next(watch.rglob('cacert.pem'))
assets=echo/'app/src/main/assets';assets.mkdir(parents=True,exist_ok=True);shutil.copyfile(cert,assets/'cacert.pem')
# Keep the room setting's false value when protobuf uses its zero-byte default message.
p=echo/'app/src/main/kotlin/com/music/echo/listentogether/MessageCodec.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('    if (payloadBytes.isEmpty()) return null','''    if (payloadBytes.isEmpty()) {
      return if (format == MessageFormat.PROTOBUF && msgType == MessageTypes.ROOM_SETTINGS_CHANGED)
        UpdateRoomSettingsPayload(false) else null
    }''')
p.write_text(s,encoding='utf-8')
p=echo/'app/src/main/kotlin/com/music/echo/listentogether/ListenTogetherManager.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('          connection.player.addListener(playerListener)','          lastSyncedIsPlaying = connection.player.playWhenReady\n          connection.player.addListener(playerListener)',1)
s=s.replace('          } else if (!playWhenReady && (lastSyncedIsPlaying == true)) {','          } else if (!playWhenReady) {',1)
s=s.replace('''    isSyncing = true

    try {
      when (action.action) {''','''    isSyncing = true
    val previousInternalSync = connection.allowInternalSync
    connection.allowInternalSync = true
    if (action.action == PlaybackActions.PLAY) lastSyncedIsPlaying = true
    if (action.action == PlaybackActions.PAUSE) lastSyncedIsPlaying = false

    try {
      when (action.action) {''',1)
a=s.index('  private fun handlePlaybackSync(');b=s.index('    } finally {',a)
if 'connection.allowInternalSync = previousInternalSync' not in s[a:]:
 s=s[:b]+s[b:].replace('    } finally {','    } finally {\n      connection.allowInternalSync = previousInternalSync',1)
p.write_text(s,encoding='utf-8')
print('Fixed millisecond trim timeline, preview error handling, PiP icons and participant pause/state decoding.')
