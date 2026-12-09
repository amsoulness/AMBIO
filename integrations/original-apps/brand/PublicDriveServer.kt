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
  private data class Source(val client:OkHttpClient,val url:String,val expires:Long)
  private val sources=linkedMapOf<String,Source>()
  private val socket=ServerSocket(0,8,InetAddress.getByName("127.0.0.1"))
  @Volatile private var closed=false
  private val workers=ThreadPoolExecutor(1,4,30,TimeUnit.SECONDS,ArrayBlockingQueue(8),
    {r->Thread(r,"AMBIO public Drive range").apply{isDaemon=true}},ThreadPoolExecutor.AbortPolicy())
  init{Thread({while(!closed){
    val client=try{socket.accept()}catch(_:java.io.IOException){if(closed)break else continue}
    try{workers.execute{serve(client)}}catch(_:java.util.concurrent.RejectedExecutionException){client.close()}
  }},"AMBIO public Drive listener").apply{isDaemon=true;start()}}
  fun publish(client:OkHttpClient,url:String):String {
    val path="/${UUID.randomUUID()}/video"
    synchronized(sources){
      sources.entries.removeAll{it.value.expires<System.currentTimeMillis()}
      while(sources.size>=16)sources.remove(sources.keys.first())
      sources[path]=Source(client,url,System.currentTimeMillis()+6*60*60*1000)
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
    val request=Request.Builder().url(source.url).header("Accept-Encoding","identity").header("User-Agent","Mozilla/5.0 AMBIO")
    if(range!=null)request.header("Range",range)
    if(parts[0]=="HEAD")request.head()
    source.client.newCall(request.build()).execute().use{response->
      if(requireNotNull(response.body).contentType()?.toString().orEmpty().contains("text/html",true)){failure(502);return}
      if(range!=null&&response.isSuccessful&&response.code!=206){failure(502);return}
      out.write("HTTP/1.1 ${response.code} Response\r\n".toByteArray())
      for(name in listOf("Content-Length","Content-Type","Content-Range","Accept-Ranges")){
        response.header(name)?.takeUnless{it.contains('\r')||it.contains('\n')}?.let{out.write("$name: $it\r\n".toByteArray())}
      }
      out.write("Cache-Control: no-store\r\nConnection: close\r\n\r\n".toByteArray())
      if(parts[0]=="GET")requireNotNull(response.body).byteStream().use{it.copyTo(out,64*1024)}
      out.flush()
    }
  }}}
  override fun close(){closed=true;socket.close();workers.shutdownNow();synchronized(sources){sources.clear()}}
}
