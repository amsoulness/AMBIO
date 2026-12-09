from pathlib import Path
import hashlib,json,sys
root=Path(__file__).resolve().parents[2]
baseline=json.loads((root.parent/'music-boundary-baseline.json').read_text(encoding='utf-8'))
changed=[name for name,digest in baseline.items() if not (root/name).exists() or hashlib.sha256((root/name).read_bytes()).hexdigest()!=digest]
if changed: print('BOUNDARY VIOLATION:',*changed,sep='\n');sys.exit(1)
print(f'PASS: {len(baseline)} frozen files match; zero Watch/shared boundary changes.')
