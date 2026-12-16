package echo.music.iad1tya.ui.musicdesign
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import echo.music.iad1tya.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AnimeConfig(val intensity:String="Everywhere",val vibe:String="Obsidian Neon",val watermark:Boolean=false,val custom:String="")
object AnimePrefs {
 fun prefs(c:Context)=c.getSharedPreferences("ambio.music.anime",Context.MODE_PRIVATE)
 fun read(c:Context):AnimeConfig {val p=prefs(c);return AnimeConfig(p.getString("intensity","Everywhere")!!,p.getString("vibe","Obsidian Neon")!!,p.getBoolean("watermark",false),p.getString("custom","")!!)}
}
@Composable
fun rememberAnimeConfig():AnimeConfig {
 val c=LocalContext.current
 var config by remember {mutableStateOf(AnimePrefs.read(c))}
 DisposableEffect(c){val p=AnimePrefs.prefs(c);val listener=android.content.SharedPreferences.OnSharedPreferenceChangeListener {_,_->config=AnimePrefs.read(c)};p.registerOnSharedPreferenceChangeListener(listener);onDispose {p.unregisterOnSharedPreferenceChangeListener(listener)}}
 return config
}
@Composable
fun AnimeArt(role:String,modifier:Modifier=Modifier,scroll:()->Float={0f}) {
 val c=LocalContext.current;val config=rememberAnimeConfig()
 if(config.intensity=="Off" || (config.intensity=="Subtle" && role in listOf("chibi","watermark")))return
 val id=when(role){"hero","watermark"->R.drawable.ambio_anime_hero;"creator_banner"->R.drawable.ambio_anime_creator_banner;"empty"->R.drawable.ambio_anime_empty;"update"->R.drawable.ambio_anime_update;"chibi"->R.drawable.ambio_anime_chibi;else->R.drawable.ambio_anime_peek}
 val banner=role in listOf("hero","creator_banner","watermark")
 val file=java.io.File(config.custom)
 val data:Any=if(banner && config.custom.isNotBlank() && file.isFile)file else id
 val request=remember(c,data,banner){ImageRequest.Builder(c).data(data).size(if(banner)1200 else 480,if(banner)675 else 480).build()}
 val connection=echo.music.iad1tya.LocalPlayerConnection.current
 val isPlaying=connection?.isPlaying?.collectAsState()?.value?:false
 AmbioAnimatedAnimeArt(role,modifier,scroll=scroll,playing={isPlaying}) {artModifier->AsyncImage(model=request,contentDescription=null,contentScale=if(banner)ContentScale.Crop else ContentScale.Fit,modifier=artModifier)}
}
@Composable
fun AnimeHero(title:String,creator:Boolean=false,scroll:()->Float={0f}) {
 val config=rememberAnimeConfig();if(config.intensity=="Off")return
 Box(Modifier.fillMaxWidth().height(166.dp).clip(RoundedCornerShape(24.dp))) {
  AnimeArt(if(creator)"creator_banner" else "hero",Modifier.fillMaxSize(),scroll)
  Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha=.86f),Color.Transparent))))
  Column(Modifier.padding(20.dp)){Text(title,style=MaterialTheme.typography.headlineSmall,color=Color.White);Text("AMSOULNESS / ASLNS",style=MaterialTheme.typography.labelSmall,color=Color(0xFFDAC4FF))}
 }
}
@Composable
fun MusicAnimeSettings() {
 val c=LocalContext.current;val config=rememberAnimeConfig();val p=remember {AnimePrefs.prefs(c)};val scope=rememberCoroutineScope()
 val picker=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()){uri->if(uri!=null)scope.launch {
  val result=withContext(Dispatchers.IO){runCatching {
   val source=android.graphics.ImageDecoder.createSource(c.contentResolver,uri)
   val bitmap=android.graphics.ImageDecoder.decodeBitmap(source){decoder,info,_->val scale=minOf(1440f/info.size.width,1440f/info.size.height,1f);decoder.setTargetSize((info.size.width*scale).toInt().coerceAtLeast(1),(info.size.height*scale).toInt().coerceIn(1,1440));decoder.allocator=android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE}
   val file=java.io.File(c.filesDir,"music-character-${System.currentTimeMillis()}.webp")
   file.outputStream().use {bitmap.compress(android.graphics.Bitmap.CompressFormat.WEBP,72,it)};bitmap.recycle()
   c.filesDir.listFiles()?.filter {it.name.startsWith("music-character-") && it!=file}?.forEach {it.delete()}
   file.absolutePath
  }}
  result.onSuccess {p.edit().putString("custom",it).apply();AmbioPillFeedback.show(c,"Character saved")}.onFailure {AmbioPillFeedback.show(c,"Could not load this image")}
 }}
 Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
  Text("Anime Theme",style=MaterialTheme.typography.titleLarge)
  val motion=rememberMusicMotionPolicy()
  var animate by remember {mutableStateOf(p.getBoolean("animate",true))}
  var reactive by remember {mutableStateOf(p.getBoolean("reactive",true))}
  Row {Text("Animate Anime Characters",Modifier.weight(1f));Switch(animate&&!motion.reduced,{animate=it;p.edit().putBoolean("animate",it).apply()},enabled=!motion.reduced)}
  Row {Text("Playback-Reactive Anime Glow",Modifier.weight(1f));Switch(reactive,{reactive=it;p.edit().putBoolean("reactive",it).apply()})}
  AnimeHero("Make it yours")
  Row {listOf("Off","Subtle","Everywhere").forEach {value->TextButton(onClick={p.edit().putString("intensity",value).apply()}){Text(if(config.intensity==value)"\u2713 $value" else value)}}}
  listOf("Obsidian Neon","Sakura Glass","Midnight Cyber").forEach {vibe->TextButton(onClick={p.edit().putString("vibe",vibe).apply()}){Text(if(config.vibe==vibe)"\u2713 $vibe" else vibe)}}
  Row {Text("Ambient watermark",Modifier.weight(1f));Switch(config.watermark,{p.edit().putBoolean("watermark",it).apply()})}
  TextButton(onClick={picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))}){Text("Choose custom character / banner")}
  if(config.custom.isNotBlank())TextButton(onClick={p.edit().remove("custom").apply()}){Text("Restore bundled artwork")}
 }
}


fun Modifier.musicAnimeWatermark()=composed {
 val config=rememberAnimeConfig()
 if(!config.watermark || config.intensity=="Off")this else {
  val c=LocalContext.current
  val painter=coil3.compose.rememberAsyncImagePainter(ImageRequest.Builder(c).data(R.drawable.ambio_anime_hero).size(480,270).build())
  this.then(Modifier.drawWithContent {drawContent();with(painter){draw(size,alpha=.10f)}})
 }
}

@Composable
fun AnimePeekHandle() {
 if(rememberAnimeConfig().intensity=="Off"){AmbioMusicHandle();return}
 Box(Modifier.fillMaxWidth().height(80.dp)) {
  AnimeArt("peek",Modifier.width(150.dp).height(76.dp).align(androidx.compose.ui.Alignment.TopEnd))
  Box(Modifier.align(androidx.compose.ui.Alignment.BottomCenter)){AmbioMusicHandle()}
 }
}

@Composable
fun AmbioMusicHandle() {
 Box(Modifier.fillMaxWidth().height(24.dp),contentAlignment=androidx.compose.ui.Alignment.Center) {
  Box(Modifier.width(36.dp).height(4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=.45f),RoundedCornerShape(50)))
 }
}
