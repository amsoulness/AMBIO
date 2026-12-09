package echo.music.iad1tya.ui.musicdesign
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import echo.music.iad1tya.ui.component.BottomSheetState

private data class ArtworkKey(val mediaId:String)
private class ArtworkTransition(val scope:SharedTransitionScope) {
 var full by mutableStateOf(false)
}
private val LocalArtworkSourceActive=staticCompositionLocalOf {true}

@Composable
fun MusicArtworkSource(active:Boolean,content:@Composable ()->Unit) {
 CompositionLocalProvider(LocalArtworkSourceActive provides active,content=content)
}

private val LocalArtworkTransition=staticCompositionLocalOf<ArtworkTransition?>{null}

/** One Music-only root includes the navigation accessory and the full player. */
@Composable
fun MusicArtworkRoot(content:@Composable ()->Unit) {
 val policy=rememberMusicMotionPolicy()
 if(policy.reduced){content();return}
 SharedTransitionLayout {
  val binding=remember(this){ArtworkTransition(this)}
  CompositionLocalProvider(LocalArtworkTransition provides binding,content=content)
 }
}

@Composable
fun MusicArtworkTransition(state:BottomSheetState,content:@Composable ()->Unit) {
 val binding=LocalArtworkTransition.current
 val full by remember(state){derivedStateOf {state.progress>=0.5f}}
 SideEffect {binding?.full=full}
 content()
}

@Composable
fun Modifier.musicSharedArtwork(url:String?,full:Boolean):Modifier {
 val binding=LocalArtworkTransition.current?:return this
 if(url.isNullOrBlank())return this
 val sourceActive=LocalArtworkSourceActive.current
 return with(binding.scope) {
  this@musicSharedArtwork.sharedElementWithCallerManagedVisibility(
   rememberSharedContentState(ArtworkKey(url)),visible=binding.full==full && (full || sourceActive),
   boundsTransform={_,_->spring(dampingRatio=0.94f,stiffness=320f)},renderInOverlayDuringTransition=true)
 }
}
