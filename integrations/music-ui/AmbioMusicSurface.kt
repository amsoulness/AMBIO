package echo.music.iad1tya.ui.musicdesign

import android.graphics.Bitmap
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException

@Immutable
data class MusicArtworkColours(val warm:Color,val cool:Color,val bitmap:Bitmap?=null)
private val fallback=MusicArtworkColours(Color(0xFF59432C),Color(0xFF122C3E))
private val artworkCache=object:LruCache<String,MusicArtworkColours>(1024*1024) {
    override fun sizeOf(key:String,value:MusicArtworkColours)=value.bitmap?.allocationByteCount?:64
}

@Composable
fun rememberMusicArtworkColours(url:String?):MusicArtworkColours {
    val context=LocalContext.current
    return produceState(fallback,url) {
        value=fallback
        if(url.isNullOrBlank())return@produceState
        artworkCache.get(url)?.let { value=it;return@produceState }
        try {
            value=withContext(Dispatchers.IO) {
                val image=context.imageLoader.execute(ImageRequest.Builder(context).data(url).size(64,64).allowHardware(false).build()).image
                val source=image?.toBitmap()?:return@withContext fallback
                withContext(Dispatchers.Default) {
                    val palette=Palette.from(source).maximumColorCount(8).generate()
                    val warm=Color(palette.getMutedColor(0xFF59432C.toInt()))
                    val cool=Color(palette.getDarkMutedColor(0xFF122C3E.toInt()))
                    val small=Bitmap.createScaledBitmap(source,16,16,true)
                    // Cached low-resolution atmospheric image, not a per-frame blur operation.
                    val softened=Bitmap.createScaledBitmap(small,64,64,true)
                    MusicArtworkColours(warm,cool,softened).also { artworkCache.put(url,it) }
                }
            }
        } catch(cancelled:CancellationException){throw cancelled} catch(_:Exception){value=fallback}
    }.value
}

@Composable
fun MusicAtmosphere(url:String?,quality:String,modifier:Modifier=Modifier) {
    val art=rememberMusicArtworkColours(url)
    val policy=rememberMusicMotionPolicy()
    val enabled=quality!="Off" && !policy.reduced
    val effect=remember(quality,enabled) { if(enabled)runCatching { musicBlurEffect(quality=="Ultra") }.getOrNull() else null }
    Box(modifier.background(Brush.linearGradient(listOf(art.warm.copy(alpha=0.30f),art.cool.copy(alpha=0.42f),Color(0xFF090D16))))) {
        if(enabled && Build.VERSION.SDK_INT>=29) art.bitmap?.let {
            Image(it.asImageBitmap(),contentDescription=null,contentScale=ContentScale.Crop,
                modifier=Modifier.fillMaxSize().graphicsLayer { alpha=0.25f;renderEffect=effect })
        }
    }
}

private fun musicBlurEffect(ultra:Boolean):RenderEffect? {
    if(Build.VERSION.SDK_INT<31)return null
    return if(Build.VERSION.SDK_INT>=33 && ultra)ultraEffect() else balancedEffect()
}
@androidx.annotation.RequiresApi(31)
private fun balancedEffect():RenderEffect = android.graphics.RenderEffect.createBlurEffect(14f,14f,android.graphics.Shader.TileMode.CLAMP).asComposeRenderEffect()
@androidx.annotation.RequiresApi(33)
private fun ultraEffect():RenderEffect {
    val shader=android.graphics.RuntimeShader("""
        uniform shader image;
        half4 main(float2 p) {
            half4 c=image.eval(p)*0.20;
            c+=image.eval(p+float2(12.,0.))*0.10;
            c+=image.eval(p-float2(12.,0.))*0.10;
            c+=image.eval(p+float2(0.,12.))*0.10;
            c+=image.eval(p-float2(0.,12.))*0.10;
            c+=image.eval(p+float2(8.,8.))*0.10;
            c+=image.eval(p-float2(8.,8.))*0.10;
            c+=image.eval(p+float2(8.,-8.))*0.10;
            c+=image.eval(p+float2(-8.,8.))*0.10;
            return c;
        }
    """.trimIndent())
    return android.graphics.RenderEffect.createRuntimeShaderEffect(shader,"image").asComposeRenderEffect()
}
