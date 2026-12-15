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
 @Test fun headUsesBoundedGetAndReportsWholeSize()=fixture { origin,proxy,url ->
  origin.createContext("/"){x->
   assertEquals("GET",x.requestMethod);assertEquals("bytes=0-1048575",x.requestHeaders.getFirst("Range"))
   x.responseHeaders.add("Content-Type","video/mp4");x.responseHeaders.add("Content-Range","bytes 0-9/10000")
   x.sendResponseHeaders(206,10);runCatching{x.responseBody.use{it.write(ByteArray(10))}};x.close()
  };origin.start()
  val request=URL(proxy.publish(OkHttpClient(),url)).openConnection() as HttpURLConnection;request.requestMethod="HEAD"
  try{assertEquals(200,request.responseCode);assertEquals(10000L,request.contentLengthLong);assertEquals("bytes",request.getHeaderField("Accept-Ranges"))}finally{request.disconnect()}
 }
 @Test fun openRangeIsFetchedInBoundedChunks()=fixture { origin,proxy,url ->
  val total=1048596
  origin.createContext("/"){x->
   val range=x.requestHeaders.getFirst("Range");val parts=range.removePrefix("bytes=").split('-');val first=parts[0].toInt();val last=minOf(parts[1].toInt(),total-1)
   assertTrue(last-first<1048576)
   x.responseHeaders.add("Content-Type","video/mp4");x.responseHeaders.add("Content-Range","bytes $first-$last/$total")
   x.sendResponseHeaders(206,(last-first+1).toLong());x.responseBody.use{it.write(ByteArray(last-first+1){7})};x.close()
  };origin.start()
  val request=URL(proxy.publish(OkHttpClient(),url)).openConnection() as HttpURLConnection;request.setRequestProperty("Range","bytes=0-")
  try{assertEquals(206,request.responseCode);assertEquals(total.toLong(),request.contentLengthLong);assertEquals(total,request.inputStream.readBytes().size)}finally{request.disconnect()}
 }
 @Test fun temporaryFailureBetweenChunksResumesWithoutDuplicatingBytes()=fixture { origin,proxy,url ->
  val total=1048600;val failed=java.util.concurrent.atomic.AtomicBoolean(false)
  origin.createContext("/"){x->
   val p=x.requestHeaders.getFirst("Range").removePrefix("bytes=").split('-');val first=p[0].toInt();val last=minOf(p[1].toInt(),total-1)
   if(first>0 && failed.compareAndSet(false,true)){x.sendResponseHeaders(503,-1);x.close()}
   else {x.responseHeaders.add("Content-Type","video/mp4");x.responseHeaders.add("Content-Range","bytes $first-$last/$total");x.sendResponseHeaders(206,(last-first+1).toLong());x.responseBody.use{it.write(ByteArray(last-first+1){i->((first+i)%251).toByte()})};x.close()}
  };origin.start()
  val request=URL(proxy.publish(OkHttpClient(),url)).openConnection() as HttpURLConnection
  try{assertArrayEquals(ByteArray(total){(it%251).toByte()},request.inputStream.readBytes());assertTrue(failed.get())}finally{request.disconnect()}
 }
 @Test fun expiredPublicUrlIsRenewedBeforeResuming()=fixture { origin,proxy,url ->
  val renewed=java.util.concurrent.atomic.AtomicInteger()
  origin.createContext("/"){x->x.sendResponseHeaders(403,-1);x.close()}
  origin.createContext("/fresh"){x->x.responseHeaders.add("Content-Type","video/mp4");x.responseHeaders.add("Content-Range","bytes 0-3/4");x.sendResponseHeaders(206,4);x.responseBody.use{it.write(byteArrayOf(1,2,3,4))};x.close()};origin.start()
  val local=proxy.publish(OkHttpClient(),url){renewed.incrementAndGet();url+"fresh"}
  val request=URL(local).openConnection() as HttpURLConnection
  try{assertArrayEquals(byteArrayOf(1,2,3,4),request.inputStream.readBytes());assertEquals(1,renewed.get())}finally{request.disconnect()}
 }
 private fun fixture(test:(HttpServer,PublicDriveServer,String)->Unit){
  val origin=HttpServer.create(InetSocketAddress("127.0.0.1",0),0)
  try{PublicDriveServer().use{proxy->test(origin,proxy,"http://127.0.0.1:${origin.address.port}/")}}
  finally{origin.stop(0)}
 }
}
