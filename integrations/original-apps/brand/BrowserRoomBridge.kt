package app.browser

import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Room-only transport bounded to Syncplay's 150-character chat limit. */
@OptIn(ExperimentalEncodingApi::class)
object BrowserRoomBridge {
  data class Packet(val sender: String, val body: String, val serial: Int = -1)
  private data class Parts(val count:Int, val chunks:MutableMap<Int,String> = mutableMapOf())
  val latest = MutableStateFlow<Packet?>(null)
  private var room: String? = null
  private var sender: ((String) -> Unit)? = null
  private var sequence=0
  private val pending=linkedMapOf<String,Parts>()
  val connected: Boolean get() = sender != null
  fun clear() { room=null;sender=null;latest.value=null;pending.clear() }
  fun attach(roomName: String, send: (String) -> Unit) {
    if(room != roomName) { latest.value = null;pending.clear() }
    room = roomName
    sender = send
  }
  fun publish(body: String) {
    if(body.length>1500)return
    val encoded=Base64.encode(body.encodeToByteArray())
    val chunks=encoded.chunked(110)
    if(chunks.size>24)return
    val id=(sequence++ and 0xFFFFFF).toString(36)
    chunks.forEachIndexed { index,part -> sender?.invoke("$PREFIX$id:${index.toString(36)}:${chunks.size.toString(36)}:$part") }
  }
  fun receive(user: String, text: String): Boolean {
    if(!text.startsWith(PREFIX))return false
    runCatching {
      val fields=text.removePrefix(PREFIX).split(':',limit=4)
      if(fields.size!=4)return@runCatching
      val id=fields[0];val index=fields[1].toIntOrNull(36)?:return@runCatching;val count=fields[2].toIntOrNull(36)?:return@runCatching
      if(id.length>6||count !in 1..24||index !in 0 until count||fields[3].length>110)return@runCatching
      val key="$room/$user/$id"
      val parts=pending.getOrPut(key){Parts(count)}
      if(parts.count!=count){pending.remove(key);return@runCatching}
      parts.chunks[index]=fields[3]
      if(parts.chunks.size==count){
        pending.remove(key)
        val decoded=Base64.decode((0 until count).joinToString(""){parts.chunks.getValue(it)}).decodeToString()
        if(decoded.length<=1500)latest.value=Packet(user,decoded,id.toIntOrNull(36)?:-1)
      }
      while(pending.size>24)pending.remove(pending.keys.first())
    }
    return true
  }
  private const val PREFIX = "[AW2]"
}
