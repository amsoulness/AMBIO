package echo.music.iad1tya.ui.musicdesign
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import echo.music.iad1tya.constants.*
import echo.music.iad1tya.utils.rememberPreference

object MusicSkipDirection {var next=true}
// Artwork movement is owned by MusicArtworkTransition. Do not stack a second
// slide/scale/fade on top of shared artwork handoff at every track change.
fun Modifier.musicTrackEntrance(id:String?):Modifier=this
@Composable
fun MusicTransitionSettings() {
 val c=LocalContext.current;val p=remember {c.getSharedPreferences("ambio.music.transitions",0)}
 var smooth by remember {mutableStateOf(p.getBoolean("smooth",true))};var visual by remember {mutableStateOf(p.getBoolean("visual",true))}
 var duration by remember {mutableFloatStateOf(p.getLong("ramp",200).toFloat())}
 var crossfade by rememberPreference(CrossfadeEnabledKey,false)
 var seconds by rememberPreference(CrossfadeDurationKey,5f)
 var gapless by rememberPreference(CrossfadeGaplessKey,true)
 var skip by rememberPreference(CrossfadeManualSkipKey,true)
 Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
  Text("Transport smoothing",style=MaterialTheme.typography.titleLarge)
  Row {Text("Pause / Resume Smooth Fade",Modifier.weight(1f));Switch(smooth,{smooth=it;p.edit().putBoolean("smooth",it).apply()})}
  Text("Pause fade ${duration.toInt()} ms · resume ${((duration*.85f).toInt())} ms")
  Slider(duration,{duration=it;p.edit().putLong("ramp",it.toLong()).apply()},valueRange=150f..300f,steps=14)







 }
}
