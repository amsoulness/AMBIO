from pathlib import Path
import re
root=Path(__file__).resolve().parents[2]
p=root/'.ambient-build/echo/app/build.gradle.kts';s=p.read_text(encoding='utf-8-sig');s=re.sub(r'versionName = "[^"]+"','versionName = "5.0.0"',s);s=re.sub(r'versionCode = \d+','versionCode = 305',s);p.write_text(s,encoding="utf-8")
