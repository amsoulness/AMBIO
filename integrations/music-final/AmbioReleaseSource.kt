package echo.music.iad1tya.ui.musicdesign

import android.content.Context
import com.music.echo.installedAppVersion
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Resolves updater metadata from all available sources, preferring the newest valid release. */
internal object AmbioReleaseSource {
  private const val LEGACY_APPLICATION_ID = "com.aslns.ambientnoise"
  private const val LEGACY_FEED_URL = "https://raw.githubusercontent.com/amsoulness/AMBIO/main/updates/android.json"
  private const val FRESH_FEED_URL = "https://raw.githubusercontent.com/amsoulness/AMBIO/main/updates/v1/android.json"
  private const val RELEASES_URL = "https://api.github.com/repos/amsoulness/AMBIO/releases?per_page=20"

  fun latest(context: Context): JSONObject {
    val installed = context.installedAppVersion()
    val expectedApplicationId = context.packageName
    val prefs = context.getSharedPreferences("ambio.music.notices", Context.MODE_PRIVATE)
    val includeTests = AmbioVersionComparator.isPrerelease(installed.name) || prefs.getBoolean("prereleases", false)
    val failures = mutableListOf<Exception>()
    val candidates = mutableListOf<JSONObject>()

    fun attempt(url: String): JSONObject = getJson(url, installed.name)
    fun eligible(value: JSONObject): Boolean {
      val version = value.optString("versionName")
      val code = value.optLong("versionCode", 0)
      val url = value.optString("downloadUrl")
      val pre = value.optBoolean("prerelease", AmbioVersionComparator.isPrerelease(version))
      val appId = value.optString("applicationId", LEGACY_APPLICATION_ID)
      return AmbioVersionComparator.valid(version) && AmbioUpdatePolicy.isMainApk(url) &&
        code > 0 && appId == expectedApplicationId && (includeTests || (!pre && !AmbioVersionComparator.isPrerelease(version)))
    }

    try {
      val feed = attempt(if (expectedApplicationId == LEGACY_APPLICATION_ID) LEGACY_FEED_URL else FRESH_FEED_URL)
      val normalized = normalizeFeed(feed)
      if (eligible(normalized)) candidates += normalized
      failures += IOException("Updater feed has no eligible downloadable AMBIO APK")
    } catch (error: Exception) { failures += error }

    val base = echo.music.iad1tya.BuildConfig.AMBIO_MASTER_API_URL.trim().trimEnd('/')
    if (base.startsWith("https://")) {
      try {
        val current = "?versionName=${java.net.URLEncoder.encode(installed.name, "UTF-8")}&versionCode=${installed.code}"
        val config = attempt("$base/api/control-config$current")
        val release = config.optJSONObject("latestRelease")
        if (release != null) {
          val normalized = normalizeFeed(release).put("applicationId", config.optString("targetApplicationId", release.optString("applicationId", LEGACY_APPLICATION_ID)))
          if (eligible(normalized)) candidates += normalized
        }
        failures += IOException("Master Control returned no eligible AMBIO release")
      } catch (error: Exception) { failures += error }
    }

    try {
      val releases = JSONArray(getText(RELEASES_URL, installed.name))
      val choices = (0 until releases.length()).mapNotNull { index ->
        val release = releases.optJSONObject(index) ?: return@mapNotNull null
        if (release.optBoolean("draft")) return@mapNotNull null
        val tag = release.optString("tag_name")
        if (!AmbioVersionComparator.valid(tag)) return@mapNotNull null
        val assets = release.optJSONArray("assets") ?: return@mapNotNull null
        val apk = (0 until assets.length()).mapNotNull { assets.optJSONObject(it) }.firstOrNull {
          it.optString("state", "uploaded") == "uploaded" && it.optLong("size") > 0 &&
            it.optString("name").endsWith(".apk", true) &&
            AmbioUpdatePolicy.isMainApk(it.optString("browser_download_url"))
        } ?: return@mapNotNull null
        val code = releaseVersionCode(release.optString("body"))
        val declaredApplicationId = Regex("(?im)^application\\s*id\\s*[:=]\\s*([A-Za-z0-9_.]+)\\s*$")
          .find(release.optString("body"))?.groupValues?.getOrNull(1) ?: LEGACY_APPLICATION_ID
        val item = JSONObject()
          .put("versionName", tag.removePrefix("v").removePrefix("V"))
          .put("versionCode", code ?: 0)
          .put("downloadUrl", apk.optString("browser_download_url"))
          .put("size", apk.optLong("size"))
          .put("sha256", apk.optString("digest").removePrefix("sha256:"))
          .put("changelog", release.optString("body"))
          .put("notesUrl", release.optString("html_url"))
          .put("prerelease", release.optBoolean("prerelease"))
          .put("applicationId", declaredApplicationId)
        item.takeIf(::eligible)
      }
      candidates += choices
    } catch (error: Exception) { failures += error }

    return newestForApplication(candidates, expectedApplicationId)
      ?: throw IOException(failures.lastOrNull()?.message ?: "No eligible AMBIO APK release was found")
  }

  internal fun newestForApplication(candidates: Collection<JSONObject>, applicationId: String): JSONObject? =
    newest(candidates.filter { it.optString("applicationId", LEGACY_APPLICATION_ID) == applicationId })

  internal fun newest(candidates: Collection<JSONObject>): JSONObject? = candidates.maxWithOrNull { a, b ->
    AmbioVersionComparator.compare(
      a.optString("versionName"), b.optString("versionName"),
      a.optLong("versionCode"), b.optLong("versionCode")
    )
  }

  internal fun normalizeFeed(feed: JSONObject): JSONObject {
    val version = feed.optString("versionName").removePrefix("v").removePrefix("V")
    val url = feed.optString("downloadUrl")
    require(AmbioVersionComparator.valid(version) && AmbioUpdatePolicy.isMainApk(url)) { "Updater metadata is missing valid AMBIO release details" }
    return JSONObject(feed.toString()).put("versionName", version)
      .put("versionCode", feed.optLong("versionCode", 0))
      .put("downloadUrl", url)
      .put("changelog", feed.optString("changelog", feed.optString("releaseNotes")))
      .put("notesUrl", feed.optString("notesUrl", "https://github.com/amsoulness/AMBIO/releases/tag/v$version"))
  }

  internal fun releaseVersionCode(body: String): Long? =
    Regex("""(?im)^version\s*code\s*[:=·]?\s*(\d+)\s*$""").find(body)?.groupValues?.getOrNull(1)?.toLongOrNull()

  private fun getJson(url: String, version: String): JSONObject = JSONObject(getText(url, version))

  private fun getText(url: String, version: String): String {
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 12_000
    connection.readTimeout = 18_000
    connection.useCaches = false
    connection.setRequestProperty("Accept", if (url.contains("api.github.com")) "application/vnd.github+json" else "application/json")
    connection.setRequestProperty("User-Agent", "AMBIO/$version")
    connection.setRequestProperty("Cache-Control", "no-cache, no-store, max-age=0")
    connection.setRequestProperty("Pragma", "no-cache")
    return try {
      val code = connection.responseCode
      if (code != HttpURLConnection.HTTP_OK) throw IOException("GitHub request failed (HTTP $code); retry or open GitHub Releases")
      connection.inputStream.bufferedReader().use { it.readText() }
    } finally { connection.disconnect() }
  }
}
