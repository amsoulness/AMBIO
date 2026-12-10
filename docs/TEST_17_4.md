# AMBIO Test 17.4 — Test checklist

`0.1.0-test.17.4` · Android version code `196` · package `com.aslns.ambientnoise` · Android 8.0+.

## Check the locked Watch Together entry

1. Tap the Watch Together Hub card several times. Confirm the glass under-construction notice opens and the joke changes each time without consecutive repeats.
2. Tap **Another update**, then **Close**. Confirm the next Hub tap continues the rotation.
3. Try a notification, shortcut, invitation/deep link or explicit launch of `app.SyncplayActivity`. Confirm it returns to the Hub notice and never enters a room.
4. Confirm Music remains available and starts normally.

The Activity entry wrapper forwards blocked launches before room initialization. Watch playback/sync engines, room services, native libraries and bundled room resources remain unchanged (`watchCoreChanges: 0`).

## Test 17.3 music fixes retained

- Verify an original recording ranks above unrequested covers, remixes or live/edited versions when a closer artist/duration match exists.
- Verify automatic lyrics use word-synced results first, then line-synced results, then plain text.
- Verify providers returning lyrics for the current track appear before empty/unavailable sources.
- Confirm screenshot-based first-run defaults persist and user changes are retained.

## Release artifacts

- APK: `outputs/AMBIO-v0.1.0-test.17.4.apk`
- SHA-256 sidecar: `outputs/AMBIO-v0.1.0-test.17.4.apk.sha256`
- Release notes: [AMBIO - Test 17.4 by Aslns](../integrations/test17-2/RELEASE-NOTES.md)

Run the full Android unit suite and `:app:assembleRelease`. Physical-device tests are still required for installer behavior, music playback and notifications.


## Built artifact

- APK: `outputs/AMBIO-v0.1.0-test.17.4.apk` � 264,733,329 bytes
- SHA-256: `57d1a517fdf43f5f03dba4654e8d51f87a1af7632395e2b66b606160fb3fb652`
- Verification: 444 Android tests passed; zero failures/errors/skips; matching Test 16 signing certificate; 96 native libraries and 24 Watch resources byte-verified. Physical-device install was not run.
