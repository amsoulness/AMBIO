package echo.music.iad1tya.listentogether

/** Ordering is transport-independent; old servers may omit extension fields. */
class RemoteTrackOrder {
 private var host="";private var sequence=0L;private var timestamp=0L
 fun accept(hostId:String,seq:Long?,time:Long?):Boolean {
  if(hostId!=host){host=hostId;sequence=0;timestamp=0}
  if(seq!=null&&seq>0){if(seq<=sequence)return false;sequence=seq}
  else if(time!=null&&time>0&&time<timestamp)return false
  timestamp=maxOf(timestamp,time?:0)
  return true
 }
}
object TrackSyncPolicy {
 fun mayBroadcast(inRoom:Boolean,control:Boolean,remoteApplying:Boolean,host:Boolean)=inRoom&&control&&(!remoteApplying||host)
 fun target(position:Long,playing:Boolean,updatedAt:Long,now:Long)=position.coerceAtLeast(0)+(if(playing)(now-updatedAt).coerceIn(0,15000) else 0)
}
