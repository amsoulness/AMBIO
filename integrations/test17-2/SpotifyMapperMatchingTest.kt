package com.music.echo.spotify

import echo.music.iad1tya.spotify.SpotifyMapper
import org.junit.Assert.assertEquals
import org.junit.Test

class SpotifyMapperMatchingTest {
  @Test fun originalRecordingRanksAboveUnrequestedRemix() {
    assertEquals(0.0, SpotifyMapper.originalVersionPenalty("Main Rang Sharbaton Ka", "Main Rang Sharbaton Ka"), 0.0)
    assertEquals(0.38, SpotifyMapper.originalVersionPenalty("Main Rang Sharbaton Ka", "Main Rang Sharbaton Ka (Remix)"), 0.0)
    assertEquals(0.0, SpotifyMapper.originalVersionPenalty("Main Rang Sharbaton Ka (Live)", "Main Rang Sharbaton Ka (Live)"), 0.0)
  }
}
