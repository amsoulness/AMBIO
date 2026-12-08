"""Apply AMBIO by ASLNS display branding, preserving package IDs and saved data."""
from pathlib import Path
import re
root=Path(__file__).resolve().parents[2]
echo=root/'.ambient-build/echo';watch=root/'.ambient-build/synkplay'
for folder in (echo/'app/src/main',watch/'shared/src',watch/'shared/src@android',watch/'shared/composeResources'):
 for p in folder.rglob('*'):
  if not p.is_file() or p.suffix not in ('.kt','.xml','.json','.txt','.html'):continue
  try:s=p.read_text(encoding='utf-8-sig')
  except UnicodeError:continue
  n=s.replace('AMBIO by ASLNS','AMBIO by ASLNS').replace('AMBIO by ASLNS','AMBIO by ASLNS').replace('AMBIO','AMBIO').replace('Ambient Connect','AMBIO Connect').replace('Ambient Ember','AMBIO').replace('Aslns','ASLNS')
  if n!=s:p.write_text(n,encoding='utf-8')
# Compact monochrome silhouette for Android notification and themed icons.
mono='<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="1254" android:viewportHeight="1254"><path android:fillColor="@android:color/transparent" android:strokeColor="#FFFFFF" android:strokeWidth="52" android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="M310,629L430,412Q451,385 474,415L592,628M410,613Q451,558 497,613M684,628L684,408Q684,390 697,404L797,507Q813,523 829,505L917,407Q942,380 943,412L943,628M767,613Q813,559 856,613M423,732C500,887 748,887 835,732"/></vector>'
(echo/'app/src/main/res/drawable/ambient_monochrome.xml').write_text(mono,encoding='utf-8')
# The actual master is copied without raster editing by logo-assets.py.
for p in (echo/'app/src/main/res/values').glob('*.xml'):
 s=p.read_text(encoding='utf-8-sig');n=s.replace('#0C0B0B','#070B17')
 if n!=s:p.write_text(n,encoding='utf-8')
# Keep version identifiers aligned with the combined release.
p=watch/'shared/src/app/home/components/PopupAPropos.kt';s=p.read_text(encoding='utf-8-sig');s=re.sub(r'0\.1\.0-preview\.\d+','0.1.0-preview.7',s);p.write_text(s,encoding='utf-8')
print('AMBIO by ASLNS display branding and selected logo integrated; update identity retained.')

# Verified user-supplied numeric Discord ID, with the existing copy-handle action retained.
import json
contact=json.loads((root/'integrations/config/brand-contact.json').read_text(encoding='utf-8'))
user_id=contact.get('discordUserId')
if user_id:
 assert re.fullmatch(r"\d{17,20}",user_id), 'Discord profile requires a numeric user ID'
 url='https://discord.com/users/'+user_id
 p=echo/'app/src/main/kotlin/com/music/echo/ui/screens/settings/AboutScreen.kt'
 s=p.read_text(encoding='utf-8')
 if url not in s:
  anchor='      OutlinedButton(onClick = { uri.openUri("https://github.com/amsoulness/AMBIO/releases") }'
  assert anchor in s
  s=s.replace(anchor,'      OutlinedButton(onClick = { uri.openUri("'+url+'") }, modifier = Modifier.fillMaxWidth()) { Text("Discord · @amsoulness") }\n'+anchor)
 p.write_text(s,encoding='utf-8')
 p=echo/'app/src/main/kotlin/com/music/echo/ui/screens/WelcomeDialog.kt'
 s=p.read_text(encoding='utf-8').replace('Text("Discord: @amsoulness", style = MaterialTheme.typography.bodyMedium)', 'TextButton(onClick = { uri.openUri("'+url+'") }) { Text("Discord · @amsoulness") }')
 p.write_text(s,encoding='utf-8')
 p=watch/'shared/src/app/home/components/PopupAPropos.kt'
 s=p.read_text(encoding='utf-8')
 if url not in s:
  anchor='            // The user starts the update check;'
  assert anchor in s
  s=s.replace(anchor,'            AccentAction(text = "Discord · @amsoulness", onClick = { onOpenUri("'+url+'") }, modifier = Modifier.fillMaxWidth())\n'+anchor)
 p.write_text(s,encoding='utf-8')
 p=echo/'app/src/main/kotlin/com/aslns/ambientnoise/CombinedLauncherActivity.kt'
 s=p.read_text(encoding='utf-8')
 if url not in s:
  anchor='        if (java.io.File(filesDir, "ambient_last_crash.txt").exists())'
  assert anchor in s
  s=s.replace(anchor,'        utility("Discord · @amsoulness") { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("'+url+'"))) }\n'+anchor)
 p.write_text(s,encoding='utf-8')
 print('Discord profile linked in opening screen, Music welcome/About, and Watch Together About.')
