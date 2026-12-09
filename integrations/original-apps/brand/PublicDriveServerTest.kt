package app.player.resolver

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.HttpURLConnection
import java.net.URL
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Test

class PublicDriveServerTest {
 @Test fun rangeAndBodyArePreservedWithoutDownloadingTheWholeFile()=fixture { origin,proxy,url ->
  origin.createContext("/"){ x->
   assertEquals("bytes=100-199",x.requestHeaders.getFirst("Range"))
   x.responseHeaders.add("Content-Type","video/mp4");x.responseHeaders.add("Content-Range","bytes 100-199/10000")
   x.sendResponseHeaders(206,100);x.responseBody.use{it.write(ByteArray(100){7})};x.close()
  };origin.start()
  val local=proxy.publish(OkHttpClient(),url)
  val request=URL(local).openConnection() as HttpURLConnection
  request.setRequestProperty("Range","bytes=100-199")
  try{assertEquals(206,request.responseCode);assertEquals("bytes 100-199/10000",request.getHeaderField("Content-Range"));assertArrayEquals(ByteArray(100){7},request.inputStream.readBytes())}
  finally{request.disconnect()}
 }
 @Test fun htmlIsNotForwardedAsVideo()=fixture { origin,proxy,url ->
  origin.createContext("/"){x->x.responseHeaders.add("Content-Type","text/html");x.sendResponseHeaders(200,0);x.responseBody.use{it.write("<html>Sign in</html>".toByteArray())};x.close()};origin.start()
  val request=URL(proxy.publish(OkHttpClient(),url)).openConnection() as HttpURLConnection
  try{assertEquals(502,request.responseCode)}finally{request.disconnect()}
 }
 @Test fun ignoredRangeIsRejectedInsteadOfReturningWrongBytes()=fixture { origin,proxy,url ->
  origin.createContext("/"){x->x.responseHeaders.add("Content-Type","video/mp4");x.sendResponseHeaders(200,20);runCatching{x.responseBody.use{it.write(ByteArray(20))}};x.close()};origin.start()
  val request=URL(proxy.publish(OkHttpClient(),url)).openConnection() as HttpURLConnection
  request.setRequestProperty("Range","bytes=10-")
  try{assertEquals(502,request.responseCode)}finally{request.disconnect()}
 }
 private fun fixture(test:(HttpServer,PublicDriveServer,String)->Unit){
  val origin=HttpServer.create(InetSocketAddress("127.0.0.1",0),0)
  try{PublicDriveServer().use{proxy->test(origin,proxy,"http://127.0.0.1:${origin.address.port}/")}}
  finally{origin.stop(0)}
 }
}
