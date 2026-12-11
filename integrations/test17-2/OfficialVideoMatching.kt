package echo.music.iad1tya.podcast

internal data class OfficialVideoCandidate(
  val id: String,
  val title: String,
  val artists: List<String>,
  val durationSeconds: Int?,
  val musicVideoType: String?,
)

/** Accept only a duration- and identity-matched official counterpart for the active audio track. */
internal object OfficialVideoMatching {
  private val blocked = Regex("(?i)\\b(cover|female version|male version|reprise|slowed|reverb|lofi|sped up|8d|lyrics?|lyrical|karaoke|instrumental|status|ringtone|mashup|remix|acoustic|tribute|live|unplugged)\\b")
  private val separators = Regex("(?:,|&|\\bx\\b|\\bfeat\\.?\\b|\\bft\\.?\\b|\\bwith\\b)", RegexOption.IGNORE_CASE)
  private val noise = Regex("(?i)\\b(official|music|video|mv|audio|topic|vevo)\\b")
  private fun words(value: String) = value.lowercase().replace(noise, " ").replace(Regex("[^\\p{L}\\p{N} ]"), " ").split(Regex("\\s+")).filter { it.length > 1 }

  fun select(title: String, artist: String, durationSeconds: Int, candidates: List<OfficialVideoCandidate>): String? {
    if (title.isBlank() || artist.isBlank() || durationSeconds <= 0) return null
    val wantedTitle = words(title).toSet()
    val wantedArtists = artist.split(separators).flatMap(::words).toSet()
    if (wantedTitle.isEmpty() || wantedArtists.isEmpty()) return null
    return candidates.asSequence().filter { c ->
      c.id.isNotBlank() && c.musicVideoType == "MUSIC_VIDEO_TYPE_OMV" &&
        c.durationSeconds != null && kotlin.math.abs(c.durationSeconds - durationSeconds) <= 15 &&
        !blocked.containsMatchIn(c.title) &&
        words(c.title).toSet().containsAll(wantedTitle) &&
        c.artists.flatMap(::words).toSet().containsAll(wantedArtists)
    }.map { c ->
      val titleWords=words(c.title).toSet(); val artistWords=c.artists.flatMap(::words).toSet()
      val officialChannel = c.artists.any { it.contains("- Topic", true) || it.contains("VEVO", true) || it.contains("official", true) }
      val score = (wantedTitle intersect titleWords).size * 10 + (wantedArtists intersect artistWords).size * 20 - kotlin.math.abs(c.durationSeconds!! - durationSeconds) + if (officialChannel) 3 else 0
      Triple(c, score, kotlin.math.abs(c.durationSeconds!! - durationSeconds))
    }.sortedWith(compareByDescending<Triple<OfficialVideoCandidate, Int, Int>> { it.second }.thenBy { it.third }.thenBy { it.first.id })
      .firstOrNull()?.first?.id
  }
}
