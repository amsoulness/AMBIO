package echo.music.iad1tya.ui.musicdesign
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import kotlinx.coroutines.delay

fun Modifier.musicMiniProgress(player:Player)=composed {
 val owner=LocalLifecycleOwner.current;val policy=rememberMusicMotionPolicy();val c=LocalContext.current
 var visible by remember {mutableStateOf(false)};val pulse=remember {Animatable(0f)}
 LaunchedEffect(player,visible,policy.reduced){if(visible)owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED){while(true){
  if(player.isPlaying&&!policy.reduced){pulse.snapTo(0f);pulse.animateTo(1f,tween(600,easing=LinearEasing))}else {pulse.snapTo(if(pulse.value==0f)1f else 0f);delay(600)}
 }}}
 onGloballyPositioned {v->val b=v.boundsInWindow();visible=v.isAttached&&b.width>0&&b.height>0&&b.bottom>0&&b.top<c.resources.displayMetrics.heightPixels}
 .drawWithContent {
  drawContent();val tick=pulse.value
  val duration=player.duration;val fraction=if(duration>0)(player.currentPosition.toFloat()/duration).coerceIn(0f,1f) else 0f
  val y=size.height-2.dp.toPx()
  drawLine(Color.White.copy(alpha=.08f),Offset(0f,y),Offset(size.width,y),strokeWidth=2.dp.toPx())
  if(fraction>0)drawLine(Brush.horizontalGradient(listOf(Color(0xFFA855F7),Color(0xFF38BDF8),Color(0xFFE6C78A))),Offset(0f,y),Offset(size.width*fraction,y),strokeWidth=2.dp.toPx())
  if(player.isPlaying)drawCircle(Color(0xFFA855F7).copy(alpha=.10f+if(policy.reduced)0f else tick*.04f),radius=3.dp.toPx(),center=Offset(size.width-9.dp.toPx(),y-6.dp.toPx()))
 }
}
