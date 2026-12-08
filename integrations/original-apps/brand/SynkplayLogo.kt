package app.uicomponents

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale

@Composable
fun SynkplayLogo(modifier: Modifier) {
  Canvas(modifier) {
    scale(size.minDimension / 108f, size.minDimension / 108f, Offset.Zero) {
      drawRoundRect(Color(0xFF0C0B0B), size = androidx.compose.ui.geometry.Size(108f, 108f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(24f))
      val a = Path().apply { moveTo(24f,67f); lineTo(43f,28f); lineTo(62f,67f); moveTo(32f,51f); lineTo(54f,51f) }
      drawPath(a, Color(0xFFF2C94C), style = Stroke(7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
      for ((x, top, bottom) in listOf(Triple(69f,45f,65f), Triple(80f,34f,76f), Triple(91f,48f,62f))) {
        drawLine(Color(0xFFE36060), Offset(x,top), Offset(x,bottom), 6f, StrokeCap.Round)
      }
    }
  }
}
