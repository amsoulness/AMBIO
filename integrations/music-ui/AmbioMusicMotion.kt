package echo.music.iad1tya.ui.musicdesign

import android.app.ActivityManager
import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import echo.music.iad1tya.utils.rememberPreference

private val SpeedKey=floatPreferencesKey("ambio.music.motion.speed")
private val BlurKey=stringPreferencesKey("ambio.music.surface.quality")

@Immutable
data class MusicMotionPolicy(val speed:Float,val reduced:Boolean) {
    fun overlay():FiniteAnimationSpec<Float> = if(reduced) snap() else spring(dampingRatio=0.88f,stiffness=420f*speed*speed)
    fun playerMorph():FiniteAnimationSpec<Float> = if(reduced) snap() else spring(dampingRatio=0.94f,stiffness=320f*speed*speed)
    fun microTap():FiniteAnimationSpec<Float> = if(reduced) snap() else spring(dampingRatio=0.82f,stiffness=760f*speed*speed)
}

@Composable
fun rememberMusicMotionPolicy():MusicMotionPolicy {
    val context=LocalContext.current
    val speed by rememberPreference(SpeedKey,1f)
    // Settings are read on entry; Compose also honours the system duration scale.
    val reduced=remember(context) {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice==true ||
        Settings.Global.getFloat(context.contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f
    }
    return remember(speed,reduced){MusicMotionPolicy(speed.coerceIn(0.65f,1.5f),reduced)}
}

fun Modifier.musicOverlayEntrance(delayMs:Long=0)=composed {
    val policy=rememberMusicMotionPolicy()
    val progress=remember { Animatable(if(policy.reduced)1f else 0f) }
    LaunchedEffect(policy.reduced) {
        if(policy.reduced)progress.snapTo(1f) else {
            kotlinx.coroutines.delay(delayMs)
            progress.animateTo(1f,policy.overlay())
        }
    }
    graphicsLayer {
        alpha=progress.value
        scaleX=0.97f+0.03f*progress.value;scaleY=scaleX
        translationY=(1f-progress.value)*10.dp.toPx()
    }
}

@Composable
fun MusicAtmosphereSettings() {
    val tick=rememberMusicHaptic()
    var popup by remember { mutableStateOf(false) }
    var speed by rememberPreference(SpeedKey,1f)
    var quality by rememberPreference(BlurKey,"Balanced")
    val player=echo.music.iad1tya.LocalPlayerConnection.current
    val metadata=player?.mediaMetadata?.collectAsState()?.value
    Surface(shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("AMBIO atmosphere",style=MaterialTheme.typography.titleLarge)
            Text("Music-only motion and depth",style=MaterialTheme.typography.bodySmall)
            Box(Modifier.fillMaxWidth().height(112.dp)) {
                MusicAtmosphere(metadata?.thumbnailUrl,quality,Modifier.matchParentSize())
                Column(Modifier.padding(16.dp).musicOverlayEntrance()) {
                    Text(metadata?.title?:"Your sound. In focus.",maxLines=1,style=MaterialTheme.typography.titleMedium)
                    Text("Live artwork atmosphere",style=MaterialTheme.typography.bodySmall)
                }
            }
            Box {
                TextButton(onClick={popup=true;tick()}) { Text("Preview floating menu") }
                AmbioMusicPopup(popup,{popup=false}) {
                    DropdownMenuItem(text={Text("AMBIO atmosphere")},onClick={popup=false;tick()})
                    DropdownMenuItem(text={Text("Keep music in focus")},onClick={popup=false;tick()})
                }
            }
            Text("Blur quality")
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf("Off","Balanced","Ultra").forEach { option ->
                    FilterChip(selected=quality==option,onClick={quality=option;tick()},label={Text(option)})
                }
            }
            Text("Animation speed: ${"%.2f".format(speed)}×")
            Slider(value=speed,onValueChange={speed=it},valueRange=0.65f..1.5f)
            Text("Reduced effects are automatic on low-memory devices. Android’s animation settings are respected.",style=MaterialTheme.typography.bodySmall)
        }
    }
}

fun Modifier.musicOverlayDepth(open:Boolean)=composed {
    val policy=rememberMusicMotionPolicy()
    val depth by animateFloatAsState(if(open && !policy.reduced)0.96f else 1f,policy.playerMorph(),label="musicOverlayDepth")
    graphicsLayer { scaleX=depth;scaleY=depth }
}
