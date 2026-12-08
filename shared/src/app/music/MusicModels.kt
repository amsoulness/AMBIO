package app.music

import kotlinx.serialization.Serializable

@Serializable
data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val duration: Long = 0,
    val artworkURL: String = "",
    val sourceUrl: String = "",
    val pageUrl: String = "",
    val sourceQuality: String = "HIGH",
)

@Serializable
data class MusicSource(val name: String, val baseUrl: String, val quality: String = "HIGH")

@Serializable
data class MusicLibrary(
    val sources: List<MusicSource> = emptyList(),
    val favorites: List<MusicTrack> = emptyList(),
)

interface MusicCatalog {
    suspend fun search(query: String): List<MusicTrack>
    suspend fun audioUrl(track: MusicTrack): String
}

expect val platformMusicCatalog: MusicCatalog?
