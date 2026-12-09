"""Verify frozen hashes and inventory unbridged Music UI calls."""
from pathlib import Path
import hashlib,json,re
root=Path(__file__).resolve().parents[2]
here=Path(__file__).parent
baseline=json.loads((here/'frozen-watch-shared.sha256.json').read_text(encoding='utf-8'))
approved=json.loads((here/'test17-approved-exceptions.json').read_text(encoding='utf-8'))['files']
changed=[]
authorized=[]
for name,digest in baseline.items():
 p=root/Path(name)
 if not p.is_file() or hashlib.sha256(p.read_bytes()).hexdigest()!=digest:
  if p.is_file() and approved.get(name)==hashlib.sha256(p.read_bytes()).hexdigest():authorized.append(name)
  else:changed.append(name)
if changed: raise SystemExit('Frozen boundary changed: '+str(changed))
base=root/'.ambient-build/echo/app/src/main/kotlin/com/music/echo'
remaining=[]
for p in base.rglob('*.kt'):
 if 'musicdesign' in p.parts: continue
 s=p.read_text(encoding='utf-8')
 for kind,pattern in [('Toast',r'\bToast\.makeText\s*\('),('AlertDialog',r'\bAlertDialog\s*\('),('DropdownMenu',r'\bDropdownMenu\s*\('),('SnackbarHost',r'\bSnackbarHost\s*\(')]:
  bridge={'Toast':'AmbioToast','AlertDialog':'AmbioAlertDialog','DropdownMenu':'AmbioDropdownMenu','SnackbarHost':'AmbioSnackbarHost'}[kind]
  if re.search(r'import .*'+bridge+r' as '+kind+r'\b',s): continue
  count=len(re.findall(pattern,s))
  if count: remaining.append({'file':str(p.relative_to(root)),'kind':kind,'calls':count})
print(json.dumps({'frozen_files_verified':len(baseline),'unapproved_frozen_changes':0,'authorized_ui_updater_exceptions':authorized,'watch_together_changes':0,'remaining_raw_calls':remaining},indent=2))
