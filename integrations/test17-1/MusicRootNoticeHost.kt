package echo.music.iad1tya.ui.musicdesign
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.awaitCancellation

/** Optional first-run notices attach only to a resumed, framed window with safe root locals. */
@Composable
fun MusicRootNoticeHost(){
 val owner=LocalLifecycleOwner.current
 var ready by remember {mutableStateOf(false)}
 LaunchedEffect(owner){owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED){
  withFrameNanos {};withFrameNanos {};ready=true
  try {awaitCancellation()} finally {ready=false}
 }}
 if(ready)CompositionLocalProvider(
  echo.music.iad1tya.LocalPlayerConnection provides null,
  echo.music.iad1tya.LocalPlayerAwareWindowInsets provides WindowInsets.systemBars,
 ){MusicNoticeHost()}
}
