from pathlib import Path
import shutil,re
root=Path(__file__).resolve().parents[2];echo=root/'.ambient-build/echo';here=Path(__file__).parent
owned=echo/'app/src/main/kotlin/com/aslns/ambientnoise';shutil.copyfile(here/'brand/AmbientUpdateActivity.kt',owned/'AmbientUpdateActivity.kt')
p=echo/'app/src/main/kotlin/com/music/echo/ui/screens/settings/UpdateSettings.kt';s=p.read_text(encoding='utf-8-sig')
if 'val context = androidx.compose.ui.platform.LocalContext.current' not in s:s=s.replace('  val uri = LocalUriHandler.current','  val uri = LocalUriHandler.current\n  val context = androidx.compose.ui.platform.LocalContext.current')
anchor='      Button(onClick = { uri.openUri('
if 'AmbientUpdateActivity::class.java' not in s:s=s.replace(anchor,'      Button(onClick = { context.startActivity(android.content.Intent(context,com.aslns.ambientnoise.AmbientUpdateActivity::class.java)) }) { Text("Check and download updates") }\n'+anchor,1)
p.write_text(s,encoding='utf-8')
p=owned/'CombinedLauncherActivity.kt';s=p.read_text(encoding='utf-8-sig')
if 'AmbientUpdatePrompt.check' not in s:s=s.replace('        setContentView(scroll)','        setContentView(scroll)\n        AmbientUpdatePrompt.check(this)')
if 'utility("App updates")' not in s:s=s.replace('        utility("Notifications & playback controls")','        utility("App updates") { startActivity(Intent(this,AmbientUpdateActivity::class.java)) }\n        utility("Notifications & playback controls")')
p.write_text(s,encoding='utf-8')
p=echo/'app/src/main/AndroidManifest.xml';s=p.read_text(encoding='utf-8-sig')
if 'android.permission.REQUEST_INSTALL_PACKAGES' not in s:s=s.replace('<application ', '<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />\n<application ',1)
if 'com.aslns.ambientnoise.AmbientUpdateActivity' not in s:s=s.replace('</application>','''<activity android:name="com.aslns.ambientnoise.AmbientUpdateActivity" android:exported="false" />
<provider android:name="androidx.core.content.FileProvider" android:authorities="${applicationId}.ambio.updates" android:exported="false" android:grantUriPermissions="true"><meta-data android:name="android.support.FILE_PROVIDER_PATHS" android:resource="@xml/ambio_update_paths" /></provider>
</application>''')
p.write_text(s,encoding='utf-8')
(echo/'app/src/main/res/xml/ambio_update_paths.xml').write_text('<paths xmlns:android="http://schemas.android.com/apk/res/android"><external-files-path name="updates" path="updates/"/></paths>',encoding='utf-8')
p=echo/'app/build.gradle.kts';s=p.read_text(encoding='utf-8-sig');s=re.sub(r'versionName = "[^"]+"','versionName = "0.1.0-preview.8"',s);s=re.sub(r'versionCode = \d+','versionCode = 179',s);p.write_text(s,encoding='utf-8')
print('Direct updater and startup update popup integrated for Preview 8.')

# The upstream FOSS overlay removes the permission; preserve it for the direct updater.
for manifest in (echo/'app/src').glob('*/AndroidManifest.xml'):
 text=manifest.read_text(encoding='utf-8-sig')
 patched=re.sub(r'<uses-permission\b(?=[^>]*android:name="android\.permission\.REQUEST_INSTALL_PACKAGES")(?=[^>]*tools:node="remove")[^>]*/>', '', text)
 if patched!=text:manifest.write_text(patched,encoding='utf-8')
