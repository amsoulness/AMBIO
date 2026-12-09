package echo.music.iad1tya.ui.musicdesign
/** Emits only meaningful lyric changes, including one clear when disabled or paused. */
class MusicNotificationLineGate {
 data class Emission(val line:String?)
 private var current:String?=null
 fun update(line:String?,playing:Boolean,enabled:Boolean):Emission? {
  val next=if(playing && enabled)line?.trim()?.takeIf {it.isNotEmpty()} else null
  if(next==current)return null
  current=next
  return Emission(next)
 }
}
