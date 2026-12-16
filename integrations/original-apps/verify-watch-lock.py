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
require('"/api/control-config?versionCode=313&versionName=5.0.8"' in publisher,
        "Control-config request still reports a stale installed build")
require('const-string v5, "5.0.8"' in publisher and "0x139" in publisher,
        "Telemetry identity is not 5.0.8 / build 313")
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
require('android:versionCode="313"' in manifest and 'android:versionName="5.0.8"' in manifest,
        "Manifest still installs as the previous build")
require('android:name="app.SyncplayActivity"' in manifest, "Watch Together activity was removed")
require('android:name="app.server.SyncplayServerService"' in manifest, "Watch Together service was removed")

metadata = (root / "apktool.yml").read_text(encoding="utf-8")
require("versionCode: 313" in metadata and "versionName: 5.0.8" in metadata, "Release identity is incorrect")

updater = (root / "smali/com/aslns/ambientnoise/AmbientUpdateActivity.smali").read_text(encoding="utf-8")
require(r'"You\'re up to date (5.0.8)"' in updater, "Updater status still carries a stale version label")
require('"5.0.8"' in updater, "Updater does not use the current app version")
require('"5.0.8 \\u00b7 Build 313"' in updater, "Updater build label is stale")
require("5.0.3" not in updater and "5.0.1" not in updater, "Old version labels remain in updater bytecode")
hub_updater = (root / "smali_classes2/dagger/internal/Preconditions.smali").read_text(encoding="utf-8")
require('const-wide/16 v1, 0x139' in hub_updater, "Hub update comparator still uses an older build code")
release_comparator = (root / "smali_classes2/com/music/innertube/models/YTItemKt.smali").read_text(encoding="utf-8")
require('const-wide/16 v1, 0x139' in release_comparator, "Update card still compares against an older build code")

reporter = (root / "smali/com/music/echo/BugReporter.smali").read_text(encoding="utf-8")
settings = (root / "smali_classes2/com/google/common/primitives/Longs.smali").read_text(encoding="utf-8")
require("https://www.aslns.online/buymeashake" in reporter and "kulhad.co" not in reporter,
        "Support action does not use Buy Me a Shake")
require("Buy Me a Shake" in settings and "Buy Me a Coffee" not in settings,
        "Settings still display the old support label")

print("Build 313 identity, live updater request, persisted/live Watch Together gates, updater labels, and support destination verified.")
