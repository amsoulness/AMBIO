package echo.music.iad1tya.ui.musicdesign

object AmbioUpdateHeadline {
 fun checked(comparison:Int,version:String,size:Long):String = when {
  comparison>0 -> "Update available: $version · ${size/1048576} MB"
  comparison<0 -> "Ahead of published release"
  else -> "Up to date"
 }
 fun failed(version:String)="Check failed · installed $version"
}
