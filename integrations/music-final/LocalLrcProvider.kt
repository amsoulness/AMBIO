package echo.music.iad1tya.lyrics
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

object LocalLrcStore {
 private fun file(c:Context,id:String):File {val name=MessageDigest.getInstance("SHA-256").digest(id.toByteArray()).joinToString(""){"%02x".format(it)};return File(c.filesDir,"music-lrc/$name.lrc")}
 suspend fun save(c:Context,id:String,text:String)=withContext(Dispatchers.IO){require(text.toByteArray().size<=1048576);val f=file(c,id);f.parentFile!!.mkdirs();f.writeText(text)}
 suspend fun read(c:Context,id:String):String?=withContext(Dispatchers.IO){file(c,id).takeIf {it.isFile && it.length()<=1048576}?.readText()?.takeIf {it.isNotBlank()}}
}
class LocalLrcProvider(private val context:Context):LyricsProvider {
 override val name="Local"
 override fun isEnabled(context:Context)=true
 override suspend fun getLyrics(id:String,title:String,artist:String,duration:Int,album:String?):Result<String> = runCatching {LocalLrcStore.read(context,id)?:error("No local .lrc imported")}
 override suspend fun getAllLyrics(id:String,title:String,artist:String,duration:Int,album:String?,callback:(String)->Unit){getLyrics(id,title,artist,duration,album).getOrNull()?.let(callback)}
}
