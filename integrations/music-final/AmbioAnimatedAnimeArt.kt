package echo.music.iad1tya.ui.musicdesign
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

@Composable
fun AmbioAnimatedAnimeArt(role:String,modifier:Modifier=Modifier,scroll:()->Float={0f},playing:()->Boolean={false},content:@Composable (Modifier)->Unit) {
 val c=LocalContext.current;val config=rememberAnimeConfig();val policy=rememberMusicMotionPolicy();val lifecycle=LocalLifecycleOwner.current
 val p=remember {AnimePrefs.prefs(c)};var animate by remember {mutableStateOf(p.getBoolean("animate",true))};var glow by remember {mutableStateOf(p.getBoolean("reactive",true))}
 DisposableEffect(p){val listener=android.content.SharedPreferences.OnSharedPreferenceChangeListener {_,_->animate=p.getBoolean("animate",true);glow=p.getBoolean("reactive",true)};p.registerOnSharedPreferenceChangeListener(listener);onDispose {p.unregisterOnSharedPreferenceChangeListener(listener)}}
 var visible by remember {mutableStateOf(false)}
 val phase=remember {Animatable(0f)};val entrance=remember {Animatable(1f)};val bounce=remember {Animatable(0f)};val scope=rememberCoroutineScope();val haptic=LocalHapticFeedback.current
 val enabled=AnimeMotionPolicy.enabled(config.intensity,animate,policy.reduced,visible)
 LaunchedEffect(enabled,role,lifecycle){
  if(!enabled){phase.snapTo(0f);entrance.snapTo(1f);return@LaunchedEffect}
  lifecycle.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED){
   entrance.snapTo(0f);delay(70);entrance.animateTo(1f,spring(dampingRatio=.62f,stiffness=360f))
   while(true){phase.snapTo(0f);phase.animateTo(6.283185f,tween(if(role=="empty")6800 else 4800,easing=LinearEasing))}
  }
 }
 Box(modifier.onGloballyPositioned {coordinates->val bounds=coordinates.boundsInWindow();val height=c.resources.displayMetrics.heightPixels;visible=coordinates.isAttached&&bounds.width>0&&bounds.height>0&&bounds.bottom>0&&bounds.top<height}) {
  val banner=role in listOf("hero","creator_banner","watermark")
  content(Modifier.matchParentSize().graphicsLayer {
   val wave=if(enabled)sin(phase.value) else 0f
   val enter=entrance.value
   alpha=enter.coerceIn(0f,1f);translationY=if(enabled)wave*3.dp.toPx()+(1f-enter)*24.dp.toPx()-bounce.value*7.dp.toPx()-(if(banner)scroll().coerceIn(0f,120f)*.12f else 0f) else 0f
   val base=if(role=="empty")1f+.011f*(wave+1f) else if(banner)1.02f+.006f*wave else 1f
   scaleX=base*(if(role=="chibi").5f+.5f*enter else .82f+.18f*enter)+bounce.value*.04f;scaleY=scaleX
   rotationZ=if(enabled&&!banner)wave*1.6f+bounce.value*5f else 0f
   transformOrigin=TransformOrigin(.5f,1f)
  }.clickable(enabled=enabled&&role=="peek") {haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);scope.launch {bounce.snapTo(1f);bounce.animateTo(0f,spring(.4f,500f))}})
  if(enabled)Canvas(Modifier.matchParentSize()) {
   val wave=sin(phase.value)
   if(role=="update"||(glow&&playing()))drawCircle(Color(0xFFA855F7).copy(alpha=.035f+.02f*(wave+1)),radius=size.minDimension*.42f,center=center)
   if(banner)repeat(12){i->val x=size.width*(i+1)/13f;val height=(3f+6f*(1f+sin(phase.value+i*.6f))).dp.toPx();drawLine(Color(0xFF38BDF8).copy(alpha=.09f),Offset(x,size.height*.88f-height),Offset(x,size.height*.88f),strokeWidth=2.dp.toPx())}
   repeat(4){i->val t=((phase.value/6.283185f+i*.23f)%1f);val x=size.width*(.15f+i*.22f);val y=size.height*(1f-t);drawCircle(Color(0xFFCEA4FF).copy(alpha=(sin(t*3.14159f)*.4f).coerceIn(0f,1f)),radius=(1.5f+i%2).dp.toPx(),center=Offset(x,y))}
  }
 }
}
