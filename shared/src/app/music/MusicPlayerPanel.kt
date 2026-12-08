package app.music

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.i18n.strings
import app.player.Playback
import app.room.LocalRoomInitialFocus
import app.room.RoomViewmodel
import app.theme.AmbientType
import app.theme.Space
import app.theme.palette
import app.uicomponents.DroppedMedia
import app.uicomponents.controls.GlyphButton
import app.uicomponents.controls.ScrubTrack
import app.uicomponents.controls.Text
import app.utils.timestampFromMillis
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun MusicPlayerPanel(room: RoomViewmodel, initial: MusicTrack, queue: List<MusicTrack>) {
    val tracks = remember(initial, queue) { queue.ifEmpty { listOf(initial) } }
    var current by remember(initial) { mutableStateOf(initial) }
    var resolving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var lyricsVisible by remember { mutableStateOf(false) }
    var queueVisible by remember { mutableStateOf(false) }
    var lyrics by remember(current) { mutableStateOf<TrackLyrics?>(null) }
    val position by room.playerManager.timeCurrentMillis.collectAsState()
    val duration by room.playerManager.timeFullMillis.collectAsState()
    val playing by room.playerManager.isNowPlaying.collectAsState()
    val ready by room.playerManager.isPlayerReady.collectAsState()
    val scope = rememberCoroutineScope()
    val index = tracks.indexOfFirst { sameTrack(it, current) }.coerceAtLeast(0)

    fun select(track: MusicTrack) {
        if (resolving || sameTrack(current, track)) return
        resolving = true
        scope.launch {
            try {
                val catalog = if (track.sourceUrl.isBlank()) platformMusicCatalog
                    else ExtensionCatalog(MusicSource("Source", track.sourceUrl, track.sourceQuality))
                val url = checkNotNull(catalog).audioUrl(track)
                current = track
                room.openDropped(DroppedMedia.Link(url))
                message = ""
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { message = failure.message ?: "Track unavailable." }
            finally { resolving = false }
        }
    }

    LaunchedEffect(current, lyricsVisible) {
        if (!lyricsVisible || lyrics != null) return@LaunchedEffect
        try { lyrics = LyricsRepository.load(current); message = "" }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { lyrics = TrackLyrics(emptyList(), "") }
    }

    Box(Modifier.fillMaxSize().background(palette.ground)) {
        if (current.artworkURL.isNotBlank()) {
            AsyncImage(current.artworkURL, null, Modifier.fillMaxSize().blur(60.dp), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)))
        }
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 16.dp, vertical = Space.gap), verticalArrangement = Arrangement.spacedBy(Space.gap)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(strings.ambientTitle, Modifier.weight(1f), style = AmbientType.footnote)
                GlyphButton(Icons.Filled.Close, strings.ambientClosePlayer) { room.goHome() }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    lyricsVisible -> MusicLyrics(lyrics, position) { room.dispatcher.seek(it) }
                    queueVisible -> LazyColumn(Modifier.fillMaxSize()) {
                        itemsIndexed(tracks) { _, track ->
                            AmbientTrackRow(track, sameTrack(current, track), { select(track) }, { select(track) })
                        }
                    }
                    else -> BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        TrackArtwork(current, Modifier.size(minOf(maxWidth, maxHeight)))
                    }
                }
            }
            Column(Modifier.fillMaxWidth()) {
                Text(current.title, style = AmbientType.track, maxLines = 2)
                Text(current.artist, style = AmbientType.body, color = palette.inkDim, maxLines = 1)
            }
            MusicSeek(room, current, position, duration)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                GlyphButton(Icons.Filled.SkipPrevious, strings.ambientPrevious, target = 64.dp, size = 36.dp,
                    enabled = !resolving && index > 0) { select(tracks[index - 1]) }
                GlyphButton(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    if (playing) strings.roomPause else strings.play, target = 72.dp, size = 48.dp,
                    enabled = ready && !resolving, focusRequester = LocalRoomInitialFocus.current) {
                    room.dispatcher.controlPlayback(if (playing) Playback.PAUSE else Playback.PLAY, false)
                }
                GlyphButton(Icons.Filled.SkipNext, strings.ambientNext, target = 64.dp, size = 36.dp,
                    enabled = !resolving && index < tracks.lastIndex) { select(tracks[index + 1]) }
            }
            MusicVolume(room, ready)
            if (message.isNotBlank()) Text(message, style = AmbientType.footnote)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                GlyphButton(Icons.Filled.Lyrics, strings.ambientLyrics, tint = if (lyricsVisible) palette.accent else palette.ink) {
                    lyricsVisible = !lyricsVisible; queueVisible = false
                }
                GlyphButton(Icons.Filled.QueueMusic, strings.ambientQueue, tint = if (queueVisible) palette.accent else palette.ink) {
                    queueVisible = !queueVisible; lyricsVisible = false
                }
            }
        }
    }
}

@Composable
private fun MusicSeek(room: RoomViewmodel, track: MusicTrack, position: Long, duration: Long) {
    val media by room.playerManager.media.collectAsState()
    var preview by remember(track, media) { mutableStateOf<Float?>(null) }
    var dragMedia by remember(track) { mutableStateOf(media) }
    DisposableEffect(track) { onDispose { room.uiState.scrubbing.value = false } }
    val fraction = preview ?: if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    Column {
        ScrubTrack(fraction, {
            if (preview == null) dragMedia = media
            preview = it
            room.uiState.scrubbing.value = true
        }, onValueChangeFinished = {
            if (media === dragMedia) preview?.let { room.dispatcher.seek((it * duration).toLong()) }
            preview = null
            room.uiState.scrubbing.value = false
        }, enabled = duration > 0, name = strings.roomSeekbarName, hitHeight = 32.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(timestampFromMillis((fraction * duration).toLong()), style = AmbientType.footnote, color = palette.inkDim)
            Text(timestampFromMillis(duration), style = AmbientType.footnote, color = palette.inkDim)
        }
    }
}

@Composable
private fun MusicVolume(room: RoomViewmodel, ready: Boolean) {
    var volume by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(ready) { if (ready) volume = room.player.volume.current().coerceIn(0, 100) / 100f }
    ScrubTrack(volume, { volume = it; if (ready) room.player.volume.set((it * 100).toInt()) },
        enabled = ready, name = strings.ambientVolume, hitHeight = 32.dp)
}

@Composable
private fun MusicLyrics(lyrics: TrackLyrics?, position: Long, seek: (Long) -> Unit) {
    val scroll = rememberLazyListState()
    val lines = lyrics?.lines.orEmpty()
    val active = lyricIndexAt(lines, position)
    LaunchedEffect(active) { if (active >= 0) scroll.animateScrollToItem((active - 2).coerceAtLeast(0)) }
    LazyColumn(Modifier.fillMaxSize(), state = scroll, verticalArrangement = Arrangement.spacedBy(Space.gap)) {
        if (lyrics == null) item { Text(strings.ambientLoadingLyrics, style = AmbientType.body) }
        else if (lines.isEmpty()) item { Text(lyrics.plain.ifBlank { strings.ambientNoLyrics }, style = AmbientType.section) }
        itemsIndexed(lines) { index, line ->
            val source = remember { MutableInteractionSource() }
            Text(line.text.ifBlank { "..." }, modifier = Modifier.fillMaxWidth()
                .clickable(interactionSource = source, indication = null, role = Role.Button) { seek(line.atMillis) }
                .semantics { contentDescription = line.text }.padding(vertical = Space.gap),
                style = AmbientType.section, color = if (index == active) palette.ink else palette.inkDim)
        }
    }
}
