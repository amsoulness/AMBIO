from pathlib import Path
import os
import re
root=Path(__file__).resolve().parents[2]
p=root/'.ambient-build/echo/app/build.gradle.kts';s=p.read_text(encoding='utf-8-sig')
version=os.environ.get('AMBIO_VERSION_NAME','1.0.0')
code=os.environ.get('AMBIO_VERSION_CODE','1')
app_id=os.environ.get('AMBIO_APPLICATION_ID','com.aslns.ambio.music')
s=re.sub(r'versionName = "[^"]+"',f'versionName = "{version}"',s)
s=re.sub(r'versionCode = \d+',f'versionCode = {int(code)}',s)
s=re.sub(r'applicationId = "[^"]+"',f'applicationId = "{app_id}"',s)
p.write_text(s,encoding="utf-8")
