package echo.music.iad1tya.ui.musicdesign

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast

object AmbioPillFeedback {
    fun show(context: Context, message: String) {
        val appContext = context.applicationContext
        val display = { Toast.makeText(appContext, message.take(180), Toast.LENGTH_SHORT).show() }
        if (Looper.myLooper() == Looper.getMainLooper()) display() else Handler(Looper.getMainLooper()).post(display)
    }
}
