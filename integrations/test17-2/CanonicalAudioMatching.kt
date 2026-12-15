package com.music.echo.spotify

import com.music.innertube.models.SongItem
import echo.music.iad1tya.spotify.SpotifyMapper
import echo.music.iad1tya.spotify.models.SpotifyTrack

/** Stable, identity-preserving ranking for Spotify-to-YouTube matches. */
internal object CanonicalAudioMatching {
  fun select(track: SpotifyTrack, candidates: List<SongItem>): SongItem? {
    val duration = track.durationMs / 1000
    val ranked = echo.music.iad1tya.podcast.Originality.rank(
      track.name,track.artists.joinToString(" ") { it.name },duration.toInt(),false,
      candidates.map { echo.music.iad1tya.podcast.SourceHit(it,"Catalog") })
    return ranked.firstOrNull { it.verified && it.hit.song.duration?.let { seconds -> kotlin.math.abs(seconds-duration) <= 4 } == true }?.hit?.song
  }
}
