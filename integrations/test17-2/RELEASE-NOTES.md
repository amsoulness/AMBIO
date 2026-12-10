# AMBIO - Test 17.4 by Aslns

Version: `0.1.0-test.17.4` Â· Android version code: `196` Â· Android 8.0+

## Watch Together entry lock

- The Hub marks Watch Together as under construction and rotates a humorous line on each tap, without repeating consecutive lines. The inset-safe native glass dialog has a close action and a shortcut back to Music.
- Direct Activity, notification, shortcut and invite/deep-link launches are intercepted before room initialization and returned to the Hub notice.
- The lock changes only the Android Activity entry wrapper and Hub UI. Room playback/sync engines, services, native libraries and Watch media resources remain unchanged (`watchCoreChanges: 0`).

## Carried forward from Test 17.3

- Original recordings continue to rank ahead of unrequested covers, remixes, slowed/sped edits and live versions, using artist and duration checks.
- Automatic lyrics prefer word-synced, then line-synced, then plain lyrics; available providers stay at the top of the picker.
- Screenshot-based first-run defaults remain in effect while saved user choices are preserved.

## Updater and creator

- The public updater feed, release tag and private Master Control compatibility target Test 17.4 / build 196.
- Creator: Emmanuel Cherian Â· AMSOULNESS / ASLNS Â· [aslns.online](https://aslns.online).
- Master Control source and credentials remain private and are not included in this public repository or APK.

## Download & verification

- APK: [AMBIO-v0.1.0-test.17.4.apk](https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-test.17.4/AMBIO-v0.1.0-test.17.4.apk) · 264,733,329 bytes
- SHA-256: `57d1a517fdf43f5f03dba4654e8d51f87a1af7632395e2b66b606160fb3fb652`
- Android unit tests: 444 passed · 0 failed · 0 errors · 0 skipped.
- Signing certificate matches Test 16. Watch native libraries (96) and generated Watch resources (24) match; `watchCoreChanges: 0`.
- The Activity entry gate, release assembly, UI compatibility and APK integrity checks passed. Device installation and playback still require physical-device confirmation.
