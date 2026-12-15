package com.aslns.ambientnoise

import android.app.Activity
import androidx.compose.foundation.layout.fillMaxSize
import android.app.DownloadManager
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import androidx.core.content.FileProvider
import com.music.echo.installedAppVersion
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

class AmbientUpdateActivity : androidx.activity.ComponentActivity() {
  private val worker = Executors.newSingleThreadExecutor()
  private val main = Handler(Looper.getMainLooper())
  private val saved by lazy { getSharedPreferences("ambio_updates", MODE_PRIVATE) }
  private val downloads by lazy { getSystemService(DownloadManager::class.java) }
  private lateinit var releaseNotes: TextView
  private lateinit var available: TextView
  private var preparingInstall=false
  private var resumed=false
  private lateinit var status: TextView
  private lateinit var download: Button
  private lateinit var install: Button
  private lateinit var progress: ProgressBar
  private var release: JSONObject? = null
  private var verified: File? = null
  private var verifying = false
  @Volatile private var directCancelled = false
  @Volatile private var directDownloading = false
  private var active = false
  private val poll = object : Runnable {
    override fun run() { if (active) { updateProgress(); refreshInstallStatus(); main.postDelayed(this, 1000) } }
  }
  override fun onCreate(state: Bundle?) {
    super.onCreate(state)
    val installed = installedAppVersion()
    window.statusBarColor=Color.rgb(6,9,18)
    window.navigationBarColor=Color.rgb(6,9,18)
    fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    fun shape(color:Int,radius:Int=22)=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,intArrayOf(color,Color.rgb(17,13,28))).apply {cornerRadius=dp(radius).toFloat();setStroke(dp(1),Color.argb(36,216,190,245))}
    val scroll=ScrollView(this).apply { setBackgroundColor(Color.rgb(6,9,18));isFillViewport=true }
    val column=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(dp(24),dp(24),dp(24),dp(32)) }
    scroll.addView(column)
    scroll.setOnApplyWindowInsetsListener {view,insets->view.setPadding(0,insets.systemWindowInsetTop,0,insets.systemWindowInsetBottom);insets}
    fun text(value:String,size:Float,color:Int=Color.WHITE)=TextView(this).apply { text=value;textSize=size;setTextColor(color);setPadding(0,dp(5),0,dp(5)) }
    fun gap(size:Int){column.addView(Space(this),LinearLayout.LayoutParams(1,dp(size)))}
    val back=text("‹   Back",16f,Color.rgb(155,174,204)).apply { setOnClickListener { finish() };setPadding(0,dp(8),0,dp(20)) };column.addView(back)
    column.addView(ImageView(this).apply { setImageResource(echo.music.iad1tya.R.drawable.ambient_logo_v2);contentDescription="AMBIO logo";scaleType=ImageView.ScaleType.FIT_CENTER },LinearLayout.LayoutParams(dp(84),dp(84)))
    gap(16)
    column.addView(text("AMBIO updates",30f).apply { setTypeface(typeface,android.graphics.Typeface.BOLD) })
    column.addView(text("Fresh features. A smoother experience.",14f,Color.rgb(155,174,204)))
    gap(22)
    val versionCard=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;background=shape(Color.rgb(18,24,39));setPadding(dp(20),dp(16),dp(20),dp(16)) }
    versionCard.addView(text("CURRENT VERSION",11f,Color.rgb(145,163,191)))
    versionCard.addView(text("${installed.name} · Build ${installed.code}",18f).apply { setTypeface(typeface,android.graphics.Typeface.BOLD) })
    available=text("Checking for a newer release…",14f,Color.rgb(49,211,233));versionCard.addView(available)
    column.addView(versionCard)
    gap(14)
    if(echo.music.iad1tya.ui.musicdesign.AnimePrefs.read(this).intensity!="Off") {
      val mascot=androidx.compose.ui.platform.ComposeView(this).apply {setContent {
        androidx.compose.runtime.CompositionLocalProvider(echo.music.iad1tya.LocalPlayerConnection provides null) {
          echo.music.iad1tya.ui.musicdesign.AnimeArt("update",androidx.compose.ui.Modifier.fillMaxSize())
        }
      }}
      column.addView(mascot,LinearLayout.LayoutParams(-1,dp(128)))
    }
    val statusCard=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;background=shape(Color.rgb(18,24,39));setPadding(dp(20),dp(16),dp(20),dp(18)) }
    statusCard.addView(text("UPDATE STATUS",11f,Color.rgb(145,163,191)))
    status=text("Ready to check for updates.",16f);status.setLineSpacing(dp(3).toFloat(),1f);statusCard.addView(status)
    progress=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply { max=100;visibility=android.view.View.GONE;progressTintList=android.content.res.ColorStateList.valueOf(Color.rgb(49,211,233));progressBackgroundTintList=android.content.res.ColorStateList.valueOf(Color.rgb(40,52,72)) }
    statusCard.addView(progress,LinearLayout.LayoutParams(-1,dp(8)).apply { topMargin=dp(14) });column.addView(statusCard)
    releaseNotes=text("",14f,Color.rgb(208,193,225)).apply {visibility=android.view.View.GONE}
    column.addView(releaseNotes)
    gap(20)
    fun button(name:String,primary:Boolean=false,action:()->Unit):Button {
      val drawable=android.graphics.drawable.StateListDrawable()
      drawable.addState(intArrayOf(-android.R.attr.state_enabled),shape(Color.rgb(29,37,52),18))
      drawable.addState(intArrayOf(),if(primary) android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(Color.rgb(230,199,138),Color.rgb(168,85,247))).apply { cornerRadius=dp(18).toFloat() } else shape(Color.rgb(21,33,49),18))
      return Button(this).apply { text=name;isAllCaps=false;textSize=15f;setTypeface(typeface,android.graphics.Typeface.BOLD);backgroundTintList=null;background=drawable
        setTextColor(android.content.res.ColorStateList(arrayOf(intArrayOf(-android.R.attr.state_enabled),intArrayOf()),intArrayOf(Color.rgb(105,119,141),if(primary)Color.rgb(12,15,23) else Color.rgb(206,224,245))))
        setOnClickListener { action() }
        setOnTouchListener { view,event ->
          if(isEnabled && android.animation.ValueAnimator.areAnimatorsEnabled()) {
            val down=event.actionMasked==android.view.MotionEvent.ACTION_DOWN
            if(down || event.actionMasked==android.view.MotionEvent.ACTION_UP || event.actionMasked==android.view.MotionEvent.ACTION_CANCEL)
              view.animate().scaleX(if(down)0.98f else 1f).scaleY(if(down)0.98f else 1f).setDuration(if(down)70 else 130).start()
          }
          false
        }
        column.addView(this,LinearLayout.LayoutParams(-1,dp(56)).apply { bottomMargin=dp(10) }) }
    }
    download=button("Download update",true) { startDownload() }.apply { isEnabled=false }
    install=button("Install verified update",true) { installVerified() }.apply { isEnabled=false;visibility=android.view.View.GONE }

    button("Check for updates / Retry",true) { check() }
    button("Download through browser") { openBrowserDownload() }
    button("Read release notes") { startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(release?.optString("notesUrl") ?: "https://github.com/amsoulness/AMBIO/releases"))) }
    val more=LinearLayout(this).apply {orientation=LinearLayout.VERTICAL;visibility=android.view.View.GONE;background=shape(Color.rgb(22,17,34));setPadding(dp(12),dp(8),dp(12),dp(8))}
    fun option(label:String,action:()->Unit){more.addView(text(label,14f,Color.rgb(208,193,225)).apply {setPadding(dp(12),dp(16),dp(12),dp(16));isClickable=true;isFocusable=true;setOnClickListener {action()}})}
    option("Install verified update"){installVerified()}
    option("Use Android file installer"){openVerifiedInSystemInstaller()}
    option("Copy installation details"){copyInstallDetails()}
    button("More install options ▾"){more.visibility=if(more.visibility==android.view.View.VISIBLE)android.view.View.GONE else android.view.View.VISIBLE}
    column.addView(more)
    gap(10)
    column.addView(text("Verified before installation",13f,Color.rgb(49,211,233)))
    column.addView(text("Your library and settings stay with you. Android will ask you to confirm installation.",13f,Color.rgb(145,163,191)))
    gap(14)
    column.addView(text("AMBIO · by Aslns",12f,Color.rgb(108,125,151)))
    setContentView(scroll)
    if(android.animation.ValueAnimator.areAnimatorsEnabled() && echo.music.iad1tya.ui.musicdesign.AnimePrefs.prefs(this).getBoolean("animate",true)) {
      for(index in 0 until column.childCount) {
        val child=column.getChildAt(index)
        if(child is Space || child.visibility!=android.view.View.VISIBLE)continue
        child.alpha=0f;child.translationY=dp(12).toFloat()
        child.animate().alpha(1f).translationY(0f).setStartDelay(minOf(index*18L,108L)).setDuration(280)
          .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
      }
    }
    AmbientInstallResult.current=java.lang.ref.WeakReference(this)
    packageManager.packageInstaller.registerSessionCallback(installCallback,main)
    check()
  }
  private fun check() {
    if(directDownloading||verifying)return
    status.text="Checking GitHub…";download.isEnabled=false
    echo.music.iad1tya.ui.musicdesign.AmbioPillFeedback.show(this,"Checking for updates…")
    worker.execute {
      try {
        val info=liveAmbioRelease(this)
        val uri=Uri.parse(info.getString("downloadUrl"))
        require(uri.scheme=="https" && uri.host=="github.com" && uri.path.orEmpty().startsWith("/amsoulness/AMBIO/releases/download/")) { "Unexpected download host" }

        main.post {
          if(isDestroyed)return@post
          release=info
          releaseNotes.text=info.optString("changelog").take(8000);releaseNotes.visibility=if(releaseNotes.text.isNotBlank())android.view.View.VISIBLE else android.view.View.GONE
          val installed=installedAppVersion()
          val newer=ambioReleaseComparison(info,installed)>0
          available.text=if(newer) "Available: ${info.getString("versionName")} · ${info.optLong("size",0)/1048576} MB" else "Installed: ${installed.name}"
          status.text=echo.music.iad1tya.ui.musicdesign.AmbioUpdatePolicy.status(installed.name,installed.code.toLong(),echo.music.iad1tya.ui.musicdesign.AmbioRelease(info.getString("versionName"),info.optLong("versionCode").takeIf {it>0},info.getString("downloadUrl")))
          download.isEnabled=newer
          echo.music.iad1tya.ui.musicdesign.AmbioPillFeedback.show(this,if(newer) "Update available" else "Up to date")
          updateProgress()
          if(newer && intent.getBooleanExtra("download_now",false)) { intent.removeExtra("download_now");startDownload() }
        }
      } catch(e:Exception) { main.post { if(!isDestroyed){release=null;available.text="Check failed · installed ${installedAppVersion().name}";status.text="Could not check updates. ${e.message}. Tap Retry or Download through browser.";echo.music.iad1tya.ui.musicdesign.AmbioPillFeedback.show(this,"Check failed") } } }
    }
  }
  private fun startDownload() {
    val info=release?:return
    if(!info.optString("sha256").matches(Regex("[a-fA-F0-9]{64}"))){status.text="Release checksum is unavailable. Use Download through browser to update safely.";return}
    if(directDownloading)return
    val previous=saved.getLong("id",-1)
    if(previous!=-1L)downloads.remove(previous)
    verified=null;install.isEnabled=false;download.isEnabled=false
    val name="AMBIO-${info.getInt("versionCode")}.apk"
    val file=File(getExternalFilesDir(null),"updates/$name")
    file.parentFile?.mkdirs();if(file.exists())file.delete()
    directCancelled=false;directDownloading=true
    saved.edit().remove("id").putString("release",info.toString()).putString("path",file.absolutePath).apply()
    progress.visibility=android.view.View.VISIBLE;progress.isIndeterminate=true
    status.text="Connecting to GitHub…"
    worker.execute {
      try {
        var lastProgress=0L
        echo.music.iad1tya.utils.RingtoneSourceDownloader.download(info.getString("downloadUrl"),emptyMap(),file,
          checkCancelled={ if(directCancelled)throw java.util.concurrent.CancellationException("Download cancelled") },
          progress={ done,total ->
            val now=SystemClock.elapsedRealtime()
            if(now-lastProgress>=300 || done==total) {
              lastProgress=now
              main.post { if(!isDestroyed) {
                progress.isIndeterminate=total<=0
                if(total>0)progress.progress=(done*100/total).toInt()
                status.text="Downloading update… ${done/1048576} / ${if(total>0)total/1048576 else info.optLong("size",0)/1048576} MB"
              } }
            }
          })
        require(file.length()==info.getLong("size")) { "Incomplete APK download" }
        main.post { directDownloading=false;if(!isDestroyed)verify() }
      } catch(e:Exception) {
        file.delete()
        main.post { directDownloading=false;if(!isDestroyed) {
          status.text="Download stopped: ${e.message?.replace("Audio", "Update")}. Tap Retry download or Open APK in browser."
          download.text="Retry download";download.isEnabled=true;progress.visibility=android.view.View.GONE
        } }
      }
    }
  }

  private fun updateProgress() {
    if(directDownloading)return
    val previous=runCatching { JSONObject(saved.getString("release",null) ?: "{}") }.getOrNull()
    if(previous != null && previous.optInt("versionCode",0)>0 && previous.optInt("versionCode",0) <= installedAppVersion().code) {
      AmbientUpdateStorage.clean(this)
      return
    }
    val id=saved.getLong("id",-1);if(id==-1L||verifying||verified!=null)return
    downloads.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
      if(!cursor.moveToFirst())return
      fun field(n:String)=cursor.getInt(cursor.getColumnIndexOrThrow(n))
      when(field(DownloadManager.COLUMN_STATUS)) {
        DownloadManager.STATUS_SUCCESSFUL -> verify()
        DownloadManager.STATUS_FAILED -> { status.text="Download failed. Tap Download APK to retry.";download.isEnabled=true;progress.visibility=android.view.View.GONE }
        else -> {
          val total=cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
          val done=cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
          progress.visibility=android.view.View.VISIBLE;progress.isIndeterminate=total<=0
          if(total>0) {progress.progress=(done*100/total).toInt();status.text="Downloading… ${progress.progress}%"}
        }
      }
    }
  }
  private fun verify() {
    verifying=true;status.text="Verifying APK…"
    worker.execute {
      try {
        val info=JSONObject(saved.getString("release",null)?:error("Missing release"))
        val file=File(saved.getString("path",null)?:error("Missing download"))
        val directory=File(getExternalFilesDir(null),"updates").canonicalFile
        require(file.canonicalFile.parentFile==directory) { "Unexpected download path" }
        val digest=MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input -> val buffer=ByteArray(65536);while(true){val count=input.read(buffer);if(count<0)break;digest.update(buffer,0,count)} }
        val hash=digest.digest().joinToString(""){"%02x".format(it.toInt() and 255)}
        require(hash.equals(info.getString("sha256"),true)) { "Checksum does not match" }
        val flags=if(Build.VERSION.SDK_INT>=28)PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        // Some OEM package-manager implementations fail to return signing details on the
        // first archive query even though the APK is readable. Retry the metadata parse
        // without optional flags; signature validation below remains mandatory.
        val archive=packageManager.getPackageArchiveInfo(file.absolutePath,flags)
          ?:packageManager.getPackageArchiveInfo(file.absolutePath,PackageManager.GET_SIGNATURES)
          ?:packageManager.getPackageArchiveInfo(file.absolutePath,0)
          ?:error("Android could not read the downloaded APK package metadata")
        val own=packageManager.getPackageInfo(packageName,flags)
        @Suppress("DEPRECATION")
        fun certificates(p:android.content.pm.PackageInfo)=if(Build.VERSION.SDK_INT>=28)(p.signingInfo?.apkContentsSigners ?: p.signatures) else p.signatures
        val archiveCode=if(Build.VERSION.SDK_INT>=28)archive.longVersionCode else archive.versionCode.toLong()
        require(archiveCode>installedAppVersion().code) { "Downloaded APK is not newer than the installed build" }
        if(info.optLong("versionCode",0)>0)require(archiveCode==info.getLong("versionCode")) { "APK version does not match release metadata" }
        info.put("versionCode",archiveCode);saved.edit().putString("release",info.toString()).apply()
        require(archive.packageName==packageName) { "Wrong application package" }
        require(certificates(archive)?.map { it.toCharsString() }?.toSet()==certificates(own)?.map { it.toCharsString() }?.toSet()) { "APK signing key does not match" }
        main.post { if(!isDestroyed){verified=file;verifying=false;status.text="Update verified. Tap Install update.";install.isEnabled=true;install.visibility=android.view.View.VISIBLE;progress.visibility=android.view.View.GONE} }
      } catch(e:Exception) { main.post { verifying=false;if(!isDestroyed){status.text="Verification failed: ${e.message}";download.isEnabled=true} } }
    }
  }
  private fun installVerified() {
    val file=verified?:return
    if(preparingInstall)return
    if(AmbientInstallResult.confirmation!=null) { presentInstallConfirmation();return }
    try {
      val declared=packageManager.getPackageInfo(packageName,PackageManager.GET_PERMISSIONS)
        .requestedPermissions.orEmpty().contains("android.permission.REQUEST_INSTALL_PACKAGES")
      if(!declared) {
        status.text="This version cannot request installation. Use Open APK in browser to update through your browser or Files app."
        return
      }
      if(!packageManager.canRequestPackageInstalls()) {
        saved.edit().putBoolean("resume_install",true).apply()
        startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:$packageName")))
        status.text="Allow AMBIO to install updates, then tap Install update again."
        return
      }
      preparingInstall=true;install.isEnabled=false
      status.text="Preparing Android installer…"
      worker.execute {
        var sessionId=-1
        try {
          val installer=packageManager.packageInstaller
          val previous=saved.getInt("install_session",-1)
          if(previous>=0)runCatching { installer.abandonSession(previous) }
          val params=android.content.pm.PackageInstaller.SessionParams(android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(packageName);setSize(file.length())
            if(Build.VERSION.SDK_INT>=31)setRequireUserAction(android.content.pm.PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
          }
          sessionId=installer.createSession(params)
          saved.edit().putInt("install_session",sessionId).putLong("install_started",System.currentTimeMillis()).putString("install_phase","staging").remove("session_finished").remove("install_status").remove("install_raw_message").remove("install_message").apply()
          installer.openSession(sessionId).use { session ->
            session.openWrite("base.apk",0,file.length()).use { output ->
              file.inputStream().use { it.copyTo(output,256*1024) };session.fsync(output)
            }
            val callback=Intent(this,AmbientInstallResultReceiver::class.java).setAction("$packageName.INSTALL_RESULT").putExtra("ambio_session",sessionId)
            val flags=android.app.PendingIntent.FLAG_UPDATE_CURRENT or (if(Build.VERSION.SDK_INT>=31)android.app.PendingIntent.FLAG_MUTABLE else 0)
            val pending=android.app.PendingIntent.getBroadcast(this,sessionId,callback,flags)
            main.post { if(!isDestroyed)status.text="Waiting for Android installation confirmation…" }
            session.commit(pending.intentSender)
          }
        } catch(e:Exception) {
          if(sessionId>=0)runCatching { packageManager.packageInstaller.abandonSession(sessionId) }
          saved.edit().remove("install_session").apply()
          main.post { preparingInstall=false;if(!isDestroyed){install.isEnabled=true;status.text="Could not prepare installation: ${e.message}. Retry or download through browser."} }
        }
      }
    } catch(e:Exception) {
      status.text="Android could not open the installer. Use Open APK in browser to update instead."
    }
  }
  private val installCallback=object:android.content.pm.PackageInstaller.SessionCallback() {
    override fun onCreated(id:Int){}
    override fun onBadgingChanged(id:Int){}
    override fun onActiveChanged(id:Int,active:Boolean){if(id==saved.getInt("install_session",-1))refreshInstallStatus()}
    override fun onProgressChanged(id:Int,value:Float){if(id==saved.getInt("install_session",-1))refreshInstallStatus()}
    override fun onFinished(id:Int,success:Boolean){
      if(id!=saved.getInt("install_session",-1))return
      saved.edit().putString("session_finished",if(success)"success" else "failed").apply()
      main.postDelayed({ refreshInstallStatus() },1200)
    }
  }
  private fun refreshInstallStatus() {
    if(isDestroyed || !::status.isInitialized)return
    val id=saved.getInt("install_session",-1)
    if(id<0)return
    val target=runCatching { JSONObject(saved.getString("release",null)?:"{}").optInt("versionCode",0) }.getOrDefault(0)
    @Suppress("DEPRECATION")
    val installed=packageManager.getPackageInfo(packageName,0).let { if(Build.VERSION.SDK_INT>=28)it.longVersionCode else it.versionCode.toLong() }
    if(target>0 && installed>=target){
      saved.edit().remove("install_session").putString("install_message","Update installed. Close and reopen AMBIO.").apply()
      preparingInstall=false;status.text="Update installed. Close and reopen AMBIO.";return
    }
    val session=packageManager.packageInstaller.getSessionInfo(id)
    val finished=saved.getString("session_finished",null)
    if(finished=="failed" || session==null){
      val message=saved.getString("install_message",null)?.takeIf { saved.getInt("install_status",-999)>=1 }
        ?:"Android ended the install session without updating AMBIO. Tap Use Android file installer, or copy installation details."
      saved.edit().remove("install_session").putString("install_message",message).apply()
      preparingInstall=false;install.isEnabled=verified!=null;status.text=message;return
    }
    if(saved.getString("install_phase",null)=="confirming" && AmbientInstallResult.confirmation==null && resumed){
      val elapsed=(System.currentTimeMillis()-saved.getLong("confirmation_opened",System.currentTimeMillis()))/1000
      if(elapsed>=2){
        status.text=if(elapsed<90)"Android is processing the update… ${elapsed}s. Waiting for the installation result."
          else "Android has not completed this update. Use Android file installer or copy installation details."
      }
    }
  }
  private fun copyInstallDetails() {
    val id=saved.getInt("install_session",-1)
    val session=if(id>=0)packageManager.packageInstaller.getSessionInfo(id) else null
    val text="AMBIO installation details\nVersion: ${installedAppVersion().name}\nAndroid: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\nSession: $id; active: ${session?.isActive}; progress: ${session?.progress}\nStatus: ${saved.getInt("install_status",-999)}; legacy: ${saved.getInt("install_legacy_status",0)}\nResult: ${saved.getString("install_raw_message", "No result callback received")}\nPhase: ${saved.getString("install_phase","none")}"
    (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("AMBIO installation details",text))
    echo.music.iad1tya.ui.musicdesign.AmbioPillFeedback.show(this,"Installation details copied")
  }
  private fun openVerifiedInSystemInstaller() {
    val file=verified
    if(file==null){status.text="Download and verify the update first.";return}
    if(!packageManager.canRequestPackageInstalls()){installVerified();return}
    val id=saved.getInt("install_session",-1)
    if(id>=0)runCatching { packageManager.packageInstaller.abandonSession(id) }
    saved.edit().remove("install_session").apply();preparingInstall=false
    status.text="Opening verified APK in Android's file installer…"
    worker.execute {
      try {
        val uri=if(Build.VERSION.SDK_INT>=29){
          val old=saved.getString("export_uri",null)?.let(Uri::parse)
          old?.let { runCatching { contentResolver.delete(it,null,null) } }
          val values=ContentValues().apply {
            put(android.provider.MediaStore.Downloads.DISPLAY_NAME,file.name)
            put(android.provider.MediaStore.Downloads.MIME_TYPE,"application/vnd.android.package-archive")
            put(android.provider.MediaStore.Downloads.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/AMBIO")
            put(android.provider.MediaStore.Downloads.IS_PENDING,1)
          }
          val exported=contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,values)?:error("Could not create installer copy")
          saved.edit().putString("export_uri",exported.toString()).apply()
          try {
            contentResolver.openOutputStream(exported,"w")!!.use { output -> file.inputStream().use { it.copyTo(output,256*1024) } }
            contentResolver.update(exported,ContentValues().apply { put(android.provider.MediaStore.Downloads.IS_PENDING,0) },null,null)
            exported
          } catch(e:Exception){contentResolver.delete(exported,null,null);throw e}
        } else FileProvider.getUriForFile(this,"$packageName.ambio.updates",file)
        main.post { if(!isDestroyed){
          startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData=ClipData.newRawUri("AMBIO verified update",uri) })
          status.text="APK opened. If Android asks, choose Package installer and confirm Update."
        } }
      } catch(e:Exception){main.post { if(!isDestroyed)status.text="Could not open file installer: ${e.message}. Use Download through browser." }}
    }
  }
  private fun openBrowserDownload() {
    val url=release?.optString("downloadUrl")?.takeIf { it.isNotBlank() }
      ?: "https://github.com/amsoulness/AMBIO/releases"
    try { startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url))) }
    catch(e:ActivityNotFoundException) { status.text="No browser is available. Open AMBIO GitHub releases in a browser to download the APK." }
  }
  fun presentInstallConfirmation() {
    if(!resumed || isFinishing || isDestroyed)return
    val confirmation=AmbientInstallResult.confirmation ?: return
    try {
      saved.edit().putString("install_phase","confirming").putLong("confirmation_opened",System.currentTimeMillis()).apply()
      preparingInstall=true;install.isEnabled=false
      startActivity(confirmation)
      AmbientInstallResult.confirmation=null
      status.text="Confirm the update in Android's installer."
    } catch(e:Exception) {
      preparingInstall=false;install.isEnabled=true
      status.text="Android could not open installation: ${e.message}. Retry or download through browser."
    }
  }
  fun installationResult(message:String) {
    runOnUiThread { if(!isDestroyed) { preparingInstall=saved.getInt("install_session",-1)>=0;install.isEnabled=verified!=null&&!preparingInstall;status.text=message;presentInstallConfirmation() } }
  }
  override fun onResume(){
    super.onResume();resumed=true;active=true;main.post(poll)
    AmbientInstallResult.current=java.lang.ref.WeakReference(this)
    saved.getString("install_message",null)?.let { installationResult(it) }
    presentInstallConfirmation()
    if(saved.getBoolean("resume_install",false) && packageManager.canRequestPackageInstalls()) {
      saved.edit().remove("resume_install").apply()
      if(verified!=null)installVerified()
    }
  }
  override fun onPause(){resumed=false;active=false;main.removeCallbacks(poll);super.onPause()}
  override fun onDestroy(){runCatching { packageManager.packageInstaller.unregisterSessionCallback(installCallback) };directCancelled=true;main.removeCallbacksAndMessages(null);worker.shutdown();super.onDestroy()}
}


object AmbientUpdatePrompt {
  private val checked = java.util.concurrent.atomic.AtomicBoolean(false)
  fun check(activity: Activity) {
    if (!checked.compareAndSet(false,true)) return
    val job=Executors.newSingleThreadExecutor()
    job.execute {
      try {
        AmbientUpdateStorage.clean(activity.applicationContext)
        val release=liveAmbioRelease(activity)
        if(ambioReleaseComparison(release,activity.installedAppVersion())>0) activity.runOnUiThread {
          if(!activity.isFinishing && !activity.isDestroyed) android.app.AlertDialog.Builder(activity)
            .setTitle("AMBIO update available")
            .setMessage("${release.getString("versionName")} is ready. Download the update now?")
            .setPositiveButton("Download update") { _,_ -> activity.startActivity(Intent(activity,AmbientUpdateActivity::class.java).putExtra("download_now",true)) }
            .setNegativeButton("Later",null).show()
        }
      } catch (_:Exception) { /* A failed update check must not interrupt app startup. */ }
      finally { job.shutdown() }
    }
  }
}

/** Keep only a pending newer update; remove installed/obsolete APKs from our own update folder. */
object AmbientUpdateStorage {
  @Synchronized fun clean(context: Context) {
    runCatching {
      val saved=context.getSharedPreferences("ambio_updates",Context.MODE_PRIVATE)
      val info=runCatching { JSONObject(saved.getString("release",null)?:"{}") }.getOrNull()
      val pending=info?.optInt("versionCode",0)?.takeIf { it>context.installedAppVersion().code }
      val directory=File(context.getExternalFilesDir(null),"updates").canonicalFile
      val keep=pending?.let { "AMBIO-$it.apk" }
      directory.listFiles()?.forEach { file ->
        if(file.isFile && file.canonicalFile.parentFile==directory && file.name.matches(Regex("AMBIO-\\d+\\.apk")) && file.name!=keep)file.delete()
      }
      // Earlier Music updater builds used a different app-owned directory.
      val legacy=File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),"echo_updates").canonicalFile
      legacy.listFiles()?.forEach { file ->
        if(file.isFile && file.canonicalFile.parentFile==legacy && file.extension.equals("apk",true)) {
          val archive=context.packageManager.getPackageArchiveInfo(file.absolutePath,0)
          val version=archive?.let { if(Build.VERSION.SDK_INT>=28)it.longVersionCode else @Suppress("DEPRECATION") it.versionCode.toLong() }
          if(archive?.packageName==context.packageName && version!=null && version<=context.installedAppVersion().code.toLong())file.delete()
        }
      }
      if(pending==null) {
        saved.getString("export_uri",null)?.let { uri -> runCatching { context.contentResolver.delete(Uri.parse(uri),null,null) } }
        saved.edit().remove("export_uri").apply()
        val id=saved.getLong("id",-1L)
        if(id>=0)context.getSystemService(DownloadManager::class.java).remove(id)
        saved.edit().remove("id").remove("release").remove("path").apply()
      }
    }
  }
}

/** Runs after Android commits an in-place update, without requiring the launcher. */
class AmbientUpdateCleanupReceiver: BroadcastReceiver() {
  override fun onReceive(context:Context,intent:Intent) {
    if(intent.action!=Intent.ACTION_MY_PACKAGE_REPLACED)return
    val pending=goAsync()
    Thread({try { AmbientUpdateStorage.clean(context.applicationContext) } finally { pending.finish() }},"AMBIO update cleanup").start()
  }
}

object AmbientInstallResult {
  var current:java.lang.ref.WeakReference<AmbientUpdateActivity>?=null
  var confirmation:Intent?=null
}
class AmbientInstallResultReceiver:BroadcastReceiver() {
  override fun onReceive(context:Context,intent:Intent) {
    if(intent.action!="${context.packageName}.INSTALL_RESULT")return
    val saved=context.getSharedPreferences("ambio_updates",Context.MODE_PRIVATE)
    val session=intent.getIntExtra(android.content.pm.PackageInstaller.EXTRA_SESSION_ID,intent.getIntExtra("ambio_session",-1))
    if(session<0 || session!=saved.getInt("install_session",-2))return
    val code=intent.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS,android.content.pm.PackageInstaller.STATUS_FAILURE)
    saved.edit().putInt("install_status",code)
      .putInt("install_legacy_status",intent.getIntExtra("android.content.pm.extra.LEGACY_STATUS",0))
      .putString("install_raw_message",intent.getStringExtra(android.content.pm.PackageInstaller.EXTRA_STATUS_MESSAGE)).apply()
    val message=when(code) {
      android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION -> {
        @Suppress("DEPRECATION")
        val confirmation=intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        AmbientInstallResult.confirmation=confirmation
        if(confirmation!=null) "Ready for Android confirmation. Tap Install verified update if needed." else "Android did not provide an installation screen. Please retry."
      }
      android.content.pm.PackageInstaller.STATUS_SUCCESS -> "Update installed. Open AMBIO again."
      android.content.pm.PackageInstaller.STATUS_FAILURE_ABORTED -> "Installation cancelled. Your download is ready to retry."
      android.content.pm.PackageInstaller.STATUS_FAILURE_STORAGE -> "Android needs more free storage to install the update. Free some space and retry."
      else -> "Android could not install the update: ${intent.getStringExtra(android.content.pm.PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "error $code"}. Retry or download through browser."
    }
    saved.edit().putString("install_message",message).apply()
    if(code!=android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION)saved.edit().remove("install_session").apply()
    AmbientInstallResult.current?.get()?.installationResult(message)
  }
}

// Proposed updater-only helper. Requires explicit approval to unlock this file.
private fun liveAmbioRelease(context:Context): JSONObject {
  val connection=URL("https://api.github.com/repos/amsoulness/AMBIO/releases?per_page=20").openConnection() as HttpURLConnection
  connection.connectTimeout=15000;connection.readTimeout=20000;connection.useCaches=false
  connection.setRequestProperty("Cache-Control","no-cache")
  connection.setRequestProperty("Accept","application/vnd.github+json")
  connection.setRequestProperty("User-Agent","AMBIO/${context.installedAppVersion().name}")
  val releases=try {
    check(connection.responseCode==200) { "GitHub HTTP ${connection.responseCode}; retry or open GitHub Releases" }
    org.json.JSONArray(connection.inputStream.bufferedReader().use {it.readText()})
  } finally {connection.disconnect()}
  val candidates=(0 until releases.length()).mapNotNull {i->
    val release=releases.getJSONObject(i)
    val version=release.optString("tag_name")
    val comparator=echo.music.iad1tya.ui.musicdesign.AmbioVersionComparator
    if(release.optBoolean("draft")||!comparator.valid(version)||(!comparator.isPrerelease(context.installedAppVersion().name)&&!context.getSharedPreferences("ambio.music.notices",0).getBoolean("prereleases",false)&&(release.optBoolean("prerelease")||comparator.isPrerelease(version))))return@mapNotNull null
    val assets=release.optJSONArray("assets")?:return@mapNotNull null
    val apk=(0 until assets.length()).map {assets.getJSONObject(it)}.firstOrNull {
      it.optString("name").endsWith(".apk",true)&&it.optString("state")=="uploaded"&&it.optLong("size")>0&&it.optString("browser_download_url").startsWith("https://github.com/amsoulness/AMBIO/releases/download/")
    }?:return@mapNotNull null
    val code=Regex("""(?im)^versionCode\s*:\s*(\d+)""").find(release.optString("body"))?.groupValues?.get(1)?.toLongOrNull()
    JSONObject().put("versionName",version.removePrefix("v").removePrefix("V")).put("versionCode",code?:0).put("downloadUrl",apk.getString("browser_download_url")).put("size",apk.getLong("size")).put("sha256",apk.optString("digest").removePrefix("sha256:")).put("changelog",release.optString("body"))
  }
  return candidates.maxWithOrNull {a,b->echo.music.iad1tya.ui.musicdesign.AmbioVersionComparator.compare(a.getString("versionName"),b.getString("versionName"),a.optLong("versionCode").takeIf {it>0},b.optLong("versionCode").takeIf {it>0})}?:error("No eligible APK release found")
}
private fun ambioReleaseComparison(info:JSONObject,current:com.music.echo.InstalledAppVersion)=echo.music.iad1tya.ui.musicdesign.AmbioVersionComparator.compare(info.getString("versionName"),current.name,info.optLong("versionCode").takeIf {it>0},current.code.toLong())
