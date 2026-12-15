package echo.music.iad1tya.playback

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioDeviceInfo
import android.media.AudioManager

/** Ear detection and physical headset pause buttons can arrive as the same media command. */
object AmbientHeadsetPolicy {
  private fun prefs(context: Context) = context.getSharedPreferences("ambio_playback_controls", Context.MODE_PRIVATE)
  fun allowed(context: Context) = prefs(context).getBoolean("allow_headset_pause", false)
  fun setAllowed(context: Context, value: Boolean) { prefs(context).edit().putBoolean("allow_headset_pause",value).apply() }
  fun shouldIgnorePause(context: Context, controller: String?): Boolean {
    if (allowed(context) || controller == null || controller == context.packageName || controller == "com.android.systemui") return false
    val name=controller.lowercase()
    if (name.contains("bluetooth") || name.contains("accessory") || name.contains("buds")) return true
    if (name != "android") return false
    val manager=context.getSystemService(AudioManager::class.java)
    return manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
      it.type in setOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO, 26, 27, 30)
    }
  }
  fun observe(context: Context, changed: (Boolean)->Unit): SharedPreferences.OnSharedPreferenceChangeListener {
    val listener=SharedPreferences.OnSharedPreferenceChangeListener { _,key -> if(key=="allow_headset_pause") changed(allowed(context)) }
    prefs(context).registerOnSharedPreferenceChangeListener(listener)
    changed(allowed(context))
    return listener
  }
  fun unobserve(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
    if(listener!=null)prefs(context).unregisterOnSharedPreferenceChangeListener(listener)
  }
}
