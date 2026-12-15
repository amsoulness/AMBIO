package echo.music.iad1tya.canvas

import echo.music.iad1tya.podcast.PodcastVideoProvider

object YouTubeVideoCanvasProvider {
  suspend fun getCanvasForVideo(
    videoId: String,
    title: String? = null,
    artist: String? = null,
    durationSec: Long? = null,
  ): CanvasArtwork? {
    if (videoId.isBlank()) return null
    val candidates = PodcastVideoProvider.findOfficialCandidates(
      title.orEmpty(), artist.orEmpty(), durationSec?.toInt() ?: 0, videoId
    )
    for (id in candidates) {
      val track = PodcastVideoProvider.resolveVideoTracks(id)
        .filter { !it.hls }
        .minByOrNull { kotlin.math.abs(it.height - 720) } ?: continue
      val durationMs = (durationSec ?: 0L) * 1000
      val start = (durationMs / 2 - 2500).coerceAtLeast(0)
      return CanvasArtwork(name = title, artist = artist, videoUrl = track.videoUrl,
        animated = track.videoUrl, clipStartMs = start, clipEndMs = (start + 5000).let {
          if (durationMs > 0) it.coerceAtMost(durationMs) else it
        })
    }
    return null
  }
}
