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

/** Public-file confirmation cookies remain on this device; no Google account or hosted relay. */
object PublicDriveResolver {
  private val server by lazy{PublicDriveServer()}
  fun resolve(url:String):ResolvedMedia? {
    val link=PublicDriveLink.parse(url)?:return null
    val cookies=object:CookieJar {
      private val jar=mutableListOf<Cookie>()
      @Synchronized override fun saveFromResponse(url:HttpUrl,cookies:List<Cookie>){
        for(c in cookies){jar.removeAll{it.name==c.name&&it.domain==c.domain&&it.path==c.path};jar.add(c)}
        jar.removeAll{it.expiresAt<System.currentTimeMillis()}
      }
      @Synchronized override fun loadForRequest(url:HttpUrl)=jar.filter{it.matches(url)&&it.expiresAt>System.currentTimeMillis()}
    }
    val client=OkHttpClient.Builder().cookieJar(cookies).connectTimeout(20,TimeUnit.SECONDS)
      .readTimeout(30,TimeUnit.SECONDS).retryOnConnectionFailure(true)
      .addNetworkInterceptor { chain ->
        val target=chain.request().url
        require(target.scheme=="https" && target.username.isEmpty() && target.password.isEmpty() && target.port==443 &&
          (target.host=="google.com"||target.host.endsWith(".google.com")||target.host.endsWith(".googleusercontent.com"))) {"Unexpected Drive redirect"}
        chain.proceed(chain.request())
      }.build()
    val prepared=prepare(client,link)
    return ResolvedMedia(server.publish(client,prepared.first) { prepare(client,link).first },prepared.second)
  }
  private fun prepare(client:OkHttpClient,link:PublicDriveLink):Pair<String,String> {
    var last:java.io.IOException?=null
    repeat(3) { attempt ->
      try { return prepareOnce(client,link) } catch(error:java.io.IOException) {
        last=error
        if(attempt<2)Thread.sleep(300L*(attempt+1))
      }
    }
    throw last ?: java.io.IOException("Drive link could not be reached")
  }
  private fun prepareOnce(client:OkHttpClient,link:PublicDriveLink):Pair<String,String> {
    var target=link.downloadUrl
    repeat(4){
      client.newCall(Request.Builder().url(target).header("Range","bytes=0-511").header("Accept-Encoding","identity")
        .header("User-Agent","Mozilla/5.0 AMBIO").build()).execute().use { response ->
        if(response.code==429 || response.code in 500..599) throw java.io.IOException("Drive temporarily returned HTTP ${response.code}")
        require(response.isSuccessful){"Drive returned HTTP ${response.code}. Check public access and download quota."}
        val type=requireNotNull(response.body).contentType()?.toString().orEmpty().lowercase()
        val prefix=response.peekBody(512).string().trimStart().lowercase()
        if(type.contains("text/html")||prefix.startsWith("<!doctype html")||prefix.startsWith("<html")) {
          val page=response.peekBody(1024*1024+1).string()
          target=PublicDriveConfirmation.next(response.request.url.toString(),page,link)
            ?:error("Drive returned a web page. Set the file to Anyone with the link; sign-in, disabled downloads and quota pages cannot be streamed.")
        } else {
          require(type.startsWith("video/")||type.startsWith("audio/")||type.contains("octet-stream")||response.header("Content-Disposition")!=null){"Drive did not return a media file"}
          val range=response.header("Content-Range")
          if(response.code==206)require(range?.startsWith("bytes 0-")==true){"Drive returned an invalid byte range"}
          val direct=response.request.url.toString()
          val disposition=response.header("Content-Disposition").orEmpty()
          val name=Regex("filename=\"([^\"]+)\"").find(disposition)?.groupValues?.get(1)?.take(200)?:"Public Drive video"
          return direct to name
        }
      }
    }
    error("Drive confirmation did not finish. Try opening the public file in your browser.")
  }
}

