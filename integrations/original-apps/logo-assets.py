"""Use the approved AN/play monogram across Android, shared UI and source branding."""
from pathlib import Path
import shutil,re
root=Path(__file__).resolve().parents[2]
here=Path(__file__).parent
echo=root/'.ambient-build/echo'
watch=root/'.ambient-build/synkplay'
master=root/'assets/brand/ambient-noise-logo-v2.png'
res=echo/'app/src/main/res'
def copy(source,target):
    target.parent.mkdir(parents=True,exist_ok=True)
    if not target.exists() or source.read_bytes()!=target.read_bytes():shutil.copyfile(source,target)
copy(master,res/'drawable-nodpi/ambient_logo_v2.png')
# Compose loads raster resources directly; XML bitmap aliases are for platform UI.
for source in (echo/'app/src').rglob('*.kt'):
    original=source.read_text(encoding='utf-8-sig')
    updated=re.sub(r'R\.drawable\.ambient_logo\b','R.drawable.ambient_logo_v2',original)
    updated=updated.replace('.setSmallIcon(R.drawable.ambient_logo_v2)', '.setSmallIcon(R.drawable.ambient_monochrome)')
    if updated!=original:source.write_text(updated,encoding='utf-8')
# Leave the resource name used throughout the app stable, using a bitmap alias.
(res/'drawable/ambient_logo.xml').write_text('<bitmap xmlns:android="http://schemas.android.com/apk/res/android" android:src="@drawable/ambient_logo_v2" android:gravity="fill" android:filter="true"/>',encoding='utf-8')
(res/'mipmap-anydpi/ambient_launcher.xml').write_text('<bitmap xmlns:android="http://schemas.android.com/apk/res/android" android:src="@drawable/ambient_logo_v2" android:gravity="fill" android:filter="true"/>',encoding='utf-8')
(res/'drawable/ambient_adaptive_foreground.xml').write_text('<inset xmlns:android="http://schemas.android.com/apk/res/android" android:drawable="@drawable/ambient_logo" android:inset="12%"/>',encoding='utf-8')
(res/'mipmap-anydpi-v26/ambient_launcher.xml').write_text('''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
<background android:drawable="@color/ambient_icon_background"/>
<foreground android:drawable="@drawable/ambient_adaptive_foreground"/>
<monochrome android:drawable="@drawable/ambient_monochrome"/>
</adaptive-icon>''',encoding='utf-8')
copy(here/'brand/ambient_monogram_monochrome.xml',res/'drawable/ambient_monochrome.xml')
copy(master,watch/'shared/composeResources/drawable/ambient_logo_v2.png')
copy(here/'brand/SynkplayLogoV2.kt',watch/'shared/src/app/uicomponents/SynkplayLogo.kt')
# Retained fallback artwork must also carry the new identity.
for name in ('synkplay_fg.png','synkplay_bg.png'):
    copy(master,watch/'shared/composeResources/drawable'/name)
build=echo/'app/build.gradle.kts'
s=build.read_text(encoding='utf-8-sig')
s=re.sub(r'versionName = "[^"]+"','versionName = "0.1.0-preview.5"',s)
s=re.sub(r'versionCode = \d+','versionCode = 176',s)
build.write_text(s,encoding='utf-8')
popup=watch/'shared/src/app/home/components/PopupAPropos.kt'
s=popup.read_text(encoding='utf-8-sig').replace('0.1.0-preview.3','0.1.0-preview.5').replace('0.1.0-preview.4','0.1.0-preview.5')
popup.write_text(s,encoding='utf-8')
assert (res/'drawable-nodpi/ambient_logo_v2.png').read_bytes()==master.read_bytes()
assert (watch/'shared/composeResources/drawable/ambient_logo_v2.png').read_bytes()==master.read_bytes()
print('New AN/play logo applied to launcher, adaptive/themed icon, Music and Watch Together.')
