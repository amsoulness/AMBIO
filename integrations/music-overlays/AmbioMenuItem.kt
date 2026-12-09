package echo.music.iad1tya.ui.musicdesign
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

internal class MusicMenuEntrance {var next=0}
internal val LocalMusicMenuEntrance=staticCompositionLocalOf<MusicMenuEntrance?>{null}

@Composable
fun AmbioDropdownMenuItem(text:@Composable ()->Unit,onClick:()->Unit,modifier:Modifier=Modifier,
 leadingIcon:(@Composable ()->Unit)?=null,trailingIcon:(@Composable ()->Unit)?=null,
 enabled:Boolean=true,colors:MenuItemColors=MenuDefaults.itemColors(),
 contentPadding:PaddingValues=MenuDefaults.DropdownMenuItemContentPadding,
 interactionSource:MutableInteractionSource?=null) {
 val entrance=LocalMusicMenuEntrance.current
 val index=remember(entrance){entrance?.let {it.next++}?:0}
 val policy=rememberMusicMotionPolicy()
 val progress=remember(entrance){Animatable(if(policy.reduced || entrance==null)1f else 0f)}
 LaunchedEffect(entrance,policy.reduced){
  if(policy.reduced || entrance==null)progress.snapTo(1f) else {
   kotlinx.coroutines.delay((index.coerceAtMost(5)*18L))
   progress.animateTo(1f,tween(140,easing=FastOutSlowInEasing))
  }
 }
 androidx.compose.material3.DropdownMenuItem(text,onClick,modifier.graphicsLayer {
  alpha=progress.value;translationY=(1f-progress.value)*6.dp.toPx()
 },leadingIcon,trailingIcon,enabled,colors,contentPadding,interactionSource)
}
