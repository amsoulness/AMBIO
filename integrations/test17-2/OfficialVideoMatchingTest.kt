package echo.music.iad1tya.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfficialVideoMatchingTest {
  private val omv = "MUSIC_VIDEO_TYPE_OMV"
  private fun candidate(id: String, title: String, artist: String, duration: Int?, type: String? = omv) =
    OfficialVideoCandidate(id, title, listOf(artist), duration, type)

  @Test fun supermanFeatureCreditAndMusicVideoRuntimeDoNotCauseFalseUnavailable() {
    val items = listOf(
      candidate("wrong", "Superman (Official Music Video)", "Different Artist", 276),
      candidate("official", "Eminem - Superman (feat. Dina Rae) [Official Music Video]", "Eminem", 294),
    )
    assertEquals("official", OfficialVideoMatching.select("Superman (feat. Dina Rae)", "Eminem", 276, items))
  }

  @Test fun jholSelectsOfficialVideoAndRejectsCoverAndLyricsDecoys() {
    val items = listOf(
      candidate("cover", "Jhol acoustic cover", "Maanu Annural Khalid", 240),
      candidate("lyrics", "Jhol official lyrics video", "Maanu Annural Khalid", 240),
      candidate("wrong", "Jhol official music video", "Different Artist", 240),
      candidate("official", "Jhol official music video", "Maanu Annural Khalid", 246),
    )
    assertEquals("official", OfficialVideoMatching.select("Jhol", "Maanu & Annural Khalid", 240, items))
  }

  @Test fun findingHerRejectsFemaleVersionsWrongArtistsAndExtremeRuntimeMismatch() {
    val items = listOf(
      candidate("female", "Finding Her female version official video", "Kushagra Bharath Saaheal", 225),
      candidate("wrong", "Finding Her official music video", "Different Artist", 225),
      candidate("clip", "Finding Her official music video", "Kushagra Bharath Saaheal", 500),
    )
    assertNull(OfficialVideoMatching.select("Finding Her", "Kushagra & Bharath & Saaheal", 225, items))
  }

  @Test fun officialCatalogUgcCanPassButAudioAndUnknownTypesCannot() {
    assertEquals("catalog", OfficialVideoMatching.select("Superman (feat. Dina Rae)", "Eminem", 276,
      listOf(candidate("catalog", "Superman official video", "Eminem", 330, "MUSIC_VIDEO_TYPE_UGC"))))
    assertNull(OfficialVideoMatching.select("Jhol", "Maanu & Annural Khalid", 240,
      listOf(candidate("audio", "Jhol", "Maanu Annural Khalid", 240, "MUSIC_VIDEO_TYPE_ATV"),
        candidate("unknown", "Jhol official video", "Maanu Annural Khalid", 240, null))))
  }
}
