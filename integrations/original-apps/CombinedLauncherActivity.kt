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
            setBackgroundColor(Color.rgb(24, 20, 25))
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
                    if (label == "Music") Color.rgb(181, 160, 255) else Color.rgb(113, 227, 213))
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
        setContentView(layout)
    }
}
