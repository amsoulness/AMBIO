package echo.music.iad1tya.ui.musicdesign
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

@Composable
fun AmbioMusicHandle() {
 var pressed by remember {mutableStateOf(false)}
 val haptic=rememberMusicHaptic()
 val policy=rememberMusicMotionPolicy()
 val width by animateFloatAsState(if(pressed)1.16f else 1f,policy.microTap(),label="musicSheetHandle")
 Box(Modifier.fillMaxWidth().height(36.dp).pointerInput(Unit){
  awaitEachGesture {
   awaitFirstDown(requireUnconsumed=false);pressed=true;haptic()
   try {waitForUpOrCancellation()} finally {pressed=false}
  }
 },contentAlignment=Alignment.Center) {
  Box(Modifier.size(36.dp,4.dp).graphicsLayer {scaleX=width}.background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.55f),RoundedCornerShape(50)))
 }
}

fun Modifier.musicHairlineProgress(progress:()->Float):Modifier = this.then(Modifier.drawWithContent {
 drawContent()
 val y=size.height-1.dp.toPx()
 drawLine(androidx.compose.ui.graphics.Color.White.copy(alpha=0.12f),androidx.compose.ui.geometry.Offset(0f,y),androidx.compose.ui.geometry.Offset(size.width,y),strokeWidth=1.dp.toPx())
 drawLine(androidx.compose.ui.graphics.Color(0xFFFFD52A),androidx.compose.ui.geometry.Offset(0f,y),androidx.compose.ui.geometry.Offset(size.width*progress().coerceIn(0f,1f),y),strokeWidth=1.dp.toPx())
})
