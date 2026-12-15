package echo.music.iad1tya.ui.component

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.cos
import kotlin.math.sin

/** A six-sided control rotating independently from its upright playback glyph. */
data class AmbientPlayShape(val rotationDegrees: Float) : Shape {
  override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
    val radius = size.minDimension * 0.48f
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val path = Path().apply {
      repeat(6) { index ->
        val angle = Math.toRadians((rotationDegrees - 30f + index * 60f).toDouble())
        val x = centerX + radius * cos(angle).toFloat()
        val y = centerY + radius * sin(angle).toFloat()
        if (index == 0) moveTo(x, y) else lineTo(x, y)
      }
      close()
    }
    return Outline.Generic(path)
  }
}
