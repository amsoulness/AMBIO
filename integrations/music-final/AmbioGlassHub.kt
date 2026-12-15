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
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** AMBIO Hub for the Music experience and app-level utilities. */
@Composable
fun AmbioGlassHub(onMusic:()->Unit,onUpdates:()->Unit,onNotifications:()->Unit) {
 val c=LocalContext.current
 val scroll=rememberScrollState()
 MaterialTheme(colorScheme=darkColorScheme(primary=Color(0xFFE6C78A),secondary=Color(0xFF38BDF8),background=Color(0xFF090812),surface=Color(0xFF191422))) {
  Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF21102F),Color(0xFF090812)))).safeDrawingPadding().verticalScroll(scroll).padding(24.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
   AnimeHero("AMBIO",scroll={scroll.value.toFloat()})
   Text("AMBIO",style=MaterialTheme.typography.displayMedium,color=Color.White)
   Text("by Aslns",color=Color(0xFFE6C78A))
   Text("Make the moment yours.",style=MaterialTheme.typography.headlineSmall,color=Color.White)
   Text("Your music. Your people. One place.",color=Color(0xFFCAC0D9))
   listOf(Triple("Music","Find your sound. Keep it playing.",onMusic)).forEachIndexed {index,(title,detail,action)->
    val source=remember {MutableInteractionSource()}
    Surface(onClick=action,interactionSource=source,modifier=Modifier.fillMaxWidth().musicOverlayEntrance(index*18L).musicPress(source),shape=RoundedCornerShape(28.dp),color=Color.White.copy(alpha=.055f),border=BorderStroke(1.dp,Color.White.copy(alpha=.14f))) {
     Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(title,style=MaterialTheme.typography.titleLarge,color=Color.White);Text(detail,color=Color(0xFFCAC0D9))}
    }
   }
   listOf("Report a bug" to {com.music.echo.BugReporter.open(c,"Hub")}, "Support AMBIO · Buy Me a Coffee" to {com.music.echo.BugReporter.coffee(c)}, "App updates" to onUpdates,"Notifications & playback controls" to onNotifications,"Discord · @amsoulness" to {try {c.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://discord.com/users/990879802686840842")))}catch(_:RuntimeException){AmbioPillFeedback.show(c,"No app can open this link")}}).forEachIndexed {index,(title,action)->
    val source=remember {MutableInteractionSource()}
    OutlinedButton(onClick=action,interactionSource=source,modifier=Modifier.fillMaxWidth().musicOverlayEntrance((index+2)*18L).musicPress(source),contentPadding=PaddingValues(18.dp)){Text(title)}
   }
  }
 }
}
