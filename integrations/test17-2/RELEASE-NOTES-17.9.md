# AMBIO - Test 17.9 by Aslns

Build 201 · `versionCode 201` · install over the existing signed AMBIO preview.

## Playback identity and mismatch fixes

- Canonical Spotify-to-YouTube matching uses a fixed `WEB_REMIX` client context and the YouTube Music Songs scope, then validates title, artist, official source, and duration before binding the resulting `videoId` to displayed metadata.
- Cover, remix, slowed, live, and unrelated candidates are rejected unless the requested track explicitly names that edition. If no safe canonical match exists, playback does not start a different track.
- Stream resolution and its versioned persistent cache remain bound to the selected track ID. Schema v201 clears legacy streamed bytes once; offline downloads are preserved.
- Playlist search/playback retains actual playlist item IDs and metadata in source order and does not substitute a fuzzy local playlist match.
- Video mode uses only a verified OMV counterpart from watch/next metadata or a strict official fallback. When none is available, it retains the track artwork and studio audio.

## Supported build floor

Master Control enforces a hard minimum supported version code of 198 (Test 17.6), blocks builds through 197, and supplies a non-dismissible bilingual English/Malayalam update lock. Watch Together sync/playback core unchanged (`watchCoreChanges: 0`).

## Verification

APK: `AMBIO-v0.1.0-test.17.9.apk` · 163,052,464 bytes · SHA-256 `dd8b7be3b12f75fa9bb3f67be00247e7194c3cae8cbae6fc3b6d63d9f81c86e2`.

Android JVM tests: 460 passed, 0 failed, 0 errors, 0 skipped. Release signing certificate matches Test 16; APK v2/v3 signatures verified. Device install/playback still requires device testing.
