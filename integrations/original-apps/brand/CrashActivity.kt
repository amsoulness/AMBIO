package echo.music.iad1tya.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

/** Uses platform widgets so a Compose/runtime failure cannot also hide its report. */
class CrashActivity : Activity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val report = intent.getStringExtra("crash_log")
      ?: runCatching { File(filesDir, "ambient_last_crash.txt").readText() }.getOrNull()
      ?: "No crash details were saved."
    val density = resources.displayMetrics.density
    fun dp(value: Int) = (value * density).toInt()
    val layout = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(dp(20), dp(32), dp(20), dp(20))
      setBackgroundColor(Color.rgb(12,11,11))
    }
    layout.addView(TextView(this).apply {
      text = "Ambient Noise crash report"
      textSize = 22f
      setTextColor(Color.WHITE)
    })
    layout.addView(Button(this).apply {
      text = "Copy report"
      backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(242,201,76))
      setTextColor(Color.BLACK)
      setOnClickListener {
        (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
          .setPrimaryClip(ClipData.newPlainText("Ambient Noise crash report", report))
        Toast.makeText(this@CrashActivity, "Report copied", Toast.LENGTH_SHORT).show()
      }
    })
    layout.addView(Button(this).apply {
      text = "Open Ambient Noise"
      backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(227,96,96))
      setTextColor(Color.BLACK)
      setOnClickListener {
        startActivity(Intent(this@CrashActivity, com.aslns.ambientnoise.CombinedLauncherActivity::class.java)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
      }
    })
    layout.addView(ScrollView(this).apply {
      addView(TextView(this@CrashActivity).apply {
        text = report
        textSize = 12f
        setTextColor(Color.LTGRAY)
        setTextIsSelectable(true)
      })
    }, LinearLayout.LayoutParams(-1, 0, 1f))
    setContentView(layout)
  }
}
