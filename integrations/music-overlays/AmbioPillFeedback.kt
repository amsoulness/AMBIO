package echo.music.iad1tya.ui.musicdesign

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.*
import java.lang.ref.WeakReference

/** A single foreground Music message slot. New messages replace old ones. */
object AmbioPillFeedback {
    private val handler=Handler(Looper.getMainLooper())
    private var foreground=WeakReference<Activity>(null)
    private var pill:View?=null
    private var pending:String?=null
    private val dismiss=Runnable { remove() }
    fun install(application:Application) {
        application.registerActivityLifecycleCallbacks(object:Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity:Activity) {
                if(activity.javaClass.name !in setOf("echo.music.iad1tya.MainActivity","com.aslns.ambientnoise.CombinedLauncherActivity","com.aslns.ambientnoise.AmbientUpdateActivity"))return
                foreground=WeakReference(activity)
                pending?.let { pending=null;show(activity,it) }
            }
            override fun onActivityPaused(activity:Activity) { if(foreground.get()===activity){remove();foreground.clear()} }
            override fun onActivityDestroyed(activity:Activity) { if(foreground.get()===activity){remove();foreground.clear()} }
            override fun onActivityCreated(a:Activity,b:Bundle?)=Unit
            override fun onActivityStarted(a:Activity)=Unit
            override fun onActivityStopped(a:Activity)=Unit
            override fun onActivitySaveInstanceState(a:Activity,b:Bundle)=Unit
        })
    }
    fun show(context:Context,message:CharSequence,duration:Int=0,actionLabel:String?=null,action:(()->Unit)?=null) {
        handler.post {
            val activity=unwrap(context)?.takeIf { it.javaClass.name in setOf("echo.music.iad1tya.MainActivity","com.aslns.ambientnoise.CombinedLauncherActivity","com.aslns.ambientnoise.AmbientUpdateActivity") }?:foreground.get()
            if(activity==null || activity.isFinishing || activity.isDestroyed){pending=message.toString();return@post}
            remove()
            val root=activity.window.decorView as? android.view.ViewGroup?:return@post
            val density=activity.resources.displayMetrics.density
            fun dp(v:Int)=(v*density).toInt()
            val row=LinearLayout(activity).apply {
                orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL
                setPadding(dp(18),dp(12),dp(12),dp(12))
                background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(0xF52A2730.toInt(),0xF5152330.toInt())).apply {cornerRadius=dp(28).toFloat();setStroke(dp(1),0x557D99AC)}
                elevation=dp(8).toFloat();isClickable=true
                importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_YES
                accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE
            }
            row.addView(TextView(activity).apply {text=when {Regex("error|failed|could not|stopped",RegexOption.IGNORE_CASE).containsMatchIn(message)->"!";Regex("saved|added|liked|copied|synced",RegexOption.IGNORE_CASE).containsMatchIn(message)->"✓";else->"•"};textSize=24f;setTextColor(0xFFFFD52A.toInt())},LinearLayout.LayoutParams(dp(24),-2))
            row.addView(TextView(activity).apply {text=message;setTextColor(Color.WHITE);textSize=14f;maxLines=3},LinearLayout.LayoutParams(0,-2,1f))
            if(action!=null && actionLabel!=null)row.addView(TextView(activity).apply {
                text=actionLabel;setTextColor(0xFF74DBEF.toInt());setPadding(dp(12),dp(8),dp(6),dp(8));setOnClickListener {remove();action()}
            })
            val top=androidx.core.view.ViewCompat.getRootWindowInsets(root)?.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars())?.top?:dp(24)
            val params=android.widget.FrameLayout.LayoutParams(-1,-2,Gravity.TOP).apply {leftMargin=dp(20);rightMargin=dp(20);topMargin=top+dp(12)}
            root.addView(row,params);pill=row
            var start=0f
            row.setOnTouchListener { v,event ->
                when(event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {start=event.rawX;true}
                    MotionEvent.ACTION_MOVE -> {v.translationX=event.rawX-start;true}
                    MotionEvent.ACTION_UP -> {if(kotlin.math.abs(v.translationX)>dp(72))remove() else {v.animate().translationX(0f).setDuration(160).start();v.performClick()};true}
                    MotionEvent.ACTION_CANCEL -> {v.animate().translationX(0f).setDuration(160).start();true}
                    else -> false
                }
            }
            if(android.provider.Settings.Global.getFloat(activity.contentResolver,android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0f) {
                row.alpha=0f;row.translationY=-dp(12).toFloat();row.scaleX=0.96f;row.scaleY=0.96f
                row.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(android.view.animation.OvershootInterpolator(0.6f)).start()
                row.getChildAt(0).apply {scaleX=0.6f;scaleY=0.6f;animate().scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(android.view.animation.OvershootInterpolator(1f)).start()}
            }
            handler.postDelayed(dismiss,if(duration==1)4500 else 2800)
        }
    }
    fun remove(){handler.removeCallbacks(dismiss);pill?.animate()?.cancel();(pill?.parent as? ViewGroup)?.removeView(pill);pill=null}
    private fun unwrap(context:Context):Activity? {
        var current=context
        repeat(12){if(current is Activity)return current as Activity;current=(current as? ContextWrapper)?.baseContext?:return null}
        return null
    }
}

/** Compatibility bridge for legacy Music call sites; no platform toast is posted. */
class AmbioToast private constructor(private val context:Context,private val text:CharSequence,private val duration:Int) {
    fun show()=AmbioPillFeedback.show(context,text,duration)
    fun cancel()=AmbioPillFeedback.remove()
    companion object {
        const val LENGTH_SHORT=0
        const val LENGTH_LONG=1
        fun makeText(context:Context,text:CharSequence,duration:Int)=AmbioToast(context,text,duration)
        fun makeText(context:Context,text:Int,duration:Int)=AmbioToast(context,context.getText(text),duration)
    }
}
