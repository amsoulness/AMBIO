package echo.music.iad1tya.ui.musicdesign

import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ManualSourcePickerTest {
  @Test fun selectionIsStoredPerCanonicalTrackAndResetReturnsToAuto() = kotlinx.coroutines.runBlocking {
    val context = RuntimeEnvironment.getApplication()
    saveManualSource(context, "canonical-1", video = false, sourceId = "audio-choice")
    saveManualSource(context, "canonical-1", video = true, sourceId = "video-choice")
    saveManualSource(context, "canonical-2", video = false, sourceId = "other-track-choice")

    assertEquals("audio-choice", readManualSource(context, "canonical-1", video = false))
    assertEquals("video-choice", readManualSource(context, "canonical-1", video = true))
    assertEquals("other-track-choice", readManualSource(context, "canonical-2", video = false))

    saveManualSource(context, "canonical-1", video = false, sourceId = null)
    assertNull(readManualSource(context, "canonical-1", video = false))
    assertEquals("video-choice", readManualSource(context, "canonical-1", video = true))
  }

  @Test fun candidateRowsLabelOfficialAndAlternateSources() {
    fun candidate(type: String?) = SongItem(
      id = "source", title = "Track", artists = listOf(Artist("Artist", null)),
      thumbnail = "https://example.invalid/thumb", musicVideoType = type,
    )
    assertEquals("Official MV", manualSourceBadge(candidate("MUSIC_VIDEO_TYPE_OMV")))
    assertEquals("Official Audio", manualSourceBadge(candidate("MUSIC_VIDEO_TYPE_ATV")))
    assertEquals("Cover / Alt", manualSourceBadge(candidate("MUSIC_VIDEO_TYPE_UGC")))
    assertEquals("YouTube Music", manualSourceBadge(candidate(null)))
  }

  @Test fun searchNameDropsFilmCreditAndKeepsTheSongTitle() {
    assertEquals("Gehra Hua", echo.music.iad1tya.podcast.Originality.cleanTitle("Gehra Hua (From \"Dhurandhar\")"))
  }
}
