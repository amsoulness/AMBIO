package app.music

import app.utils.httpClient
import com.music.lrclib.models.Track
import com.music.lrclib.models.bestMatchingFor
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.withTimeout

data class TrackLyrics(val lines: List<LyricLine>, val plain: String)

object LyricsRepository {
    suspend fun load(track: MusicTrack): TrackLyrics = withTimeout(20_000) {
        val response = httpClient.get("https://lrclib.net/api/search") {
            parameter("track_name", track.title)
            if (track.artist.isNotBlank()) parameter("artist_name", track.artist)
        }
        check(response.status.value in 200..299) { "Lyrics service returned HTTP ${response.status.value}." }
        val candidates = musicJson.decodeFromString<List<Track>>(response.bodyAsText())
        val duration = track.duration.coerceAtMost(Int.MAX_VALUE.toLong()).toInt().takeIf { it > 0 } ?: -1
        val match = candidates.bestMatchingFor(duration, track.title, track.artist)
        val synced = match?.syncedLyrics.orEmpty()
        TrackLyrics(parseLrc(synced), match?.plainLyrics ?: synced)
    }
}
