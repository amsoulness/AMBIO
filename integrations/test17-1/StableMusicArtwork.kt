package echo.music.iad1tya.ui.musicdesign
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import echo.music.iad1tya.R

/** The real image is always mounted. Shared visibility controls only an animation copy. */
@Composable
fun StableMusicArtwork(model:Any?,mediaId:String?,full:Boolean,modifier:Modifier=Modifier,contentScale:ContentScale=ContentScale.Crop,morphSlot:ArtworkMorphSlot=ArtworkMorphSlot.NONE) {
 var previousId by remember {mutableStateOf<String?>(null)}
 val identity=mediaId?.takeIf {it.isNotBlank()}?:previousId
 SideEffect {if(!mediaId.isNullOrBlank())previousId=mediaId}
 key(identity){
 StableArtworkSlot(model,identity,morphSlot,modifier,contentScale)
 }
}
@Composable
private fun StableArtworkSlot(model:Any?,mediaId:String?,morphSlot:ArtworkMorphSlot,modifier:Modifier,contentScale:ContentScale) {
 val context=LocalContext.current
 val retention=remember {ArtworkRetention()}
 // Keep stable metadata across transient null emissions; all endpoints use MediaItem.mediaId.
 retention.update(mediaId,model?.toString())
 val uri=retention.uri
 val key=retention.mediaId
 var fallbackUri by remember(uri){mutableStateOf<String?>(null)}
 val effectiveUri=fallbackUri?:uri
 val request=remember(context,effectiveUri,key){ImageRequest.Builder(context).data(effectiveUri).memoryCacheKey("ambio-art:$key:$effectiveUri").crossfade(false).build()}
 val loader=rememberAsyncImagePainter(request)
 val state by loader.state.collectAsState()
 var lastPainter by remember {mutableStateOf<Painter?>(null)}
 LaunchedEffect(state,uri){
  if(state is AsyncImagePainter.State.Error && fallbackUri==null && uri?.contains("ytimg.com")==true) {
   val id=key?.takeIf {it.matches(Regex("[A-Za-z0-9_-]{11}"))} ?: android.net.Uri.parse(uri).pathSegments.let {parts->parts.indexOf("vi").takeIf {it>=0}?.let {parts.getOrNull(it+1)}}
   if(id!=null)fallbackUri="https://i.ytimg.com/vi/$id/hqdefault.jpg"
  }
 }
 val success=state as? AsyncImagePainter.State.Success
 SideEffect {if(success!=null)lastPainter=success.painter}
 val painter=success?.painter?:lastPainter?:painterResource(R.drawable.music_note)
 var targetValid by remember {mutableStateOf(false)}
 val binding=if(targetValid)rememberArtworkBinding(key,morphSlot) else null
 Box(modifier.clipToBounds().onSizeChanged {targetValid=retention.validTarget(it.width,it.height)}) {
  Image(painter,null,contentScale=contentScale,modifier=Modifier.fillMaxSize().then(binding?.modifier?:Modifier))
 }
}
