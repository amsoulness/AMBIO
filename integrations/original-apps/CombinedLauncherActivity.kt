package com.aslns.ambientnoise
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
class CombinedLauncherActivity:ComponentActivity() {
 private var showWatchNotice by mutableStateOf(false)
 override fun onCreate(state:Bundle?){
  super.onCreate(state)
  showWatchNotice=intent.getBooleanExtra(EXTRA_SHOW_WATCH_NOTICE,false)
  setContent {
   androidx.compose.runtime.CompositionLocalProvider(echo.music.iad1tya.LocalPlayerConnection provides null) {
   echo.music.iad1tya.ui.musicdesign.AmbioGlassHub(
    onMusic={startActivity(Intent(this,echo.music.iad1tya.MainActivity::class.java))},
    onUpdates={startActivity(Intent(this,AmbientUpdateActivity::class.java))},
    onNotifications={startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,packageName))},
    showWatchNoticeOnStart=showWatchNotice,
    onWatchNoticeConsumed={showWatchNotice=false}
   )
   com.music.echo.AmbioAnnouncementHost()
  }
  }
  AmbientUpdatePrompt.check(this)
 }
 override fun onNewIntent(intent:Intent){
  super.onNewIntent(intent)
  setIntent(intent)
  if(intent.getBooleanExtra(EXTRA_SHOW_WATCH_NOTICE,false))showWatchNotice=true
 }
 companion object { const val EXTRA_SHOW_WATCH_NOTICE="ambio.show_watch_construction_notice" }
}
