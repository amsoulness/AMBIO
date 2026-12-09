from pathlib import Path
import re
root=Path(__file__).resolve().parents[2];watch=root/'.ambient-build/synkplay'
p=watch/'shared/src/app/PlatformCallback.kt';s=p.read_text(encoding='utf-8-sig')
if 'fun applicationVersion()' not in s:s=s.replace('interface PlatformCallback {','interface PlatformCallback {\n    fun applicationVersion(): String = SyncplayMobile.shared.KiteBuildConfig.APP_VERSION')
p.write_text(s,encoding='utf-8')
p=watch/'shared/src@android/app/AndroidPlatformCallback.kt';s=p.read_text(encoding='utf-8-sig')
if 'override fun applicationVersion()' not in s:
 pos=s.rfind('\n}')
 s=s[:pos]+'''
    override fun applicationVersion(): String = runCatching {
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName ?: "AMBIO"
    }.getOrDefault("AMBIO")
'''+s[pos:]
p.write_text(s,encoding='utf-8')
p=watch/'shared/src/app/home/components/PopupAPropos.kt';s=p.read_text(encoding='utf-8-sig')
s=re.sub(r'strings.aboutVersionValue\("0\.1\.0-preview\.\d+"\)', 'strings.aboutVersionValue(app.utils.platformCallback.applicationVersion())',s)
s=s.replace('${KiteBuildConfig.APP_VERSION}', '${app.utils.platformCallback.applicationVersion()}')
p.write_text(s,encoding='utf-8')
