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
fun Modifier.musicTrackEntrance(id:String?)=composed {
 val c=LocalContext.current;val policy=rememberMusicMotionPolicy();val p=c.getSharedPreferences("ambio.music.transitions",0)
 var previous by remember {mutableStateOf(id)};val progress=remember {Animatable(1f)};val tick=rememberMusicHaptic()
 LaunchedEffect(id){if(previous!=id && id!=null && !policy.reduced && p.getBoolean("visual",true)){progress.snapTo(0f);tick();progress.animateTo(1f,policy.playerMorph())};previous=id}
 graphicsLayer {val q=progress.value;translationX=(1f-q)*(if(MusicSkipDirection.next)18 else -18).dp.toPx();scaleX=.965f+.035f*q;scaleY=scaleX;alpha=.7f+.3f*q}
}
@Composable
fun MusicTransitionSettings() {
 val c=LocalContext.current;val p=remember {c.getSharedPreferences("ambio.music.transitions",0)}
 var smooth by remember {mutableStateOf(p.getBoolean("smooth",true))};var visual by remember {mutableStateOf(p.getBoolean("visual",true))}
 var duration by remember {mutableFloatStateOf(p.getLong("ramp",200).toFloat())}
 var crossfade by rememberPreference(CrossfadeEnabledKey,false)
 var seconds by rememberPreference(CrossfadeDurationKey,5f)
 var gapless by rememberPreference(CrossfadeGaplessKey,true)
 var skip by rememberPreference(CrossfadeManualSkipKey,false)
 Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
  Text("Playback · Transitions",style=MaterialTheme.typography.titleLarge)
  Row {Text("Pause / Resume Smooth Fade",Modifier.weight(1f));Switch(smooth,{smooth=it;p.edit().putBoolean("smooth",it).apply()})}
  Text("Pause fade ${duration.toInt()} ms · resume ${((duration*.85f).toInt())} ms")
  Slider(duration,{duration=it;p.edit().putLong("ramp",it.toLong()).apply()},valueRange=150f..300f,steps=14)
  Row {Text("Skip audio micro-fade",Modifier.weight(1f));Switch(skip,{skip=it})}
  Row {Text("Skip transition effects",Modifier.weight(1f));Switch(visual,{visual=it;p.edit().putBoolean("visual",it).apply()})}
  Row {Text("Gapless Playback",Modifier.weight(1f));Switch(gapless,{gapless=it})}
  Row {Text("Song-to-Song Crossfade",Modifier.weight(1f));Switch(crossfade,{crossfade=it})}
  Text(if(crossfade)"${seconds.toInt()} seconds" else "Off")
  Slider(seconds.coerceIn(1f,12f),{seconds=it},enabled=crossfade,valueRange=1f..12f,steps=10)
  TextButton(onClick={crossfade=true;seconds=1f;skip=true;smooth=true;p.edit().putBoolean("smooth",true).putLong("ramp",200).apply()}){Text("Quick Smooth Fade preset")}
 }
}
