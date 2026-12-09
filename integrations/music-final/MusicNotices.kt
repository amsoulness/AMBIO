package echo.music.iad1tya.ui.musicdesign
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.BuildConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject

data class MusicNotice(val key:String,val title:String,val text:String,val actionLabel:String?=null,val action:(()->Unit)?=null,val version:Int=0,val url:String="",val preview:Boolean=false)
object MusicNotices {
 val current=MutableStateFlow<MusicNotice?>(null)
 fun show(notice:MusicNotice){current.value=notice}
 private suspend fun loadReleaseInfo():JSONObject=withContext(Dispatchers.IO) {
  fun read(url:String):String {
   val conn=java.net.URL(url).openConnection() as java.net.HttpURLConnection
   conn.connectTimeout=4000;conn.readTimeout=6000;conn.setRequestProperty("User-Agent","AMBIO Music")
   try {require(conn.responseCode==200);return conn.inputStream.bufferedReader().use {it.readText().take(1000000)}} finally {conn.disconnect()}
  }
  val release=runCatching {
   val array=org.json.JSONArray(read("https://api.github.com/repos/amsoulness/AMBIO/releases?per_page=20"))
   (0 until array.length()).map {array.getJSONObject(it)}.filter {!it.optBoolean("draft")}.mapNotNull {item->
    val body=item.optString("body");val code=Regex("(?im)^versionCode\\s*:\\s*(\\d+)").find(body)?.groupValues?.get(1)?.toIntOrNull()?:return@mapNotNull null
    val assets=item.optJSONArray("assets")?:return@mapNotNull null
    val apk=(0 until assets.length()).map {assets.getJSONObject(it)}.firstOrNull {it.optString("name").endsWith(".apk")}?:return@mapNotNull null
    JSONObject().put("versionCode",code).put("versionName",item.optString("tag_name").removePrefix("v")).put("notesUrl",item.optString("html_url")).put("changelog",body).put("downloadUrl",apk.getString("browser_download_url"))
   }.maxByOrNull {it.getInt("versionCode")}
  }.getOrNull()
  release ?: JSONObject(read("https://raw.githubusercontent.com/amsoulness/AMBIO/main/updates/android.json"))
 }
 suspend fun check(c:Context,manual:Boolean=false) {
  val p=c.getSharedPreferences("ambio.music.notices",0)
  try {
   val info=loadReleaseInfo()
   val version=info.getInt("versionCode")
   if(version<=BuildConfig.VERSION_CODE){if(manual)AmbioPillFeedback.show(c,"You have the latest Music build");return}
   if(!manual && p.getInt("skip",0)==version)return
   val notesUrl=info.optString("notesUrl","https://github.com/amsoulness/AMBIO/releases")
   val notes=info.optString("changelog").takeIf {it.isNotBlank()} ?: withContext(Dispatchers.IO){runCatching {
    val conn=java.net.URL("https://api.github.com/repos/amsoulness/AMBIO/releases").openConnection() as java.net.HttpURLConnection
    conn.connectTimeout=4000;conn.readTimeout=5000
    try {val array=org.json.JSONArray(conn.inputStream.bufferedReader().use {it.readText().take(500000)});(0 until array.length()).map {array.getJSONObject(it)}.firstOrNull {it.optString("html_url")==notesUrl}?.optString("body").orEmpty()} finally {conn.disconnect()}
   }.getOrDefault("")}
   show(MusicNotice("update","Music update available","${BuildConfig.VERSION_NAME} → ${info.getString("versionName")}\n\n${notes.ifBlank {"A newer build is available. Read the release notes before updating."}}",version=version,url=info.optString("downloadUrl",info.optString("apkUrl",notesUrl))))
  } catch(cancelled:CancellationException){throw cancelled} catch(_:Exception){if(manual)AmbioPillFeedback.show(c,"Could not check updates. Try again.")}
 }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicNoticeHost() {
 val c=LocalContext.current;val scope=rememberCoroutineScope();val p=remember {c.getSharedPreferences("ambio.music.notices",0)}
 var creator by remember {mutableStateOf(false)}
 val notice by MusicNotices.current.collectAsState()
 LaunchedEffect(Unit) {
  val info=c.packageManager.getPackageInfo(c.packageName,0)
  val previous=p.getInt("seen",if(info.lastUpdateTime>info.firstInstallTime)BuildConfig.VERSION_CODE-1 else BuildConfig.VERSION_CODE)
  if(previous<BuildConfig.VERSION_CODE && p.getBoolean("whatsnew",true))MusicNotices.show(MusicNotice("whatsnew","What’s new","Lyrics provider control, reliable translation retries, smooth playback transitions and your anime theme.\n\nAMBIO ${BuildConfig.VERSION_NAME}","Continue"))
  if(previous==BuildConfig.VERSION_CODE && !p.getBoolean("betaShown",false) && !p.getBoolean("hide.beta",false))MusicNotices.show(MusicNotice("beta","AMBIO test build","This build includes new Music features. Please report reproducible problems with the version number."))
  p.edit().putInt("seen",BuildConfig.VERSION_CODE).putBoolean("betaShown",true).apply()
  if(p.getBoolean("auto",true) && System.currentTimeMillis()-p.getLong("checked",0)>86400000L){delay(1800);if(MusicNotices.current.value==null)MusicNotices.check(c);p.edit().putLong("checked",System.currentTimeMillis()).apply()}
 }
 notice?.let {n->
  ModalBottomSheet(onDismissRequest={MusicNotices.current.value=null},dragHandle={AnimePeekHandle()}) {
   Column(Modifier.fillMaxWidth().heightIn(max=640.dp).verticalScroll(rememberScrollState()).padding(horizontal=24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
    AnimeArt(if(n.key in listOf("update","whatsnew"))"update" else "peek",Modifier.fillMaxWidth().height(130.dp))
    Text(n.title,style=MaterialTheme.typography.headlineSmall)
    if(n.key=="update")Surface(color=MaterialTheme.colorScheme.primaryContainer,shape=MaterialTheme.shapes.large){Text(n.text.substringBefore("\n"),Modifier.padding(12.dp),style=MaterialTheme.typography.labelLarge)}
    val body=if(n.key=="update")n.text.substringAfter("\n").trim() else n.text
    body.lines().forEach {line->Text(line.trimStart('#',' ').replace("**",""),style=if(line.startsWith("#"))MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)}
    if(n.key=="update") {
     Button(enabled=!n.preview,onClick={try{c.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(n.url)))}catch(_:Exception){AmbioPillFeedback.show(c,"No app can open the download")}},modifier=Modifier.fillMaxWidth()){Text("Download / Update")}
     TextButton(onClick={MusicNotices.current.value=null}){Text("Remind Me Later")}
     TextButton(onClick={if(!n.preview)p.edit().putInt("skip",n.version).apply();MusicNotices.current.value=null}){Text("Skip This Version")}
    } else {
     Button(onClick={MusicNotices.current.value=null;if(n.key=="support")creator=true else n.action?.invoke()},modifier=Modifier.fillMaxWidth()){Text(n.actionLabel?:if(n.key=="support")"Open Creator Hub" else "Continue")}
     if(n.key in listOf("support","beta","backup"))TextButton(onClick={p.edit().putBoolean("hide.${n.key}",true).apply();MusicNotices.current.value=null}){Text("Don’t Show Again")}
    }
    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
   }
  }
 }
 if(creator)ModalBottomSheet(onDismissRequest={creator=false}) {Box(Modifier.fillMaxWidth().height(620.dp)){CompositionLocalProvider(echo.music.iad1tya.LocalPlayerAwareWindowInsets provides WindowInsets.systemBars){AmbioCreatorHub(TopAppBarDefaults.pinnedScrollBehavior()){creator=false}}}}
}
@Composable
fun MusicNoticeSettings() {
 val c=LocalContext.current;val scope=rememberCoroutineScope();val p=remember {c.getSharedPreferences("ambio.music.notices",0)}
 var auto by remember {mutableStateOf(p.getBoolean("auto",true))};var whats by remember {mutableStateOf(p.getBoolean("whatsnew",true))}
 Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
  Text("Updates & Notices",style=MaterialTheme.typography.titleLarge)
  Row {Text("Auto-check Music updates",Modifier.weight(1f));Switch(auto,{auto=it;p.edit().putBoolean("auto",it).apply()})}
  Row {Text("Show What’s New",Modifier.weight(1f));Switch(whats,{whats=it;p.edit().putBoolean("whatsnew",it).apply()})}
  TextButton(onClick={scope.launch {MusicNotices.check(c,true)}}){Text("Check for Updates")}
  TextButton(onClick={MusicNotices.show(MusicNotice("update","Update sheet preview","${BuildConfig.VERSION_NAME} → Next build\n\n• Lyric controls\n• Playback polish\n• Anime theme\n\nPreview only — no update is downloaded.",preview=true))}){Text("Preview Update Sheet")}
  listOf("beta" to "Beta / Test build notice","backup" to "Local backup reminder","support" to "Creator support").forEach {(key,label)->
   if(!p.getBoolean("hide.$key",false))TextButton(onClick={MusicNotices.show(MusicNotice(key,label,when(key){"beta"->"This is an AMBIO test build. Please report reproducible issues with the app version.";"backup"->"Back up your library using Music Settings → Backup before reinstalling or changing devices.";else->"Made by Emmanuel Cherian · AMSOULNESS / ASLNS. Find creator links in Music Settings → About."}))}){Text(label)}
  }
 }
}
