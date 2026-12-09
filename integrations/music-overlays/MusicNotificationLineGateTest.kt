package echo.music.iad1tya.ui.musicdesign
import org.junit.Assert.*
import org.junit.Test
class MusicNotificationLineGateTest {
 @Test fun repeatedPlaybackTicksEmitOnceThenPauseClearsOnce() {
  val gate=MusicNotificationLineGate()
  var count=0
  repeat(10000){if(gate.update("A lyric line",true,true)!=null)count++}
  assertEquals(1,count)
  assertNull(gate.update("A lyric line",false,true)!!.line)
  assertNull(gate.update("A lyric line",false,true))
  assertEquals("A lyric line",gate.update("A lyric line",true,true)!!.line)
 }
 @Test fun disablingRestoresArtistFallbackEvenWithoutNewLine() {
  val gate=MusicNotificationLineGate()
  gate.update("Line",true,true)
  assertNull(gate.update("Line",true,false)!!.line)
  assertNull(gate.update("Another line",true,false))
 }
 @Test fun blankOrAbsentLyricsNeverProduceEmptyNotificationText() {
  val gate=MusicNotificationLineGate()
  assertNull(gate.update("   ",true,true))
  assertNull(gate.update(null,true,true))
  assertEquals("First",gate.update(" First ",true,true)!!.line)
  assertNull(gate.update("",true,true)!!.line)
 }
}
