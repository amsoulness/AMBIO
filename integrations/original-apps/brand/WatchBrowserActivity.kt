package com.aslns.ambientnoise

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.*
import android.widget.*
import app.browser.BrowserRoomBridge
import org.json.JSONObject
import org.json.JSONTokener
import java.net.URLEncoder
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect

/** Experimental shared page/video browser. Authentication remains local to each WebView. */
class WatchBrowserActivity : Activity() {
  private lateinit var web: WebView
  private lateinit var address: EditText
  private lateinit var status: TextView
  private lateinit var progress: ProgressBar
  private val main=Handler(Looper.getMainLooper())
  private val token=UUID.randomUUID().toString().take(8)
  private var mode=0
  private var owner:String?=null
  private var last:BrowserRoomBridge.Packet?=null
  private var active=false
  private var sentUrl:String?=null
  private var urlSentAt=0L
  private var remoteUrl:String?=null
  private val browserScope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
  private val timing=BrowserSyncTiming()
  private var pendingRead=false
  private var forceUrlPending=false
  private var lastLegacy=0L
  private var lastSent=0L
  private var lastPing=0L
  private var pingAt=0L
  private var previousState:BrowserWireState?=null
  private var ownerToken:String?=null
  private var lastSerial=-1
  private var remotePageKey:String?=null
  private var remotePageAt=0L
  private var upload:ValueCallback<Array<Uri>>?=null
  private var fullscreen:View?=null
  private var fullscreenCallback:WebChromeClient.CustomViewCallback?=null
  private lateinit var root:FrameLayout
  private lateinit var column:LinearLayout
  private val tick=object:Runnable {
    override fun run() {
      if(!active)return
      if(mode==1) sendState()
      if(mode==2 && android.os.SystemClock.elapsedRealtime()-lastPing>15000) ping()
      main.postDelayed(this,250)
    }
  }
  override fun onCreate(saved:Bundle?) {
    super.onCreate(saved)
    root=FrameLayout(this)
    column=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setBackgroundColor(Color.rgb(7,11,23));setPadding(8,12,8,8) }
    root.addView(column,FrameLayout.LayoutParams(-1,-1))
    fun row()=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL;column.addView(this,LinearLayout.LayoutParams(-1,-2)) }
    fun button(parent:LinearLayout,text:String,action:()->Unit)=Button(this).apply { this.text=text;isAllCaps=false;minWidth=0;setPadding(10,4,10,4);setOnClickListener {action()};parent.addView(this,LinearLayout.LayoutParams(0,-2,1f)) }
    val navigation=row()
    button(navigation,"Back") { if(web.canGoBack())web.goBack() else finish() }
    button(navigation,"Forward") { if(web.canGoForward())web.goForward() }
    button(navigation,"Refresh") { web.reload() }
    button(navigation,"Close") { finish() }
    address=EditText(this).apply { isSingleLine=true;setTextColor(Color.WHITE);hint="Website or search";setHintTextColor(Color.LTGRAY);inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI;imeOptions=EditorInfo.IME_ACTION_GO }
    column.addView(address,LinearLayout.LayoutParams(-1,-2))
    val sync=row()
    button(sync,"Host") { if(!BrowserRoomBridge.connected){status.text="Join a Watch Together room first"}else{mode=1;owner=null;sentUrl=null;status.text="Hosting page and supported video controls";sendState()} }
    button(sync,"Follow") { if(!BrowserRoomBridge.connected){status.text="Join a Watch Together room first"}else{mode=2;owner=null;ownerToken=null;lastSerial=-1;last=null;remoteUrl=null;timing.reset();status.text="Waiting for a room browser host";ping()} }
    button(sync,"Local") { mode=0;owner=null;status.text="Browsing locally · Each person signs in separately" }
    status=TextView(this).apply { text="Browsing locally · Each person signs in separately";setTextColor(Color.LTGRAY);textSize=12f;setPadding(8,8,8,8) }
    column.addView(status,LinearLayout.LayoutParams(-1,-2))
    progress=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply { max=100 }
    column.addView(progress,LinearLayout.LayoutParams(-1,5))
    web=WebView(this).apply {
      settings.javaScriptEnabled=true
      settings.domStorageEnabled=true
      settings.allowFileAccess=false
      settings.allowContentAccess=false
      settings.mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
      settings.safeBrowsingEnabled=true
      settings.mediaPlaybackRequiresUserGesture=false
      settings.setSupportMultipleWindows(false)
      setBackgroundColor(Color.BLACK)
    }
    CookieManager.getInstance().setAcceptCookie(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(web,true)
    web.webViewClient=object:WebViewClient() {
      override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean {
        return request.url.scheme !in listOf("https","http")
      }
      override fun onPageFinished(view:WebView,url:String) { pendingRead=false; if(!address.hasFocus())address.setText(url);CookieManager.getInstance().flush() }
    }
    web.webChromeClient=object:WebChromeClient() {
      override fun onProgressChanged(view:WebView,value:Int){progress.progress=value;progress.visibility=if(value==100)View.GONE else View.VISIBLE}
      override fun onShowFileChooser(view:WebView,callback:ValueCallback<Array<Uri>>,params:FileChooserParams):Boolean {
        upload?.onReceiveValue(null);upload=callback
        return try { startActivityForResult(params.createIntent(),82);true }catch(e:Exception){upload=null;false}
      }
      override fun onCreateWindow(view:WebView,isDialog:Boolean,isUserGesture:Boolean,resultMsg:android.os.Message):Boolean = false
      override fun onShowCustomView(view:View,callback:CustomViewCallback){fullscreen=view;fullscreenCallback=callback;column.visibility=View.GONE;root.addView(view,FrameLayout.LayoutParams(-1,-1))}
      override fun onHideCustomView(){fullscreen?.let {root.removeView(it)};fullscreen=null;fullscreenCallback?.onCustomViewHidden();fullscreenCallback=null;column.visibility=View.VISIBLE}
    }
    column.addView(web,LinearLayout.LayoutParams(-1,0,1f))
    address.setOnEditorActionListener { _,action,event ->
      if(action==EditorInfo.IME_ACTION_GO || event?.keyCode==KeyEvent.KEYCODE_ENTER){navigate(address.text.toString());true}else false
    }
    setContentView(root)
    browserScope.launch {
      BrowserRoomBridge.latest.collect { packet ->
        if(active && packet!=null && packet!=last){last=packet;receive(packet)}
      }
    }
    if(saved!=null)web.restoreState(saved) else web.loadUrl("https://duckduckgo.com/")
  }
  private fun navigate(raw:String) {
    val text=raw.trim()
    val url=when {text.startsWith("https://")||text.startsWith("http://")->text;!text.contains(' ')&&text.contains('.') -> "https://$text";else -> "https://duckduckgo.com/?q="+URLEncoder.encode(text,"UTF-8")}
    if(valid(url)){address.clearFocus();web.loadUrl(url)}
  }
  private fun valid(url:String):Boolean = runCatching { val u=Uri.parse(url);u.scheme in listOf("https","http")&&!u.host.isNullOrBlank()&&u.userInfo==null&&url.length<1100 }.getOrDefault(false)
  private fun shareable(url:String):Boolean {
    if(!valid(url))return false
    val uri=Uri.parse(url)
    if(uri.path.orEmpty().lowercase().split('/').any {it in setOf("login","signin","oauth","authorize","challenge","password","accounts")})return false
    return uri.queryParameterNames.none {it.lowercase() in setOf("code","token","access_token","id_token","password","secret","session")}
  }
  private fun ping() {
    if(!active || mode!=2)return
    lastPing=android.os.SystemClock.elapsedRealtime();pingAt=System.currentTimeMillis()
    BrowserRoomBridge.publish(JSONObject().put("q",token).put("a",pingAt).put("need",remoteUrl==null).toString())
  }
  private fun sendState(force:Boolean=false) {
    if(force)forceUrlPending=true
    if(!active || mode!=1 || pendingRead)return
    val url=web.url?:return
    if(!shareable(url)){status.text="Sign-in and private authorization pages stay local";return}
    pendingRead=true
    web.evaluateJavascript("""(()=>{const all=Array.from(document.querySelectorAll('video'));const v=all.find(x=>{const r=x.getBoundingClientRect();return r.width>0&&r.height>0&&r.bottom>0&&r.top<innerHeight})||all.find(x=>!x.paused&&!x.ended)||all[0];return JSON.stringify({u:location.href,y:Math.max(0,scrollY)/Math.max(1,document.documentElement.scrollHeight-innerHeight),t:v&&Number.isFinite(v.currentTime)?v.currentTime:0,p:v?v.paused:true,r:v?v.playbackRate:1,h:!!v,at:Date.now()})})()""") { result ->
      pendingRead=false
      if(!active||mode!=1)return@evaluateJavascript
      runCatching {
        val body=JSONTokener(result).nextValue() as? String?:return@runCatching
        val data=JSONObject(body)
        val page=data.getString("u")
        if(!shareable(page))return@runCatching
        val now=System.currentTimeMillis()
        val elapsed=android.os.SystemClock.elapsedRealtime()
        val captured=data.optLong("at",now).takeIf { kotlin.math.abs(now-it)<5000 }?:now
        val state=BrowserWireState(token,captured,data.optDouble("t",0.0).coerceIn(0.0,864000.0),
          data.optDouble("y",0.0).coerceIn(0.0,1.0),data.optBoolean("p",true),data.optDouble("r",1.0).coerceIn(0.25,3.0),data.optBoolean("h",false))
        val old=previousState
        val changed=old==null || old.paused!=state.paused || old.rate!=state.rate || old.video!=state.video ||
          kotlin.math.abs(old.scroll-state.scroll)>0.005 ||
          kotlin.math.abs(state.position-(old.position+if(old.paused)0.0 else (captured-old.at)/1000.0*old.rate))>0.7
        val navigation=sentUrl!=page
        val sendUrl=navigation || force || forceUrlPending
        if(!sendUrl && elapsed-lastSent < if(changed)400L else if(state.paused)2500L else 1000L)return@runCatching
        val compatible=changed || sendUrl || elapsed-lastLegacy>10000
        val message=if(compatible) JSONObject().put("c",token).put("at",captured)
          .put("t",kotlin.math.round(state.position*100)/100).put("y",kotlin.math.round(state.scroll*1000)/1000)
          .put("p",state.paused).put("r",state.rate).put("h",state.video)
          else JSONObject().put("s",BrowserSyncCodec.encode(state))
        message.put("g",(page.hashCode().toLong() and 0xffffffffL).toString(36))
        if(sendUrl){message.put("u",page);sentUrl=page;urlSentAt=now;forceUrlPending=false}
        if(compatible)lastLegacy=elapsed
        BrowserRoomBridge.publish(message.toString())
        previousState=state;lastSent=elapsed
        status.text=if(state.video) "Hosting · page, scroll and video" else "Hosting · page and scroll"
      }
    }
  }
  private fun receive(packet:BrowserRoomBridge.Packet) {
    runCatching {
      val data=JSONObject(packet.body)
      if(mode==1 && data.has("q")) {
        val target=data.optString("q")
        if(target.matches(Regex("[A-Za-z0-9_-]{6,32}"))) {
          BrowserRoomBridge.publish(JSONObject().put("z",target).put("a",data.optLong("a")).put("b",System.currentTimeMillis()).toString())
          if(data.optBoolean("need",false))sendState(true)
        }
        return@runCatching
      }
      if(mode!=2)return@runCatching
      if(data.optString("z")==token && data.optLong("a")==pingAt) {
        if(owner==null || owner==packet.sender)timing.sample(pingAt,data.optLong("b"),System.currentTimeMillis())
        return@runCatching
      }
      if(data.has("s")) {
        val state=BrowserSyncCodec.decode(data.getString("s"))?:return@runCatching
        data.put("c",state.token).put("at",state.at).put("t",state.position).put("y",state.scroll)
          .put("p",state.paused).put("r",state.rate).put("h",state.video)
      }
      if(data.optString("c")==token)return@runCatching
      if(kotlin.math.abs(timing.ageMs(data.optLong("at",0),System.currentTimeMillis()))>20000)return@runCatching
      if(owner!=null && owner!=packet.sender)return@runCatching
      val url=data.optString("u").takeIf {it.isNotBlank()} ?: remoteUrl ?: return@runCatching
      if(!shareable(url))return@runCatching
      if(owner==null)owner=packet.sender
      val session=data.optString("c")
      if(ownerToken!=session){ownerToken=session;lastSerial=-1;remotePageKey=null;remotePageAt=0}
      val pageKey=data.optString("g").takeIf { it.isNotBlank() }
      if(pageKey!=null && pageKey!=remotePageKey) {
        if(data.optString("u").isBlank() || data.optLong("at")<remotePageAt)return@runCatching
        remotePageKey=pageKey;remotePageAt=data.optLong("at");lastSerial=-1
      }
      if(packet.serial>=0 && lastSerial>=0 && ((packet.serial-lastSerial) and 0xffffff) !in 1..0x7fffff)return@runCatching
      lastSerial=packet.serial
      remoteUrl=url
      status.text="Following ${packet.sender} · Sign in on this device if needed"
      if(web.url?.let { !shareable(it) }==true){status.text="Sign in locally, then return to the shared page";return@runCatching}
      if(web.url?.substringBefore('#')!=url.substringBefore('#')){web.loadUrl(url);return@runCatching}
      val scroll=data.optDouble("y",0.0).coerceIn(0.0,1.0)
      val base=data.optDouble("t",0.0).coerceIn(0.0,864000.0)
      val paused=data.optBoolean("p",true)
      val rate=data.optDouble("r",1.0).coerceIn(0.25,3.0)
      val target=timing.target(base,paused,rate,data.optLong("at",System.currentTimeMillis()),System.currentTimeMillis())
      if(!scroll.isFinite()||!base.isFinite()||!rate.isFinite())return@runCatching
      web.evaluateJavascript("""(()=>{window.scrollTo(0,$scroll*Math.max(0,document.documentElement.scrollHeight-innerHeight));const all=Array.from(document.querySelectorAll('video'));const v=all.find(x=>{const r=x.getBoundingClientRect();return r.width>0&&r.height>0&&r.bottom>0&&r.top<innerHeight})||all.find(x=>!x.paused&&!x.ended)||all[0];if(!v||!${data.optBoolean("h",false)})return JSON.stringify({video:false});const t=$target;const d=t-v.currentTime;let lo=0,hi=Number.isFinite(v.duration)?Math.max(0,v.duration-.05):Infinity;if(v.seekable.length){lo=v.seekable.start(v.seekable.length-1);hi=Math.min(hi,v.seekable.end(v.seekable.length-1)-.05)}if(Number.isFinite(t)&&Math.abs(d)>($paused ? 0.12 : 1.2)&&hi>=lo){try{v.currentTime=Math.max(lo,Math.min(t,hi))}catch(e){}}v.playbackRate=(!$paused&&Math.abs(d)>.15&&Math.abs(d)<=1.2)?Math.max(.25,Math.min(3,$rate+Math.sign(d)*.04)):$rate;if(!v.paused&&v.readyState>=2)window.__ambioNeedsTap=false;if($paused)v.pause();else v.play().catch(()=>{window.__ambioNeedsTap=true});return JSON.stringify({video:true,buffering:v.readyState<3,tap:!!window.__ambioNeedsTap,drift:d})})()""") { result ->
        if(!active||mode!=2)return@evaluateJavascript
        runCatching {
          val state=JSONObject(JSONTokener(result).nextValue() as? String?:return@runCatching)
          status.text=when {
            !state.optBoolean("video")->"Following ${packet.sender} · Waiting for page video"
            state.optBoolean("tap")->"Following ${packet.sender} · Tap the video once to allow playback"
            state.optBoolean("buffering")->"Following ${packet.sender} · Video buffering"
            kotlin.math.abs(state.optDouble("drift"))>1.2->"Following ${packet.sender} · Aligning playback"
            else->"Following ${packet.sender} · In sync"
          }
        }
      }
    }
  }
  @Deprecated("Platform back navigation")
  override fun onBackPressed(){if(fullscreen!=null)web.webChromeClient?.onHideCustomView() else if(web.canGoBack())web.goBack() else super.onBackPressed()}
  @Deprecated("Platform file chooser result")
  override fun onActivityResult(request:Int,result:Int,data:Intent?){super.onActivityResult(request,result,data);if(request==82){upload?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));upload=null}}
  override fun onSaveInstanceState(out:Bundle){web.saveState(out);super.onSaveInstanceState(out)}
  override fun onResume(){super.onResume();web.onResume();active=true;main.post(tick);if(mode==2)ping()}
  override fun onPause(){active=false;main.removeCallbacks(tick);web.onPause();CookieManager.getInstance().flush();super.onPause()}
  override fun onDestroy(){active=false;browserScope.cancel();main.removeCallbacksAndMessages(null);upload?.onReceiveValue(null);web.stopLoading();web.destroy();super.onDestroy()}
}
