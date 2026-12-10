# AMBIO - Test 17.2 by Aslns

Version: `0.1.0-test.17.2` · Android version code: `194` · Android 8.0+
versionCode: 194

## Lyrics provider selection

- Automatic parallel lookup can now prefer word-synced lyrics, then line-synced lyrics, then plain lyrics.
- The remote `lyricsAutoBestWordSync` setting is now read by Music's provider manager. When disabled, the user's provider order selects the fallback; a manually selected provider remains authoritative.
- Plain lyric results are retained as a last fallback when no timed result is available.

## Announcements and version controls

- The public client checks remote configuration on app open and while active, and uses its cached configuration when offline. Remote control polling remains active when usage telemetry is opted out; only the anonymous heartbeat is disabled.
- Active announcements can appear at launch and live while AMBIO is already open. Editing an announcement increments its revision so clients can show the updated content.
- Launch announcements and remote update/maintenance notices render in an inset-safe native Anime Obsidian-Glass dialog. Update actions open AMBIO's native download/install screen; no browser is needed to present or start an update.
- The client supports maintenance notices, recommended updates, soft reminders, hard update blocks, retired version-code lists, custom messages and HTTPS announcement actions.
- Usage reporting is opt-out in Music → Settings → Privacy. The heartbeat contains a random install token, app/build and Android versions, device model, active surface, playback/room booleans, and an anonymized crash counter. It does not send names, song titles, IP addresses or room codes. A Master Control API URL must be configured for remote reporting and controls.

## Updater and creator tools

- The release feed and GitHub prerelease updater target Test 17.2 (build 194).
- AMBIO Master Control is a separate creator-only companion, version 1.0.0 / code 1. Its source is kept outside the public repository and is not included in the AMBIO APK.

## Watch Together and compatibility

- Watch Together playback and sync implementation, codecs, native libraries and bundled room resources are carried forward from Test 17.1. The release verification gate checks the frozen watch files and package contents.
- This remains a prerelease. The remote controls require a deployed backend, and physical-device update, room sync and playback behavior should be checked on your devices.

## What to check

1. Update from Test 17.1 and confirm Android offers the in-place update; app identity and signing certificate should match Test 16/17.1.
2. Open Lyrics options, select a provider manually, then switch it back to Auto. Test a track with word-timed, line-timed and plain provider results.
3. With a configured Master Control backend, push an announcement while AMBIO is open, then test maintenance and soft/hard version enforcement. Turn off usage reporting in Privacy and confirm reporting stops.
4. Recheck Watch Together playback and sync on your usual devices.

## Validation

Android unit tests: **440 passed, 0 failed, 0 skipped**. Release build: **passed**. APK size: **264,734,757 bytes**. SHA-256: `1b22a37a9be8c2395032f31109ff7958fd15d56294f7a629c62c2f561aad16cc`. Signing certificate matches Test 16. Integrity check: 96 native libraries and 24 Watch Together resources unchanged; Watch Together core changes: **0**. Device installation and frame profiling have not been performed in this build environment.
