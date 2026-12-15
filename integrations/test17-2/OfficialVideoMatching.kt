package echo.music.iad1tya.podcast

internal data class OfficialVideoCandidate(
  val id: String,
  val title: String,
  val artists: List<String>,
  val durationSeconds: Int?,
  val musicVideoType: String?,
)

/** Match catalog video candidates without treating feature credits or MV edits as song identity. */
internal object OfficialVideoMatching {
  private val blocked = Regex("(?i)\\b(cover|female version|male version|reprise|slowed|reverb|lofi|sped up|8d|nightcore|lyrics?|lyrical|karaoke|instrumental|status|ringtone|mashup|remix|acoustic|tribute|live|unplugged|fan made|tiktok)\\b")
  private val featureCredit = Regex("(?i)\\s*(?:\\(\\s*(?:feat(?:uring)?|ft)\\.?\\s+[^)]*\\)|\\[\\s*(?:feat(?:uring)?|ft)\\.?\\s+[^]]*])")
  private val featTail = Regex("(?i)\\s+(?:feat(?:uring)?|ft)\\.?\\s+.+$")
  private val noise = Regex("(?i)\\b(official|music|video|mv|audio|topic|vevo|visualizer|4k|hd|remaster(?:ed)?)\\b")
  private val separators = Regex("(?:,|&|×|\\bx\\b|\\bfeat(?:uring)?\\b|\\bft\\.?\\b|\\bwith\\b)", RegexOption.IGNORE_CASE)
  private val words = Regex("[^\\p{L}\\p{N} ]+")

  private fun tokens(value: String): Set<String> = value
    .replace(featureCredit, " ")
    .replace(featTail, " ")
    .replace(noise, " ")
    .replace(words, " ")
    .lowercase()
    .split(Regex("\\s+"))
    .filter { it.length > 1 }
    .toSet()

  private fun artistTokens(values: List<String>): Set<String> = values
    .flatMap { it.split(separators) }
    .flatMap { tokens(it) }
    .toSet()

  fun select(title: String, artist: String, durationSeconds: Int, candidates: List<OfficialVideoCandidate>): String? {
    if (title.isBlank() || artist.isBlank()) return null
    val wantedTitle = tokens(title)
    val wantedArtists = artistTokens(listOf(artist))
    if (wantedTitle.isEmpty() || wantedArtists.isEmpty()) return null
    val primaryArtist = artist.split(separators).firstOrNull()?.let(::tokens).orEmpty()
    if (primaryArtist.isEmpty()) return null

    return candidates.asSequence().mapNotNull { candidate ->
      if (candidate.id.isBlank() || candidate.musicVideoType !in setOf("MUSIC_VIDEO_TYPE_OMV", "MUSIC_VIDEO_TYPE_UGC")) return@mapNotNull null
      if (blocked.containsMatchIn(candidate.title)) return@mapNotNull null

      val candidateTitle = tokens(candidate.title)
      val candidateArtists = artistTokens(candidate.artists)
      val overlap = wantedTitle.intersect(candidateTitle).size
      val titleCoverage = overlap.toDouble() / wantedTitle.size
      // YouTube often omits a featured artist from the title/byline on its linked official video.
      // The lead artist and a meaningful title match are required; feature credits are optional.
      if (titleCoverage < 0.66 || primaryArtist.intersect(candidateArtists).isEmpty()) return@mapNotNull null
      val durationDelta = if (durationSeconds > 0 && candidate.durationSeconds != null) {
        kotlin.math.abs(candidate.durationSeconds - durationSeconds)
      } else 0
      // Video cuts can include intros/outros. Duration helps rank candidates but is not an exact gate.
      if (durationDelta > 150) return@mapNotNull null
      val artistCoverage = wantedArtists.intersect(candidateArtists).size.toDouble() / wantedArtists.size
      val typeScore = if (candidate.musicVideoType == "MUSIC_VIDEO_TYPE_OMV") 30 else 12
      val durationPenalty = (durationDelta / 5).coerceAtMost(30)
      val score = titleCoverage * 100 + artistCoverage * 45 + typeScore - durationPenalty
      Triple(candidate, score, durationDelta)
    }.sortedWith(
      compareByDescending<Triple<OfficialVideoCandidate, Double, Int>> { it.second }
        .thenBy { it.third }
        .thenBy { it.first.id },
    ).firstOrNull()?.first?.id
  }
}
