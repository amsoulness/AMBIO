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
  private var upload:ValueCallback<Array<Uri>>?=null
  private var fullscreen:View?=null
  private var fullscreenCallback:WebChromeClient.CustomViewCallback?=null
  private lateinit var root:FrameLayout
  private lateinit var column:LinearLayout
  private val tick=object:Runnable {
    override fun run() {
      if(!active)return
      if(mode==1) sendState()
      if(mode==2) BrowserRoomBridge.latest.value?.let { packet -> if(packet!=last){last=packet;receive(packet)} }
      main.postDelayed(this,1000)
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
    button(sync,"Follow") { if(!BrowserRoomBridge.connected){status.text="Join a Watch Together room first"}else{mode=2;owner=null;last=null;remoteUrl=null;status.text="Waiting for a room browser host"} }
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
      override fun onPageFinished(view:WebView,url:String) { if(!address.hasFocus())address.setText(url);CookieManager.getInstance().flush() }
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
  private fun sendState() {
    if(!active || mode!=1)return
    val url=web.url?:return
    if(!shareable(url)){status.text="Sign-in and private authorization pages stay local";return}
    web.evaluateJavascript("""(()=>{const v=Array.from(document.querySelectorAll('video')).find(x=>{const r=x.getBoundingClientRect();return r.width>0&&r.height>0&&r.bottom>0&&r.top<innerHeight});return JSON.stringify({u:location.href,y:Math.max(0,scrollY)/Math.max(1,document.documentElement.scrollHeight-innerHeight),t:v&&Number.isFinite(v.currentTime)?v.currentTime:0,p:v?v.paused:true,r:v?v.playbackRate:1,h:!!v})})()""") { result ->
      if(!active||mode!=1)return@evaluateJavascript
      runCatching {
        val body=JSONTokener(result).nextValue() as? String?:return@runCatching
        val data=JSONObject(body)
        if(!shareable(data.getString("u")))return@runCatching
        val now=System.currentTimeMillis()
        if(sentUrl==data.getString("u") && now-urlSentAt<5000)data.put("u","")
        else {sentUrl=data.getString("u");urlSentAt=now}
        data.put("t",kotlin.math.round(data.optDouble("t",0.0)*1000)/1000)
        data.put("y",kotlin.math.round(data.optDouble("y",0.0)*1000)/1000)
        data.put("c",token);data.put("at",now)
        BrowserRoomBridge.publish(data.toString())
        status.text=if(data.optBoolean("h",false)) "Hosting · page, scroll and video" else "Hosting · page and scroll"
      }
    }
  }
  private fun receive(packet:BrowserRoomBridge.Packet) {
    runCatching {
      val data=JSONObject(packet.body)
      if(data.optString("c")==token)return@runCatching
      if(kotlin.math.abs(System.currentTimeMillis()-data.optLong("at",0))>15000)return@runCatching
      if(owner!=null && owner!=packet.sender)return@runCatching
      val url=data.optString("u").takeIf {it.isNotBlank()} ?: remoteUrl ?: return@runCatching
      if(!shareable(url))return@runCatching
      if(owner==null)owner=packet.sender
      remoteUrl=url
      status.text="Following ${packet.sender} · Sign in on this device if needed"
      if(web.url?.substringBefore('#')!=url.substringBefore('#')){web.loadUrl(url);return@runCatching}
      val scroll=data.optDouble("y",0.0).coerceIn(0.0,1.0)
      val base=data.optDouble("t",0.0).coerceIn(0.0,864000.0)
      val paused=data.optBoolean("p",true)
      val rate=data.optDouble("r",1.0).coerceIn(0.25,3.0)
      val latency=if(paused)0.0 else ((System.currentTimeMillis()-data.optLong("at",System.currentTimeMillis())).coerceIn(0,3000)/1000.0)
      if(!scroll.isFinite()||!base.isFinite()||!rate.isFinite())return@runCatching
      web.evaluateJavascript("""(()=>{window.scrollTo(0,$scroll*Math.max(0,document.documentElement.scrollHeight-innerHeight));const v=Array.from(document.querySelectorAll('video')).find(x=>{const r=x.getBoundingClientRect();return r.width>0&&r.height>0&&r.bottom>0&&r.top<innerHeight});if(v&&${data.optBoolean("h",false)}){v.playbackRate=$rate;const t=${base+latency};if(Number.isFinite(v.duration)&&Math.abs(v.currentTime-t)>1.5)v.currentTime=Math.min(t,v.duration);if($paused)v.pause();else v.play().catch(()=>{});}})()""",null)
    }
  }
  @Deprecated("Platform back navigation")
  override fun onBackPressed(){if(fullscreen!=null)web.webChromeClient?.onHideCustomView() else if(web.canGoBack())web.goBack() else super.onBackPressed()}
  @Deprecated("Platform file chooser result")
  override fun onActivityResult(request:Int,result:Int,data:Intent?){super.onActivityResult(request,result,data);if(request==82){upload?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));upload=null}}
  override fun onSaveInstanceState(out:Bundle){web.saveState(out);super.onSaveInstanceState(out)}
  override fun onResume(){super.onResume();web.onResume();active=true;main.post(tick)}
  override fun onPause(){active=false;main.removeCallbacks(tick);web.onPause();CookieManager.getInstance().flush();super.onPause()}
  override fun onDestroy(){active=false;main.removeCallbacksAndMessages(null);upload?.onReceiveValue(null);web.stopLoading();web.destroy();super.onDestroy()}
}
