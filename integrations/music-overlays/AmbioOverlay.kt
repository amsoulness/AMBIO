package echo.music.iad1tya.ui.musicdesign

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.window.PopupProperties

@Composable
fun AmbioAlertDialog(onDismissRequest:()->Unit,confirmButton:@Composable ()->Unit,
 modifier:Modifier=Modifier,dismissButton:(@Composable ()->Unit)?=null,icon:(@Composable ()->Unit)?=null,
 title:(@Composable ()->Unit)?=null,text:(@Composable ()->Unit)?=null,
 shape:Shape=RoundedCornerShape(28.dp),containerColor:Color=MaterialTheme.colorScheme.surfaceContainerHigh,
 iconContentColor:Color=MaterialTheme.colorScheme.secondary,titleContentColor:Color=MaterialTheme.colorScheme.onSurface,
 textContentColor:Color=MaterialTheme.colorScheme.onSurfaceVariant,tonalElevation:Dp=0.dp,
 properties:DialogProperties=DialogProperties()) {
 Dialog(onDismissRequest,properties=properties) {
  Surface(modifier.musicOverlayEntrance(),shape=shape,color=containerColor,
   border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=0.55f)),tonalElevation=tonalElevation) {
   Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
    icon?.let { androidx.compose.runtime.CompositionLocalProvider(LocalContentColor provides iconContentColor){it()} }
    title?.let { androidx.compose.runtime.CompositionLocalProvider(LocalContentColor provides titleContentColor){ProvideTextStyle(MaterialTheme.typography.headlineSmall){it()}} }
    text?.let { androidx.compose.runtime.CompositionLocalProvider(LocalContentColor provides textContentColor){ProvideTextStyle(MaterialTheme.typography.bodyMedium){it()}} }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) { dismissButton?.invoke();Spacer(Modifier.width(8.dp));confirmButton() }
   }
  }
 }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbioAlertDialog(onDismissRequest:()->Unit,modifier:Modifier=Modifier,
 properties:DialogProperties=DialogProperties(),content:@Composable ()->Unit) {
 Dialog(onDismissRequest,properties=properties){Box(modifier.musicOverlayEntrance()){content()}}
}

@Composable
fun AmbioDropdownMenu(expanded:Boolean,onDismissRequest:()->Unit,modifier:Modifier=Modifier,
 offset:DpOffset=DpOffset.Zero,scrollState:ScrollState=rememberScrollState(),
 properties:PopupProperties=PopupProperties(focusable=true),shape:Shape=RoundedCornerShape(22.dp),
 containerColor:Color=MaterialTheme.colorScheme.surfaceContainerHigh,tonalElevation:Dp=0.dp,
 shadowElevation:Dp=8.dp,border:BorderStroke?=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=0.55f)),
 content:@Composable ColumnScope.()->Unit) {
 androidx.compose.material3.DropdownMenu(expanded,onDismissRequest,modifier.musicOverlayEntrance(),offset,
  scrollState=scrollState,properties=properties,shape=shape,containerColor=containerColor,
  tonalElevation=tonalElevation,shadowElevation=shadowElevation,border=border) {
   val entrance=androidx.compose.runtime.remember{MusicMenuEntrance()}
   androidx.compose.runtime.CompositionLocalProvider(LocalMusicMenuEntrance provides entrance) { content() }
  }
}

/** Snackbar callers retain action results; their Music host renders the unified pill. */
@Composable
fun AmbioSnackbarHost(hostState:SnackbarHostState,modifier:Modifier=Modifier,
 snackbar:@Composable (SnackbarData)->Unit={}) {
 val context=androidx.compose.ui.platform.LocalContext.current
 val data=hostState.currentSnackbarData
 androidx.compose.runtime.LaunchedEffect(data) {
  if(data!=null) {
   AmbioPillFeedback.show(context,data.visuals.message,
    duration=if(data.visuals.duration==SnackbarDuration.Short)0 else 1,
    actionLabel=data.visuals.actionLabel,
    action=if(data.visuals.actionLabel!=null)({data.performAction()}) else null)
   kotlinx.coroutines.delay(if(data.visuals.duration==SnackbarDuration.Short)2800L else 4500L)
   data.dismiss()
  }
 }
}

suspend fun SnackbarHostState.showMusicSnackbar(message:String,actionLabel:String?=null,
 withDismissAction:Boolean=false,duration:SnackbarDuration=if(actionLabel==null)SnackbarDuration.Short else SnackbarDuration.Indefinite):SnackbarResult {
 currentSnackbarData?.dismiss()
 return showSnackbar(message,actionLabel,withDismissAction,duration)
}
suspend fun SnackbarHostState.showMusicSnackbar(visuals:SnackbarVisuals):SnackbarResult {
 currentSnackbarData?.dismiss()
 return showSnackbar(visuals)
}
