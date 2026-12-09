from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2];echo=root/'.ambient-build/echo';base=echo/'app/src/main/kotlin/com/music/echo'
p=base/'ui/player/Player.kt';s=p.read_text(encoding='utf-8')
s=s.replace('        delay(200)\n        if (sliderPosition == null) {','        delay(if (state.isExpanded) 200 else 1000)\n        if (sliderPosition == null) {');p.write_text(s,encoding='utf-8')
p=base/'ui/player/MiniPlayer.kt';s=p.read_text(encoding='utf-8')
s=s.replace('val isBluetoothConnected = isBluetoothHeadphoneConnected(context)', 'val isBluetoothConnected = rememberAmbientBluetoothConnected(context)')
if 'private fun rememberAmbientBluetoothConnected' not in s:s += '''
@Composable
private fun rememberAmbientBluetoothConnected(context: android.content.Context): Boolean {
  var connected by remember { mutableStateOf(false) }
  androidx.compose.runtime.DisposableEffect(context) {
    val manager=context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
    fun update(){ connected=isBluetoothHeadphoneConnected(context) }
    val callback=object:android.media.AudioDeviceCallback(){
      override fun onAudioDevicesAdded(devices:Array<out android.media.AudioDeviceInfo>){update()}
      override fun onAudioDevicesRemoved(devices:Array<out android.media.AudioDeviceInfo>){update()}
    }
    manager.registerAudioDeviceCallback(callback,android.os.Handler(android.os.Looper.getMainLooper()));update()
    onDispose { manager.unregisterAudioDeviceCallback(callback) }
  }
  return connected
}
'''
if '    PlayerBackgroundStyle.GLOW_ANIMATED -> {' in s:
 a=s.index('    PlayerBackgroundStyle.GLOW_ANIMATED -> {');b=s.index('    PlayerBackgroundStyle.LIVE_MESH -> {',a)
 s=s[:a]+s[b:]
s=s.replace('    PlayerBackgroundStyle.GRADIENT -> {','    PlayerBackgroundStyle.GRADIENT, PlayerBackgroundStyle.GLOW_ANIMATED -> {')
p.write_text(s,encoding='utf-8')
p=base/'ui/component/MetroLyrics.kt';s=p.read_text(encoding='utf-8')
s=s.replace('LaunchedEffect(isActiveLine) {','LaunchedEffect(isActiveLine, entry.time, lyricsOffset) {')
s=s.replace('System.currentTimeMillis()', 'android.os.SystemClock.elapsedRealtime()')
s=s.replace('(if (currentlyPlaying) elapsed else 0L)', '(if (currentlyPlaying) elapsed.coerceIn(0L, 250L) else 0L)')
p.write_text(s,encoding='utf-8')
print('Test 14 Music rendering and lyric clock fixes installed.')

p=base/'ui/component/Lyrics.kt';s=p.read_text(encoding='utf-8')
if 'lyricRecoveryAttempted' not in s:
 anchor='  val isSynced = remember(parsedLines) { parsedLines.any { it.time > 0L } }'
 addition='''
  val recoveryCurrentLyrics by rememberUpdatedState(lyrics)
  var lyricRecoveryAttempted by remember(mediaMetadata?.id) { mutableStateOf(false) }
  LaunchedEffect(lyrics, mediaMetadata?.id) {
    val track = mediaMetadata ?: return@LaunchedEffect
    val durationMs = track.duration.toLong() * 1000
    val last = parsedLines.maxOfOrNull { it.time } ?: 0L
    val source = lyricsEntity?.provider
    if (lyricRecoveryAttempted || durationMs<=0 || last<=0 || last>=durationMs*65/100 ||
        source !in echo.music.iad1tya.lyrics.LyricsProviderRegistry.providerNames) return@LaunchedEffect
    lyricRecoveryAttempted=true
    withContext(Dispatchers.IO) {
      runCatching {
        val helper=dagger.hilt.android.EntryPointAccessors.fromApplication(context.applicationContext,
          echo.music.iad1tya.di.LyricsHelperEntryPoint::class.java).lyricsHelper()
        val candidates=java.util.concurrent.CopyOnWriteArrayList<echo.music.iad1tya.lyrics.LyricsResult>()
        helper.getAllLyrics(track.id,track.title,track.artists.joinToString { it.name },track.duration,track.album?.title) { candidates.add(it) }
        val replacement=candidates.filter { result ->
          val end=parseLyrics(result.lyrics).maxOfOrNull { it.time } ?: 0L
          end>last+30000 && end>=durationMs*65/100 && end<=durationMs+10000
        }.minByOrNull { result -> kotlin.math.abs(durationMs-(parseLyrics(result.lyrics).maxOfOrNull { it.time } ?: 0L)) }
        if(replacement!=null) database.query {
          // Preserve an intervening user edit/provider selection.
          val current=database.lyrics(track.id).first()
          if(current?.lyrics?.trim()==lyrics) upsert(echo.music.iad1tya.db.entities.LyricsEntity(track.id,replacement.lyrics,replacement.providerName))
        }
      }
    }
  }
'''
 # Candidate recovery should not nest a blocking database Flow collection in a transaction.
 addition=addition.replace('          val current=database.lyrics(track.id).first()\n          if(current?.lyrics?.trim()==lyrics) upsert(', '          if(recoveryCurrentLyrics==lyrics) upsert(')
 s=s.replace(anchor,anchor+addition)
 p.write_text(s,encoding='utf-8')

p=base/'ui/player/Player.kt';s=p.read_text(encoding='utf-8').replace('      Box(modifier = Modifier.fillMaxSize().background(bottomSheetBackgroundColor)) {\n        when (playerBackground) {','      Box(modifier = Modifier.fillMaxSize().background(bottomSheetBackgroundColor)) {\n        when (if (showCanvas) playerBackground else PlayerBackgroundStyle.DEFAULT) {');p.write_text(s,encoding='utf-8')
