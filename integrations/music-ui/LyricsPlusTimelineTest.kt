package echo.music.iad1tya.lyrics
import com.music.youlyplus.LyricsPlusTimeline
import com.music.youlyplus.models.*
import org.junit.Assert.*
import org.junit.Test
class LyricsPlusTimelineTest {
 @Test fun preservesSingerAndExactLastWordEnd() {
  val raw=LyricsPlusTimeline.encode(listOf(LyricsItem(text="Hello world",time=1000,duration=2200,
   element=LyricElement(singer="v2"),syllabus=listOf(Syllable("Hello ",1000,400),Syllable("world",2000,1200)))))!!
  val line=LyricsUtils.parseLyrics(raw).first { it.text.isNotBlank() }
  assertEquals("v2",line.agent)
  assertEquals(3.2,line.words!!.last().endTime,0.001)
 }
 @Test fun preservesUntimedLyricsWithoutInventingTimestamps() {
  val raw=LyricsPlusTimeline.encode(listOf(LyricsItem(text="Untimed line")))!!
  assertEquals("Untimed line",raw)
 }
 @Test fun keepsBackgroundVocals() {
  val raw=LyricsPlusTimeline.encode(listOf(LyricsItem(text="Echo",time=1200,isBackground=true)))!!
  assertTrue(LyricsUtils.parseLyrics(raw).first { it.text.isNotBlank() }.isBackground)
 }
}
