package com.aslns.ambientnoise

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast

/** Resumes the explicit Set ringtone action after Android's special-access screen. */
class ApplyRingtoneActivity : Activity() {
  private var waiting = false
  override fun onCreate(state: Bundle?) {
    super.onCreate(state)
    waiting = state?.getBoolean("waiting") ?: false
    val uri = intent.data
    if (uri == null) { finish(); return }
    if (Settings.System.canWrite(this)) { apply(uri); return }
    if (!waiting) {
      waiting = true
      try { startActivityForResult(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName")), 19) }
      catch (error: Exception) { Toast.makeText(this, "Allow Modify system settings for AMBIO, then try Set ringtone again.", Toast.LENGTH_LONG).show(); finish() }
    }
  }
  override fun onSaveInstanceState(out: Bundle) { out.putBoolean("waiting", waiting); super.onSaveInstanceState(out) }
  @Deprecated("Platform special-access result")
  override fun onActivityResult(request: Int, result: Int, data: Intent?) {
    super.onActivityResult(request, result, data)
    if (request != 19) return
    if (Settings.System.canWrite(this)) intent.data?.let { apply(it) }
    else { Toast.makeText(this, "Ringtone saved. Allow Modify system settings to apply it.", Toast.LENGTH_LONG).show(); finish() }
  }
  private fun apply(uri: Uri) {
    try {
      contentResolver.openAssetFileDescriptor(uri, "r")?.use { }
        ?: throw java.io.IOException("Saved ringtone could not be opened")
      RingtoneManager.setActualDefaultRingtoneUri(this, RingtoneManager.TYPE_RINGTONE, uri)
      Toast.makeText(this, "Ringtone set", Toast.LENGTH_LONG).show()
    } catch (error: Exception) {
      Toast.makeText(this, "Could not apply ringtone. Select the saved clip in Sound settings.", Toast.LENGTH_LONG).show()
      runCatching { startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) }
    }
    finish()
  }
}
