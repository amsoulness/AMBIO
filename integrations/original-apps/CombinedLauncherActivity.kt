package com.aslns.ambientnoise

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

/** Lightweight opening screen using the Music section's dark surfaces and rounded cards. */
class CombinedLauncherActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        fun rounded(color: Int, radius: Int = 26) = GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radius).toFloat()
        }
        fun text(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
        val gold = Color.rgb(255, 213, 42)
        val cyan = Color.rgb(74, 213, 241)
        val white = Color.rgb(247, 245, 250)
        val muted = Color.rgb(169, 170, 183)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(24), dp(36), dp(24), dp(36))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.rgb(7, 11, 23))
            addView(layout, ViewGroup.LayoutParams(-1, -2))
        }
        scroll.setOnApplyWindowInsetsListener { view, insets ->
            @Suppress("DEPRECATION")
            view.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        heading.addView(ImageView(this).apply {
            setImageResource(echo.music.iad1tya.R.drawable.ambient_logo_v2)
            contentDescription = "AMBIO logo"
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = rounded(Color.rgb(10, 13, 26), 24)
            clipToOutline = true
        }, LinearLayout.LayoutParams(dp(100), dp(100)).apply { rightMargin = dp(18) })
        heading.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(text("AMBIO", 34f, white, true).apply { letterSpacing = 0.03f })
            addView(text("by ASLNS", 13f, muted).apply { letterSpacing = 0.1f; setPadding(0, dp(6), 0, 0) })
        })
        layout.addView(heading, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(34) })
        layout.addView(text("Make the moment yours.", 23f, white, true), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        layout.addView(text("Your music. Your people. One place.", 14f, muted), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(28) })
        fun section(label: String, detail: String, glyph: String, accent: Int, target: Class<*>, watch: Boolean) {
            val surface = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.rgb(31, 33, 45), Color.rgb(18, 21, 33))).apply {
                cornerRadius = dp(26).toFloat(); setStroke(dp(1), Color.rgb(52, 55, 72))
            }
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(20), dp(22), dp(18), dp(22))
                background = RippleDrawable(ColorStateList.valueOf(Color.argb(35, Color.red(accent), Color.green(accent), Color.blue(accent))), surface, null)
                isClickable = true; isFocusable = true
                contentDescription = "$label. $detail"
                setOnClickListener {
                    if (watch) echo.music.iad1tya.playback.MusicService.pauseForAmbientWatch()
                    startActivity(Intent(this@CombinedLauncherActivity, target))
                }
            }
            card.addView(text(glyph, 28f, accent, true).apply {
                gravity = Gravity.CENTER
                background = rounded(Color.argb(24, Color.red(accent), Color.green(accent), Color.blue(accent)), 18)
                importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(dp(54), dp(54)).apply { rightMargin = dp(18) })
            card.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(text(label, 20f, white, true))
                addView(text(detail, 12f, muted).apply { setPadding(0, dp(6), 0, 0) })
            }, LinearLayout.LayoutParams(0, -2, 1f))
            card.addView(text("›", 30f, accent), LinearLayout.LayoutParams(dp(22), -2))
            layout.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })
        }
        section("Music", "Find your sound. Keep it playing.", "♫", gold, echo.music.iad1tya.MainActivity::class.java, false)
        section("Watch Together", "Start a room. Share the moment.", "▶", cyan, app.SyncplayActivity::class.java, true)
        fun utility(label: String, action: () -> Unit) {
            layout.addView(text(label, 13f, muted).apply {
                gravity = Gravity.CENTER; setPadding(dp(16), dp(16), dp(16), dp(16))
                background = RippleDrawable(ColorStateList.valueOf(0x18FFFFFF), rounded(Color.rgb(19, 22, 34), 18), null)
                isClickable = true; isFocusable = true; setOnClickListener { action() }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        utility("Notifications & playback controls") {
            startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName))
        }
        if (java.io.File(filesDir, "ambient_last_crash.txt").exists()) utility("View last crash report") {
            startActivity(Intent(this, echo.music.iad1tya.ui.screens.CrashActivity::class.java))
        }
        setContentView(scroll)
    }
}
