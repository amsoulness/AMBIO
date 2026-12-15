from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2];echo=root/'.ambient-build/echo';here=Path(__file__).parent
shutil.copyfile(here/'brand/AmbientPlaybackNotification.kt',echo/'app/src/main/kotlin/com/music/echo/playback/AmbientPlaybackNotification.kt')
p=echo/'app/src/main/kotlin/com/music/echo/playback/MusicService.kt';s=p.read_text(encoding='utf-8-sig')
if 'sessionBitmapLoader) { currentSong' not in s:
 s=s.replace('AmbientPlaybackNotification(this, NOTIFICATION_ID, sessionBitmapLoader)', 'AmbientPlaybackNotification(this, NOTIFICATION_ID, sessionBitmapLoader) { currentSong.value?.song?.liked == true }')
s=s.replace('Player.EVENT_TIMELINE_CHANGED, Player.EVENT_AVAILABLE_COMMANDS_CHANGED))', 'Player.EVENT_TIMELINE_CHANGED, Player.EVENT_AVAILABLE_COMMANDS_CHANGED, Player.EVENT_POSITION_DISCONTINUITY, Player.EVENT_PLAYBACK_PARAMETERS_CHANGED))')
a=s.index('  private fun updateNotification() {');b=s.index('\n  /**',a+10)
s=s[:a]+'''  private fun updateNotification() {
    val liked = currentSong.value?.song?.liked == true
    val buttons = listOf(
      CommandButton.Builder(if (liked) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED)
        .setDisplayName(if (liked) "Unlike" else "Like")
        .setIconResId(if (liked) R.drawable.ic_heart else R.drawable.ic_heart_outline)
        .setSessionCommand(CommandToggleLike)
        .setSlots(CommandButton.SLOT_BACK_SECONDARY)
        .setEnabled(currentSong.value != null).build(),
      CommandButton.Builder(when (player.repeatMode) {
        REPEAT_MODE_ONE -> CommandButton.ICON_REPEAT_ONE
        REPEAT_MODE_ALL -> CommandButton.ICON_REPEAT_ALL
        else -> CommandButton.ICON_REPEAT_OFF
      })
        .setDisplayName(when (player.repeatMode) { REPEAT_MODE_ONE -> "Repeat one"; REPEAT_MODE_ALL -> "Repeat all"; else -> "Repeat off" })
        .setIconResId(when (player.repeatMode) { REPEAT_MODE_ONE -> R.drawable.repeat_one_on; REPEAT_MODE_ALL -> R.drawable.repeat_on; else -> R.drawable.repeat })
        .setSessionCommand(CommandToggleRepeatMode)
        .setSlots(CommandButton.SLOT_FORWARD_SECONDARY)
        .build(),
    )
    mediaSession.setCustomLayout(buttons)
    mediaSession.setMediaButtonPreferences(buttons)
    if (!isSessionReleased) ambientNotification.update(mediaSession, player)
  }
'''+s[b:]
p.write_text(s,encoding='utf-8')
print('System notification uses Like / Previous / Play-Pause / Next / Repeat, with stateful heart/repeat icons.')
