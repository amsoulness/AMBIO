# AMBIO - Test 17.5 by Aslns

Version: `0.1.0-test.17.5` · Android version code: `197` · Android 8.0+

## Highlights

- AMBIO now connects to the live Master Control service at `https://ambio-master-control.vercel.app` for public control configuration and release analytics. The creator admin key remains in Vercel and is never bundled in the APK.
- Release verification checks the configured backend URL inside the APK and confirms the Test 16 / 17.4 signing certificate matches.
- The prerelease-aware GitHub updater continues to read public AMBIO releases.
- Test 17.4 fixes remain: Watch Together is locked at every entry point behind the rotating construction notice; original recordings are preferred over covers/remixes; Lyrics Auto prioritizes word-synced, then line-synced, then plain results; available lyric sources appear first.
- Watch Together playback/sync services, shared synchronization sources, native room libraries and room resources are unchanged (`watchCoreChanges: 0`).

## Install

Install `AMBIO-v0.1.0-test.17.5.apk` over the existing AMBIO package to retain app data. It is a prerelease for testing; physical-device checks are still recommended.

## Verification

- Android unit suite: see the release verification result.
- Release APK signature matches Test 16 / 17.4.
- APK includes the live Master Control base URL and no admin credential.
- APK size and SHA-256 are recorded in `updates/android.json` and the attached `.sha256` sidecar.
