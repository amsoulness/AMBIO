package com.aslns.ambientnoise

import app.browser.BrowserRoomBridge
import org.junit.Assert.*
import org.junit.Test

class BrowserSyncTimingTest {
 @Test fun compactWorstCaseSnapshotFitsOneRoomFrame(){
  val state=BrowserWireState("a1b2c3d4",1796778000123,864000.0,0.999,false,3.0,true)
  val encoded=BrowserSyncCodec.encode(state)
  val sent=mutableListOf<String>();BrowserRoomBridge.clear();BrowserRoomBridge.attach("test"){sent.add(it)}
  BrowserRoomBridge.publish("{\"s\":\"$encoded\",\"g\":\"1abcdef\"}")
  assertEquals(1,sent.size);assertTrue(sent.single().length<=150)
  assertEquals(state,BrowserSyncCodec.decode(encoded))
 }
 @Test fun invalidCompactFieldsAreRejected(){
  assertNull(BrowserSyncCodec.decode("a1b2c3d4|abc|1|9999|9|1"))
  assertNull(BrowserSyncCodec.decode("bad|abc|1|0|1|2s"))
 }
 @Test fun deviceClockSkewDoesNotBecomePlaybackDelay(){
  val timing=BrowserSyncTiming()
  assertTrue(timing.sample(10000,17100,10200)) // Host clock is seven seconds ahead.
  assertEquals(31.0,timing.target(30.0,false,1.0,18000,12000),0.001)
  assertEquals(30.0,timing.target(30.0,true,1.0,18000,12000),0.001)
 }
 @Test fun longTransitIsCompensatedAtPlaybackRateAndOutliersIgnored(){
  val timing=BrowserSyncTiming();assertTrue(timing.sample(10000,10100,10200))
  assertEquals(40.0,timing.target(30.0,false,2.0,20000,25000),0.001)
  assertFalse(timing.sample(30000,34000,38000))
  assertEquals(200L,timing.roundTripMs)
 }
}
