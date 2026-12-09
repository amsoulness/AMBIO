package app.browser

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class BrowserRoomBridgeTest {
 @Before fun reset(){BrowserRoomBridge.clear()}
 @Test fun framesRespectServerLimitAndReassembleOutOfOrder(){
  val sent=mutableListOf<String>()
  BrowserRoomBridge.attach("test"){sent.add(it)}
  val body="{\"u\":\"https://example.com/"+"x".repeat(900)+"\",\"t\":123.5}"
  BrowserRoomBridge.publish(body)
  assertTrue(sent.size>1)
  assertTrue(sent.all{it.length<=150})
  sent.reversed().forEach{assertTrue(BrowserRoomBridge.receive("host",it))}
  assertEquals(body,BrowserRoomBridge.latest.value?.body)
  assertEquals("host",BrowserRoomBridge.latest.value?.sender)
 }
 @Test fun normalChatAndMalformedFramesDoNotBecomeState(){
  assertFalse(BrowserRoomBridge.receive("user","hello"))
  assertTrue(BrowserRoomBridge.receive("user","[AW2]x:0:99:invalid"))
  assertNull(BrowserRoomBridge.latest.value)
 }
 @Test fun oversizedPayloadIsNotSent(){
  val sent=mutableListOf<String>();BrowserRoomBridge.attach("test"){sent.add(it)}
  BrowserRoomBridge.publish("x".repeat(1501));assertTrue(sent.isEmpty())
 }
 @Test fun unicodeRoundTripAndRoomReset(){
  val sent=mutableListOf<String>();BrowserRoomBridge.attach("one"){sent.add(it)}
  val body="{\"u\":\"https://example.com/🎵\"}"
  BrowserRoomBridge.publish(body);sent.forEach{BrowserRoomBridge.receive("host",it)}
  assertEquals(body,BrowserRoomBridge.latest.value?.body)
  BrowserRoomBridge.attach("two"){};assertNull(BrowserRoomBridge.latest.value)
 }
}
