from pathlib import Path
import re,shutil
root=Path(__file__).resolve().parents[2];echo=root/'.ambient-build/echo';here=Path(__file__).parent
p=echo/'app/src/main/kotlin/com/music/echo/utils/RingtoneHelper.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('        inputFile.copyTo(outputFile, overwrite = true)\n        true','''        require(startMs >= 0 && endMs > startMs) { "Choose a valid ringtone range" }
        val result = com.arthenica.ffmpegkit.FFmpegKit.executeWithArguments(arrayOf(
          "-y", "-ss", (startMs / 1000.0).toString(), "-i", inputFile.absolutePath,
          "-t", ((endMs - startMs) / 1000.0).toString(), "-vn",
          "-c:a", "aac", "-b:a", "192k", "-ar", "44100", "-ac", "2",
          "-movflags", "+faststart", outputFile.absolutePath))
        com.arthenica.ffmpegkit.ReturnCode.isSuccess(result.returnCode) && outputFile.length() > 0L''')
s=s.replace('        connection.connect()', '        connection.connectTimeout = 20_000\n        connection.readTimeout = 30_000\n        connection.connect()')
s=s.replace('context.contentResolver.openOutputStream(uri)?.use { outputStream ->','(context.contentResolver.openOutputStream(uri) ?: throw java.io.IOException("Cannot write ringtone" )).use { outputStream ->')
s=s.replace('"\\\"$title\\\" added to system ringtones. Please select it from settings."','"\\\"$title\\\" saved. Tap below to apply it as your ringtone."')
a=s.index('  fun openRingtoneSettings(');b=s.index('\n  fun hasSettingsPermission',a)
s=s[:a]+'''  fun openRingtoneSettings(context: Context, ringtoneUri: Uri? = null) {
    val target = if (ringtoneUri != null) {
      Intent(context, com.aslns.ambientnoise.ApplyRingtoneActivity::class.java).setData(ringtoneUri)
    } else Intent(Settings.ACTION_SOUND_SETTINGS)
    target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(target)
  }
'''+s[b:]
p.write_text(s,encoding='utf-8')
ui=echo/'app/src/main/kotlin/com/music/echo/ui/component/RingtoneProgressDialog.kt'
t=ui.read_text(encoding='utf-8-sig').replace('if (isSuccess) "Open Settings"', 'if (isSuccess) "Set ringtone"');ui.write_text(t,encoding='utf-8')
target=echo/'app/src/main/kotlin/com/aslns/ambientnoise/ApplyRingtoneActivity.kt';shutil.copyfile(here/'brand/ApplyRingtoneActivity.kt',target)
p=echo/'app/src/main/AndroidManifest.xml';s=p.read_text(encoding='utf-8-sig')
if 'com.aslns.ambientnoise.ApplyRingtoneActivity' not in s:s=s.replace('</application>','<activity android:name="com.aslns.ambientnoise.ApplyRingtoneActivity" android:exported="false" android:theme="@android:style/Theme.Material.NoActionBar" />\n</application>')
p.write_text(s,encoding='utf-8')
print('Ringtone export now trims/transcodes AAC and applies through a permission-aware Android activity.')
