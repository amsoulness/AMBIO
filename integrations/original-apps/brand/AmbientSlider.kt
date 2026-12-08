package echo.music.iad1tya.ui.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/** Keeps Echo's custom track/thumb appearance using the current state-based Material API. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbientSlider(
  value: Float,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
  steps: Int = 0,
  onValueChangeFinished: (() -> Unit)? = null,
  colors: SliderColors = SliderDefaults.colors(),
  interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
  thumb: @Composable (SliderState) -> Unit = {
    SliderDefaults.Thumb(interactionSource = interactionSource, colors = colors, enabled = enabled)
  },
  track: @Composable (SliderState) -> Unit = {
    SliderDefaults.Track(sliderState = it, colors = colors, enabled = enabled)
  },
) {
  val state = remember(steps, valueRange) { SliderState(value, steps, valueRange) }
  state.value = value
  androidx.compose.material3.Slider(
    state = state, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
    onValueChangeFinished = onValueChangeFinished, colors = colors,
    interactionSource = interactionSource, thumb = thumb, track = track,
  )
}
