from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2];echo=root/'.ambient-build/echo';here=Path(__file__).parent
base=echo/'app/src/main/kotlin/com/music/echo'
shutil.copyfile(here/'brand/AmbientHeadsetPolicy.kt',base/'playback/AmbientHeadsetPolicy.kt')
p=base/'playback/AmbientPlaybackNotification.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('override fun onPause() { currentPlayer?.pause() }','override fun onPause() { if (!AmbientHeadsetPolicy.shouldIgnorePause(service, if (android.os.Build.VERSION.SDK_INT >= 28) controls.currentControllerInfo?.packageName else null)) currentPlayer?.pause() }')
s=s.replace('private val controls = android.media.session.MediaSession', 'private val controls: android.media.session.MediaSession = android.media.session.MediaSession')
p.write_text(s,encoding='utf-8')
p=base/'playback/MediaLibrarySessionCallback.kt';s=p.read_text(encoding='utf-8-sig')
if 'AmbientHeadsetPolicy.shouldIgnorePause' not in s:
 anchor='  private val scope = CoroutineScope(Dispatchers.Main) + Job()'
 s=s.replace(anchor,'''  override fun onPlayerCommandRequest(session: MediaSession, controller: MediaSession.ControllerInfo, playerCommand: Int): Int {
    if (playerCommand == androidx.media3.common.Player.COMMAND_PLAY_PAUSE && session.player.playWhenReady &&
        AmbientHeadsetPolicy.shouldIgnorePause(context, controller.packageName)) return SessionError.ERROR_NOT_SUPPORTED
    return SessionResult.RESULT_SUCCESS
  }

'''+anchor)
p.write_text(s,encoding='utf-8')
p=base/'playback/MusicService.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('.setHandleAudioBecomingNoisy(true)', '.setHandleAudioBecomingNoisy(AmbientHeadsetPolicy.allowed(this))')
if 'private var ambientHeadsetListener' not in s:
 s=s.replace('  private val audioDeviceCallback =','  private var ambientHeadsetListener: android.content.SharedPreferences.OnSharedPreferenceChangeListener? = null\n\n  private val audioDeviceCallback =')
 s=s.replace('    audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)','''    audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)
    ambientHeadsetListener = AmbientHeadsetPolicy.observe(this) { allowed ->
      if (::player.isInitialized) player.setHandleAudioBecomingNoisy(allowed)
    }''')
 s=s.replace('    audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)','    AmbientHeadsetPolicy.unobserve(this, ambientHeadsetListener)\n    audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)')
p.write_text(s,encoding='utf-8')
p=base/'ui/screens/settings/PlayerSettings.kt';s=p.read_text(encoding='utf-8-sig')
if 'ambientAllowHeadsetPause' not in s:
 anchor='  val (pauseOnMute, onPauseOnMuteChange) = rememberPreference(PauseOnMute, defaultValue = false)'
 s=s.replace(anchor,anchor+'''
  val ambientHeadsetContext = androidx.compose.ui.platform.LocalContext.current
  var ambientAllowHeadsetPause by remember { mutableStateOf(echo.music.iad1tya.playback.AmbientHeadsetPolicy.allowed(ambientHeadsetContext)) }
  fun setAmbientHeadsetPause(value: Boolean) {
    ambientAllowHeadsetPause = value
    echo.music.iad1tya.playback.AmbientHeadsetPolicy.setAllowed(ambientHeadsetContext, value)
  }
''')
 pos=s.rfind('          Material3SettingsItem(',0,s.index('title = { Text(stringResource(R.string.pause_music_when_media_is_muted))'))
 s=s[:pos]+'''          Material3SettingsItem(
            icon = painterResource(R.drawable.volume_off_pause),
            title = { Text("Headset auto-pause") },
            description = { Text("Pause on headphone disconnect or recognized Bluetooth pause commands. Off also ignores headset pause buttons; music may continue on the speaker. Ear-detection support varies by earbuds.") },
            trailingContent = { Switch(checked = ambientAllowHeadsetPause, onCheckedChange = ::setAmbientHeadsetPause) },
            onClick = { setAmbientHeadsetPause(!ambientAllowHeadsetPause) },
          ),
'''+s[pos:]
p.write_text(s,encoding='utf-8')
