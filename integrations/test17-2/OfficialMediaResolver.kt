package echo.music.iad1tya.podcast

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import echo.music.iad1tya.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

private val Context.mediaDiscovery by preferencesDataStore(name = "official_media_v300")

internal object OfficialMediaResolver {
  private val http = OkHttpClient.Builder().callTimeout(8, TimeUnit.SECONDS).build()
  private val ids = Regex("[a-zA-Z0-9_-]{11}")
  data class Result(val selectedId: String, val rows: List<RankedSource>)

  suspend fun find(context: Context, title: String, artist: String, video: Boolean): Result? = withContext(Dispatchers.IO) {
    val cleanTitle = Originality.cleanTitle(title)
    if (cleanTitle.isBlank()) return@withContext null
    val mode = if (video) "video" else "audio"
    val key = stringPreferencesKey(listOf("v301", mode, Originality.normalize(cleanTitle), Originality.normalize(artist)).joinToString("|"))
    val now = System.currentTimeMillis()
    val store = context.applicationContext.mediaDiscovery
    try {
      val cached = store.data.first()[key]?.let(::JSONObject)
      val json = if (cached != null && now < cached.optLong("until")) cached else {
        val endpoint = BuildConfig.AMBIO_MASTER_API_URL.toHttpUrlOrNull()?.newBuilder()
          ?.addPathSegments("api/resolve-media")?.addQueryParameter("title", cleanTitle)
          ?.addQueryParameter("artist", artist)?.addQueryParameter("mode", mode)?.build() ?: return@withContext null
        val response = suspendCancellableCoroutine<String?> { continuation ->
          val call = http.newCall(Request.Builder().url(endpoint).build())
          continuation.invokeOnCancellation { call.cancel() }
          call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { continuation.resume(null) }
            override fun onResponse(call: Call, response: Response) {
              response.use {
                val body = try { if (it.isSuccessful) it.body.string() else null } catch (_: IOException) { null }
                continuation.resume(body)
              }
            }
          })
        } ?: return@withContext null
        val value = JSONObject(response)
        if (!ids.matches(value.optString("videoId")) || value.optString("mode") != mode) return@withContext null
        value.put("until", now + TimeUnit.DAYS.toMillis(7))
        store.edit { it[key] = value.toString() }
        value
      }
      val selected = json.getString("videoId")
      val list = json.getJSONArray("candidates")
      val rows = (0 until list.length()).mapNotNull { i ->
        val row = list.getJSONObject(i)
        val id = row.optString("videoId").takeIf(ids::matches) ?: return@mapNotNull null
        val provider = when (json.optString("source")) {
          "google_ai" -> "Google AI match"
          "google_rank" -> "Google Search"
          else -> "YouTube catalog"
        }
        RankedSource(SourceHit(SongItem(id,row.getString("title"),listOf(Artist(row.optString("channel"),null)),
          duration=row.optInt("duration").takeIf { it>0 }, thumbnail="https://i.ytimg.com/vi/$id/mqdefault.jpg"),
          provider),row.optInt("confidence").coerceIn(0,100), id == selected)
      }
      Result(selected,rows)
    } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
  }
}
