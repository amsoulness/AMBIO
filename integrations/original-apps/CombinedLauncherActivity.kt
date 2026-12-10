package com.aslns.ambientnoise
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
class CombinedLauncherActivity:ComponentActivity() {
 override fun onCreate(state:Bundle?){
  super.onCreate(state)
  setContent {
   androidx.compose.runtime.CompositionLocalProvider(echo.music.iad1tya.LocalPlayerConnection provides null) {
   echo.music.iad1tya.ui.musicdesign.AmbioGlassHub(
    onMusic={startActivity(Intent(this,echo.music.iad1tya.MainActivity::class.java))},
    onWatch={echo.music.iad1tya.playback.MusicService.pauseForAmbientWatch();startActivity(Intent(this,app.SyncplayActivity::class.java))},
    onUpdates={startActivity(Intent(this,AmbientUpdateActivity::class.java))},
    onNotifications={startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,packageName))}
   )
   com.music.echo.AmbioAnnouncementHost()
  }
  }
  AmbientUpdatePrompt.check(this)
 }
}
