from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2]
base=root/'.ambient-build/echo/app/src/main'
shutil.copy2(root/'integrations/original-apps/brand/AmbientUpdateActivity.kt',base/'kotlin/com/aslns/ambientnoise/AmbientUpdateActivity.kt')
p=base/'AndroidManifest.xml';s=p.read_text(encoding='utf-8')
if 'AmbientUpdateCleanupReceiver' not in s:
 s=s.replace('</application>', '\n<receiver android:name="com.aslns.ambientnoise.AmbientUpdateCleanupReceiver" android:exported="false"><intent-filter><action android:name="android.intent.action.MY_PACKAGE_REPLACED" /></intent-filter></receiver>\n</application>')
if 'AmbientInstallResultReceiver' not in s:
 s=s.replace('</application>', '<receiver android:name="com.aslns.ambientnoise.AmbientInstallResultReceiver" android:exported="false" />\n</application>')
p.write_text(s,encoding='utf-8')
print('Installed and legacy AMBIO update APK cleanup installed.')
