package echo.music.iad1tya.ui.musicdesign
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun MusicLiveLyricsSettings() {
 val context=LocalContext.current
 val prefs=remember(context){context.getSharedPreferences("ambio.music.liveLyrics",Context.MODE_PRIVATE)}
 var notification by remember {mutableStateOf(prefs.getBoolean("notification",false))}
 var floating by remember {mutableStateOf(prefs.getBoolean("floating",false))}
 var explain by remember {mutableStateOf(false)}
 val lifecycle=androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
 DisposableEffect(lifecycle,context) {
  val observer=androidx.lifecycle.LifecycleEventObserver {_,event->
   if(event==androidx.lifecycle.Lifecycle.Event.ON_RESUME)floating=prefs.getBoolean("floating",false) && Settings.canDrawOverlays(context)
  }
  lifecycle.addObserver(observer)
  onDispose {lifecycle.removeObserver(observer)}
 }

 Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
  Text("Live lyric notifications",style=MaterialTheme.typography.titleMedium)
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("Lyrics in Notification",Modifier.weight(1f));Switch(notification,{notification=it;prefs.edit().putBoolean("notification",it).apply()})}
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("Floating Lyrics Pill",Modifier.weight(1f));Switch(floating,{on->
   if(on && !Settings.canDrawOverlays(context))explain=true else {floating=on;prefs.edit().putBoolean("floating",on).apply()}
  })}
  Text("The floating pill needs display-over-other-apps permission. It hides when playback pauses or the screen turns off.",style=MaterialTheme.typography.bodySmall)
 }
 if(explain)AmbioAlertDialog(onDismissRequest={explain=false},title={Text("Floating lyrics, only when you choose")},
  text={Text("Allow AMBIO to display a small lyric pill over other apps. You can move, lock or close it. Playback and ordinary notifications work without this permission. After allowing access, return here and turn the switch on.")},
  dismissButton={TextButton({explain=false}){Text("Not now")}},confirmButton={TextButton({explain=false;runCatching{context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:${context.packageName}")))}}){Text("Open permission settings")}})
}
