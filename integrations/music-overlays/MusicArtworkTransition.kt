package echo.music.iad1tya.ui.musicdesign
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import echo.music.iad1tya.ui.component.BottomSheetState

private data class ArtworkKey(val url:String)
private data class ArtworkTransition(val scope:SharedTransitionScope,val full:Boolean)
private val LocalArtworkTransition=staticCompositionLocalOf<ArtworkTransition?>{null}

/** Caller-managed bounds keep the existing drag state and swipe-to-skip controls. */
@Composable
fun MusicArtworkTransition(state:BottomSheetState,content:@Composable ()->Unit) {
 val policy=rememberMusicMotionPolicy()
 val full by remember(state){derivedStateOf {state.progress>=0.5f}}
 if(policy.reduced){content();return}
 SharedTransitionLayout {
  CompositionLocalProvider(LocalArtworkTransition provides ArtworkTransition(this,full),content=content)
 }
}

@Composable
fun Modifier.musicSharedArtwork(url:String?,full:Boolean):Modifier {
 val binding=LocalArtworkTransition.current?:return this
 if(url.isNullOrBlank())return this
 return with(binding.scope) {
  this@musicSharedArtwork.sharedElementWithCallerManagedVisibility(
   rememberSharedContentState(ArtworkKey(url)),visible=binding.full==full,
   boundsTransform={_,_->spring(dampingRatio=0.94f,stiffness=320f)},renderInOverlayDuringTransition=true)
 }
}
