package com.music.echo

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Base64
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import echo.music.iad1tya.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.Executors

object BugReporter : SensorEventListener {
  private val worker = Executors.newSingleThreadExecutor()
  private val main = Handler(Looper.getMainLooper())
  private var host = WeakReference<Activity>(null)
  private var sheet: Dialog? = null
  private var replyDialog: AlertDialog? = null
  private var lastShake = 0L
  private var firstPeak = 0L
  private fun prefs(ctx: Context) = ctx.getSharedPreferences("ambio_support", Context.MODE_PRIVATE)
  private fun client(ctx: Context): String = synchronized(this) {
    prefs(ctx).getString("client", null) ?: UUID.randomUUID().toString().also {
      prefs(ctx).edit().putString("client", it).apply()
    }
  }
  fun resume(activity: Activity) {
    host = WeakReference(activity)
    val manager = activity.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    manager.unregisterListener(this)
    if (prefs(activity).getBoolean("shake", true)) manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
      manager.registerListener(this,it,SensorManager.SENSOR_DELAY_UI)
    }
  }
  fun pause(activity: Activity) {
    if (host.get() !== activity) return
    (activity.getSystemService(Context.SENSOR_SERVICE) as SensorManager).unregisterListener(this)
    host.clear()
    sheet?.dismiss()
    replyDialog?.dismiss()
    firstPeak = 0
  }
  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
  override fun onSensorChanged(event: SensorEvent) {
    val peak = event.values.let { v -> v[0]*v[0] + v[1]*v[1] + v[2]*v[2] }
    val now = SystemClock.elapsedRealtime()
    if (peak < 2.8 * 2.8 * 9.81 * 9.81 || now-lastShake < 2500) return
    if (now-firstPeak in 100..700) {
      lastShake=now
      firstPeak=0
      host.get()?.let { open(it, automaticSnapshot=true) }
    } else if (now-firstPeak>700) firstPeak=now
  }
  fun shake(ctx: Context) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.aslns.online/buymeashake"))) }
      .onFailure { Toast.makeText(ctx,"No browser available",Toast.LENGTH_SHORT).show() }
  }
  private fun api(path: String, body: JSONObject?=null): JSONObject {
    val url=URL(BuildConfig.AMBIO_MASTER_API_URL.trimEnd('/')+path)
    val con=url.openConnection() as HttpURLConnection
    try {
      con.connectTimeout=5000
      con.readTimeout=8000
      con.useCaches=false
      if (body!=null) {
        con.requestMethod="POST"
        con.doOutput=true
        con.setRequestProperty("Content-Type","application/json")
        con.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
      }
      check(con.responseCode in 200..299) { "HTTP "+con.responseCode }
      return con.inputStream.bufferedReader().use { JSONObject(it.readText()) }
    } finally { con.disconnect() }
  }
  private fun read(ctx: Context)=api("/api/bug-reports/replies?clientId="+client(ctx)).getJSONArray("reports")
  fun poll(ctx: Context) {
    if (!prefs(ctx).getBoolean("submitted",false)) return
    val rows=runCatching { read(ctx) }.getOrNull() ?: return
    main.post {
      val activity=host.get() ?: return@post
      if (sheet!=null || replyDialog!=null || activity.isFinishing) return@post
      for(i in 0 until rows.length()) {
        val replies=rows.getJSONObject(i).getJSONArray("replies")
        for(j in 0 until replies.length()) {
          val row=replies.getJSONObject(j)
          val key="seen_"+row.getString("id")
          if(prefs(ctx).getBoolean(key,false)) continue
          replyDialog=AlertDialog.Builder(activity).setTitle("Developer reply · "+row.getString("status"))
            .setMessage(row.getString("message")).setPositiveButton("Got it"){_,_->prefs(ctx).edit().putBoolean(key,true).apply()}
            .setCancelable(false).create().apply { setOnDismissListener { replyDialog=null };show() }
          return@post
        }
      }
    }
  }
  private fun capture(activity: Activity): Bitmap {
    val view=activity.window.decorView
    require(view.width>0 && view.height>0)
    val scale=minOf(1f,760f/maxOf(view.width,view.height))
    val bitmap=Bitmap.createBitmap((view.width*scale).toInt().coerceAtLeast(1),(view.height*scale).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
    val canvas=Canvas(bitmap)
    canvas.scale(scale,scale)
    view.draw(canvas)
    return bitmap
  }
  fun open(ctx: Context,screen: String?=null,track: String?=null,automaticSnapshot:Boolean=false) {
    val activity=host.get() ?: ctx as? Activity ?: return
    if(activity.isFinishing || activity.isDestroyed || sheet!=null) return
    val automaticImage=if(automaticSnapshot)runCatching { capture(activity) }.getOrNull() else null
    val themed=android.view.ContextThemeWrapper(activity,android.R.style.Theme_Material_Dialog_Alert)
    val dialog=Dialog(themed)
    sheet=dialog
    dialog.setOnDismissListener { sheet=null }
    val box=LinearLayout(themed).apply {
      orientation=LinearLayout.VERTICAL
      setPadding(28,24,28,20)
      setBackgroundColor(0xFF10111A.toInt())
    }
    val scroll=ScrollView(themed).apply { addView(box) }
    fun label(value:String)=TextView(themed).apply {
      text=value;setTextColor(-1);textSize=15f;setPadding(0,8,0,8);box.addView(this)
    }
    fun button(value:String,action:()->Unit)=Button(themed).apply { text=value;setOnClickListener { action() };box.addView(this) }
    TextView(themed).apply { text="AMBIO  /  SUPPORT";setTextColor(0xFFFF5BB7.toInt());textSize=12f;letterSpacing=.12f;box.addView(this) }
    TextView(themed).apply { text="Report a bug";setTextColor(-1);textSize=26f;setPadding(0,10,0,2);box.addView(this) }
    TextView(themed).apply {
      text=if(automaticSnapshot) "This screen and device details are attached to help reproduce the issue." else "Tell us what happened and we will take a look."
      setTextColor(0xFFBFC2D1.toInt());textSize=14f;box.addView(this)
    }
    val location=screen ?: activity.javaClass.simpleName.take(120)
    label("Screen - "+location)
    val category=Spinner(themed).apply {
      adapter=ArrayAdapter(themed,android.R.layout.simple_spinner_dropdown_item,listOf("Playback","Video","Lyrics","Rooms","Interface","Other"))
      box.addView(this)
    }
    val input=EditText(themed).apply { hint="What happened?";minLines=2;box.addView(this) }
    val snap=CheckBox(themed).apply {
      text="Attach screen image";isChecked=automaticSnapshot;isEnabled=!automaticSnapshot
      setTextColor(0xFFE9EAF2.toInt());box.addView(this)
    }
    val automaticLogs=automaticSnapshot
    if(automaticSnapshot) label("Device - "+Build.MANUFACTURER+" "+Build.MODEL+" - Android "+Build.VERSION.RELEASE)
    val shake=CheckBox(themed).apply { text="Shake to report";isChecked=prefs(activity).getBoolean("shake",true);box.addView(this) }
    shake.setOnCheckedChangeListener { _,value -> prefs(activity).edit().putBoolean("shake",value).apply();resume(activity) }
    val status=label("")
    var sending=false
    button("Send report") {
      if (!sending) {
        val message=input.text.toString().trim()
        if(message.length !in 1..4000) status.text="Enter a message of up to 4,000 characters."
        else {
          val image=automaticImage ?: if(snap.isChecked)runCatching{capture(activity)}.getOrNull() else null
          val data=JSONObject().put("clientId",client(activity)).put("message",message).put("category",category.selectedItem.toString())
            .put("appVersion",activity.installedAppVersion().name).put("versionCode",activity.installedAppVersion().code)
            .put("androidVersion",Build.VERSION.RELEASE).put("deviceModel",Build.MODEL.take(100))
            .put("screenName",location).put("currentTrackContext",listOfNotNull(track,if(automaticLogs) "shake_report=true; device="+Build.MANUFACTURER+" "+Build.MODEL+"; android="+Build.VERSION.RELEASE+"; sdk="+Build.VERSION.SDK_INT else null).joinToString(" · ").take(400))
          status.text="Sending…";sending=true
          worker.execute {
            val result=runCatching {
              image?.let { bitmap ->
                try {
                  val out=ByteArrayOutputStream()
                  bitmap.compress(Bitmap.CompressFormat.JPEG,65,out)
                  check(out.size()<=250*1024) { "Preview is too large" }
                  data.put("screenshotBase64",Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP))
                } finally { bitmap.recycle() }
              }
              api("/api/bug-reports",data)
            }
            if(result.isSuccess)prefs(activity).edit().putBoolean("submitted",true).apply()
            main.post { sending=false;if(dialog.isShowing) { status.text=result.fold({"Report sent"},{"Failed · "+it.message});if(result.isSuccess)input.setText("") } }
          }
        }
      }
    }
    button("My reports & replies") {
      status.text="Loading…"
      worker.execute {
        val result=runCatching {
          val rows=read(activity)
          (0 until rows.length()).joinToString("\n\n") { i->
            val row=rows.getJSONObject(i)
            val replies=row.getJSONArray("replies")
            buildString {
              append(row.getString("status")+" · "+row.getString("message"))
              for(j in 0 until replies.length())append("\nDeveloper · "+replies.getJSONObject(j).getString("message"))
            }
          }.ifBlank { "No reports yet." }
        }
        main.post { if(dialog.isShowing) status.text=result.getOrElse { "Failed · "+it.message } }
      }
    }
    button("Close"){dialog.dismiss()}
    dialog.setContentView(scroll)
    dialog.window?.apply {setGravity(Gravity.BOTTOM);setLayout(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT)}
    dialog.show()
  }
}
