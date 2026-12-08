"""Generate the user-approved screenshot preset using the app's typed preference keys."""
from pathlib import Path
import json,re
root=Path(__file__).resolve().parents[2]
echo=root/'.ambient-build/echo'
here=Path(__file__).parent
p=root/'integrations/config/default-settings.json'
settings=json.loads(p.read_text(encoding='utf-8'));settings['SuggestionRegionKey']='system';p.write_text(json.dumps(settings,indent=2)+'\n',encoding='utf-8')
keys=(echo/'core/src/main/kotlin/echo/music/iad1tya/constants/PreferenceKeys.kt').read_text(encoding='utf-8-sig')
assignments=[]
for name,value in settings.items():
 match=re.search(r'val '+re.escape(name)+r' = (boolean|float|int|string)PreferencesKey\(',keys)
 assert match, f'Unknown preset key {name}'
 kind=match[1]
 if kind=='boolean':assert type(value)==bool; literal=str(value).lower()
 elif kind=='float':assert type(value) in (int,float);literal=str(float(value))+'f'
 elif kind=='int':assert type(value)==int;literal=str(value)
 else:assert isinstance(value,str);literal=json.dumps(value)
 assignments.append(f'    prefs[{name}] = {literal}')
source='''package com.aslns.ambientnoise

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import echo.music.iad1tya.constants.*

/** User-supplied screenshot settings, applied once to both new and upgraded installations. */
object AmbientDefaultPreferences {
  private val applied = booleanPreferencesKey("ambient_screenshot_preset_v7")
  fun applyTo(prefs: MutablePreferences) {
    if (prefs[applied] == true) return
'''+ '\n'.join(assignments)+'''
    prefs[applied] = true
  }
}
'''
target=echo/'core/src/main/kotlin/com/aslns/ambientnoise/AmbientDefaultPreferences.kt';target.parent.mkdir(parents=True,exist_ok=True);target.write_text(source,encoding='utf-8')
wrapper=echo/'app/src/main/kotlin/com/aslns/ambientnoise/AmbientDefaultSettings.kt'
wrapper.parent.mkdir(parents=True,exist_ok=True)
wrapper.write_text("package com.aslns.ambientnoise\nimport android.content.Context\nimport androidx.datastore.preferences.core.edit\nimport echo.music.iad1tya.utils.dataStore\nobject AmbientDefaultSettings { suspend fun apply(context: Context) { context.dataStore.edit { AmbientDefaultPreferences.applyTo(it) } } }\n",encoding='utf-8')
app=echo/'app/src/main/kotlin/com/music/echo/App.kt';s=app.read_text(encoding='utf-8-sig');anchor='    com.aslns.ambientnoise.AmbientAppearance.apply(this)';assert anchor in s
if 'AmbientDefaultSettings.apply(this)' not in s:s=s.replace(anchor,anchor+'\n    com.aslns.ambientnoise.AmbientDefaultSettings.apply(this)')
app.write_text(s,encoding='utf-8')
build=echo/'app/build.gradle.kts';s=build.read_text(encoding='utf-8-sig');s=re.sub(r'versionName = "[^"]+"','versionName = "0.1.0-preview.7"',s);s=re.sub(r'versionCode = \d+','versionCode = 178',s);build.write_text(s,encoding='utf-8')
# Focused regression tests exercise first-run/update migration and preservation on subsequent starts.
import shutil
test=echo/'core/src/test/kotlin/com/aslns/ambientnoise/AmbientDefaultSettingsTest.kt';test.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(here/'brand/AmbientDefaultSettingsTest.kt',test)
print(f'Applied {len(settings)} typed default settings; one-time migration retains later user changes and credentials.')
