package com.music.echo.spotify

import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import echo.music.iad1tya.spotify.models.SpotifySimpleArtist
import echo.music.iad1tya.spotify.models.SpotifyTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CanonicalAudioMatchingTest {
  private fun track() = SpotifyTrack(id = "spotify-jhol", name = "Jhol", artists = listOf(SpotifySimpleArtist("a", "Maanu"), SpotifySimpleArtist("b", "Annural Khalid")), durationMs = 240_000)
  private fun findingHer() = SpotifyTrack(id = "spotify-finding-her", name = "Finding Her", artists = listOf(SpotifySimpleArtist("a", "Kushagra"), SpotifySimpleArtist("b", "Bharath")), durationMs = 225_000)
  private fun song(id: String, title: String, artist: String, duration: Int, type: String = "MUSIC_VIDEO_TYPE_ATV") =
    SongItem(id = id, title = title, artists = listOf(Artist(name = artist, id = "artist-$id")), duration = duration, musicVideoType = type, thumbnail = "https://example.test/$id.jpg")

  @Test fun studioRecordingWinsRegardlessOfSearchResultOrderAndKeepsItsId() {
    val original = song("studio-id", "Jhol", "Maanu Annural Khalid - Topic", 240)
    val decoys = listOf(
      song("cover-id", "Jhol Cover", "Random Singer", 240, "MUSIC_VIDEO_TYPE_UGC"),
      song("slow-id", "Jhol Slowed and Reverb", "Maanu", 240),
      song("remix-id", "Jhol Remix", "Maanu", 245),
      song("wrong-id", "Jhol", "Different Artist", 240),
    )
    assertEquals("studio-id", CanonicalAudioMatching.select(track(), decoys + original)?.id)
    assertEquals("studio-id", CanonicalAudioMatching.select(track(), listOf(original) + decoys)?.id)
  }

  @Test fun differentSongAndCoverOnlyResultsAreRejected() {
    assertNull(CanonicalAudioMatching.select(track(), listOf(song("x", "Jhol live", "Maanu", 240))))
    assertNull(CanonicalAudioMatching.select(track(), listOf(song("x", "Jhol", "Different Artist", 240))))
  }

  @Test fun findingHerRejectsCoversAndSlowedVersionsAndKeepsOfficialTopicId() {
    val decoys = listOf(
      song("female-cover", "Finding Her female cover", "Unknown Singer", 225, "MUSIC_VIDEO_TYPE_UGC"),
      song("slowed", "Finding Her slowed reverb", "Kushagra", 225),
      song("remix", "Finding Her remix", "Kushagra Bharath", 225),
    )
    val original = song("finding-studio", "Finding Her", "Kushagra Bharath - Topic", 225)
    assertEquals("finding-studio", CanonicalAudioMatching.select(findingHer(), decoys + original)?.id)
    assertNull(CanonicalAudioMatching.select(findingHer(), decoys))
  }
}
