package echo.music.iad1tya.podcast

import com.music.innertube.NewPipeExtractor
import com.music.innertube.YouTube
import com.music.innertube.models.YouTubeClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive
import timber.log.Timber

data class VideoTrackOption(
  val label: String, // e.g. "1080p", "720p", "480p", "360p"
  val height: Int,
  val videoUrl: String,
  val audioUrl: String? = null,
  val isMuxed: Boolean = true,
  val headers: Map<String,String> = emptyMap(),
  val hls: Boolean = false,
  val avc: Boolean = false,
)

object PodcastVideoProvider {
  private const val TAG = "PodcastVideoProvider"

  suspend fun findOfficialCandidates(title: String, artist: String, duration: Int, id: String, includeLinked:Boolean=true): List<String> {
    val linked = try { if(includeLinked) YouTube.officialCounterpart(id) else null }
      catch (e: CancellationException) { throw e } catch (_: Exception) { null }
    if (linked != null) return listOf(linked)
    val searchTitle = Originality.cleanTitle(title)
    return Originality.rank(searchTitle,artist,duration,true,MusicSources.search(searchTitle,true))
      .filter { it.verified }.map { it.hit.song.id }
  }

  suspend fun resolveVideoTracks(videoId: String): List<VideoTrackOption> =
    withContext(Dispatchers.IO) {
      val results = mutableListOf<VideoTrackOption>()

      // 1. Try each client in fixed order shared by all builds; each profile runs at most once.
      val clients = MusicSources.clients + YouTubeClient.VISIONOS

      for (client in clients) {
        val candidates = mutableListOf<VideoTrackOption>()
        try {
          val response = YouTube.player(videoId = videoId, client = client).getOrNull()
          if (response?.videoDetails?.videoId != videoId) continue
          val streamingData = response.streamingData ?: continue
          fun url(format: com.music.innertube.models.response.PlayerResponse.StreamingData.Format): String? =
            if (format.url != null && format.url?.contains("n=") == false) format.url
            else NewPipeExtractor.getStreamUrl(format,videoId) ?: format.url

          val bestAudio =
            streamingData.adaptiveFormats
              .filter { it.mimeType.startsWith("audio/")  }
              .maxByOrNull { it.bitrate }
              ?.let(::url)

          // Muxed formats (audio + video combined)
          for (f in streamingData.formats.orEmpty()) {
            val url = url(f) ?: continue
            val h = f.height ?: continue
            if (h >= 144) {
              candidates.add(
                VideoTrackOption(
                  label = "${h}p",
                  height = h,
                  videoUrl = url,
                  audioUrl = null,
                  isMuxed = true,
                  avc = f.mimeType.contains("avc1", ignoreCase = true),
                ),
              )
            }
          }

          // Adaptive video formats (1080p, 720p, 480p, 360p, etc.)
          for (f in
            streamingData.adaptiveFormats.filter {
              (it.width != null || it.mimeType.startsWith("video/"))
            }) {
            val url = url(f) ?: continue
            val h = f.height ?: continue
            if (h >= 144) {
              candidates.add(
                VideoTrackOption(
                  label = "${h}p",
                  height = h,
                  videoUrl = url,
                  audioUrl = bestAudio,
                  isMuxed = false,
                  avc = f.mimeType.contains("avc1", ignoreCase = true),
                ),
              )
            }
          }

          streamingData.hlsManifestUrl?.let { manifest ->
            candidates.add(0,VideoTrackOption("Auto",0,manifest,hls=true))
          }
          val headers = mapOf("User-Agent" to client.userAgent)
          val usable = candidates.map { it.copy(headers=headers) }
            .filter { it.isMuxed || it.audioUrl != null }
            .sortedWith(compareByDescending<VideoTrackOption> { it.avc }
              .thenBy { kotlin.math.abs(it.height - 720) }.thenByDescending { it.isMuxed })
          val first = usable.take(3).firstOrNull(MusicSources::readable)
          if (first != null) {
            results.add(first)
            results.addAll(usable.filter { it.height != first.height }.distinctBy { it.height })
          }
          if (results.isNotEmpty()) {
            Timber.tag(TAG)
              .d("Resolved ${results.size} video streams via InnerTube ${client.clientName}")
            break
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Timber.tag(TAG).w(e, "InnerTube failed to resolve video tracks for $videoId")
        }
      }

      // 2. Fall back to NewPipe Extractor if InnerTube did not yield video tracks
      if (results.isEmpty()) {
        try {
          val npTracks = NewPipeExtractor.getVideoTracks(videoId)
          for (t in npTracks) {
            results.add(
              VideoTrackOption(
                label = t.label,
                height = t.height,
                videoUrl = t.videoUrl,
                audioUrl = t.audioUrl,
                isMuxed = t.isMuxed,
              ),
            )
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Timber.tag(TAG).w(e, "NewPipe failed to resolve video tracks for $videoId")
        }
      }

      results.removeAll { !it.isMuxed && it.audioUrl.isNullOrBlank() }
      if (results.isNotEmpty() && results.none { it.headers.isNotEmpty() }) {
        results.removeAll { !MusicSources.readable(it) }
      }
      if (results.isEmpty()) results += MusicSources.video(videoId).filter(MusicSources::readable)

      // Deduplicate by resolution height and pick best stream
      val distinctTracks =
        results
          .groupBy { it.height }
          .mapNotNull { (_, tracks) ->
            // Prefer MP4/muxed if available, or first valid
            tracks.firstOrNull { it.videoUrl.contains("mp4", ignoreCase = true) && it.isMuxed }
              ?: tracks.firstOrNull { it.videoUrl.contains("mp4", ignoreCase = true) }
              ?: tracks.firstOrNull()
          }
          .sortedByDescending { it.height }

      distinctTracks
    }
}
