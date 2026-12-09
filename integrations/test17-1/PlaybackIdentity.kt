package echo.music.iad1tya.playback
/** A request's identity never depends on mutable queue index or current UI state. */
object PlaybackIdentity {
 fun accepts(activeId:String?,candidateId:String?)=!activeId.isNullOrBlank()&&activeId==candidateId
 fun currentGeneration(expected:Long,current:Long,queueMatches:Boolean)=expected==current&&queueMatches
 fun cacheBelongsTo(id:String,key:String?)=key==id||key=="${id}_diff"||key?.startsWith("${id}#")==true
}
