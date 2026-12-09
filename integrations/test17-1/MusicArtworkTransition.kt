package echo.music.iad1tya.ui.musicdesign
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import echo.music.iad1tya.ui.component.BottomSheetState
import echo.music.iad1tya.ui.component.LocalMenuState
import echo.music.iad1tya.ui.component.LocalBottomSheetPageState

private data class ArtworkKey(val namespace:String)
private class ArtworkTransition(val scope:SharedTransitionScope) {
 var full by mutableStateOf(false)
 var moving by mutableStateOf(false)
 var blocked by mutableStateOf(false)
 var revision by mutableIntStateOf(0)
 val ownership=ArtworkMorphPolicy()
}
private val LocalArtworkSourceActive=staticCompositionLocalOf {false}
private val LocalArtworkTransition=staticCompositionLocalOf<ArtworkTransition?>{null}
@Composable
fun MusicArtworkSource(active:Boolean,content:@Composable ()->Unit){CompositionLocalProvider(LocalArtworkSourceActive provides active,content=content)}
@Composable
fun MusicArtworkRoot(content:@Composable ()->Unit){
 SharedTransitionLayout {
  val binding=remember(this){ArtworkTransition(this)}
  CompositionLocalProvider(LocalArtworkTransition provides binding,content=content)
 }
}
@Composable
fun MusicArtworkTransition(state:BottomSheetState,content:@Composable ()->Unit){
 val binding=LocalArtworkTransition.current
 val moving by remember(state){derivedStateOf {state.progress>0f&&state.progress<1f}}
 val full by remember(state){derivedStateOf {state.progress>=.5f}}
 val menu=LocalMenuState.current;val page=LocalBottomSheetPageState.current
 val notice by MusicNotices.current.collectAsState()
 SideEffect {
  binding?.full=full
  binding?.moving=moving
  binding?.blocked=menu.isVisible||page.isVisible||notice!=null
 }
 content()
}
internal class ArtworkBinding(val modifier:Modifier,val transitionActive:()->Boolean,val matched:()->Boolean)
@Composable
internal fun rememberArtworkBinding(id:String?,slot:ArtworkMorphSlot):ArtworkBinding? {
 val binding=LocalArtworkTransition.current?:return null
 val policy=rememberMusicMotionPolicy();val active=LocalArtworkSourceActive.current
 val owner=remember {Any()}
 val allowed=!id.isNullOrBlank()&&binding.ownership.enabled(slot,binding.moving,policy.reduced,binding.blocked,active)
 DisposableEffect(binding,slot,allowed,id){
  if(allowed){binding.ownership.claim(slot,owner);binding.revision++}
  onDispose {binding.ownership.release(slot,owner);binding.revision++}
 }
 SideEffect {
  if(allowed&&!binding.ownership.owns(slot,owner)&&binding.ownership.claim(slot,owner))binding.revision++
 }
 val revision=binding.revision
 if(!allowed||!binding.ownership.owns(slot,owner))return null
 return with(binding.scope){
  val shared=rememberSharedContentState(ArtworkKey(binding.ownership.key(id!!)))
  val modifier=Modifier.sharedElementWithCallerManagedVisibility(shared,
   visible=binding.full==(slot==ArtworkMorphSlot.FULL),
   boundsTransform={_,_->spring(dampingRatio=.94f,stiffness=320f)},
   renderInOverlayDuringTransition=false)
  ArtworkBinding(modifier,{binding.moving&&binding.scope.isTransitionActive},{shared.isMatchFound})
 }
}
@Composable
fun Modifier.musicSharedArtwork(url:String?,full:Boolean):Modifier=this
