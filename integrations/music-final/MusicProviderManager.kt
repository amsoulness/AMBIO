package echo.music.iad1tya.ui.musicdesign
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.LocalPlayerConnection
import echo.music.iad1tya.LocalDatabase
import echo.music.iad1tya.lyrics.*
import echo.music.iad1tya.utils.rememberPreference
import echo.music.iad1tya.constants.TranslateLanguageKey
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicProviderManager(perTrack:Boolean=false) {
 val context=LocalContext.current
 val p=remember {MusicProviderPrefs.prefs(context)}
 val connection=LocalPlayerConnection.current
 val database=LocalDatabase.current
 val scope=rememberCoroutineScope()
 var open by remember {mutableStateOf(false)}
 var primary by remember {mutableStateOf(p.getString("primary","Auto")?:"Auto")}
 var order by remember {mutableStateOf(ProviderPolicy.order(listOf("Local")+LyricsProviderRegistry.providerNames,p.getString("order","").orEmpty(),"Auto",emptySet()))}
 var disabled by remember {mutableStateOf(p.getStringSet("disabled",emptySet()).orEmpty().toSet())}
 var busy by remember {mutableStateOf<String?>(null)}
 var available by remember {mutableStateOf<Set<String>>(emptySet())}
 var checkingAvailability by remember {mutableStateOf(false)}
 val currentTrack=connection?.mediaMetadata?.collectAsState()?.value
 LaunchedEffect(open,perTrack,currentTrack?.id) {
  if(open && perTrack && currentTrack!=null) {
   checkingAvailability=true
   available=emptySet()
   try {
    val helper=dagger.hilt.android.EntryPointAccessors.fromApplication(context,echo.music.iad1tya.di.LyricsHelperEntryPoint::class.java).lyricsHelper()
    available=withContext(Dispatchers.IO){helper.fetchCandidates(currentTrack).map { it.providerName }.toSet()}
   } catch(e:kotlinx.coroutines.CancellationException){throw e}
     catch(_:Exception){available=emptySet()}
   finally{checkingAvailability=false}
  }
 }
 var sources by remember {mutableStateOf(p.getString("sources","apple,lyricsplus,spotify,qq,musixmatch").orEmpty())}
 var language by rememberPreference(TranslateLanguageKey,java.util.Locale.getDefault().language)
 var importFor by remember {mutableStateOf<String?>(null)}
 val localPicker=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()){uri->
  val id=importFor
  if(uri!=null && id!=null)scope.launch {
   val file=com.music.echo.songedit.LyricsFileReader.read(context,uri)
   if(file!=null){LocalLrcStore.save(context,id,file.text);database.query {upsert(echo.music.iad1tya.db.entities.LyricsEntity(id,file.text,"Custom"))};AmbioPillFeedback.show(context,"Local lyrics saved")}else AmbioPillFeedback.show(context,"Could not read this .lrc file")
  }
 }

 fun save(){p.edit().putString("order",order.joinToString(",")).putString("primary",primary).putStringSet("disabled",disabled).putString("sources",sources).apply()}
 OutlinedButton(onClick={open=true},modifier=Modifier.fillMaxWidth()) {Text(if(perTrack)"Lyrics Source / Provider" else "Lyrics Provider · ${if(primary=="Auto")"Auto (Priority Order)" else primary}")}
 if(perTrack && currentTrack != null && connection != null) {
  var picking by remember(currentTrack.id) { mutableStateOf(false) }
  OutlinedButton(onClick={picking=true},modifier=Modifier.fillMaxWidth()) {Text("Audio Sources")}
  if(picking) ManualSourcePicker(currentTrack.title,currentTrack.artists.joinToString { it.name },currentTrack.id,
    duration=currentTrack.duration, onSelect={_,_->picking=false;connection.reloadSource(currentTrack.id)},
    onReset={picking=false;connection.reloadSource(currentTrack.id)},onDismiss={picking=false})
 }
 if(open)ModalBottomSheet(onDismissRequest={open=false},dragHandle={AnimePeekHandle()}) {
  Column(Modifier.fillMaxWidth().heightIn(max=620.dp).verticalScroll(rememberScrollState()).padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
   Text("Lyrics Source / Provider",style=MaterialTheme.typography.headlineSmall)
   Text("Imported .lrc files stay on-device and take priority. Choose a live source for this track, or set automatic lookup order.",style=MaterialTheme.typography.bodySmall)
   if(perTrack)Text(if(checkingAvailability)"Checking sources for this track…" else "Available for this track · ${available.size}",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
   TextButton(onClick={primary="Auto";save()}){Text(if(primary=="Auto")"✓ Auto (Priority Order)" else "Auto (Priority Order)")}
   val shownOrder=if(perTrack)ProviderPolicy.availableFirst(order,available) else order
   if(perTrack && available.isNotEmpty())Text("AVAILABLE NOW",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
   shownOrder.forEachIndexed { index,name ->
    Surface(shape=MaterialTheme.shapes.large,color=MaterialTheme.colorScheme.surfaceContainerHigh) {
     Column(Modifier.fillMaxWidth().padding(12.dp)) {
      Row {
       Column(Modifier.weight(1f)) {
        Text(if(name=="Local")"Local .lrc" else LyricsProviderRegistry.getDisplayName(name),style=MaterialTheme.typography.titleSmall)
        Text(buildString { append(when(name){"YouLyPlus","BetterLyrics","Paxsenix","Unison"->"Word-Synced · Line-Synced · Plain";"YouTubeMusic"->"Plain";else->"Line-Synced · Plain"});if(perTrack)append(if(name in available)" · Available" else " · Not found") },style=MaterialTheme.typography.labelSmall)
       }
       Switch(checked=name !in disabled,onCheckedChange={on->disabled=if(on)disabled-name else disabled+name;save()})
      }
      Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
       val savedIndex=order.indexOf(name)
       TextButton(enabled=savedIndex>0,onClick={order=order.toMutableList().apply {add(savedIndex-1,removeAt(savedIndex))};save()}){Text("↑")}
       TextButton(enabled=savedIndex<order.lastIndex,onClick={order=order.toMutableList().apply {add(savedIndex+1,removeAt(savedIndex))};save()}){Text("↓")}
       TextButton(onClick={primary=name;disabled=disabled-name;save()}){Text(if(primary==name)"✓ Primary" else "Primary")}
       if(perTrack)TextButton(enabled=busy==null && name !in disabled,onClick={
        val track=connection?.mediaMetadata?.value?:return@TextButton
        busy=name
        scope.launch {
         try {
          val helper=dagger.hilt.android.EntryPointAccessors.fromApplication(context,echo.music.iad1tya.di.LyricsHelperEntryPoint::class.java).lyricsHelper()
          val result=withContext(Dispatchers.IO){helper.fetchCandidate(track,(if(name=="Local")LocalLrcProvider(context) else LyricsProviderRegistry.getProviderByName(name)!!),index,fresh=true)}
          if(result!=null){helper.rememberChoice(track.id,echo.music.iad1tya.playback.LyricsWithProvider(result.lyrics,result.providerName));database.query {upsert(echo.music.iad1tya.db.entities.LyricsEntity(track.id,result.lyrics,result.providerName))};AmbioPillFeedback.show(context,"Lyrics synced · ${result.providerName}");open=false}
          else AmbioPillFeedback.show(context,"No lyrics from this provider. Try another.")
         } catch(c:kotlinx.coroutines.CancellationException){throw c} catch(_:Exception){AmbioPillFeedback.show(context,"Provider failed. Try again.")} finally {busy=null}
        }
       }){Text(if(busy==name)"Fetching…" else "Use now")}
      }
     }
    }
   }
   Text("Import local .lrc from Timing options · Word / Line / Plain",style=MaterialTheme.typography.titleSmall)
   Text("Use Import local .lrc in Lyrics options to select a file. Explicit imports are retained offline.",style=MaterialTheme.typography.bodySmall)
   OutlinedTextField(sources,{sources=it;save()},label={Text("LyricsPlus source order (comma-separated)")},supportingText={Text("apple, lyricsplus, spotify, qq, musixmatch — availability depends on the server")})
   TextButton(onClick={importFor=connection?.mediaMetadata?.value?.id;if(importFor!=null)localPicker.launch(arrayOf("*/*")) else AmbioPillFeedback.show(context,"Play a track before importing lyrics")}){Text("Import local .lrc")}
   Text("Translation target",style=MaterialTheme.typography.titleSmall)
   Row(Modifier.horizontalScroll(rememberScrollState())) { listOf(java.util.Locale.getDefault().language,"en","ml","hi","ar","ja").distinct().forEach {code->TextButton(onClick={language=code}){Text(if(language==code)"✓ $code" else code)}} }
   OutlinedTextField(language,{language=it.trim().take(12)},label={Text("Language code")})
   TextButton(onClick={LyricsTranslationHelper.clearCache();LyricsTranslationHelper.triggerManualTranslation();AmbioPillFeedback.show(context,"Retrying translation")}){Text("Retry translation (clear failed results)")}
   Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
  }
 }
}
