package echo.music.iad1tya.ui.musicdesign

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

/** Anchoring and accessibility are owned by Material's popup, not absolute screen coordinates. */
@Composable
fun AmbioMusicPopup(expanded:Boolean,onDismiss:()->Unit,content:@Composable ColumnScope.()->Unit) {
    DropdownMenu(expanded=expanded,onDismissRequest=onDismiss,containerColor=MaterialTheme.colorScheme.surfaceContainerHigh,
        shape=RoundedCornerShape(22.dp),border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=0.55f))) {
        Column(Modifier.widthIn(min=200.dp,max=320.dp).musicOverlayEntrance().padding(8.dp),content=content)
    }
}

@Composable
fun MusicFeedbackPill(message:String,modifier:Modifier=Modifier) {
    Surface(modifier.musicOverlayEntrance(),shape=RoundedCornerShape(50),
        color=MaterialTheme.colorScheme.inverseSurface,contentColor=MaterialTheme.colorScheme.inverseOnSurface,
        border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=0.4f))) {
        Text(message,Modifier.padding(horizontal=18.dp,vertical=10.dp),style=MaterialTheme.typography.labelLarge)
    }
}

/** Native system/view haptic settings remain authoritative. */
@Composable
fun rememberMusicHaptic():()->Unit {
    val view=LocalView.current
    val policy=rememberMusicMotionPolicy()
    return remember(view,policy.reduced) {
        val click:()->Unit = {
            if(!policy.reduced) { view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK); Unit }
        }
        click
    }
}

@Composable
fun MusicSheetSurface(content:@Composable ColumnScope.()->Unit) {
    val connection=echo.music.iad1tya.LocalPlayerConnection.current
    val track=connection?.mediaMetadata?.collectAsState()?.value
    val quality by echo.music.iad1tya.utils.rememberPreference(
        androidx.datastore.preferences.core.stringPreferencesKey("ambio.music.surface.quality"),"Balanced")
    Box(Modifier.fillMaxWidth()) {
        MusicAtmosphere(track?.thumbnailUrl,quality,Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().padding(horizontal=20.dp),content=content)
    }
}
