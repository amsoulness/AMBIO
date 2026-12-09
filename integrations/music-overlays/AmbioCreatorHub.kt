package echo.music.iad1tya.ui.musicdesign

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.BuildConfig
import echo.music.iad1tya.LocalPlayerAwareWindowInsets
import echo.music.iad1tya.R

private data class CreatorLink(val title:String,val value:String)
private val creatorLinks=listOf(
 CreatorLink("Website","https://aslns.online"),
 CreatorLink("GitHub","https://github.com/amsoulness"),
 CreatorLink("Instagram","https://www.instagram.com/ft.aslns/"),
 CreatorLink("LinkedIn","https://linkedin.com/in/aslns/"),
 CreatorLink("Discord","https://discord.com/users/990879802686840842"),
 CreatorLink("WhatsApp","https://wa.me/918848060663"),
 CreatorLink("Email","mailto:godblessyou20061@gmail.com"))

private fun openCreatorLink(context:Context,value:String) {
 try {
  val intent=Intent(if(value.startsWith("mailto:"))Intent.ACTION_SENDTO else Intent.ACTION_VIEW,Uri.parse(value))
  context.startActivity(intent)
 } catch(_:RuntimeException) {
  AmbioPillFeedback.show(context,"No app is available to open this link")
 }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbioCreatorHub(scrollBehavior:TopAppBarScrollBehavior,onBack:()->Unit) {
 val context=LocalContext.current
 val haptic=LocalHapticFeedback.current
 var credits by rememberSaveableCreatorState()
 val frame=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=.45f))
 Scaffold(topBar={TopAppBar(title={Text("About AMBIO")},scrollBehavior=scrollBehavior,
  navigationIcon={TextButton(onClick=onBack){Text("Back")}})}) { padding ->
  Column(Modifier.fillMaxSize().padding(padding)
   .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Bottom))
   .verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
   Surface(Modifier.fillMaxWidth().musicOverlayEntrance(),shape=RoundedCornerShape(28.dp),
    color=MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha=.92f),border=frame) {
    Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
     Image(painterResource(R.drawable.ambient_logo_v2),"AMBIO logo",Modifier.size(72.dp))
     Text("AMBIO",style=MaterialTheme.typography.displaySmall,fontWeight=FontWeight.Bold)
     Text("AMSOULNESS / ASLNS",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
     Text("Emmanuel Cherian",style=MaterialTheme.typography.titleLarge)
     Text("BCA student from Kerala, India. I build web projects, explore automation, and create cinematic video edits.",style=MaterialTheme.typography.bodyMedium)
     HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.45f))
     Text("Version "+BuildConfig.VERSION_NAME+" · Build "+BuildConfig.VERSION_CODE,style=MaterialTheme.typography.labelMedium)
    }
   }
   Text("Connect",style=MaterialTheme.typography.titleLarge)
   Text("Tap to open · Hold to copy",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   creatorLinks.chunked(2).forEach { pair ->
    Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
     pair.forEach { link ->
      Surface(Modifier.weight(1f).combinedClickable(
       onClick={haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);openCreatorLink(context,link.value)},
       onLongClick={
        try {
         val value=link.value.removePrefix("mailto:")
         (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(link.title,value))
         haptic.performHapticFeedback(HapticFeedbackType.LongPress)
         AmbioPillFeedback.show(context,"Copied to clipboard")
        } catch(_:RuntimeException){AmbioPillFeedback.show(context,"Could not copy to clipboard")}
       }),shape=RoundedCornerShape(22.dp),border=frame,color=MaterialTheme.colorScheme.surfaceContainer.copy(alpha=.9f)) {
       Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        CreatorLinkGlyph(Modifier.size(22.dp))
        Text(link.title,style=MaterialTheme.typography.titleSmall)
       }
      }
     }
     if(pair.size==1)Spacer(Modifier.weight(1f))
    }
   }
   OutlinedButton(onClick={credits=true},modifier=Modifier.fillMaxWidth()) {Text("Open-Source Credits & Licenses")}
   TextButton(onClick={openCreatorLink(context,"https://github.com/amsoulness/AMBIO/releases")},modifier=Modifier.align(Alignment.CenterHorizontally)){Text("Downloads & release notes")}
   Spacer(Modifier.height(24.dp))
  }
 }
 if(credits)ModalBottomSheet(onDismissRequest={credits=false},dragHandle={AmbioMusicHandle()},
  containerColor=MaterialTheme.colorScheme.surfaceContainerHigh,shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp)) {
  Column(Modifier.fillMaxWidth().heightIn(max=520.dp).verticalScroll(rememberScrollState()).padding(horizontal=24.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
   Text("Built with open source",style=MaterialTheme.typography.headlineSmall)
   Text("Original authors and contributors retain credit. AMBIO integration and design by Aslns.")
   listOf(
    CreatorLink("LyricsPlus · timed lyrics","https://github.com/ibratabian17/LyricsPlus"),
    CreatorLink("LRCLIB · lyrics","https://lrclib.net"),
    CreatorLink("Echo Music · music foundation","https://github.com/EchoMusicApp/Echo-Music"),
    CreatorLink("Synkplay · watch-together foundation","https://github.com/yuroyami/syncplay-mobile"),
    CreatorLink("Mochy Music · lyrics inspiration","https://github.com/realidkroo/Mochy-Music"),
    CreatorLink("AndroidX · Compose & Media3","https://developer.android.com/jetpack/androidx"),
    CreatorLink("Full licenses & acknowledgements","https://github.com/amsoulness/AMBIO/tree/main/LICENSES")
   ).forEach { link -> TextButton(onClick={openCreatorLink(context,link.value)},modifier=Modifier.fillMaxWidth()){Text(link.title)} }
   Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
  }
 }
}

@Composable
private fun rememberSaveableCreatorState()=androidx.compose.runtime.saveable.rememberSaveable {mutableStateOf(false)}

/** Small custom vector arrow; no icon-font or extended-icon dependency. */
@Composable
private fun CreatorLinkGlyph(modifier:Modifier) {
 val color=MaterialTheme.colorScheme.primary
 Canvas(modifier){
  val w=size.width;val h=size.height;val stroke=2.dp.toPx()
  drawLine(color,Offset(w*.22f,h*.78f),Offset(w*.78f,h*.22f),stroke,StrokeCap.Round)
  drawLine(color,Offset(w*.38f,h*.22f),Offset(w*.78f,h*.22f),stroke,StrokeCap.Round)
  drawLine(color,Offset(w*.78f,h*.22f),Offset(w*.78f,h*.62f),stroke,StrokeCap.Round)
 }
}
