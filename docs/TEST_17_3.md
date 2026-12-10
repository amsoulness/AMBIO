# AMBIO Test 17.3 — Test checklist

`0.1.0-test.17.3` · Android version code `195` · package `com.aslns.ambientnoise` · Android 8.0+.

## Changes

- Automatic lyrics selection ranks word-synchronized lyrics first, then line-synchronized lyrics, then plain text. An explicit provider selection remains respected.
- The per-track lyrics provider sheet probes providers for the current track and groups providers returning a result ahead of providers with no result.
- Song matching penalizes unrequested live, remix, cover, slowed, sped-up, nightcore, karaoke, 8D and bootleg variants. Artist and duration checks remain in the existing resolution flow.
- Watch Together entry opens a rotating humorous under-construction notice. Room creation does not start from this entry; Watch Together core playback, services and synchronization sources are carried forward unchanged (`watchCoreChanges: 0`).
- Fresh/default settings follow the supplied screenshots, including crossfade, manual-skip smoothing and Automix off. Existing customized preferences are not reset.
- Updater metadata and the private Master Control companion target this version.

## Verification

The full Android test suite passed: **442 tests, 0 failures, 0 errors, 0 skipped**. Master Control backend tests passed: **7 tests, 0 failures**. Release assembly, UI compatibility, package/manifest checks, APK signing comparison against Test 16, six anime assets, 96 native files and 24 Watch resources passed.

- APK: `outputs/AMBIO-v0.1.0-test.17.3.apk` · **264,738,221 bytes**
- SHA-256: `1241deff4413227674defd3344ee29af624ae85737a1011c71aafbeb83357c39`
- Signing certificate SHA-256: `0b47d4f9c2a42eaea0fefdbbf62910eeee8b52d6ba1f5ff81e7cdd6a9995e0af` (matches Test 16)
- Watch Together snapshot: **0 core changes**; generated launcher/updater exceptions are reported by the integrity proof.
- Device install test: not performed in this environment.

Physical-device installation, playback behavior, provider availability and animation profiling require device testing.

## Install

Download [AMBIO - Test 17.3 by Aslns](https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-test.17.3/AMBIO-v0.1.0-test.17.3.apk), then install over the existing AMBIO app to preserve app data.
