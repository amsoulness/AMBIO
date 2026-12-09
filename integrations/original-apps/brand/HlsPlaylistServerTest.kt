package app.player.resolver

import java.net.HttpURLConnection
import java.net.URL
import org.junit.Assert.*
import org.junit.Test

class HlsPlaylistServerTest {
  @Test fun manifestIsServedOnlyFromPublishedPathAndSupportsHead() {
    HlsPlaylistServer().use { server ->
      val manifest="#EXTM3U\n#EXT-X-VERSION:6\n"
      val url=server.publish(manifest)
      assertEquals("127.0.0.1",URL(url).host)
      val c=URL(url).openConnection() as HttpURLConnection
      try { assertEquals(200,c.responseCode);assertEquals(manifest,c.inputStream.bufferedReader().use { it.readText() }) }
      finally { c.disconnect() }
      val head=URL(url).openConnection() as HttpURLConnection
      head.requestMethod="HEAD"
      try { assertEquals(200,head.responseCode);assertEquals(manifest.length,head.contentLength);assertEquals(-1,head.inputStream.read()) }
      finally { head.disconnect() }
      val absent=URL(url.replace("master.m3u8","missing")).openConnection() as HttpURLConnection
      try { assertEquals(404,absent.responseCode) } finally { absent.disconnect() }
    }
  }
  @Test fun registryEvictionIsBounded() {
    HlsPlaylistServer().use { server ->
      val first=server.publish("#EXTM3U\n")
      repeat(128) { server.publish("#EXTM3U\n") }
      val c=URL(first).openConnection() as HttpURLConnection
      try { assertEquals(404,c.responseCode) } finally { c.disconnect() }
    }
  }
}
