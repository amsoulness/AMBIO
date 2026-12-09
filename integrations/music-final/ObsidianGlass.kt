package echo.music.iad1tya.ui.musicdesign
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

fun ColorScheme.ambioObsidian()=copy(background=Color(0xFF090812),surface=Color(0xFF100D18),surfaceContainerLowest=Color(0xFF0B0911),surfaceContainerLow=Color(0xFF17121F),surfaceContainer=Color(0xFF1C1728),surfaceContainerHigh=Color(0xFF251E33),surfaceContainerHighest=Color(0xFF302640),primary=Color(0xFFE6C78A),onPrimary=Color(0xFF261D0D),secondary=Color(0xFF38BDF8),tertiary=Color(0xFFA855F7),outlineVariant=Color(0xFF4B3B61))
fun Modifier.musicGlassRow(active:Boolean=false)=drawBehind {
 val radius=CornerRadius(18.dp.toPx())
 drawRoundRect(Brush.linearGradient(listOf(Color(0xFFA855F7).copy(alpha=if(active).14f else .035f),Color(0xFF38BDF8).copy(alpha=.025f))),cornerRadius=radius)
 drawRoundRect(Color.White.copy(alpha=if(active).18f else .07f),cornerRadius=radius,style=Stroke(1.dp.toPx()))
}
fun Modifier.musicFocusGlow(focused:Boolean)=drawBehind {
 drawRoundRect(Color(0xFF1C1728).copy(alpha=.7f),cornerRadius=CornerRadius(20.dp.toPx()))
 drawRoundRect(if(focused)Color(0xFFA855F7).copy(alpha=.7f) else Color.White.copy(alpha=.12f),cornerRadius=CornerRadius(20.dp.toPx()),style=Stroke(1.dp.toPx()))
}
fun Modifier.musicSelectedBounce(selected:Boolean)=composed {
 val policy=rememberMusicMotionPolicy();val scale=remember {Animatable(1f)}
 LaunchedEffect(selected){if(selected&&!policy.reduced){scale.snapTo(.87f);scale.animateTo(1f,policy.microTap())}else scale.snapTo(1f)}
 graphicsLayer {scaleX=scale.value;scaleY=scale.value}
}
