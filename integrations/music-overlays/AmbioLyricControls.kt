package echo.music.iad1tya.ui.musicdesign
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.LocalDatabase
import echo.music.iad1tya.LocalPlayerConnection
import echo.music.iad1tya.ui.component.LocalMenuState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

@Composable
fun AmbioInstrumentalPulse(start:Long,end:Long,position:()->Long,playing:()->Boolean) {
 var active by remember(start,end){mutableStateOf(false)}
 val phase=remember {mutableFloatStateOf(0f)}
 val policy=rememberMusicMotionPolicy()
 LaunchedEffect(start,end) {
  while(true) {
   val time=position();active=time in start until end
   if(active && playing() && !policy.reduced)withFrameNanos { phase.floatValue=(it%1_200_000_000L)/1_200_000_000f }
   else delay(250)
  }
 }
 if(active)Canvas(Modifier.fillMaxWidth().height(38.dp)) {
  val center=size.width/2
  repeat(3){index->
   val glow=if(policy.reduced)0.6f else (0.45f+0.3f*sin((phase.floatValue*6.283f)-index*0.8f)).coerceIn(0.15f,0.9f)
   drawLine(Color(0xFFFFD52A).copy(alpha=glow),Offset(center+(index-1)*16.dp.toPx(),size.height/2-5.dp.toPx()),Offset(center+(index-1)*16.dp.toPx(),size.height/2+5.dp.toPx()),strokeWidth=3.dp.toPx())
  }
 }
}

@Composable
fun AmbioQuickLyricMenu() {
 val player=LocalPlayerConnection.current?:return
 val database=LocalDatabase.current
 val metadata by player.mediaMetadata.collectAsState()
 val song by player.currentSong.collectAsState(initial=null)
 val lyrics by player.currentLyrics.collectAsState(initial=null)
 val menus=LocalMenuState.current
 var expanded by remember {mutableStateOf(false)}
 val context=androidx.compose.ui.platform.LocalContext.current
 val scope=rememberCoroutineScope()
 var importFor by androidx.compose.runtime.saveable.rememberSaveable {mutableStateOf<String?>(null)}
 val importLyrics=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) {uri->
  val id=importFor
  if(uri!=null && id!=null)scope.launch {
   val file=com.music.echo.songedit.LyricsFileReader.read(context,uri)
   if(file!=null) {
    database.query {upsert(echo.music.iad1tya.db.entities.LyricsEntity(id,file.text,"Custom"))}
    AmbioPillFeedback.show(context,"Local lyrics saved")
   } else AmbioPillFeedback.show(context,"Could not read this lyric file")
  }
 }
 val offset=song?.song?.lyricsOffset?:0
 fun save(value:Int){metadata?.id?.let {id->database.query {updateLyricsOffset(id,value.coerceIn(-9999,9999))}}}
 Box {
  FilledTonalButton(onClick={expanded=true}){Text("Timing · Source")}
  AmbioDropdownMenu(expanded,{expanded=false}) {
   DropdownMenuItem(text={Text("−100 ms")},onClick={save(offset-100)})
   DropdownMenuItem(text={Text("+100 ms")},onClick={save(offset+100)})
   DropdownMenuItem(text={Text("Reset timing")},onClick={save(0);expanded=false})
   DropdownMenuItem(text={Text("Import local .lrc")},onClick={expanded=false;importFor=metadata?.id;if(importFor!=null)importLyrics.launch(arrayOf("*/*"))})
   DropdownMenuItem(text={Text("Choose lyric source")},onClick={
    expanded=false
    metadata?.let {track->menus.show {
     echo.music.iad1tya.ui.menu.LyricsMenu(lyricsProvider={lyrics},songProvider={song?.song},mediaMetadataProvider={track},onDismiss=menus::dismiss)
    }}
   })
  }
 }
}

@Composable
fun AmbioStreamActions(songId:String) {
 val connection=LocalPlayerConnection.current?:return
 val database=LocalDatabase.current
 val metadata by connection.mediaMetadata.collectAsState()
 val lyrics by connection.currentLyrics.collectAsState(initial=null)
 val menus=LocalMenuState.current
 val scope=rememberCoroutineScope()
 var refreshing by remember(songId){mutableStateOf(false)}
 Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
  Text("Track & stream",style=MaterialTheme.typography.titleMedium)
  Text("Audio source: ${connection.service.musicStreamSourceLabel(songId)}",style=MaterialTheme.typography.bodySmall)
  Text("Lyric source: ${lyrics?.provider?:"Not loaded"}",style=MaterialTheme.typography.bodySmall)
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
   OutlinedButton(onClick={metadata?.takeIf {it.id==songId}?.let {track->menus.show {
    echo.music.iad1tya.ui.menu.LyricsMenu(lyricsProvider={lyrics},songProvider={null},mediaMetadataProvider={track},onDismiss=menus::dismiss)
   }}}){Text("Lyric sources")}
   OutlinedButton(enabled=!refreshing,onClick={
    val track=metadata?.takeIf {it.id==songId}?:return@OutlinedButton
    refreshing=true
    scope.launch {
     try {
      val context=connection.service.applicationContext
      val helper=dagger.hilt.android.EntryPointAccessors.fromApplication(context,echo.music.iad1tya.di.LyricsHelperEntryPoint::class.java).lyricsHelper()
      val result=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){helper.getLyrics(track,forceRefresh=true)}
      if(result.providerName!=echo.music.iad1tya.lyrics.LyricsHelper.NoConnectionProvider)database.query {
       upsert(echo.music.iad1tya.db.entities.LyricsEntity(track.id,result.lyrics.orEmpty(),result.providerName))
      }
      AmbioPillFeedback.show(context,"Lyric sources checked")
     } catch(cancelled:kotlinx.coroutines.CancellationException) {throw cancelled} catch(_:Exception) {AmbioPillFeedback.show(connection.service,"Could not re-match lyrics. Try again.")} finally {refreshing=false}
    }
   }){Text(if(refreshing)"Checking…" else "Re-match lyrics")}
  }
 }
}
