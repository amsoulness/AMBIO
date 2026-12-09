package echo.music.iad1tya.ui.musicdesign

import android.content.*
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.PowerManager
import android.provider.Settings
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import echo.music.iad1tya.lyrics.LyricsEntry
import echo.music.iad1tya.lyrics.LyricsUtils
import kotlinx.coroutines.*

/** Music-owned lifecycle. Parsing is off-main; notification callbacks run only on line changes. */
class MusicLiveLyrics(private val context:Context,scope:CoroutineScope,
 private val player:()->Player?,private val offset:()->Long,private val notify:(String?)->Unit):java.io.Closeable {
 private val preferences=context.getSharedPreferences("ambio.music.liveLyrics",Context.MODE_PRIVATE)
 private var screenOn=context.getSystemService(PowerManager::class.java)?.isInteractive!=false
 private var raw:String?=null
 private var lines:List<LyricsEntry> = emptyList()
 private var parseJob:Job?=null
 private val publication=MusicNotificationLineGate()
 private var window:LinearLayout?=null
 private var label:TextView?=null
 private var locked=false
 private var dismissed=false
 private var closed=false
 private val manager=context.getSystemService(WindowManager::class.java)
 private var layout:WindowManager.LayoutParams?=null
 private val screen=object:BroadcastReceiver(){override fun onReceive(c:Context?,i:Intent?){
  screenOn=i?.action!=Intent.ACTION_SCREEN_OFF
  if(!screenOn)detach()
 }}
 private val job=scope.launch(Dispatchers.Main.immediate) {
  while(isActive && !closed) {
   val active=player()?.takeIf {it.isPlaying}
   val enabled=preferences.getBoolean("notification",false)
   val floating=preferences.getBoolean("floating",false)
   val line=if(active!=null && (enabled || (floating && screenOn))) {
    val index=LyricsUtils.findCurrentLineIndex(lines,active.currentPosition+offset())
    lines.getOrNull(index)?.text?.trim()?.takeIf {it.isNotBlank()}
   } else null
   publication.update(line,active!=null,enabled)?.let {publish(it.line)}
   if(floating && screenOn && line!=null && !dismissed && Settings.canDrawOverlays(context))show(line) else detach()
   delay(if(active!=null && (enabled || (floating && screenOn)))250 else 1000)
  }
 }
 init {ContextCompat.registerReceiver(context,screen,IntentFilter().apply {addAction(Intent.ACTION_SCREEN_OFF);addAction(Intent.ACTION_SCREEN_ON)},ContextCompat.RECEIVER_NOT_EXPORTED)}
 fun playbackChanged() {
  if(player()?.isPlaying!=true) {
   detach()
   publication.update(null,false,false)?.let {publish(it.line)}
  }
 }
 fun lyrics(value:String?) {
  if(value==raw)return
  raw=value;lines=emptyList();dismissed=false;parseJob?.cancel()
  parseJob=CoroutineScope(job+Dispatchers.Default).launch {
   val parsed=value?.let(LyricsUtils::parseLyricsCached).orEmpty()
   val timed=parsed.takeIf { !LyricsUtils.isUnsynced(it) }.orEmpty()
   withContext(Dispatchers.Main.immediate){if(raw==value)lines=timed}
  }
 }
 private fun publish(text:String?) { try {notify(text)} catch(error:RuntimeException) {timber.log.Timber.w(error,"Music lyric notification unavailable")} }
 private fun show(text:String) {
  if(window==null) {
   val density=context.resources.displayMetrics.density
   fun dp(v:Int)=(density*v).toInt()
   val row=LinearLayout(context).apply {
    gravity=Gravity.CENTER_VERTICAL;setPadding(dp(14),dp(8),dp(8),dp(8))
    background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(0xEA302735.toInt(),0xEA112A35.toInt())).apply {cornerRadius=dp(30).toFloat();setStroke(dp(1),0x5579D1E4)}
    elevation=dp(8).toFloat()
   }
   val line=TextView(context).apply {setTextColor(android.graphics.Color.WHITE);textSize=14f;maxLines=2;setOnClickListener {openMusic()};contentDescription="Lyrics. Tap to open AMBIO"}
   row.addView(line,LinearLayout.LayoutParams(dp(210),-2));label=line
   row.addView(TextView(context).apply {this.text="↔";setTextColor(0xFFFFD52A.toInt());setPadding(dp(10),dp(8),dp(10),dp(8));contentDescription="Lock or unlock lyric position";setOnClickListener {locked=!locked;alpha=if(locked)0.45f else 1f}})
   row.addView(TextView(context).apply {this.text="×";textSize=22f;setTextColor(android.graphics.Color.WHITE);setPadding(dp(10),dp(8),dp(10),dp(8));contentDescription="Close floating lyrics";setOnClickListener {dismissed=true;detach()}})
   val params=WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT).apply {gravity=Gravity.TOP or Gravity.START;x=dp(16);y=dp(100)}
   var downX=0f;var downY=0f;var oldX=0;var oldY=0
   row.setOnTouchListener {v,event ->
    if(locked)return@setOnTouchListener false
    when(event.actionMasked) {
     MotionEvent.ACTION_DOWN->{downX=event.rawX;downY=event.rawY;oldX=params.x;oldY=params.y;true}
     MotionEvent.ACTION_MOVE->{val bounds=context.resources.displayMetrics;params.x=(oldX+(event.rawX-downX).toInt()).coerceIn(0,(bounds.widthPixels-v.width).coerceAtLeast(0));params.y=(oldY+(event.rawY-downY).toInt()).coerceIn(0,(bounds.heightPixels-v.height).coerceAtLeast(0));runCatching{manager.updateViewLayout(v,params)};true}
     MotionEvent.ACTION_UP->{v.performClick();true}
     else->false
    }
   }
   try {manager.addView(row,params);window=row;layout=params} catch(_:RuntimeException){preferences.edit().putBoolean("floating",false).apply();label=null;return}
  }
  if(label?.text?.toString()!=text)label?.text=text
 }
 private fun openMusic(){context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {intent->
  intent.setClassName(context.packageName,"echo.music.iad1tya.MainActivity");intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);runCatching{context.startActivity(intent)}
 }}
 private fun detach(){window?.let{runCatching{manager.removeView(it)}};window=null;label=null;layout=null}
 override fun close(){closed=true;parseJob?.cancel();job.cancel();runCatching{context.unregisterReceiver(screen)};detach()}
}
