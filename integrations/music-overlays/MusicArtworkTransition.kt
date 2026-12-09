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

internal class ArtworkBinding(val modifier:Modifier,val transitionActive:()->Boolean,val matched:()->Boolean)

@Composable
internal fun rememberArtworkBinding(id:String?,full:Boolean):ArtworkBinding? {
 val binding=LocalArtworkTransition.current?:return null
 if(id.isNullOrBlank())return null
 val active=LocalArtworkSourceActive.current
 return with(binding.scope) {
  val shared=rememberSharedContentState(ArtworkKey(id))
  val modifier=Modifier.sharedElementWithCallerManagedVisibility(shared,
   visible=binding.full==full && (full || active),
   boundsTransform={_,_->spring(dampingRatio=.94f,stiffness=320f)},renderInOverlayDuringTransition=true)
  ArtworkBinding(modifier,{binding.scope.isTransitionActive},{shared.isMatchFound})
 }
}

/** Compatibility only. Persistent artwork must never be governed by shared visibility. */
@Composable
fun Modifier.musicSharedArtwork(url:String?,full:Boolean):Modifier=this
