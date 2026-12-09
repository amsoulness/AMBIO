# AMBIO Test 17.1 integration

Main app version 0.1.0-test.17.1 / code 193. Master Control is deferred to Phase 2.

After preparing the combined Echo/Watch project using the existing original-app integration, run `integrations/test17-1/build.ps1` with the Android SDK and JDK 21 configured. This reapplies the Test17 Music layers and then this version's authoritative source files. Versioning is direct in `app.gradle.kts`; there is no version init-script override.

`apply.py` copies the canonical sources and regression tests into the generated `.ambient-build/echo` tree. `package.ps1` verifies signatures, version, APK integrity, native/resource preservation and tests, then exports the APK and checksum. `verify.py` audits the original frozen baseline with the explicitly unlocked launcher/updater/MainActivity/Gradle exceptions; it does not claim that all 1,563 original files are unchanged.

The main app exposes no Master Control UI or admin secrets. Watch core/network/player/native sources are unchanged; this release preserves its existing layout. Physical installation, two-device playback and frame profiling require device checks.
