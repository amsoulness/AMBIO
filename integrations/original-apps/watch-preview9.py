from pathlib import Path
root=Path(__file__).resolve().parents[2];watch=root/'.ambient-build/synkplay'
p=watch/'shared/src@nonWeb/app/player/kite/KiteImpl.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('kiteEngine.forcesComposeCanvas || composeRenderer || glassEnabled()', 'kiteEngine.forcesComposeCanvas || composeRenderer')
p.write_text(s,encoding='utf-8')
# Prefer an adaptive master over a single muxed stream. Keep real muxed alternatives for sites
# that expose no adaptive master; do not invent alternate encodings for local/Drive files.
p=watch/'shared/src/app/player/resolver/MediaResolver.kt';s=p.read_text(encoding='utf-8-sig')
if 'data class StreamQuality' not in s:
 s=s.replace('data class ResolvedMedia(', 'data class StreamQuality(val label: String, val url: String)\n\ndata class ResolvedMedia(')
 s=s.replace('    val durationSec: Double? = null,','    val durationSec: Double? = null,\n    val qualities: List<StreamQuality> = emptyList(),')
p.write_text(s,encoding='utf-8')
p=watch/'shared/src@jvmShared/app/player/resolver/NewPipeMediaResolver.kt';s=p.read_text(encoding='utf-8-sig')
if 'qualities = info.videoStreams' not in s and 'HlsPlaylistBridge.publish' not in s:s=s.replace('                durationSec = info.duration.takeIf { it > 0L }?.toDouble(),','''                durationSec = info.duration.takeIf { it > 0L }?.toDouble(),
                qualities = info.videoStreams.orEmpty().filter { it.heightPx() > 0 && !it.content.isNullOrBlank() }
                    .sortedBy { if(it.format?.suffix == "mp4") 0 else 1 }
                    .distinctBy { it.heightPx() }.sortedByDescending { it.heightPx() }
                    .map { StreamQuality("${it.heightPx()}p", it.content) },''')
if 'Keep all adaptive resolutions visible' not in s:s=s.replace('        // Combined audio and video streams,','''        // Keep all adaptive resolutions visible to each engine's track selector.
        info.hlsUrl?.takeIf { it.isNotBlank() }?.let { return it }
        info.dashMpdUrl?.takeIf { it.isNotBlank() }?.let { return it }
        // Combined audio and video streams,''')
p.write_text(s,encoding='utf-8')
p=watch/'shared/src/app/player/models/MediaFile.kt';s=p.read_text(encoding='utf-8-sig')
if 'val streamQualities:' not in s:s=s.replace('    val chapters: SnapshotStateList<Chapter> = mutableStateListOf(),','''    val chapters: SnapshotStateList<Chapter> = mutableStateListOf(),
    val streamQualities: List<app.player.resolver.StreamQuality> = emptyList(),''')
p.write_text(s,encoding='utf-8')
p=watch/'shared/src/app/player/PlayerImpl.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('finalUrl.mediaFromUrl(pageUrl = input.takeIf { resolved != null }).also { media ->','finalUrl.mediaFromUrl(pageUrl = input.takeIf { resolved != null }).copy(streamQualities = resolved?.qualities.orEmpty()).also { media ->')
anchor='    suspend fun injectVideoFile(file: PlatformFile'
if 'suspend fun selectStreamQuality(' not in s:
 pos=s.index(anchor)
 s=s[:pos]+'''    suspend fun selectStreamQuality(quality: app.player.resolver.StreamQuality) {
        val old = viewmodel.media ?: return
        if (quality !in old.streamQualities) return
        val prior = old.location as? MediaFileLocation.Remote ?: return
        val position = withContext(Dispatchers.Main) { currentPositionMs() }
        val playing = isPlaying()
        inject(quality.url, {}, { input ->
            old.copy(location = MediaFileLocation.Remote(input, prior.pageUrl), tracks = androidx.compose.runtime.mutableStateListOf())
        }) { injectVideoURLImpl(it.location as MediaFileLocation.Remote) }
        if (viewmodel.isSoloMode) withContext(Dispatchers.Main) {
            var waits = 0
            while(playerManager.timeFullMillis.value <= 0L && waits++ < 50) delay(100)
            seekTo(position)
            if(playing) play() else pause()
        }
    }

'''+s[pos:]
p.write_text(s,encoding='utf-8')
p=watch/'shared/src/app/room/ui/rightcards/CardTracks.kt';s=p.read_text(encoding='utf-8-sig')
if 'qualities = media?.streamQualities' not in s:s=s.replace('                onChoose = ::choose,','''                onChoose = ::choose,
                qualities = media?.streamQualities.orEmpty(),
                selectedQualityUrl = (media?.location as? app.player.models.MediaFileLocation.Remote)?.url,
                onQuality = { quality ->
                    if (!selecting) {
                        selecting = true
                        viewmodel.viewModelScope.launch {
                            try { viewmodel.player.selectStreamQuality(quality) }
                            finally { selecting = false }
                        }
                    }
                },''')
if 'qualities: List<app.player.resolver.StreamQuality>' not in s:s=s.replace('    onTypeChange: (TrackType) -> Unit = {},','''    onTypeChange: (TrackType) -> Unit = {},
    qualities: List<app.player.resolver.StreamQuality> = emptyList(),
    selectedQualityUrl: String? = null,
    onQuality: (app.player.resolver.StreamQuality) -> Unit = {},''')
s=s.replace('if (shown.size <= 1) "Original quality · This source has no alternate resolutions."','if (shown.size <= 1 && qualities.size <= 1) "Original quality · This source has no alternate resolutions."')
if 'itemsIndexed(qualities)' not in s:s=s.replace('            LazyColumn(Modifier.fillMaxSize(), state = listState) {','''            LazyColumn(Modifier.fillMaxSize(), state = listState) {
                if (selectedType == TrackType.VIDEO && qualities.size > 1) {
                    itemsIndexed(qualities) { _, quality ->
                        ListRow(onClick = { onQuality(quality) }, enabled = enabled,
                            selected = quality.url == selectedQualityUrl, minHeight = Space.row, horizontalPadding = Space.gap) {
                            Text(quality.label, style = Type.value, modifier = Modifier.weight(1f))
                            if (quality.url == selectedQualityUrl) Icon(CheckGlyph, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
''')
p.write_text(s,encoding='utf-8')
print('Kite glass no longer forces Compose video; adaptive manifests and real source-resolution alternatives retained.')
# The Watch wordmark is generated from module.yaml, not Android string resources.
p=watch/'shared/module.yaml';s=p.read_text(encoding='utf-8-sig').replace('appName: Ambient Noise','appName: AMBIO');p.write_text(s,encoding='utf-8')
p=watch/'shared/src/app/utils/CommonUtils.kt';s=p.read_text(encoding='utf-8-sig').replace('val appName: String = KiteBuildConfig.APP_NAME','val appName: String = "AMBIO"');p.write_text(s,encoding='utf-8')
for folder in (watch/'shared/src',watch/'shared/composeResources'):
 for p in folder.rglob('*'):
  if not p.is_file() or p.suffix not in ('.kt','.xml'):continue
  s=p.read_text(encoding='utf-8-sig')
  n=s.replace('by ASLNS','by Aslns').replace('github.com/amsoulness/Ambient-Noise','github.com/amsoulness/AMBIO').replace('0.1.0-preview.8','0.1.0-preview.9')
  if n!=s:p.write_text(n,encoding='utf-8')
p=watch/'shared/src@android/app/player/exo/ExoImpl.kt';s=p.read_text(encoding='utf-8-sig')
anchor='        exoplayer = ExoPlayer.Builder(context)'
if 'val ambientHttp' not in s:
 s=s.replace(anchor,'''        // Stable byte offsets and a longer timeout for redirected large cloud files.
        val ambientHttp = androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 AMBIO")
            .setConnectTimeoutMs(30_000).setReadTimeoutMs(30_000)
            .setDefaultRequestProperties(mapOf("Accept-Encoding" to "identity"))
        val ambientSources = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context)
            .setDataSourceFactory(androidx.media3.datasource.DefaultDataSource.Factory(context, ambientHttp))
'''+anchor+'\n            .setMediaSourceFactory(ambientSources)')
s=s.replace('''        super.seekTo(toPositionMs)
        exoplayer?.seekTo((toPositionMs))''','''        val target = exoplayer?.let { p -> knownDuration(p)?.let { toPositionMs.coerceIn(0L, (it - 1L).coerceAtLeast(0L)) } }
            ?: toPositionMs.coerceAtLeast(0L)
        super.seekTo(target)
        exoplayer?.seekTo(target)''')
s=s.replace('                val reason = error.errorCodeName','''                val reason = if (error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE)
                    "The source rejected a video byte range. Reload the file; if it persists, use another engine or download the file first."
                    else error.errorCodeName''')
p.write_text(s,encoding='utf-8')
