package com.aslns.ambientnoise

import kotlin.math.roundToLong

data class BrowserWireState(val token:String,val at:Long,val position:Double,val scroll:Double,
  val paused:Boolean,val rate:Double,val video:Boolean)

/** Small snapshots stay within one room-chat frame. No credentials or form contents are encoded. */
object BrowserSyncCodec {
  fun encode(s:BrowserWireState):String {
    require(s.token.matches(Regex("[A-Za-z0-9_-]{6,32}")))
    require(s.at>0 && s.position.isFinite() && s.position in 0.0..864000.0 && s.scroll.isFinite() && s.scroll in 0.0..1.0 && s.rate.isFinite() && s.rate in 0.25..3.0)
    val flags=(if(s.video)1 else 0)+(if(s.paused)2 else 0)
    return listOf(s.token,s.at.toString(36),(s.position*100).roundToLong().toString(36),
      (s.scroll*1000).roundToLong().toString(36),flags.toString(),(s.rate*100).roundToLong().toString(36)).joinToString("|")
  }
  fun decode(text:String):BrowserWireState? = runCatching {
    val p=text.split('|');require(p.size==6 && p[0].matches(Regex("[A-Za-z0-9_-]{6,32}")))
    val flags=p[4].toInt();require(flags in 0..3)
    val state=BrowserWireState(p[0],p[1].toLong(36),p[2].toLong(36)/100.0,p[3].toInt(36)/1000.0,
      flags and 2 != 0,p[5].toInt(36)/100.0,flags and 1 != 0)
    encode(state) // Validate decoded ranges, too.
    state
  }.getOrNull()
}

/** Estimate clock offset from a round trip instead of assuming both phone clocks agree. */
class BrowserSyncTiming {
  private var offset:Double?=null
  private var bestRtt=Long.MAX_VALUE
  var roundTripMs:Long?=null;private set
  fun reset(){offset=null;bestRtt=Long.MAX_VALUE;roundTripMs=null}
  fun sample(sent:Long,host:Long,received:Long):Boolean {
    val rtt=received-sent
    if(sent<=0 || host<=0 || rtt !in 0..12000)return false
    if(bestRtt!=Long.MAX_VALUE && rtt>bestRtt+500)return false
    bestRtt=minOf(bestRtt,rtt);roundTripMs=rtt
    val next=host-(sent/2.0+received/2.0)
    offset=offset?.let { it*0.2+next*0.8 }?:next
    return true
  }
  fun ageMs(hostAt:Long,now:Long):Long = (now+(offset?:0.0)-hostAt).roundToLong()
  fun target(position:Double,paused:Boolean,rate:Double,hostAt:Long,now:Long):Double =
    position+if(paused)0.0 else ageMs(hostAt,now).coerceIn(0,15000)/1000.0*rate
}
