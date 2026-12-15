package echo.music.iad1tya.ui.musicdesign
object AnimeMotionPolicy {
 fun enabled(intensity:String,animate:Boolean,reduced:Boolean,visible:Boolean)=intensity!="Off"&&animate&&!reduced&&visible
}
