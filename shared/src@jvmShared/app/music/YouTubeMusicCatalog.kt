package app.music

import app.player.resolver.NewPipeMediaResolver
import app.utils.ioDispatcher
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import com.music.echo.metadata.cleaner.ApiText

actual val platformMusicCatalog: MusicCatalog? = YouTubeMusicCatalog

internal object YouTubeMusicCatalog : MusicCatalog {
    override suspend fun search(query: String): List<MusicTrack> = withContext(ioDispatcher) {
        NewPipeMediaResolver.ensureInit()
        val search = ServiceList.YouTube.getSearchExtractor("$query music")
        search.fetchPage()
        search.initialPage.items.filterIsInstance<StreamInfoItem>().map {
            MusicTrack(id = it.url, title = ApiText.clean(it.name), artist = ApiText.clean(it.uploaderName.orEmpty()),
                duration = it.duration.coerceAtLeast(0), pageUrl = it.url,
                artworkURL = it.thumbnails.lastOrNull()?.url.orEmpty())
        }
    }

    override suspend fun audioUrl(track: MusicTrack): String = withContext(ioDispatcher) {
        NewPipeMediaResolver.ensureInit()
        val info = StreamInfo.getInfo(track.pageUrl)
        info.audioStreams.orEmpty().maxByOrNull { it.averageBitrate }?.content
            ?: error("No audio stream is available for this track.")
    }
}
