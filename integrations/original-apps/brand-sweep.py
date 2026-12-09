from pathlib import Path
import re
root=Path(__file__).resolve().parents[2];echo=root/'.ambient-build/echo';watch=root/'.ambient-build/synkplay'
changed=0
for directory in (echo/'app/src/main/res',watch/'shared/composeResources'):
 for p in directory.rglob('*.xml'):
  if not p.parent.name.startswith('values'):continue
  s=p.read_text(encoding='utf-8-sig')
  def replace(m):
   name=m[2];body=m[3]
   if re.search(r'license|acknowledg|credit|special_thanks|about_independent|about_author',name,re.I) or 'http://' in body or 'https://' in body:return m[0]
   body=re.sub(r'(?i)ambient noise(?: by aslns)?|echo\s*music|echomusic|synkplay','AMBIO',body)
   body=re.sub(r'\bEcho Connect\b','AMBIO Connect',body)
   if name in ('app_name','appname','about_title'):body='AMBIO'
   return m[1]+body+m[4]
  n=re.sub(r'(<string\b[^>]*name="([^"]+)"[^>]*>)(.*?)(</string>)',replace,s,flags=re.S)
  if n!=s:p.write_text(n,encoding='utf-8');changed+=1
p=echo/'app/src/main/kotlin/com/music/echo/ui/screens/wrapped/components/WrappedShareCard.kt'
if not p.exists():p=next((echo/'app/src/main/kotlin').rglob('WrappedShareCard.kt'))
s=p.read_text(encoding='utf-8-sig').replace('ECHO MUSIC','AMBIO');p.write_text(s,encoding='utf-8')
p=echo/'app/src/main/AndroidManifest.xml';s=p.read_text(encoding='utf-8-sig').replace('android:label="AMBIO by ASLNS"','android:label="AMBIO"');p.write_text(s,encoding='utf-8')
print(f'AMBIO visible-name sweep updated {changed} resource files; internal IDs and credits retained.')

# App name and creator credit are separate display fields.
for p in (echo/'app/src/main').rglob('*'):
 if p.is_file() and p.suffix in ('.kt','.xml'):
  try:s=p.read_text(encoding='utf-8-sig')
  except UnicodeError:continue
  n=s.replace('AMBIO by ASLNS','AMBIO by Aslns').replace('by ASLNS','by Aslns')
  if n!=s:p.write_text(n,encoding='utf-8')
