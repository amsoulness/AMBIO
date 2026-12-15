"""Static verification for an apktool-decoded AMBIO release candidate."""

from pathlib import Path
import re
import sys


def require(condition: bool, message: str) -> None:
    if not condition:
        raise SystemExit(message)


if len(sys.argv) != 2:
    raise SystemExit("usage: verify-watch-lock.py <apktool-decoded-directory>")

root = Path(sys.argv[1])
head_office = root / "smali_classes2/com/music/echo/AmbioHeadOfficeClient.smali"
hub = root / "smali_classes2/com/google/common/base/Suppliers.smali"
require(head_office.is_file() and hub.is_file(), "Expected AMBIO lock classes were not found")

publisher = head_office.read_text(encoding="utf-8")
key = 'const-string/jumbo v2, "watchTogetherEnabled"'
start = publisher.find(key)
end = publisher.find("SharedPreferences$Editor;->putBoolean", start)
require(start >= 0 and end > start, "Persisted Watch Together flag write is missing")
require(
    re.search(r"move-result v4[\s\S]{0,100}const/4 v4, 0x0", publisher[start:end]) is not None,
    "Persisted Watch Together flag is not forced off",
)

hub_text = hub.read_text(encoding="utf-8")
method_start = hub_text.find(".method public static final AmbioGlassHub(")
method_end = hub_text.find(".end method", method_start)
require(method_start >= 0 and method_end > method_start, "AMBIO Hub method is missing")
hub_method = hub_text[method_start:method_end]
key = 'const-string/jumbo v15, "watchTogetherEnabled"'
start = hub_method.find(key)
end = hub_method.find('const-string/jumbo v2, "watchTogetherLockReason"', start)
require(start >= 0 and end > start, "Live Watch Together feature gate is missing")
require(
    re.search(r"move-result v15[\s\S]{0,100}const/4 v15, 0x0", hub_method[start:end]) is not None,
    "Live Watch Together feature gate is not forced off",
)
require("Watch Together is under construction" in hub_text, "Locked-entry message is missing")

manifest = (root / "AndroidManifest.xml").read_text(encoding="utf-8")
require('android:name="app.SyncplayActivity"' in manifest, "Watch Together activity was removed")
require('android:name="app.server.SyncplayServerService"' in manifest, "Watch Together service was removed")

metadata = (root / "apktool.yml").read_text(encoding="utf-8")
require("versionCode: 309" in metadata and "versionName: 5.0.4" in metadata, "Release identity is incorrect")
print("Watch Together runtime retained; persisted and live entry gates forced off; release identity 5.0.4/309 verified.")
