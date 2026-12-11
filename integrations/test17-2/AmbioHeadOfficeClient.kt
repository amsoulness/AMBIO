package com.music.echo

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.datastore.preferences.core.edit
import echo.music.iad1tya.constants.ListenTogetherServerUrlKey
import echo.music.iad1tya.utils.dataStore
import echo.music.iad1tya.utils.get
import echo.music.iad1tya.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.security.MessageDigest
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/** Public, credential-free client for anonymous usage and public remote config. */
object AmbioHeadOfficeClient : Application.ActivityLifecycleCallbacks {
  private const val PREFS = "ambio_head_office"
  private const val ENABLED = "share_usage"
  private const val INSTALL_ID = "ambio_anon_install_id"
  private val worker = Executors.newSingleThreadExecutor()
  private val main = Handler(Looper.getMainLooper())
  @Volatile private var app: Application? = null
  @Volatile private var foreground = 0
  @Volatile private var playing = false
  @Volatile private var listenRoom = ""
  @Volatile private var watchRoom = ""
  @Volatile private var activeSurface = "hub"
  @Volatile private var lastHeartbeatAt = 0L
  private val _announcement = MutableStateFlow<JSONObject?>(null)
  val announcement: StateFlow<JSONObject?> = _announcement.asStateFlow()
  private val _remoteConfig = MutableStateFlow<JSONObject?>(null)
  val remoteConfig: StateFlow<JSONObject?> = _remoteConfig.asStateFlow()
  private var periodic: Runnable? = null
  private const val CONFIG_POLL_INTERVAL_MS = 15_000L

  fun start(application: Application) {
    app = application
    application.registerActivityLifecycleCallbacks(this)
    application.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("public_config", null)?.let { cached ->
      runCatching { JSONObject(cached).let { config -> _remoteConfig.value=config; applyRemoteFlags(application, config.optJSONObject("flags")); config.optJSONArray("announcements")?.let { items -> _announcement.value=(0 until items.length()).mapNotNull { items.optJSONObject(it) }.firstOrNull { it.optBoolean("enabled", it.optBoolean("active")) } } } }
    }
    if (baseUrl().isNotBlank()) worker.execute { pollConfig(application); if (enabled(application)) heartbeat(application, "hub") }
  }

  fun setEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(ENABLED, enabled).apply()
    if (baseUrl().isNotBlank()) worker.execute { pollConfig(context.applicationContext); if (enabled) heartbeat(context.applicationContext, "hub") }
  }

  fun setPlayback(isPlaying: Boolean) { playing = isPlaying }

  fun setSurface(surface: String) { activeSurface = surface }

  fun setRoom(kind: String, roomCode: String?) {
    val fingerprint = roomCode?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
      MessageDigest.getInstance("SHA-256").digest("${kind}:${installId(app ?: return)}:$raw".toByteArray()).joinToString("") { "%02x".format(it) }
    }.orEmpty()
    if (kind == "listen") {
      listenRoom = fingerprint
      if (fingerprint.isNotEmpty()) activeSurface = "listen_together"
      else if (activeSurface == "listen_together") activeSurface = "music"
    }
    if (kind == "watch") watchRoom = fingerprint
    app?.let { context -> if (foreground > 0 && enabled(context) && baseUrl().isNotBlank()) worker.execute { heartbeat(context, activeSurface) } }
  }

  fun recordCrash(context: Context) {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    prefs.edit().putInt("pending_crashes", (prefs.getInt("pending_crashes", 0) + 1).coerceAtMost(100)).apply()
  }

  private fun enabled(context: Context) = shouldSendTelemetry(
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ENABLED, true),
    baseUrl(),
  )
  private fun baseUrl() = BuildConfig.AMBIO_MASTER_API_URL.trim().trimEnd('/')

  private fun installId(context: Context): String {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    prefs.getString(INSTALL_ID, null)?.let { return it }
    val id = UUID.randomUUID().toString()
    prefs.edit().putString(INSTALL_ID, id).apply()
    return id
  }

  private fun request(path: String, body: JSONObject? = null): String {
    val connection = (URL(baseUrl() + path).openConnection() as HttpURLConnection).apply {
      connectTimeout = 5000
      readTimeout = 5000
      useCaches = false
      setRequestProperty("Accept", "application/json")
      setRequestProperty("Cache-Control", "no-store, max-age=0")
      setRequestProperty("Pragma", "no-cache")
      if (body != null) { requestMethod = "POST"; doOutput = true; setRequestProperty("Content-Type", "application/json") }
    }
    if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
    val code = connection.responseCode
    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
    val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    connection.disconnect()
    if (code !in 200..299) throw java.io.IOException("HTTP $code")
    return text
  }

  private fun heartbeat(context: Context, surface: String) {
    if (!enabled(context) || baseUrl().isBlank()) return
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val crashes = prefs.getInt("pending_crashes", 0)
    val payload = JSONObject()
      .put("installId", installId(context))
      .put("versionName", BuildConfig.VERSION_NAME)
      .put("appVersion", BuildConfig.VERSION_NAME)
      .put("versionCode", BuildConfig.VERSION_CODE)
      .put("androidApi", android.os.Build.VERSION.SDK_INT)
      .put("deviceModel", android.os.Build.MODEL.orEmpty().filter { it.isLetterOrDigit() || it in " ._-" }.take(80))
      .put("activeSurface", if (surface == "hub") activeSurface else surface)
      .put("isPlaying", playing)
      .put("active", foreground > 0)
      .put("offline", foreground == 0)
      .put("listening", playing)
      .put("homeHubActive", activeSurface == "hub")
      .put("inListenRoom", listenRoom.isNotEmpty())
      .put("inWatchRoom", watchRoom.isNotEmpty())
      .put("listenRoomKey", listenRoom)
      .put("watchRoomKey", watchRoom)
      .put("recentErrorCount", crashes)
      .put("errorType", if (crashes > 0) "crash" else "")
      .put("timestamp", System.currentTimeMillis())
    runCatching { request("/api/telemetry", payload).also { prefs.edit().putInt("pending_crashes", 0).apply(); lastHeartbeatAt=System.currentTimeMillis() } }
  }

  private fun pollConfig(context: Context) {
    // Public control configuration is not analytics: keep announcement, shutdown,
    // and feature controls available even when the user opts out of telemetry.
    if (baseUrl().isBlank()) return
    runCatching {
      val json = request("/api/control-config")
      JSONObject(json).let { value ->
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("public_config", value.toString()).apply()
        _remoteConfig.value = value
        applyRemoteFlags(context, value.optJSONObject("flags"))
        val items = value.optJSONArray("announcements") ?: JSONArray()
        _announcement.value = (0 until items.length()).mapNotNull { items.optJSONObject(it) }.firstOrNull { it.optBoolean("enabled", it.optBoolean("active")) }
      }
    }
  }

  private fun applyRemoteFlags(context: Context, flags: JSONObject?) {
    if (flags == null) return
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    flags.optString("animeThemeDefault").takeIf { it in setOf("Off", "Subtle", "Everywhere") }?.let { theme ->
      context.getSharedPreferences("ambio.music.anime", Context.MODE_PRIVATE).edit().putString("intensity", theme).apply()
    }
    if (flags.has("updaterPrereleaseEnabled")) {
      context.getSharedPreferences("ambio.music.notices", Context.MODE_PRIVATE).edit().putBoolean("prereleases", flags.optBoolean("updaterPrereleaseEnabled")).apply()
    }
    if (flags.has("lyricsAutoBestWordSync")) {
      prefs.edit().putBoolean("remote_lyrics_auto_best_word_sync", flags.optBoolean("lyricsAutoBestWordSync")).apply()
    }
    if (flags.has("listenTogetherServerOverride")) {
      val requested = flags.optString("listenTogetherServerOverride").trim()
      runCatching {
        runBlocking {
          val previous = prefs.getString("listen_server_before_remote_override", null)
          if (requested.startsWith("wss://")) {
            if (previous == null) prefs.edit().putString("listen_server_before_remote_override", context.dataStore.get(ListenTogetherServerUrlKey, echo.music.iad1tya.listentogether.ListenTogetherServers.defaultServerUrl)).apply()
            context.dataStore.edit { it[ListenTogetherServerUrlKey] = requested }
          } else if (previous != null) {
            context.dataStore.edit { it[ListenTogetherServerUrlKey] = previous }
            prefs.edit().remove("listen_server_before_remote_override").apply()
          }
        }
      }
    }
  }

  override fun onActivityResumed(activity: Activity) {
    foreground++
    val context = activity.applicationContext
    val surface = when {
      activity.javaClass.name.contains("Syncplay", true) -> "watch_together"
      activity.javaClass.name.contains("ListenTogether", true) -> "listen_together"
      activity.javaClass.name.contains("MainActivity", true) -> "music"
      else -> "hub"
    }
    setSurface(surface)
    if (surface == "watch_together") {
      val roomCode = activity.intent?.extras?.keySet()?.firstOrNull { it.contains("room", true) }?.let { activity.intent?.getStringExtra(it) }
      setRoom("watch", roomCode)
    } else setRoom("watch", null)
    if (baseUrl().isNotBlank()) worker.execute { pollConfig(context); if (enabled(context)) heartbeat(context, surface) }
    if (periodic == null) {
      periodic = object : Runnable {
        override fun run() {
          val application = app ?: return
          if (foreground > 0 && baseUrl().isNotBlank()) worker.execute { pollConfig(application); if (enabled(application) && System.currentTimeMillis()-lastHeartbeatAt>=5*60_000L) heartbeat(application, surface) }
          main.postDelayed(this, CONFIG_POLL_INTERVAL_MS)
        }
      }
      main.postDelayed(periodic!!, CONFIG_POLL_INTERVAL_MS)
    }
  }
  override fun onActivityPaused(activity: Activity) { foreground = (foreground - 1).coerceAtLeast(0) }
  override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
  override fun onActivityStarted(activity: Activity) = Unit
  override fun onActivityStopped(activity: Activity) = Unit
  override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
  override fun onActivityDestroyed(activity: Activity) = Unit
}

internal fun shouldSendTelemetry(consentEnabled: Boolean, configuredApiUrl: String): Boolean =
  consentEnabled && configuredApiUrl.isNotBlank()

internal fun shouldShowRemoteAnnouncement(active: Boolean, id: String, lastDismissedId: String, showEveryTime: Boolean, sessionDismissedId: String = ""): Boolean =
  active && id.isNotBlank() && if (showEveryTime) sessionDismissedId != id else lastDismissedId != id
