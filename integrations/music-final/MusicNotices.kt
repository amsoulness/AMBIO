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
 val status=MutableStateFlow("")
 val checking=MutableStateFlow(false)
 private suspend fun loadReleaseInfo(includeTests:Boolean,manual:Boolean):AmbioRelease=withContext(Dispatchers.IO) {
  val conn=java.net.URL("https://api.github.com/repos/amsoulness/AMBIO/releases?per_page=20").openConnection() as java.net.HttpURLConnection
  conn.connectTimeout=10000;conn.readTimeout=15000
  conn.setRequestProperty("User-Agent","AMBIO/${BuildConfig.VERSION_NAME}")
  conn.setRequestProperty("Accept","application/vnd.github+json")
  if(manual){conn.useCaches=false;conn.setRequestProperty("Cache-Control","no-cache");conn.setRequestProperty("Pragma","no-cache")}
  try {
   val code=conn.responseCode
   if(code!=200)throw java.io.IOException(AmbioUpdatePolicy.failure(code))
   val array=org.json.JSONArray(conn.inputStream.bufferedReader().use {it.readText()})
   val releases=(0 until array.length()).flatMap {i->
    val item=array.getJSONObject(i);val body=item.optString("body")
    val versionCode=Regex("(?im)^versionCode\\s*:\\s*(\\d+)").find(body)?.groupValues?.get(1)?.toLongOrNull()
    val assets=item.optJSONArray("assets")?:org.json.JSONArray()
    (0 until assets.length()).mapNotNull {j->
     val asset=assets.getJSONObject(j)
     if(asset.optString("state","uploaded")!="uploaded"||asset.optLong("size",0)<=0||!asset.optString("name").endsWith(".apk",true))null
     else AmbioRelease(item.optString("tag_name"),versionCode,asset.optString("browser_download_url"),body,item.optBoolean("draft"),item.optBoolean("prerelease"))
    }
   }
   AmbioUpdatePolicy.select(releases,includeTests)?:throw java.io.IOException("No eligible APK release was found. Open GitHub Releases to review available builds.")
  } finally {conn.disconnect()}
 }
 suspend fun check(c:Context,manual:Boolean=false) {
  if(checking.value)return
  checking.value=true;status.value="Checking for updates…"
  val p=c.getSharedPreferences("ambio.music.notices",0)
  try {
   val info=loadReleaseInfo(AmbioVersionComparator.isPrerelease(BuildConfig.VERSION_NAME)||p.getBoolean("prereleases",false),manual)
   status.value=AmbioUpdatePolicy.status(BuildConfig.VERSION_NAME,BuildConfig.VERSION_CODE.toLong(),info)
   val newer=AmbioVersionComparator.compare(info.version,BuildConfig.VERSION_NAME,info.code,BuildConfig.VERSION_CODE.toLong())>0
   if(newer&&(manual||p.getString("skip.name",null)!=info.version))show(MusicNotice("update","Music update available",status.value+"\n\n"+info.notes.ifBlank {"A newer build is available."},version=info.code?.toInt()?:0,url=info.url))
   else if(manual)AmbioPillFeedback.show(c,status.value)
  } catch(cancelled:CancellationException){throw cancelled} catch(e:Exception){
   status.value=e.message?.takeIf {it.startsWith("GitHub")||it.startsWith("No eligible")}?:AmbioUpdatePolicy.failure(null)
   if(manual)show(MusicNotice("update.error","Update check failed",status.value,"Retry",{CoroutineScope(Dispatchers.Main).launch {check(c,true)}}))
  } finally {checking.value=false}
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
     TextButton(onClick={if(!n.preview)p.edit().putString("skip.name",n.text.substringBefore("\n").substringAfter("→ ").removeSuffix(")")).apply();MusicNotices.current.value=null}){Text("Skip This Version")}
    } else {
     Button(onClick={MusicNotices.current.value=null;if(n.key=="support")creator=true else n.action?.invoke()},modifier=Modifier.fillMaxWidth()){Text(n.actionLabel?:if(n.key=="support")"Open Creator Hub" else "Continue")}
     if(n.key in listOf("support","beta","backup"))TextButton(onClick={p.edit().putBoolean("hide.${n.key}",true).apply();MusicNotices.current.value=null}){Text("Don’t Show Again")}
    }
    if(n.key=="update.error")TextButton(onClick={try{c.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/amsoulness/AMBIO/releases")))}catch(_:Exception){AmbioPillFeedback.show(c,"No browser is available")}}){Text("Open GitHub Releases")}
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
  val checking by MusicNotices.checking.collectAsState()
  val status by MusicNotices.status.collectAsState()
  var tests by remember {mutableStateOf(p.getBoolean("prereleases",AmbioVersionComparator.isPrerelease(BuildConfig.VERSION_NAME)))}
  Row {Text("Include test/prerelease updates",Modifier.weight(1f));Switch(tests,{tests=it;p.edit().putBoolean("prereleases",it).apply()},enabled=!AmbioVersionComparator.isPrerelease(BuildConfig.VERSION_NAME))}
  if(status.isNotEmpty())Text(status,style=MaterialTheme.typography.bodyMedium)
  TextButton(enabled=!checking,onClick={scope.launch {MusicNotices.check(c,true)}}){Text(if(checking)"Checking…" else "Check for Updates / Retry")}
  TextButton(onClick={try{c.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/amsoulness/AMBIO/releases")))}catch(_:Exception){AmbioPillFeedback.show(c,"No browser is available")}}){Text("Open GitHub Releases")}
  TextButton(onClick={MusicNotices.show(MusicNotice("update","Update sheet preview","${BuildConfig.VERSION_NAME} → Next build\n\n• Lyric controls\n• Playback polish\n• Anime theme\n\nPreview only — no update is downloaded.",preview=true))}){Text("Preview Update Sheet")}
  listOf("beta" to "Beta / Test build notice","backup" to "Local backup reminder","support" to "Creator support").forEach {(key,label)->
   if(!p.getBoolean("hide.$key",false))TextButton(onClick={MusicNotices.show(MusicNotice(key,label,when(key){"beta"->"This is an AMBIO test build. Please report reproducible issues with the app version.";"backup"->"Back up your library using Music Settings → Backup before reinstalling or changing devices.";else->"Made by Emmanuel Cherian · AMSOULNESS / ASLNS. Find creator links in Music Settings → About."}))}){Text(label)}
  }
 }
}
