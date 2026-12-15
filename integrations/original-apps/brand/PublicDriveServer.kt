package app.player.resolver
import okhttp3.*
import java.io.Closeable
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Device-loopback range adapter: keeps public download cookies out of room messages. */
internal class PublicDriveServer:Closeable {
  private data class Source(val client:OkHttpClient,@Volatile var url:String,val expires:Long,val refresh:(()->String)?)
  private val sources=linkedMapOf<String,Source>()
  private val socket=ServerSocket(0,8,InetAddress.getByName("127.0.0.1"))
  @Volatile private var closed=false
  private val workers=ThreadPoolExecutor(4,4,30,TimeUnit.SECONDS,ArrayBlockingQueue(8),
    {r->Thread(r,"AMBIO public Drive range").apply{isDaemon=true}},ThreadPoolExecutor.AbortPolicy())
  init{Thread({while(!closed){
    val client=try{socket.accept()}catch(_:java.io.IOException){if(closed)break else continue}
    try{workers.execute{serve(client)}}catch(_:java.util.concurrent.RejectedExecutionException){client.close()}
  }},"AMBIO public Drive listener").apply{isDaemon=true;start()}}
  fun publish(client:OkHttpClient,url:String,refresh:(()->String)?=null):String {
    val path="/${UUID.randomUUID()}/video"
    synchronized(sources){
      sources.entries.removeAll{it.value.expires<System.currentTimeMillis()}
      while(sources.size>=16)sources.remove(sources.keys.first())
      sources[path]=Source(client,url,System.currentTimeMillis()+6*60*60*1000,refresh)
    }
    return "http://127.0.0.1:${socket.localPort}$path"
  }
  private fun serve(client:Socket){client.use{s->runCatching{
    s.soTimeout=10000
    val input=s.getInputStream();val text=StringBuilder()
    while(text.length<8192){val b=input.read();if(b<0)return; text.append(b.toChar());if(text.endsWith("\r\n\r\n"))break}
    if(!text.endsWith("\r\n\r\n"))return
    val lines=text.toString().split("\r\n");val parts=lines.first().split(' ')
    val source=synchronized(sources){sources[parts.getOrNull(1)?.substringBefore('?')]?.takeIf{it.expires>System.currentTimeMillis()}}
    val out=s.getOutputStream()
    fun failure(code:Int){out.write("HTTP/1.1 $code Failed\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray());out.flush()}
    if(source==null||parts[0] !in listOf("GET","HEAD")){failure(404);return}
    val range=lines.drop(1).firstOrNull{it.startsWith("Range:",true)}?.substringAfter(':')?.trim()
    if(range!=null&&!range.matches(Regex("bytes=(?:[0-9]+-[0-9]*|-[0-9]+)"))){failure(416);return}
    val head=parts[0]=="HEAD"
    var start=range?.substringAfter("bytes=")?.substringBefore('-')?.toLongOrNull()?:0L
    val requestedEnd=range?.substringAfter('-')?.toLongOrNull()
    val suffix=range?.startsWith("bytes=-")==true
    var end=requestedEnd?:Long.MAX_VALUE
    var wroteHeaders=false
    var failures=0
    var expectedTotal:Long?=null
    var refreshes=0
    while(true) {
      val fetchRange=if(suffix && !wroteHeaders)range!! else "bytes=$start-${minOf(end,if(start>Long.MAX_VALUE-1048575)Long.MAX_VALUE else start+1048575)}"
      val request=Request.Builder().url(source.url).header("Accept-Encoding","identity")
        .header("User-Agent","Mozilla/5.0 AMBIO").header("Range",fetchRange).build()
      try {
      source.client.newCall(request).execute().use{response->
        val body=requireNotNull(response.body)
        if(response.code==429 || response.code in 500..599) throw java.io.IOException("Temporary Drive response ${response.code}")
        if((response.code in listOf(401,403,410) || body.contentType()?.toString().orEmpty().contains("text/html",true)) && source.refresh!=null && refreshes<2) {
          refreshes++
          synchronized(source) { source.url=source.refresh.invoke() }
          throw java.io.IOException("Drive stream renewed")
        }
        if(!response.isSuccessful){if(!wroteHeaders)failure(response.code);return}
        if(body.contentType()?.toString().orEmpty().contains("text/html",true)){if(!wroteHeaders)failure(502);return}
        val matched=response.header("Content-Range")?.let{Regex("bytes ([0-9]+)-([0-9]+)/([0-9]+)").matchEntire(it)}
        if(response.code!=206||matched==null){if(!wroteHeaders)failure(502);return}
        val first=matched.groupValues[1].toLong();val last=matched.groupValues[2].toLong();val total=matched.groupValues[3].toLong()
        if(expectedTotal!=null && expectedTotal!=total) throw java.io.IOException("Drive file size changed")
        expectedTotal=total
        if(((!suffix || wroteHeaders)&&first!=start)||last<first||last>=total){if(!wroteHeaders)failure(502);return}
        if(!wroteHeaders){
          start=first;end=if(suffix)total-1 else minOf(end,total-1)
          val partial=range!=null && !head
          out.write("HTTP/1.1 ${if(partial)206 else 200} OK\r\n".toByteArray())
          out.write("Content-Length: ${if(head)total else end-start+1}\r\nAccept-Ranges: bytes\r\n".toByteArray())
          if(partial)out.write("Content-Range: bytes $start-$end/$total\r\n".toByteArray())
          response.header("Content-Type")?.takeUnless{it.contains('\r')||it.contains('\n')}?.let{out.write("Content-Type: $it\r\n".toByteArray())}
          out.write("Cache-Control: no-store\r\nConnection: close\r\n\r\n".toByteArray());out.flush();wroteHeaders=true
          if(head)return
        }
        var remaining=minOf(last,end)-first+1
        body.byteStream().use{stream->
          val buffer=ByteArray(64*1024)
          while(remaining>0){val count=stream.read(buffer,0,minOf(buffer.size.toLong(),remaining).toInt());if(count<0)throw java.io.EOFException("Drive range ended early");out.write(buffer,0,count);remaining-=count;start+=count;failures=0}
        }
        out.flush()
        if(last>=end)return
        start=last+1
      }
      } catch(error:java.io.IOException) {
        if(s.isClosed || ++failures>4) { if(!wroteHeaders)failure(502);return }
        // Resume at the first byte not yet delivered, never replay a written prefix.
        Thread.sleep((250L shl (failures-1)).coerceAtMost(2000L))
      }
    }
  }}}
  override fun close(){closed=true;socket.close();workers.shutdownNow();synchronized(sources){sources.clear()}}
}
