**[Download AMBIO Test 17.1 APK](https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-test.17.1/AMBIO-v0.1.0-test.17.1.apk)**

# AMBIO Test 17.1

`0.1.0-test.17.1` · Android version code `193` · Android 8.0+.

versionCode: 193

## Player artwork and track identity
- Shared artwork participates only in the active mini-player/full-player transition, with a player-specific key and one owner for each endpoint. Settled artwork stays mounted; sheets, reduced motion and inactive slots detach the morph.
- Carousel and suggestion rows use distinct keys. Inactive carousel artwork retains its own track identity.
- Delayed queue loads cannot replace a newer selected queue. Metadata publications must match the active player's media ID; stale MediaItem tags are rejected.
- Resolved streams validate their cache owner before use. A mismatched YouTube response is rejected before storing the format.
- Crossfade handoff publishes the incoming track metadata before switching the exposed player.

## Cold-start reliability
- Root notices wait for a resumed window and two frames before attaching.
- Unbound player state and root insets have safe defaults, preventing first-run notices from reading an unavailable player provider.
- Optional recommendation startup has isolated error handling. Existing singleton caches and notification setup are preserved.

## Updates from GitHub
- Hub updates, Music update checks and version-specific release notes use the AMBIO release repository, including eligible prereleases.
- Numeric prerelease comparison handles `test.17.1`, `test.17`, `test.16` and stable promotion correctly.
- Main APK selection excludes companion APKs. Manual checks bypass cache; failures and locally newer builds have accurate status text.
- Music's Download / Update action opens the verified in-app downloader and installer.

## Listen Together and lyrics
- Host track changes include track identity, metadata, position, playing state and ordering information immediately. Guest loads use generation checks and prepare the selected track before applying playback.
- Ready confirmations no longer reload the same track unnecessarily.
- Auto lyrics queries enabled providers concurrently and ranks word timing above line timing above plain text. Completed answers progressively update the active track without moving playback; manual provider choices remain authoritative.
- Failed or empty lyrics are not persisted as successful results. Imported custom lyrics are preserved.
- Source and timing controls remain together inside Lyrics options.

## Motion and responsiveness
- Removed the extra track slide/scale/fade competing with artwork morphs and duplicate transition switches. Existing equal-power crossfade/Crossmix controls remain authoritative.
- Pause, skip and crossfade handoffs cancel competing ramps; obsolete skip jobs cannot restore stale volume. Crossfade gain and completion follow the current mute/audio-focus/user-volume target.
- Main Music pairing dialogs, snackbars and invalid-link feedback use the AMBIO glass components.
- Carries forward the animated glass Hub, Updates, Creator Hub, Listen Together surfaces and all six anime WebP assets with reduced-motion and lifecycle controls.

## Carried forward
- Test 16/17 LyricsPlus, translation and romanization, notification lyrics, Floating Lyrics Pill, creator identity and links.
- Watch Together core networking, synchronization, playback engines, services, native libraries and resources are preserved. This patch does not replace the Watch Together screen layout.
- Master Control is reserved for Phase 2; this release contains the main AMBIO app only.

## What to check
1. Update directly from Test 16 or Test 17, keeping app data.
2. Cold open Music, rapidly choose several songs and confirm artwork/title/audio agree.
3. Expand/collapse the player, switch tracks, open sheets and try reduced motion.
4. Change tracks while playing in a two-device Listen Together room.
5. Check lyrics progression, manual sources and timing offsets; test mute and interruptions during transitions.
6. Check Watch Together playback and Drive recovery on your device.

## Validation

- 437 Music multi-module tests passed, zero failures/errors/skips.
- Watch Together JVM tests: 1,009 passed, zero failed; 3 opt-in live tests aborted because their live-run flags were not enabled.
- Release assembly and Compose/Material runtime compatibility passed.
- Signing matches Test 15 and Test 16; package/version manifest verified.
- 96 native libraries, 24 Watch resources and all six anime assets verified against the approved copies.
- APK: 264,718,205 bytes; +66,136 bytes versus Test 16.

Automated checks do not replace physical phone installation, live two-device playback or 120 Hz frame profiling; those checks were not performed here.

SHA-256: da78f13376f6ecca81fa6905926a1aec38e6e7e689d9b7307284676165ee18b1
