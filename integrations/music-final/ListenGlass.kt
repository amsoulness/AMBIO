package echo.music.iad1tya.ui.musicdesign

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

fun Modifier.listenGlass(index:Int=0)=this.musicOverlayEntrance(index.coerceIn(0,6)*18L)
fun Modifier.musicPress(source:MutableInteractionSource)=composed {
 val pressed by source.collectIsPressedAsState();val policy=rememberMusicMotionPolicy()
 val scale=remember {Animatable(1f)}
 LaunchedEffect(pressed,policy.reduced){scale.animateTo(if(pressed&&!policy.reduced).97f else 1f,policy.microTap())}
 graphicsLayer {scaleX=scale.value;scaleY=scale.value}
}
@Composable
fun ListenGlassHeader(connection:String,role:String,inRoom:Boolean) {
 val lifecycle=LocalLifecycleOwner.current
 val policy=rememberMusicMotionPolicy();val pulse=remember {Animatable(1f)}
 LaunchedEffect(connection,policy.reduced){
  if(policy.reduced)pulse.snapTo(1f) else lifecycle.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED){while(true){pulse.animateTo(.45f,tween(1000));pulse.animateTo(1f,tween(1000))}}
 }
 Surface(shape=RoundedCornerShape(28.dp),border=BorderStroke(1.dp,Color.White.copy(alpha=.12f)),color=Color(0xD51C172D),modifier=Modifier.fillMaxWidth().listenGlass()) {
  Box(Modifier.fillMaxWidth().heightIn(min=190.dp)) {
   AnimeArt("hero",Modifier.matchParentSize())
   Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color(0xF5100D1A),Color(0xAA100D1A)))))
   Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
    Text("Listen Together",style=MaterialTheme.typography.headlineMedium,color=Color.White)
    Text(if(inRoom)"One room. One shared soundtrack." else "Bring your people. Find your sound.",color=Color(0xFFD8CBEA))
    Surface(shape=RoundedCornerShape(50),color=Color.White.copy(alpha=.09f)) {
     Row(Modifier.padding(horizontal=14.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      Box(Modifier.size(7.dp).graphicsLayer {alpha=pulse.value}.background(if(connection=="CONNECTED")Color(0xFF94E7C4) else Color(0xFFF0C689),RoundedCornerShape(50)))
      Text(connection.lowercase().replaceFirstChar {it.uppercase()}+" · "+role,color=Color.White,style=MaterialTheme.typography.labelLarge)
     }
    }
   }
  }
 }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListenGlassDialog(onDismiss:()->Unit,modifier:Modifier=Modifier,icon:(@Composable ()->Unit)?=null,title:(@Composable ()->Unit)?=null,buttons:(@Composable RowScope.()->Unit)?=null,horizontalAlignment:Alignment.Horizontal=Alignment.CenterHorizontally,content:@Composable ColumnScope.()->Unit) {
 ModalBottomSheet(onDismissRequest=onDismiss,dragHandle={AnimePeekHandle()},containerColor=Color(0xFF171321),contentWindowInsets={WindowInsets.safeDrawing.union(WindowInsets.ime)}) {
  Column(modifier.fillMaxWidth().heightIn(max=560.dp).verticalScroll(rememberScrollState()).padding(horizontal=24.dp),horizontalAlignment=horizontalAlignment,verticalArrangement=Arrangement.spacedBy(14.dp)) {
   icon?.invoke();title?.invoke();content()
   if(buttons!=null)Row(Modifier.align(Alignment.End),content=buttons)
   Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
  }
 }
}
@Composable
fun ListenNowPlaying(title:String?,artist:String?,artwork:String?) {
 Surface(shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha=.65f),border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=.35f)),modifier=Modifier.fillMaxWidth().listenGlass(2)) {
  Row(Modifier.padding(18.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
   if(artwork!=null)StableMusicArtwork(artwork,title,false,Modifier.size(64.dp)) else AnimeArt("peek",Modifier.size(64.dp))
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
    Text("ROOM NOW PLAYING",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
    Text(title?:"Your next shared favourite",style=MaterialTheme.typography.titleMedium,maxLines=2)
    Text(artist?:"Choose a track to get started",style=MaterialTheme.typography.bodySmall,maxLines=1)
   }
  }
 }
}
