package echo.music.iad1tya.listentogether

import org.junit.Assert.*
import org.junit.Test

class ParticipantControlBridgeTest {
 private val members=setOf("host","guest","other")
 private fun pair():Pair<ParticipantControlBridge,ParticipantControlBridge> {
  val h=ParticipantControlBridge();val g=ParticipantControlBridge()
  h.sync("room","host","host");g.sync("room","host","guest");return h to g
 }
 @Test fun grantRequestsAndRevoke() {
  val(h,g)=pair()
  h.grant(true).forEach { g.receive("host",it,members) }
  val frames=g.request("seek:1234".toByteArray())
  assertTrue(frames.isNotEmpty())
  val action=frames.mapNotNull { h.receive("guest",it,members) }.single() as ParticipantControlBridge.Received.Action
  assertEquals("seek:1234",String(action.bytes))
  val queued=g.request("play".toByteArray())
  h.grant(false).forEach { g.receive("host",it,members) }
  assertTrue(g.request("pause".toByteArray()).isEmpty())
  assertTrue(queued.mapNotNull { h.receive("guest",it,members) }.isEmpty())
 }
 @Test fun forgedGrantAndNonMemberAreRejected() {
  val(h,g)=pair();val grant=h.grant(true)
  grant.forEach { assertNull(g.receive("other",it,members)) }
  assertTrue(g.request(byteArrayOf(1)).isEmpty())
  grant.forEach { g.receive("host",it,members) }
  g.request(byteArrayOf(1)).forEach { assertNull(h.receive("intruder",it,members)) }
 }
 @Test fun fragmentReplayAndPreviousGrantRejected() {
  val(h,g)=pair();val old=h.grant(true)
  old.forEach { g.receive("host",it,members) }
  val data=ByteArray(4000){(it%251).toByte()}
  val frames=g.request(data);assertTrue(frames.size>1)
  val result=frames.reversed().mapNotNull { h.receive("guest",it,members) }.single() as ParticipantControlBridge.Received.Action
  assertArrayEquals(data,result.bytes)
  frames.forEach { assertNull(h.receive("guest",it,members)) }
  h.grant(false).forEach { g.receive("host",it,members) }
  old.forEach { g.receive("host",it,members) }
  assertTrue(g.request(data).isEmpty())
 }
 @Test fun roomAndHostChangesDropPermission() {
  val(h,g)=pair();h.grant(true).forEach { g.receive("host",it,members) }
  g.sync("other-room","host","guest");assertTrue(g.request(byteArrayOf(1)).isEmpty())
 }
}
