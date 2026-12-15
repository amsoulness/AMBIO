# AMBIO Changelog
## 5.0.5 (Build 310)
- Fixed the Hub release comparator that still used installed build 308, causing it to offer 5.0.5 again after build 310 was installed.
- Corrected the updater page build label to 310 and aligned its release metadata with the installed package identity.
- Updated support actions to Buy Me a Shake.

## 5.0.4 (Build 309)
- Locked the Watch Together entry behind its existing rotating under-construction screen; Watch Together implementation and services remain packaged.
- Kept the existing AMBIO app and update identity; no Music-only pruning was applied.

## 5.0.3 (Build 308)
- Fixed the persistent full-screen update lock: startup, telemetry, reports, update checks, and lock-screen version gates now use the installed package manifest instead of stale inlined 1.0.1 / build 301 constants.
- Removed the automatic test-build notice on first launch; What's New remains user-controlled.
- Added regression tests proving a manifest build above the support floor is not locked.

## 5.0.2 (Build 307)
- Fixed the repeated update offer: the Hub's embedded release comparator retained `1.0.1` / build `301` while the visible app identity was `5.0.1` / build `306`.
- Added regression coverage for installed-version equality and parsing both `Version code:` and `versionCode:` release-note formats.
- Hardened APK metadata parsing with a legacy-signature retry while retaining strict package, version, checksum, and signing-certificate checks.

## 5.0.1 (Build 306)

- Fixed version identity in the updater, in-app version labels, changelog state, and crash report metadata so installs no longer offer the same release repeatedly.
- Fixed the About screen logo crash by loading the underlying PNG resource instead of a bitmap XML wrapper through Compose `painterResource`.
- Preserves the package name and signing identity so v1.0.1 and v5.0.0 installations can update in place.

## 5.0.0 (Build 305)

- Rebuilt from the full AMBIO 1.0.1 APK baseline.
- Updated the app version for an in-place update. The current support destination is [Buy Me a Shake](https://www.aslns.online/buymeashake).

## 4.0.0 (Build 304) — local preparation

- Restored the AMBIO 1.0.1 Music app baseline and applied the v4.0.0 version identity, retaining the current AMBIO launcher logo.
- Removed Watch Together UI, routes, deep links, telemetry/config hooks, local-room permissions, assets and runtime keep rules from the app package.
- Added native video-frame and playback-clock stall detection plus early-end recovery. This catches the case where a merged audio stream keeps advancing after video frames stop. AMBIO retries another available source; when all sources fail, it returns to artwork and resumes audio at the saved position.
- Kept package identity and release signing compatible with the existing AMBIO installation.

Release build and publication status are recorded in the release metadata.
## AMBIO release sync — v5.0.1 (build 306)

- GitHub sync recognizes v5.0.1 / build 306 and sorts it above older AMBIO releases.
- Updated the updater feed and release metadata to 5.0.1 / build 306.
- Updated app source version settings and build output naming for the new release.

- Published current version metadata consistently to the updater feed and Master Control release config to prevent a repeated update offer.

# AMBIO 5.0.6

- Fixed the repeated update offer: the Hub updater's installed version code was behind the package build and update screen.
- Aligned the app identity and control-config request to version 5.0.6, build 311.
- Master Control now includes prereleases and falls back to the public updater feed when GitHub API requests are rate-limited.

# AMBIO 5.0.7

- Fixed the release-card comparator still reporting 5.0.6 as newer than installed Build 311.
- Aligned the Hub comparator, update-screen comparator, telemetry identity, and control-config query to Build 312.
- Replaced the stale 5.0.5 Settings version label with 5.0.7.

