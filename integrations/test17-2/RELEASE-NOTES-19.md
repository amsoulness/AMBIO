# AMBIO — Test 19 by Aslns

**Version:** `0.1.0-test.19` · **Build:** `203`

## What changed

- Split Audio Sources in the Song/Lyrics experience from Video Sources in the Video HUD.
- Keep manual source choices keyed per canonical track and media type.
- Retain the selected source ID through video stream resolution and preserve artwork when no playable video stream is available.
- Keep existing canonical song, playlist, lyrics, announcement, and Watch Together entry-lock behavior. Watch Together core sync/playback files remain unchanged (`watchCoreChanges: 0`).

## Build verification

- APK: `162,786,340` bytes
- SHA-256: `353d4d95b6a78a32f83c3ec8a81ad940ac0de598a3eedf5e769054eb2ebe4874`
- Android unit tests: 463 passed, 0 failed, 0 skipped
- Release signing certificate matches Test 16: `0b47d4f9c2a42eaea0fefdbbf62910eeee8b52d6ba1f5ff81e7cdd6a9995e0af`
- Watch Together core changes: 0
- APK install and playback on a physical device were not tested.

## Verification

