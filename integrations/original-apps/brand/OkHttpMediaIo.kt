package app.player.kite

import io.github.yuroyami.kiteplayer.MediaIo
import io.github.yuroyami.kiteplayer.PlaybackWarning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit

/** Use Android's IPv4/IPv6-capable OkHttp transport for native-player byte reads. */
internal class OkHttpMediaIo private constructor(private val url:String):MediaIo {
  private var response:Response?=null
  private var input:InputStream?=null
  private var position=0L
  private var length:Long?=null
  private var ranges=false
  @Volatile private var closed=false
  override val size:Long? get()=length
  override val seekable:Boolean get()=ranges
  private fun openAt(at:Long) {
    if(closed)throw IOException("Media reader is closed")
    response?.close();response=null;input=null
    if(length!=null && at==length){position=at;return}
    val r=client.newCall(Request.Builder().url(url).header("Range","bytes=$at-")
      .header("Accept-Encoding","identity").header("User-Agent","Mozilla/5.0 AMBIO").build()).execute()
    try {
      if(!r.isSuccessful)throw IOException("Video server returned HTTP ${r.code}")
      val range=r.header("Content-Range")?.let { Regex("bytes (\\d+)-(\\d+)/(\\d+|\\*)").matchEntire(it) }
      if(r.code==206 && (range==null || range.groupValues[1].toLong()!=at))throw IOException("Video server returned an invalid byte range")
      if(at>0 && r.code!=206)throw IOException("This video server does not support seeking")
      if(r.body.contentType()?.toString().orEmpty().contains("text/html",true))throw IOException("The video host returned a web page; check file access")
      length=range?.groupValues?.get(3)?.toLongOrNull() ?: r.body.contentLength().takeIf { it>=0 }?.let { at+it }
      ranges=r.code==206 || r.header("Accept-Ranges").equals("bytes",true)
      position=at;response=r;input=r.body.byteStream()
    } catch(e:Exception){r.close();throw e}
  }
  override suspend fun read(into:ByteArray,offset:Int,length:Int):Int = withContext(Dispatchers.IO) {
    if(closed)throw IOException("Media reader is closed")
    if(length==0)return@withContext 0
    if(this@OkHttpMediaIo.length==position)return@withContext -1
    var count:Int
    try { count=input?.read(into,offset,length) ?: -1 }
    catch(e:IOException){if(closed)throw e;openAt(position);count=input?.read(into,offset,length) ?: -1}
    if(count>0)position+=count
    count
  }
  override suspend fun seek(position:Long) { require(position>=0);withContext(Dispatchers.IO){openAt(position)} }
  override fun close(){closed=true;response?.close();response=null;input=null}
  override fun setWarningSink(sink:(PlaybackWarning)->Unit) { }
  companion object {
    private val client=OkHttpClient.Builder().connectTimeout(20,TimeUnit.SECONDS).readTimeout(30,TimeUnit.SECONDS).retryOnConnectionFailure(true).build()
    suspend fun open(url:String):OkHttpMediaIo = withContext(Dispatchers.IO){OkHttpMediaIo(url).apply {openAt(0)}}
  }
}
