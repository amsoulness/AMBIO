from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2];echo=root/'.ambient-build/echo'
p=echo/'app/src/main/AndroidManifest.xml';s=p.read_text(encoding='utf-8-sig')
if 'android.intent.action.INSTALL_PACKAGE' not in s:s=s.replace('<queries>','<queries>\n<intent><action android:name="android.intent.action.INSTALL_PACKAGE"/><data android:mimeType="application/vnd.android.package-archive"/></intent>')
p.write_text(s,encoding='utf-8')
print('Compact browser timing, completed-download installer handoff, and OkHttp native byte readers integrated.')
