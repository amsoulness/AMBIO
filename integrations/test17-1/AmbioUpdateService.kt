package echo.music.iad1tya.ui.musicdesign
import android.content.Context
import echo.music.iad1tya.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class AmbioUpdateException(val statusCode:Int?,message:String):java.io.IOException(message)
data class UpdateHttpResult(val code:Int,val body:String)
fun interface UpdateTransport {fun get(url:String,noCache:Boolean):UpdateHttpResult}
class GitHubUpdateTransport:UpdateTransport {
 override fun get(url:String,noCache:Boolean):UpdateHttpResult {
  val c=URL(url).openConnection() as HttpURLConnection
  c.connectTimeout=10000;c.readTimeout=15000;c.setRequestProperty("User-Agent","AMBIO/${BuildConfig.VERSION_NAME}")
  c.setRequestProperty("Accept",if(url.startsWith("https://api.github.com/"))"application/vnd.github+json" else "text/plain")
  if(noCache){c.useCaches=false;c.setRequestProperty("Cache-Control","no-cache");c.setRequestProperty("Pragma","no-cache")}
  return try {val code=c.responseCode;UpdateHttpResult(code,if(code==200)c.inputStream.bufferedReader().use {it.readText()} else "")}finally{c.disconnect()}
 }
}
class AmbioReleaseRepository(private val transport:UpdateTransport=GitHubUpdateTransport()) {
 companion object {
  const val RELEASES="https://api.github.com/repos/amsoulness/AMBIO/releases?per_page=25"
  const val LEGACY_FEED="https://raw.githubusercontent.com/amsoulness/AMBIO/main/updates/android.json"
  const val CONTROL_CONFIG="https://ambio-master-control.vercel.app/api/control-config"
  private val hash=Regex("[a-fA-F0-9]{64}")
 }
 private fun read(url:String,manual:Boolean):String {
  val r=transport.get(url,manual)
  if(r.code!=200)throw AmbioUpdateException(r.code,AmbioUpdatePolicy.failure(r.code))
  return r.body
 }
 fun parseReleases(body:String):List<AmbioRelease> {
  val array=JSONArray(body)
  return (0 until array.length()).flatMap {i->
   val release=array.getJSONObject(i);val notes=release.optString("body")
   val code=Regex("(?im)^versionCode\\s*:\\s*(\\d+)").find(notes)?.groupValues?.get(1)?.toLongOrNull()
   val assets=release.optJSONArray("assets")?:JSONArray()
   (0 until assets.length()).mapNotNull {j->
    val asset=assets.getJSONObject(j);val url=asset.optString("browser_download_url")
    if(!AmbioUpdatePolicy.isMainApk(url)||asset.optString("state","uploaded")!="uploaded"||asset.optLong("size",0)<=0)null
    else {
     val name=asset.optString("name");val checksum=(0 until assets.length()).map {assets.getJSONObject(it)}.firstOrNull {it.optString("name")=="$name.sha256"}?.optString("browser_download_url").orEmpty()
     val digest=asset.optString("digest").removePrefix("sha256:").takeIf {hash.matches(it)}.orEmpty()
     val bodyHash=Regex("(?im)^(?:Main APK SHA-256|SHA-256|sha256)\\s*:\\s*`?([a-fA-F0-9]{64})").find(notes)?.groupValues?.get(1).orEmpty()
     AmbioRelease(release.optString("tag_name").removePrefix("v").removePrefix("V"),code,url,notes,release.optBoolean("draft"),release.optBoolean("prerelease"),asset.optLong("size"),digest.ifBlank {bodyHash},release.optString("html_url"),checksum)
    }
   }
  }
 }
 fun fetch(current:String,currentCode:Long,includePrereleases:Boolean,manual:Boolean):AmbioRelease {
  val errors=mutableListOf<Exception>()
  for(source in listOf(LEGACY_FEED,CONTROL_CONFIG)) try {
   val json=JSONObject(read(source,true))
   val metadata=if(source==CONTROL_CONFIG) json.optJSONObject("latestRelease") ?: json.optJSONObject("update") ?: json else json
   val version=metadata.optString("versionName")
   val url=metadata.optString("downloadUrl")
   val release=AmbioRelease(version,metadata.optLong("versionCode").takeIf {it>0},url,metadata.optString("changelog"),size=metadata.optLong("size"),sha256=metadata.optString("sha256"),notesUrl=metadata.optString("notesUrl"))
   if(!AmbioVersionComparator.valid(version)||!AmbioUpdatePolicy.isMainApk(url)||release.size<=0||!hash.matches(release.sha256))throw IllegalArgumentException("Incomplete update metadata")
   if(!includePrereleases&&!AmbioVersionComparator.isPrerelease(current)&&AmbioVersionComparator.isPrerelease(version))throw IllegalArgumentException("Prerelease excluded")
   return release
  } catch(error:Exception){errors.add(error)}
  try {
   var release=AmbioUpdatePolicy.select(parseReleases(read(RELEASES,manual)),includePrereleases||AmbioVersionComparator.isPrerelease(current))
    ?:throw AmbioUpdateException(null,"No eligible main AMBIO APK release was found. Open GitHub Releases.")
   if(!hash.matches(release.sha256)&&release.checksumUrl.startsWith("https://github.com/amsoulness/AMBIO/releases/download/")){
    val text=read(release.checksumUrl,manual)
    val digest=Regex("(?im)^([a-fA-F0-9]{64})(?:\\s+[* ]?${Regex.escape(release.url.substringAfterLast('/'))})?\\s*$").find(text.trim())?.groupValues?.get(1)
    if(digest!=null)release=release.copy(sha256=digest.lowercase())
   }
   return release
  } catch(e:Exception) {throw AmbioUpdateException((e as? AmbioUpdateException)?.statusCode,"Update sources failed: ${errors.size} feed errors; ${e.message}")}
 }
}
object AmbioUpdateService {
 fun fetch(c:Context,manual:Boolean=true):AmbioRelease {
  val tests=c.getSharedPreferences("ambio.music.notices",0).getBoolean("prereleases",AmbioVersionComparator.isPrerelease(BuildConfig.VERSION_NAME))
  return AmbioReleaseRepository().fetch(BuildConfig.VERSION_NAME,BuildConfig.VERSION_CODE.toLong(),tests,manual)
 }
 fun json(r:AmbioRelease)=JSONObject().put("versionName",r.version).put("versionCode",r.code?:0).put("downloadUrl",r.url).put("size",r.size).put("sha256",r.sha256).put("notesUrl",r.notesUrl).put("changelog",r.notes).put("warning",r.warning)
}
