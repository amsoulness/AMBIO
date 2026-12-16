package echo.music.iad1tya.podcast

import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class OriginalityTest {
  private fun song(id:String,title:String,artist:String,time:Int,video:Boolean) = SourceHit(
    SongItem(id,title,listOf(Artist(artist,null)),duration=time,thumbnail=id,
      musicVideoType=if(video) "MUSIC_VIDEO_TYPE_OMV" else "MUSIC_VIDEO_TYPE_ATV"), "Catalog")

  @Test fun movieCreditIsRemovedFromSearchNameButNotFromVisibleTrackMetadata() {
    assertEquals("Gehra Hua", Originality.cleanTitle("Gehra Hua (From \"Dhurandhar\")"))
    val official = song("official", "Gehra Hua", "Shashwat Sachdev", 231, true)
    val ranked = Originality.rank(Originality.cleanTitle("Gehra Hua (From \"Dhurandhar\")"),
      "Shashwat Sachdev", 231, true, listOf(official))
    assertTrue(ranked.single().verified)
  }

  @Test fun originalsKeepTheirIdentityAcrossSearchProviders() {
    for ((title,artist) in listOf("Jhol" to "Maanu", "Finding Her" to "Kushagra", "Superman (feat. Dina Rae)" to "Eminem")) {
      for(video in listOf(true,false)) {
        val original = song("official",title.substringBefore(" (") ,artist,220,video)
        val decoys = listOf("acoustic","remix","slowed reverb","nightcore","karaoke","live").map {
          song(it,title+" "+it,artist,220,video)
        } + song("wrong",title,"Other Artist",220,video)
        val ranked = Originality.rank(title,artist,220,video,decoys+original)
        assertEquals(original,ranked.single { it.verified }.hit)
        assertEquals(original,ranked.first().hit)
      }
    }
  }

  @Test fun verifiedPublisherCanCreditArtistsInVideoTitle() {
    val label = song("official", "Jhol | Coke Studio Pakistan | Season 15 | Maanu x Annural Khalid",
      "Coke Studio Pakistan", 279, true)
    val upload = SourceHit(label.song.copy(musicVideoType = "MUSIC_VIDEO_TYPE_UGC"), "NewPipe", true)
    val impostor = upload.copy(verifiedChannel = false)
    val ranked = Originality.rank("Jhol", "Maanu Annural Khalid", 266, true, listOf(upload))
    assertTrue(ranked.single().verified)
    assertFalse(Originality.rank("Jhol", "Maanu Annural Khalid", 266, true, listOf(impostor)).single().verified)
  }

  @Test fun explicitEditionAndAccentsSurviveNormalization() {
    val remix=song("remix","Cafe (Remix)","Singer",201,false)
    val studio=song("studio","Café","Singer",200,false)
    assertEquals(remix,Originality.rank("Café Remix","Singer",201,false,listOf(studio,remix)).single { it.verified }.hit)
  }

  @Test fun failoverRetainsCanonicalIdAndRejectsDifferentRecording() = runBlocking {
    val seen=mutableListOf<String>()
    val providers=listOf<suspend (String)->String?>(
      { seen+=it; throw java.io.IOException() },{ seen+=it;null },{ seen+=it;"different" },{ seen+=it;it })
    assertEquals("canonical",MusicSources.firstMatching("canonical",{it},providers))
    assertEquals(List(4){"canonical"},seen)
  }

  @Test fun cancelledTrackDoesNotLaunchAnotherProvider() = runBlocking {
    var requests=0
    try {
      MusicSources.firstMatching("id",{it},listOf<suspend (String)->String?>({throw CancellationException()},{requests++;it}))
      fail("Cancellation must propagate")
    } catch (_: CancellationException) { assertEquals(0,requests) }
  }
}
