package echo.music.iad1tya.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfficialVideoMatchingTest {
  private val omv="MUSIC_VIDEO_TYPE_OMV"
  private fun candidate(id:String,title:String,artist:String,duration:Int,type:String?=omv)=OfficialVideoCandidate(id,title,listOf(artist),duration,type)

  @Test fun jholSelectsOfficialLinkedVideoAndRejectsCoverAndLyricsDecoys() {
    val items=listOf(
      candidate("cover","Jhol acoustic cover","Maanu Annural Khalid",240),
      candidate("lyrics","Jhol official lyrics video","Maanu Annural Khalid",240),
      candidate("wrong","Jhol official music video","Maanu Annural Khalid",330),
      candidate("official","Jhol official music video","Maanu Annural Khalid",246),
    )
    assertEquals("official",OfficialVideoMatching.select("Jhol","Maanu & Annural Khalid",240,items))
  }

  @Test fun findingHerRejectsFemaleAndMismatchedVideosAndFallsBackToArtwork() {
    val items=listOf(
      candidate("female","Finding Her female version official video","Kushagra Bharath Saaheal",225),
      candidate("wrong","Finding Her official music video","Different Artist",225),
      candidate("clip","Finding Her official music video","Kushagra Bharath Saaheal",260),
    )
    assertNull(OfficialVideoMatching.select("Finding Her","Kushagra & Bharath & Saaheal",225,items))
  }

  @Test fun audioTrackAndUnverifiedVideoTypesNeverPass() {
    val decoys=listOf(
      candidate("audio","Jhol","Maanu Annural Khalid",240,"MUSIC_VIDEO_TYPE_ATV"),
      candidate("ugc","Jhol official video","Maanu Annural Khalid",240,"MUSIC_VIDEO_TYPE_UGC"),
    )
    assertNull(OfficialVideoMatching.select("Jhol","Maanu & Annural Khalid",240,decoys))
  }
}
