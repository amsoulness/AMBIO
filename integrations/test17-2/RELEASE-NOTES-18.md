# AMBIO — Test 18 by Aslns

**Version:** `0.1.0-test.18` · **Build:** `202`

## What's new

- Added a manual source picker with Audio Sources and Video Sources tabs, editable search, artwork, artist/channel, duration and source badges.
- Source choices are saved locally per canonical track and media type; Reset to Auto clears that track's choice.
- Added a Switch Source action to the player menu and Video HUD.
- Improved official video matching for feature-credit differences and normal music-video runtime variance. Obvious unofficial edits and mismatched artists remain excluded by the matcher.
- Added a Support / Tip AMBIO action that opens Buy Me a Coffee in the browser.
- Added Buy Me a Coffee support links and GitHub funding metadata to public AMSOULNESS repositories.

## Carried forward

- Canonical audio identity, metadata and playlist queue mapping from Test 17.9.
- Watch Together entry remains locked under construction; core playback/synchronization services are unchanged (`watchCoreChanges: 0`).
- FOSS universal release variant and existing Test 16 release signing certificate.

## Verification

- APK size: `162793388` bytes.
- SHA-256: `92403affa4ccf3920e93a53611bc218da8bd1e378513e130bb8e7ce48a410669`.
- Android unit tests: `463` tests, `0` failures/errors/skips.
- APK v2/v3 signature verified; signing certificate matches Test 16.
- Portfolio TypeScript and Vite production build completed successfully.