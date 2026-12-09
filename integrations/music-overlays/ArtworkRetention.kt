package echo.music.iad1tya.ui.musicdesign

/** UI-independent metadata handoff: transient empty emissions never erase valid artwork. */
class ArtworkRetention {
 var mediaId:String?=null;private set
 var uri:String?=null;private set
 fun update(id:String?,url:String?) {
  if(!id.isNullOrBlank())mediaId=id
  if(!url.isNullOrBlank())uri=url
 }
 fun showBase(transitionActive:Boolean,matched:Boolean)=!transitionActive || !matched
 fun validTarget(width:Int,height:Int)=width>0 && height>0
}
