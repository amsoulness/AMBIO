package echo.music.iad1tya.podcast

import com.music.innertube.NewPipeExtractor
import com.music.innertube.YouTube
import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import echo.music.iad1tya.utils.InnerTubeXResolver
import kotlinx.coroutines.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

internal object MusicSources {
  private data class Instance(val host: String, val piped: Boolean)
  private data class Health(val latency: Long, val retryAt: Long)
  private val servers = listOf(Instance("pipedapi.kavin.rocks",true), Instance("pipedapi.adminforge.de",true),
    Instance("invidious.nerdvpn.de",false), Instance("invidious.tiekoetter.com",false))
  private val health = ConcurrentHashMap<Instance, Health>()
  private val http = OkHttpClient.Builder().callTimeout(3,TimeUnit.SECONDS).build()
  private val idPattern = Regex("[a-zA-Z0-9_-]{11}")

  private suspend fun <T> attempt(block: suspend () -> T?): T? = try { block() }
    catch (e: CancellationException) { throw e } catch (_: Exception) { null }

  private suspend fun <T> pool(piped: Boolean, block: (Instance) -> T?): T? = withContext(Dispatchers.IO) {
    val now = android.os.SystemClock.elapsedRealtime()
    val ready = servers.filter { it.piped == piped && (health[it]?.retryAt ?: 0L) <= now }
      .sortedBy { health[it]?.latency ?: 1000L }
    for (server in ready) {
      ensureActive()
      val start = android.os.SystemClock.elapsedRealtime()
      val result = attempt { runInterruptible { block(server) } }
      val end = android.os.SystemClock.elapsedRealtime()
      health[server] = Health(end - start, if (result == null) end + 30_000L else 0L)
      if (result != null) return@withContext result
    }
    null
  }

  private fun request(server: Instance, path: String, params: Map<String,String> = emptyMap()): String {
    val url = ("https://" + server.host + path).toHttpUrl().newBuilder()
    params.forEach { (key,value) -> url.addQueryParameter(key,value) }
    return http.newCall(Request.Builder().url(url.build()).build()).execute().use {
      check(it.isSuccessful)
      it.body.string()
    }
  }
  fun readable(option: VideoTrackOption): Boolean {
    fun probe(url: String): Boolean {
      val builder = Request.Builder().url(url)
      if (!option.hls) builder.header("Range", "bytes=0-1")
      option.headers.forEach { (name,value) -> builder.header(name,value) }
      return try {
        http.newCall(builder.build()).execute().use { response ->
          if (!response.isSuccessful) return@use false
          if (option.hls) return@use response.peekBody(7).string() == "#EXTM3U"
          val type = response.body.contentType()
          type?.type != "text" && type?.subtype != "json" && response.body.source().request(1)
        }
      } catch (_: java.io.IOException) { false }
    }
    return probe(option.videoUrl) && (option.audioUrl?.let(::probe) ?: option.isMuxed)
  }

  private fun JSONArray?.rows() = (0 until (this?.length() ?: 0)).mapNotNull { this?.optJSONObject(it) }

  private suspend fun searchPool(query: String, piped: Boolean) = pool(piped) { server ->
    val rows = if (piped) JSONObject(request(server,"/search",mapOf("q" to query,"filter" to "videos"))).getJSONArray("items")
      else JSONArray(request(server,"/api/v1/search",mapOf("q" to query,"type" to "video")))
    rows.rows().mapNotNull { row ->
      val id = if (piped) row.optString("url").substringAfter("watch?v=","").substringBefore('&') else row.optString("videoId")
      if (!idPattern.matches(id)) return@mapNotNull null
      val channel = row.optString(if(piped) "uploaderName" else "author")
      val song = SongItem(id, row.getString("title"), listOf(Artist(channel,null)),
        thumbnail = row.optString("thumbnail").ifBlank { "https://i.ytimg.com/vi/$id/mqdefault.jpg" },
        duration = row.optInt(if(piped) "duration" else "lengthSeconds").takeIf { it > 0 },
        musicVideoType = "MUSIC_VIDEO_TYPE_UGC")
      SourceHit(song, if(piped) "Piped" else "Invidious", row.optBoolean(if(piped) "uploaderVerified" else "authorVerified"))
    }
  }.orEmpty()

  suspend fun search(query: String, video: Boolean): List<SourceHit> = withContext(Dispatchers.IO) {
    val results = listOf(
      async { attempt { YouTube.search(query, if(video) YouTube.SearchFilter.FILTER_VIDEO else YouTube.SearchFilter.FILTER_SONG)
        .getOrThrow().items.filterIsInstance<SongItem>().map { SourceHit(it,"YouTube Music") } }.orEmpty() },
      async { attempt { runInterruptible { NewPipeExtractor.searchSongs(query) }.map { SourceHit(it.first,"NewPipe",it.second) } }.orEmpty() },
      async { searchPool(query,true) }, async { searchPool(query,false) })
    results.awaitAll().flatten().groupBy { it.song.id }.values.map { duplicates ->
      duplicates.first().copy(verifiedChannel = duplicates.any { it.verifiedChannel })
    }
  }

  private suspend fun <T> streams(id: String, parse: (JSONObject,Boolean) -> T?): T? {
    if (!idPattern.matches(id)) return null
    for (piped in listOf(true,false)) {
      val found = pool(piped) { server ->
        val json = JSONObject(request(server,(if(piped) "/streams/" else "/api/v1/videos/") + id))
        val returnedId = json.optString("videoId")
        if (returnedId.isNotEmpty() && returnedId != id || json.has("error")) null else parse(json,piped)
      }
      if (found != null) return found
    }
    return null
  }
  private fun JSONObject.streamUrl() = optString("url").takeIf { it.startsWith("https://") }

  suspend fun video(id: String): List<VideoTrackOption> = streams(id) { json,piped ->
    val audio = json.optJSONArray(if (piped) "audioStreams" else "adaptiveFormats").rows()
      .firstNotNullOfOrNull { if (piped || it.optString("type").startsWith("audio/")) it.streamUrl() else null }
    val muxed = json.optJSONArray(if(piped) "videoStreams" else "formatStreams").rows()
    val adaptive = if(piped) emptyList() else json.optJSONArray("adaptiveFormats").rows().filter { it.optString("type").startsWith("video/") }
    (muxed + adaptive).mapNotNull { row ->
      val height = row.optInt("height").takeIf { it > 0 } ?: row.optString(if(piped) "quality" else "qualityLabel").takeWhile(Char::isDigit).toIntOrNull() ?: return@mapNotNull null
      val only = row.optBoolean("videoOnly") || row in adaptive
      if (only && audio == null) return@mapNotNull null
      VideoTrackOption(height.toString()+"p",height,row.streamUrl() ?: return@mapNotNull null, if(only) audio else null,!only)
    }.takeIf { it.isNotEmpty() }
  }.orEmpty()

  internal suspend fun <T:Any> firstMatching(id: String, identity: (T)->String, providers: List<suspend (String)->T?>): T? {
    for (provider in providers) {
      currentCoroutineContext().ensureActive()
      val value = attempt { provider(id) } ?: continue
      if (identity(value) == id) return value
    }
    return null
  }

  suspend fun audio(id: String, maxKbps: Int): InnerTubeXResolver.Extracted? =
    firstMatching<InnerTubeXResolver.Extracted>(id,{ it.videoId },listOf(
      { key -> InnerTubeXResolver.extract(key,maxKbps) },
      { key -> directAudio(key,maxKbps) },
      { key -> withContext(Dispatchers.IO) {
          runInterruptible { NewPipeExtractor.audioFor(key,maxKbps) }?.let { np ->
            InnerTubeXResolver.Extracted(key,np.url,np.kbps,np.mime,null,clientName="NewPipe",profileId="newpipe",headers=emptyMap(),itag=np.itag)
          }
        }
      },
      { key -> publicAudio(key,maxKbps) }
    ))

  internal val clients = with(com.music.innertube.models.YouTubeClient) {
    listOf(WEB_REMIX,ANDROID_VR_NO_AUTH,ANDROID_MUSIC,IOS,TVHTML5_SIMPLY_EMBEDDED_PLAYER,MWEB)
  }

  private suspend fun directAudio(id:String,maxKbps:Int):InnerTubeXResolver.Extracted? {
    for(client in clients) {
      val response = YouTube.player(videoId=id,client=client).getOrNull() ?: continue
      if(response.videoDetails?.videoId != id) continue
      val formats = response.streamingData?.adaptiveFormats.orEmpty().filter { it.mimeType.startsWith("audio/") }
      val format = formats.filter { it.bitrate <= maxKbps * 1000 }.maxByOrNull { it.bitrate } ?: formats.minByOrNull { it.bitrate } ?: continue
      val url = withContext(Dispatchers.IO) { NewPipeExtractor.getStreamUrl(format,id) ?: format.url } ?: continue
      return InnerTubeXResolver.Extracted(id,url,format.bitrate/1000,format.mimeType,null,clientName=client.clientName,
        profileId=client.clientName,headers=mapOf("User-Agent" to client.userAgent),itag=format.itag)
    }
    return null
  }

  private suspend fun publicAudio(id:String,maxKbps:Int): InnerTubeXResolver.Extracted? {
    return streams(id) { json,piped ->
      val rows = json.optJSONArray(if(piped) "audioStreams" else "adaptiveFormats").rows()
      val options = rows.filter { it.streamUrl()!=null && it.optString(if(piped) "mimeType" else "type").startsWith("audio/") }
      val row = options.filter { it.optInt("bitrate") <= maxKbps*1000 }.maxByOrNull { it.optInt("bitrate") } ?: options.minByOrNull { it.optInt("bitrate") }
      row?.let { InnerTubeXResolver.Extracted(id,it.getString("url"),it.optInt("bitrate")/1000,it.optString(if(piped) "mimeType" else "type"),null,
        clientName=if(piped) "Piped" else "Invidious",profileId=if(piped) "piped" else "invidious",headers=emptyMap(),itag=it.optInt("itag")) }
    }
  }
}
