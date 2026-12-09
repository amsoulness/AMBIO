package echo.music.iad1tya.listentogether

import java.util.Base64
import java.util.UUID

/** Host-authorized control transport for servers without room-settings support. */
class ParticipantControlBridge {
  sealed interface Received {
    data class Grant(val enabled: Boolean): Received
    data class Action(val bytes: ByteArray): Received
  }
  private data class Parts(val count:Int,val started:Long,val chunks:MutableMap<Int,String> = mutableMapOf())
  private var identity=""
  private var host=""
  private var self=""
  private var token=""
  private var generation=0L
  private var enabled=false
  private val pending=linkedMapOf<String,Parts>()
  private val seen=linkedSetOf<String>()
  @Synchronized fun sync(room:String,hostId:String,selfId:String) {
    val next="$room/$hostId/$selfId"
    if(identity!=next){identity=next;host=hostId;self=selfId;token="";generation=0;enabled=false;pending.clear();seen.clear()}
  }
  @Synchronized fun grant(allow:Boolean):List<String> {
    check(self==host && self.isNotEmpty())
    token=UUID.randomUUID().toString();generation=maxOf(generation+1,System.currentTimeMillis());enabled=allow
    return grantFrames()
  }
  @Synchronized fun grantFrames():List<String> = if(self==host && token.isNotEmpty()) frames("G:$generation:$token:${if(enabled) 1 else 0}") else emptyList()
  @Synchronized fun request(bytes:ByteArray):List<String> {
    if(!enabled || self==host || token.isEmpty())return emptyList()
    return frames("A:$token:${Base64.getEncoder().encodeToString(bytes)}")
  }
  @Synchronized fun receive(sender:String,text:String,members:Set<String>,now:Long=System.currentTimeMillis()):Received? {
    if(!text.startsWith(PREFIX)||sender !in members)return null
    return runCatching {
      pending.entries.removeAll { now-it.value.started>10000 }
      val f=text.removePrefix(PREFIX).split(':',limit=4)
      if(f.size!=4 || f[0].length!=32)return null
      val index=f[1].toIntOrNull()?:return null;val count=f[2].toIntOrNull()?:return null
      if(count !in 1..128 || index !in 0 until count || f[3].length>180)return null
      val key="$sender/${f[0]}"
      if(key in seen)return null
      val parts=pending.getOrPut(key){Parts(count,now)}
      if(parts.count!=count){pending.remove(key);return null}
      parts.chunks[index]=f[3]
      while(pending.size>16)pending.remove(pending.keys.first())
      if(parts.chunks.size!=count)return null
      pending.remove(key);seen.add(key);while(seen.size>256)seen.remove(seen.first())
      val body=(0 until count).joinToString(""){parts.chunks.getValue(it)}
      val fields=body.split(':',limit=4)
      if(fields[0]=="G" && fields.size==4 && sender==host && self!=host){
        val number=fields[1].toLongOrNull()?:return null
        if(number<=generation || fields[2].length!=36 || fields[3] !in listOf("0","1"))return null
        generation=number;token=fields[2];enabled=fields[3]=="1"
        Received.Grant(enabled)
      } else if(fields[0]=="A" && self==host && enabled && fields.size==3 && fields[1]==token && sender!=host){
        val data=Base64.getDecoder().decode(fields[2]);if(data.size>16000)return null
        Received.Action(data)
      } else null
    }.getOrNull()
  }
  private fun frames(body:String):List<String> {
    if(body.length>23040)return emptyList()
    val id=UUID.randomUUID().toString().replace("-","")
    val chunks=body.chunked(180)
    return chunks.mapIndexed { i,p -> "$PREFIX$id:$i:${chunks.size}:$p" }
  }
  companion object { const val PREFIX="[AMBIO-C1]" }
}
