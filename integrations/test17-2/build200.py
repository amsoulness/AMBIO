from pathlib import Path
import re
root=Path(__file__).resolve().parents[2]
build=root/'.ambient-build/echo'
app=build/'app/src/main'
# Install the platform permission/type required for consented playback capture.
manifest=app/'AndroidManifest.xml'; s=manifest.read_text(encoding='utf-8')
if 'android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION' not in s:
    s=s.replace('<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MICROPHONE" />','<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MICROPHONE" />\n  <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION" />')
s=s.replace('android:name=".recognition.RecognitionForegroundService" android:exported="false" android:foregroundServiceType="microphone"','android:name=".recognition.RecognitionForegroundService" android:exported="false" android:foregroundServiceType="microphone|mediaProjection"')
manifest.write_text(s,encoding='utf-8')
# Recognition capture uses Android's user-consented playback-capture API and falls back to the
# existing microphone path if the source app disallows capture or the platform is too old.
p=app/'kotlin/com/music/echo/recognition/MusicRecognitionService.kt'; s=p.read_text(encoding='utf-8')
if 'AudioPlaybackCaptureConfiguration' not in s:
    s=s.replace('import android.media.MediaRecorder','import android.media.MediaRecorder\nimport android.media.AudioPlaybackCaptureConfiguration\nimport android.media.AudioAttributes\nimport android.media.projection.MediaProjection\nimport android.os.Build')
    s=s.replace('  private val _recognitionStatus =', '  @Volatile private var playbackProjection: MediaProjection? = null\n  fun setPlaybackProjection(projection: MediaProjection?) { playbackProjection = projection }\n\n  private val _recognitionStatus =',1)
    start=s.index('  @SuppressLint("MissingPermission")\n  private suspend fun recordAudio(): ByteArray =')
    end=s.index('\n  fun reset() {',start)
    new='''  @SuppressLint("MissingPermission")
  private suspend fun recordAudio(): ByteArray =
    withContext(Dispatchers.IO) {
      val bufferSize = maxOf(4096, AudioRecord.getMinBufferSize(RECORDING_SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT))
      val projection = playbackProjection
      val playbackRecord = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && projection != null) {
        runCatching {
          val config = AudioPlaybackCaptureConfiguration.Builder(projection)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
            .addMatchingUsage(AudioAttributes.USAGE_GAME)
            .build()
          AudioRecord.Builder().setAudioPlaybackCaptureConfig(config)
            .setAudioFormat(AudioFormat.Builder().setEncoding(AUDIO_FORMAT).setSampleRate(RECORDING_SAMPLE_RATE).setChannelMask(CHANNEL_CONFIG).build())
            .setBufferSizeInBytes(bufferSize).build().takeIf { it.state == AudioRecord.STATE_INITIALIZED }
        }.getOrNull()
      } else null
      val audioRecord = playbackRecord ?: AudioRecord(MediaRecorder.AudioSource.MIC, RECORDING_SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT, bufferSize)
      val outputStream = ByteArrayOutputStream()
      val buffer = ByteArray(bufferSize)
      val startTime = System.currentTimeMillis()
      try {
        audioRecord.startRecording()
        while (System.currentTimeMillis() - startTime < RECORDING_DURATION_MS && isActive) {
          val bytesRead = audioRecord.read(buffer, 0, buffer.size)
          if (bytesRead > 0) outputStream.write(buffer, 0, bytesRead)
        }
      } finally {
        runCatching { audioRecord.stop() }
        audioRecord.release()
      }
      // A capture-denied app may produce no samples; the caller can run the existing mic flow next time.
      outputStream.toByteArray()
    }
'''
    s=s[:start]+new+s[end:]
    p.write_text(s,encoding='utf-8')
# Launch consent and pass the one-use result token to the foreground service.
p=app/'kotlin/com/music/echo/ui/screens/recognition/RecognitionScreen.kt'; s=p.read_text(encoding='utf-8')
if 'playbackCaptureLauncher' not in s:
    s=s.replace('import android.Manifest','import android.Manifest\nimport android.app.Activity\nimport android.content.Intent\nimport android.media.projection.MediaProjectionManager\nimport android.os.Build')
    anchor='  val permissionLauncher =\n'
    insertion='''  val playbackCaptureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
    if (result.resultCode == Activity.RESULT_OK && result.data != null) {
      val service = Intent(context, echo.music.iad1tya.recognition.RecognitionForegroundService::class.java)
        .putExtra(echo.music.iad1tya.recognition.RecognitionForegroundService.EXTRA_CAPTURE_RESULT, result.resultCode)
        .putExtra(echo.music.iad1tya.recognition.RecognitionForegroundService.EXTRA_CAPTURE_DATA, result.data)
      ContextCompat.startForegroundService(context, service)
    } else if (result.resultCode == Activity.RESULT_CANCELED) {
      coroutineScope.launch { echo.music.iad1tya.recognition.MusicRecognitionService.recognize(context) }
    }
  }

'''
    s=s.replace(anchor,insertion+anchor,1)
    s=s.replace('ReadyState(onStartRecognition = ::startRecognition)','ReadyState(onStartRecognition = ::startRecognition, onStartPlaybackRecognition = {\n                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {\n                      val manager = context.getSystemService(MediaProjectionManager::class.java)\n                      playbackCaptureLauncher.launch(manager.createScreenCaptureIntent())\n                    } else startRecognition()\n                  })',1)
    s=s.replace('private fun ReadyState(onStartRecognition: () -> Unit) {','private fun ReadyState(onStartRecognition: () -> Unit, onStartPlaybackRecognition: () -> Unit) {',1)
    marker='''    Text(
      text = stringResource(R.string.tap_to_recognize),'''
    # Place the external-app option and fallback explanation beneath the existing mic CTA.
    # The first matching text belongs to ReadyState.
    idx=s.index(marker,s.index('private fun ReadyState'))
    close=s.index('\n  }\n}',idx)
    s=s[:close]+'''\n    OutlinedButton(onClick = onStartPlaybackRecognition) { Text("Recognize audio from other apps") }
    Text("Android 10+ asks for one-time screen-audio permission. If an app blocks capture, use microphone recognition instead.", color=MaterialTheme.colorScheme.onSurfaceVariant, textAlign=TextAlign.Center, modifier=Modifier.padding(horizontal=24.dp))'''+s[close:]
    p.write_text(s,encoding='utf-8')
# Configure the service as a MediaProjection foreground service when consent was granted and
# expose a persistent Stop notification action.
p=app/'kotlin/com/music/echo/recognition/RecognitionForegroundService.kt'; s=p.read_text(encoding='utf-8')
if 'EXTRA_CAPTURE_RESULT' not in s:
    s=s.replace('import android.os.IBinder','import android.os.IBinder\nimport android.media.projection.MediaProjectionManager')
    s=s.replace('  private var terminalStateHandled = false','  private var terminalStateHandled = false\n  private var playbackCaptureRequested = false',1)
    s=s.replace('''  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    Timber.tag(TAG).d("onStartCommand: flags=%d, startId=%d", flags, startId)
    if (!startInForeground()) return START_NOT_STICKY''','''  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    Timber.tag(TAG).d("onStartCommand: flags=%d, startId=%d", flags, startId)
    if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
    val resultCode = intent?.getIntExtra(EXTRA_CAPTURE_RESULT, Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
    val captureData = if (Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra(EXTRA_CAPTURE_DATA, Intent::class.java) else @Suppress("DEPRECATION") intent?.getParcelableExtra(EXTRA_CAPTURE_DATA)
    if (resultCode == Activity.RESULT_OK && captureData != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      playbackCaptureRequested = runCatching { MusicRecognitionService.setPlaybackProjection(getSystemService(MediaProjectionManager::class.java).getMediaProjection(resultCode, captureData)); true }.getOrDefault(false)
    }
    if (!startInForeground()) return START_NOT_STICKY''',1)
    s=s.replace('''          getString(R.string.recognition_notification_listening),''','''          if (playbackCaptureRequested) "Listening to device audio…" else getString(R.string.recognition_notification_listening),''',1)
    s=s.replace('''          actionIntent = null,
        )''','''          actionIntent = stopPendingIntent(),
          actionTitle = "Stop",
        )''',1)
    s=s.replace('''          ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,''','''          ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or if (playbackCaptureRequested) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION else 0,''',1)
    s=s.replace('''    serviceScope.cancel()
    if (!keepNotificationOnStop)''','''    serviceScope.cancel()
    MusicRecognitionService.setPlaybackProjection(null)
    if (!keepNotificationOnStop)''',1)
    s=s.replace('''  companion object {
    const val EXTRA_RECOGNITION_TRACK_ID''','''  private fun stopPendingIntent(): PendingIntent = PendingIntent.getService(this, 9102, Intent(this, RecognitionForegroundService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

  companion object {
    const val EXTRA_CAPTURE_RESULT = "capture_result"
    const val EXTRA_CAPTURE_DATA = "capture_data"
    const val ACTION_STOP = "com.music.echo.recognition.STOP_CAPTURE"
    const val EXTRA_RECOGNITION_TRACK_ID''',1)
    s=s.replace('import android.app.NotificationChannel','import android.app.Activity\nimport android.app.NotificationChannel',1)
    p.write_text(s,encoding='utf-8')
# Keep a visible Stop control and correct device-audio status on the ongoing capture notification.
p=app/'kotlin/com/music/echo/recognition/RecognitionForegroundService.kt'; s=p.read_text(encoding='utf-8')
s=s.replace('contentText = getString(R.string.recognition_notification_listening),\n        isTerminal = false,\n        contentIntent = null,\n        largeIcon = null,\n        actionIntent = null,\n        actionTitle = null,', 'contentText = if (playbackCaptureRequested) "Listening to device audio…" else getString(R.string.recognition_notification_listening),\n        isTerminal = false,\n        contentIntent = null,\n        largeIcon = null,\n        actionIntent = stopPendingIntent(),\n        actionTitle = "Stop",',1)
p.write_text(s,encoding='utf-8')
# A source app may create a capture stream but return only silence because it disallows capture;
# switch to the existing microphone recognizer in that case.
p=app/'kotlin/com/music/echo/recognition/MusicRecognitionService.kt'; s=p.read_text(encoding='utf-8')
s=s.replace('      outputStream.toByteArray()\n    }\n', '      val captured = outputStream.toByteArray()\n      if (playbackRecord != null && captured.isNotEmpty() && captured.all { it == 0.toByte() }) {\n        playbackProjection?.stop()\n        playbackProjection = null\n        return@withContext recordAudio()\n      }\n      captured\n    }\n', 1)
p.write_text(s,encoding='utf-8')
print('Build 200 source integrations applied')
