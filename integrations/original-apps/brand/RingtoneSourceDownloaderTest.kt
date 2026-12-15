package echo.music.iad1tya.utils

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class RingtoneSourceDownloaderTest {
  private val bytes=ByteArray(16000) { (it%251).toByte() }
  @Test fun interruptedDownloadResumesAndPreservesHeaders() = runServer { server,url,file ->
    var calls=0
    var resumed=false
    server.createContext("/") { x ->
      calls++
      if(x.requestHeaders.getFirst("X-Stream-Token") != "test-only") {
        x.sendResponseHeaders(403,-1);x.close()
      } else if(calls==1) {
        x.responseHeaders.add("ETag","\"one\"")
        x.sendResponseHeaders(200,bytes.size.toLong())
        x.responseBody.write(bytes,0,4000)
        runCatching { x.responseBody.close() };x.close()
      } else {
        val offset=x.requestHeaders.getFirst("Range").substringAfter("bytes=").substringBefore('-').toInt()
        resumed=offset>0 && x.requestHeaders.getFirst("If-Range")=="\"one\""
        x.responseHeaders.add("Content-Range","bytes $offset-${bytes.lastIndex}/${bytes.size}")
        x.responseHeaders.add("ETag","\"one\"")
        x.sendResponseHeaders(206,(bytes.size-offset).toLong())
        x.responseBody.use { it.write(bytes,offset,bytes.size-offset) };x.close()
      }
    }
    server.start()
    RingtoneSourceDownloader.download(url,mapOf("X-Stream-Token" to "test-only"),file)
    assertTrue(resumed);assertArrayEquals(bytes,file.readBytes())
  }
  @Test fun serverIgnoringRangeRestartsInsteadOfAppending() = runServer { server,url,file ->
    file.writeBytes(byteArrayOf(9,9,9))
    server.createContext("/") { x ->
      x.sendResponseHeaders(200,bytes.size.toLong())
      x.responseBody.use { it.write(bytes) };x.close()
    }
    server.start()
    RingtoneSourceDownloader.download(url,emptyMap(),file)
    assertArrayEquals(bytes,file.readBytes())
  }
  @Test fun invalidRangeIsDiscardedBeforeRetry() = runServer { server,url,file ->
    file.writeBytes(byteArrayOf(9,9,9));var calls=0
    server.createContext("/") { x ->
      calls++
      if(calls==1) x.responseHeaders.add("Content-Range","bytes 1-${bytes.lastIndex}/${bytes.size}")
      x.sendResponseHeaders(if(calls==1)206 else 200,bytes.size.toLong())
      runCatching { x.responseBody.use { it.write(bytes) } };x.close()
    }
    server.start();RingtoneSourceDownloader.download(url,emptyMap(),file)
    assertEquals(2,calls);assertArrayEquals(bytes,file.readBytes())
  }
  @Test fun rejectedRequestsHaveBoundedRetries() = runServer { server,url,file ->
    var calls=0
    server.createContext("/") { x -> calls++;x.sendResponseHeaders(403,-1);x.close() }
    server.start()
    try { RingtoneSourceDownloader.download(url,emptyMap(),file);fail("Must reject HTTP error") }
    catch(e: java.io.IOException) { assertTrue(e.message!!.contains("403")) }
    assertEquals(4,calls)
  }
  private fun runServer(test:(HttpServer,String,java.io.File)->Unit) {
    val server=HttpServer.create(InetSocketAddress("127.0.0.1",0),0)
    val file=Files.createTempFile("ringtone-test-",".bin").toFile()
    try { test(server,"http://127.0.0.1:${server.address.port}/",file) }
    finally { server.stop(0);file.delete() }
  }
}
