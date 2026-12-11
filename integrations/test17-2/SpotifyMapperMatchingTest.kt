package com.music.echo.spotify

import echo.music.iad1tya.spotify.SpotifyMapper
import org.junit.Assert.assertEquals
import org.junit.Test

class SpotifyMapperMatchingTest {
  @Test fun originalRecordingRanksAboveUnrequestedRemix() {
    assertEquals(0.0, SpotifyMapper.originalVersionPenalty("Main Rang Sharbaton Ka", "Main Rang Sharbaton Ka"), 0.0)
    assertEquals(0.58, SpotifyMapper.originalVersionPenalty("Main Rang Sharbaton Ka", "Main Rang Sharbaton Ka (Remix)"), 0.0)
    assertEquals(0.0, SpotifyMapper.originalVersionPenalty("Main Rang Sharbaton Ka (Live)", "Main Rang Sharbaton Ka (Live)"), 0.0)
  }
  @Test fun jholOriginalBeatsCoverAndSlowedUpload() {
    val original = SpotifyMapper.matchScore("Jhol", "Maanu Annural Khalid", 240000, "Jhol", "Maanu Annural Khalid", 240)
    val cover = SpotifyMapper.matchScore("Jhol", "Maanu Annural Khalid", 240000, "Jhol acoustic cover", "Maanu Annural Khalid", 240)
    val slowed = SpotifyMapper.matchScore("Jhol", "Maanu Annural Khalid", 240000, "Jhol slowed reverb", "Maanu Annural Khalid", 255)
    assert(original > cover && original > slowed)
  }
  @Test fun findingHerOriginalBeatsFemaleVersionAndRemix() {
    val original = SpotifyMapper.matchScore("Finding Her", "Kushagra Bharath Saaheal", 225000, "Finding Her", "Kushagra Bharath Saaheal", 225)
    val female = SpotifyMapper.matchScore("Finding Her", "Kushagra Bharath Saaheal", 225000, "Finding Her female version", "Kushagra Bharath Saaheal", 225)
    val remix = SpotifyMapper.matchScore("Finding Her", "Kushagra Bharath Saaheal", 225000, "Finding Her remix", "Kushagra Bharath Saaheal", 230)
    assert(original > female && original > remix)
  }
}
