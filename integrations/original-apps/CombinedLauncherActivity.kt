package com.aslns.ambientnoise

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ImageView
import android.content.res.ColorStateList
import android.graphics.Typeface

class CombinedLauncherActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(Color.rgb(12, 11, 11))
        }
        layout.addView(ImageView(this).apply {
            setImageResource(echo.music.iad1tya.R.drawable.ambient_logo)
            contentDescription = "Ambient Noise"
        }, LinearLayout.LayoutParams(dp(88), dp(88)).apply { bottomMargin = dp(24) })
        layout.addView(TextView(this).apply {
            text = "Ambient Noise"
            textSize = 32f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        layout.addView(TextView(this).apply {
            text = "by Aslns"
            textSize = 16f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(8), 0, dp(32))
        })
        fun section(label: String, target: Class<*>) {
            layout.addView(Button(this).apply {
                text = label
                isAllCaps = false
                textSize = 18f
                minHeight = dp(72)
                backgroundTintList = ColorStateList.valueOf(
                    if (label == "Music") Color.rgb(242, 201, 76) else Color.rgb(227, 96, 96))
                setTextColor(Color.rgb(23, 19, 34))
                setOnClickListener {
                    if (label == "Watch Together") echo.music.iad1tya.playback.MusicService.pauseForAmbientWatch()
                    startActivity(Intent(this@CombinedLauncherActivity, target))
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(16)
            })
        }
        section("Music", echo.music.iad1tya.MainActivity::class.java)
        section("Watch Together", app.SyncplayActivity::class.java)
        layout.addView(Button(this).apply {
            text = if (getSystemService(android.app.NotificationManager::class.java).areNotificationsEnabled())
                "Notification settings" else "Enable music notifications"
            isAllCaps = false
            backgroundTintList = ColorStateList.valueOf(Color.rgb(40, 30, 29))
            setTextColor(Color.LTGRAY)
            setOnClickListener {
                startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName))
            }
        }, LinearLayout.LayoutParams(-1, -2))
        if (java.io.File(filesDir, "ambient_last_crash.txt").exists()) {
            layout.addView(Button(this).apply {
                text = "Last crash report"
                isAllCaps = false
                setOnClickListener {
                    startActivity(Intent(this@CombinedLauncherActivity, echo.music.iad1tya.ui.screens.CrashActivity::class.java))
                }
            }, LinearLayout.LayoutParams(-1, -2))
        }
        setContentView(layout)
    }
}
