package echo.music.iad1tya.ui.screens.podcast

import android.content.Intent
import android.net.Uri
import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

internal class EmbeddedControls {
  var view: WebView? = null
  var pausedByUser: Boolean = false
    private set
  fun play(playing:Boolean) {
    pausedByUser = !playing
    command(if(playing) "playVideo()" else "pauseVideo()")
  }
  fun resumeAfterLifecycle() { if (!pausedByUser) command("playVideo()") }
  fun seek(ms:Long) { command("seekTo("+ms.coerceAtLeast(0)/1000.0+",true)") }
  fun speed(rate:Float) { command("setPlaybackRate("+rate+")") }
  private fun command(action:String) { view?.evaluateJavascript("window.player && player."+action,null) }
}

/** Use the publisher's embedded player when the native media server declines playback. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun OfficialVideoPlayer(
  id: String, startPosition: Long, controls: EmbeddedControls, zoom:Boolean, onProgress: (Boolean,Long,Long) -> Unit,
  onUnavailable: () -> Unit,
) {
  val context = LocalContext.current
  val owner = LocalLifecycleOwner.current
  val progress by rememberUpdatedState(onProgress)
  val unavailable by rememberUpdatedState(onUnavailable)
  val web = remember(id) {
    require(Regex("[a-zA-Z0-9_-]{11}").matches(id))
    val origin = "https://${context.packageName}/"
    WebView(context).apply {
      setBackgroundColor(android.graphics.Color.BLACK)
      webChromeClient=android.webkit.WebChromeClient()
      settings.javaScriptEnabled = true
      settings.allowFileAccess = false
      settings.allowContentAccess = false
      settings.domStorageEnabled = true
      settings.mediaPlaybackRequiresUserGesture = false
      webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
          request.isForMainFrame
      }
      val start = (startPosition / 1000).coerceAtLeast(0)
      loadDataWithBaseURL(origin, """
        <!doctype html><meta name="viewport" content="width=device-width,initial-scale=1">
        <style>html,body{margin:0;width:100vw;height:100vh;background:#000}iframe,#player{display:block;width:100vw;height:100vh;border:0}</style>
        <div id="player"></div><script>
        var player, failed=false;
        function onYouTubeIframeAPIReady(){
          player=new YT.Player('player',{width:'100%',height:'100%',videoId:'$id',
            playerVars:{controls:0,playsinline:1,start:$start,origin:location.origin},
            events:{onReady:function(e){e.target.playVideo()},onError:function(){failed=true}}});
        }
        </script><script src="https://www.youtube.com/iframe_api"></script>
      """.trimIndent(), "text/html", "UTF-8", null)
    }
  }
  val watchdog = remember(web) { VideoPlaybackWatchdog() }
  DisposableEffect(web,owner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_PAUSE) {
        web.evaluateJavascript("window.player && player.pauseVideo && player.pauseVideo()", null)
        web.onPause()
      } else if (event == Lifecycle.Event.ON_RESUME) {
        web.onResume()
        controls.resumeAfterLifecycle()
      }
    }
    owner.lifecycle.addObserver(observer)
    onDispose { owner.lifecycle.removeObserver(observer) }
  }
  DisposableEffect(web,controls) {
    controls.view=web
    onDispose { if(controls.view===web)controls.view=null }
  }
  LaunchedEffect(web) {
    var started=false
    var finished=false
    var ticks=0
    var uninitializedTicksAfterStart = 0
    while (!finished) {
      if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
        web.evaluateJavascript("window.failed ? [-2,0,0] : (window.player && player.getPlayerState ? [player.getPlayerState(),Math.floor(player.getCurrentTime()*1000),Math.floor(player.getDuration()*1000)] : [-1,0,0])") { result ->
          val row=runCatching { org.json.JSONArray(result) }.getOrNull()
          val state=row?.optInt(0,-1) ?: -1
          if(state == 1 || state == 2 || state == 3) {
            started=true
            uninitializedTicksAfterStart = 0
            val position=row!!.optLong(1)
            val activelyPlaying = state == 1 || (state == 3 && !controls.pausedByUser)
            if (watchdog.update(activelyPlaying,position,android.os.SystemClock.elapsedRealtime())) {
              finished=true
              web.evaluateJavascript("window.player && player.pauseVideo && player.pauseVideo()", null)
              unavailable()
            } else {
              progress(activelyPlaying,position,row.optLong(2))
              if (state == 2 && !controls.pausedByUser) controls.resumeAfterLifecycle()
            }
          } else if(shouldExitEmbeddedPlayer(state, started, 0)) {
            // A completed/failed iframe otherwise leaves the WebView surface black while
            // the app's native player remains paused underneath it.
            finished=true
            unavailable()
          } else if (state == -1 && ++uninitializedTicksAfterStart >= 3 &&
            shouldExitEmbeddedPlayer(state, started, uninitializedTicksAfterStart)) {
            // The iframe can lose its player after playback began (for example after a
            // WebView renderer reset). Do not leave a permanently black surface mounted.
            finished=true
            unavailable()
          }
        }
        if(!started && ++ticks>=45) { finished=true; unavailable() }
      }
      delay(400)
    }
  }
  AndroidView(factory={web},modifier=Modifier.fillMaxSize(),update={
    val scale=if(zoom)1.14f else 1f
    it.scaleX=scale
    it.scaleY=scale
  },onRelease={it.stopLoading();it.destroy()})
}
