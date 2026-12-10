# AMBIO - Test 17.3 by Aslns

Version: `0.1.0-test.17.3` · Android version code: `195` · Android 8.0+

## Music

- Automatic lyric selection now always ranks word-synced results first, line-synced second and plain text last. A remote preference can no longer make Auto choose static lyrics over a timed result; an explicit provider selection remains respected.
- The current track's Lyrics Source / Provider sheet checks providers in the background and groups sources that returned lyrics at the top. Empty or unavailable sources remain below, and saved source priority is unchanged.
- Spotify-to-YouTube and add-on matching score title, artist and duration while penalizing an unrequested cover, remix, slowed/sped edit, karaoke or live recording. If no strong result is available, the existing playback fallback remains available.
- Screenshot-derived first-run defaults are refreshed. Crossfade, skip micro-fade and Automix start off; later user choices are retained.

## Watch Together entry

- The Hub's Watch Together tile is marked under construction. Tapping opens an Anime Obsidian-Glass notice with a rotating joke and a clear close action; no room is launched from this tile.
- Watch Together room services, sync/playback engines, native libraries and bundled room resources are carried forward unchanged. `watchCoreChanges: 0`.

## Updater and creator information

- The public updater feed, release tag and in-app version target Test 17.3 / build 195.
- Creator: Emmanuel Cherian · AMSOULNESS / ASLNS · [aslns.online](https://aslns.online).
- AMBIO Master Control remains a separate private creator companion. Its source and credentials are not included in this repository or the public APK.

## Validation

Verification: 442 Android tests and 7 backend tests passed with zero failures. Release assembly, APK integrity, signing certificate comparison, and Watch Together boundary checks passed (`watchCoreChanges: 0`). APK: 264,738,221 bytes; SHA-256: `1241deff4413227674defd3344ee29af624ae85737a1011c71aafbeb83357c39`. Device installation and live playback still require physical-device confirmation.
