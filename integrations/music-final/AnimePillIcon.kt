package echo.music.iad1tya.ui.musicdesign
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import echo.music.iad1tya.R
import java.lang.ref.WeakReference

/** One downsampled sticker, decoded off the UI thread, shared by foreground feedback. */
object AnimePillIcon {
 private val worker=java.util.concurrent.Executors.newSingleThreadExecutor()
 @Volatile private var bitmap:android.graphics.Bitmap?=null
 fun load(view:ImageView) {
  if(AnimePrefs.read(view.context).intensity!="Everywhere")return
  val weak=WeakReference(view);val resources=view.resources
  worker.execute {
   val image=bitmap?:BitmapFactory.decodeResource(resources,R.drawable.ambio_anime_chibi,BitmapFactory.Options().apply {inSampleSize=8}).also {bitmap=it}
   Handler(Looper.getMainLooper()).post {weak.get()?.let {if(it.isAttachedToWindow){
     it.setImageBitmap(image)
     val prefs=AnimePrefs.prefs(it.context)
     val reduced=android.provider.Settings.Global.getFloat(it.context.contentResolver,android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f
     if(prefs.getBoolean("animate",true)&&!reduced){
      it.scaleX=.5f;it.scaleY=.5f
      it.animate().scaleX(1f).scaleY(1f).setDuration(220).start()
      android.animation.ObjectAnimator.ofFloat(it,"rotation",0f,-9f,8f,0f).apply {duration=320;start()}
     }
    }}}
  }
 }
}
