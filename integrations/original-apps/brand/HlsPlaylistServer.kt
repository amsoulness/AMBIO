package app.player.resolver

import java.io.Closeable
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Serves only bounded, in-memory manifests on loopback. Video/audio stay on the original host. */
class HlsPlaylistServer : Closeable {
  private val socket=ServerSocket(0,8,InetAddress.getByName("127.0.0.1"))
  private val entries=linkedMapOf<String,ByteArray>()
  @Volatile private var closed=false
  private val workers=ThreadPoolExecutor(1,2,30,TimeUnit.SECONDS,ArrayBlockingQueue(8),
    { job -> Thread(job,"AMBIO playlist request").apply { isDaemon=true } },ThreadPoolExecutor.AbortPolicy())
  init {
    Thread({
      while(!closed) {
        val client=try { socket.accept() } catch(e:java.io.IOException) { if(closed)break else continue }
        try { workers.execute { serve(client) } } catch(e:java.util.concurrent.RejectedExecutionException) { client.close() }
      }
    },"AMBIO playlist listener").apply { isDaemon=true;start() }
  }
  fun publish(playlist: String): String {
    val bytes=playlist.toByteArray(Charsets.UTF_8)
    require(!closed && bytes.size<=64*1024 && playlist.startsWith("#EXTM3U"))
    val path="/${UUID.randomUUID()}/master.m3u8"
    synchronized(entries) {
      while(entries.size>=128)entries.remove(entries.keys.first())
      entries[path]=bytes
    }
    return "http://127.0.0.1:${socket.localPort}$path"
  }
  private fun serve(client: Socket) {
    client.use { s ->
      try {
        s.soTimeout=3000
        val input=s.getInputStream()
        val request=StringBuilder()
        while(request.length<8192) {
          val b=input.read();if(b<0)return
          request.append(b.toChar())
          if(request.endsWith("\r\n\r\n"))break
        }
        if(!request.endsWith("\r\n\r\n"))return
        val parts=request.lineSequence().first().split(' ')
        val method=parts.getOrNull(0)
        val path=parts.getOrNull(1)?.substringBefore('?')
        val bytes=if(method in listOf("GET","HEAD")) synchronized(entries) { entries[path] } else null
        val code=if(bytes!=null)"200 OK" else "404 Not Found"
        val body=bytes?:ByteArray(0)
        val out=s.getOutputStream()
        out.write(("HTTP/1.1 $code\r\nContent-Type: application/vnd.apple.mpegurl\r\nContent-Length: ${body.size}\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n").toByteArray(Charsets.US_ASCII))
        if(method!="HEAD")out.write(body)
        out.flush()
      } catch(_:java.io.IOException) { /* A player may cancel a manifest request at any time. */ }
    }
  }
  override fun close() { closed=true;socket.close();workers.shutdownNow();synchronized(entries) { entries.clear() } }
}

object HlsPlaylistBridge {
  private val server by lazy { HlsPlaylistServer() }
  fun publish(playlist: String): String = server.publish(playlist)
}
