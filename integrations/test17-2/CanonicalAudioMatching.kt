package com.music.echo.spotify

import com.music.innertube.models.SongItem
import echo.music.iad1tya.spotify.SpotifyMapper
import echo.music.iad1tya.spotify.models.SpotifyTrack

/** Stable, identity-preserving ranking for Spotify-to-YouTube matches. */
internal object CanonicalAudioMatching {
  private val decoy = Regex("(?i)\\b(cover|female|male|version|reprise|slowed|reverb|lofi|sped up|8d|acoustic|live|unplugged|karaoke|instrumental|mashup|remix|status|ringtone|lyrics?|lyrical|fan edit|nightcore|bootleg)\\b")
  private val requestedEdition = decoy

  fun select(track: SpotifyTrack, candidates: List<SongItem>): SongItem? {
    val wantedEdition = requestedEdition.find(track.name)?.value?.lowercase()
    return candidates.asSequence().mapNotNull { candidate ->
      val edition = decoy.find(candidate.title)?.value?.lowercase()
      if (edition != null && edition != wantedEdition) return@mapNotNull null

      val title = SpotifyMapper.titleSimilarity(track.name, candidate.title)
      val artist = SpotifyMapper.titleSimilarity(
        track.artists.joinToString(" ") { it.name },
        candidate.artists.joinToString(" ") { it.name }.replace(Regex("(?i)\\s*-\\s*Topic\\b"), ""),
      )
      val candidateDuration = candidate.duration
      val durationDiff = if (track.durationMs > 0 && candidateDuration != null)
        kotlin.math.abs(track.durationMs / 1000 - candidateDuration) else Int.MAX_VALUE
      if (title < 0.82 || artist < 0.62 || durationDiff == Int.MAX_VALUE || durationDiff > 4) return@mapNotNull null

      val channel = candidate.artists.joinToString(" ") { it.name }
      val official = candidate.musicVideoType == "MUSIC_VIDEO_TYPE_ATV" ||
        channel.contains("- Topic", ignoreCase = true) || channel.contains("VEVO", ignoreCase = true) ||
        channel.contains("official", ignoreCase = true)
      if (!official) return@mapNotNull null
      val score = SpotifyMapper.matchScore(
        spotifyTitle = track.name,
        spotifyArtist = track.artists.joinToString(" ") { it.name },
        spotifyDurationMs = track.durationMs,
        candidateTitle = candidate.title,
        candidateArtist = channel.replace(Regex("(?i)\\s*-\\s*Topic\\b"), ""),
        candidateDurationSec = candidateDuration,
      ) + if (official) 0.08 else 0.0
      if (score < 0.68) return@mapNotNull null
      Triple(candidate, score, durationDiff)
    }.sortedWith(
      compareByDescending<Triple<SongItem, Double, Int>> { it.second }
        .thenBy { it.third }
        .thenBy { it.first.id },
    ).firstOrNull()?.first
  }
}
