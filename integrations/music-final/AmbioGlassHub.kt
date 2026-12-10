package echo.music.iad1tya.ui.musicdesign
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** AMBIO Hub; Watch Together is locked until the room entry is ready again. */
@Composable
fun AmbioGlassHub(onMusic:()->Unit,onUpdates:()->Unit,onNotifications:()->Unit,showWatchNoticeOnStart:Boolean=false,onWatchNoticeConsumed:()->Unit={}) {
 val c=LocalContext.current
 val scroll=rememberScrollState()
 var showWatchConstruction by remember { mutableStateOf(false) }
 var watchJoke by remember { mutableIntStateOf(-1) }
 val watchNotes=listOf(
  "Watch Together is under construction. The tiny sync goblins asked for one more coffee break.",
  "This room is locked while we tighten the bolts. No videos were harmed in the meantime.",
  "Watch Together is getting a backstage pass to the workshop. Please enjoy the music lounge meanwhile.",
  "Construction update: the pixels are wearing hard hats and will be back after their safety meeting."
 )
 fun rotateWatchMessage():Int {
  val prefs=c.getSharedPreferences("ambio_watch_construction",android.content.Context.MODE_PRIVATE)
  val next=WatchConstructionCycle.nextIndex(prefs.getInt("last_index",-1),watchNotes.size)
  prefs.edit().putInt("last_index",next).apply()
  return next
 }
 LaunchedEffect(showWatchNoticeOnStart) {
  if(showWatchNoticeOnStart) {
   watchJoke=rotateWatchMessage()
   showWatchConstruction=true
   onWatchNoticeConsumed()
  }
 }
 MaterialTheme(colorScheme=darkColorScheme(primary=Color(0xFFE6C78A),secondary=Color(0xFF38BDF8),background=Color(0xFF090812),surface=Color(0xFF191422))) {
  Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF21102F),Color(0xFF090812)))).safeDrawingPadding().verticalScroll(scroll).padding(24.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
   AnimeHero("AMBIO",scroll={scroll.value.toFloat()})
   Text("AMBIO",style=MaterialTheme.typography.displayMedium,color=Color.White)
   Text("by Aslns",color=Color(0xFFE6C78A))
   Text("Make the moment yours.",style=MaterialTheme.typography.headlineSmall,color=Color.White)
   Text("Your music. Your people. One place.",color=Color(0xFFCAC0D9))
   listOf(Triple("Music","Find your sound. Keep it playing.",onMusic),Triple("Watch Together · Under construction","Room playback is temporarily locked while we work on it.",{watchJoke=rotateWatchMessage();showWatchConstruction=true})).forEachIndexed {index,(title,detail,action)->
    val source=remember {MutableInteractionSource()}
    Surface(onClick=action,interactionSource=source,modifier=Modifier.fillMaxWidth().musicOverlayEntrance(index*18L).musicPress(source),shape=RoundedCornerShape(28.dp),color=Color.White.copy(alpha=.055f),border=BorderStroke(1.dp,Color.White.copy(alpha=.14f))) {
     Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(title,style=MaterialTheme.typography.titleLarge,color=Color.White);Text(detail,color=Color(0xFFCAC0D9))}
    }
   }
   listOf("App updates" to onUpdates,"Notifications & playback controls" to onNotifications,"Discord · @amsoulness" to {try {c.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://discord.com/users/990879802686840842")))}catch(_:RuntimeException){AmbioPillFeedback.show(c,"No app can open this link")}}).forEachIndexed {index,(title,action)->
    val source=remember {MutableInteractionSource()}
    OutlinedButton(onClick=action,interactionSource=source,modifier=Modifier.fillMaxWidth().musicOverlayEntrance((index+2)*18L).musicPress(source),contentPadding=PaddingValues(18.dp)){Text(title)}
   }
  }
  if(showWatchConstruction) Dialog(onDismissRequest={showWatchConstruction=false}) {
   Surface(shape=RoundedCornerShape(28.dp),color=Color(0xFF171220),border=BorderStroke(1.dp,Color(0xFFBA91FF).copy(alpha=.42f))) {
    Column(Modifier.background(Brush.verticalGradient(listOf(Color(0xFF271837),Color(0xFF111018)))).padding(24.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
     Text("WATCH TOGETHER",style=MaterialTheme.typography.labelLarge,color=Color(0xFFD8B9FF))
     Text("Under construction",style=MaterialTheme.typography.headlineSmall,color=Color.White)
     Text(watchNotes[watchJoke%watchNotes.size],color=Color(0xFFE2D9EC))
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      TextButton(onClick={showWatchConstruction=false}){Text("Close")}
      Spacer(Modifier.weight(1f))
      TextButton(onClick={watchJoke=rotateWatchMessage()}){Text("Another update")}
     }
     TextButton(onClick={showWatchConstruction=false;onMusic()}) { Text("Open Music") }
    }
   }
  }
 }
}
