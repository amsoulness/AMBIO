# AMBIO Test 16 — Music upgrade

versionCode: 191

AMBIO Music gains its original glass overlay system, creator hub, lyrics controls and anime theme while the 1,563-file Watch Together/shared boundary remains unchanged.

## Artwork repair

Test 16's initial review applied caller-managed shared visibility directly to the real thumbnail and reset the full-player URL state on transient metadata changes. The repair keeps a persistent base image, retains the last successful painter/URI, stabilizes requests and media-ID keys, and uses a separate shared animation copy. The base returns to full opacity after the transition, independently of the incoming accessory gate. A nonzero measured anchor is required.

## Lyrics

- Timing header is clean; source/provider selection is inside Lyrics options.
- Local LRC, LyricsPlus, LRCLIB and existing fallback providers support enablement, ordering and a primary provider. Explicit per-track switching fetches fresh data.
- Optional LyricsPlus upstream source order and mirror failover.
- Complete-response translation caching, locale target controls, manual retry and bounded endpoint failover. Optional upstream auxiliary tracks and local romanization are supported when available.

## Playback and overlays

- Configurable pause/resume volume ramps, independent skip micro-fades, gapless and Off/1–12 second crossfade controls, plus Quick Smooth Fade.
- Directional artwork entrance and 450 ms ambient backdrop changes. Existing swipe controls remain.
- Coalescing feedback pills, 18 ms capped menu stagger, Music update/What's New/notice sheets, optional lyric notification lines and floating lyrics.

## Theme and creator

- All six creator-supplied images bundled as compact WebP, with Off/Subtle/Everywhere intensity and three color vibes.
- Custom Photo Picker character/banner and optional watermark.
- AMSOULNESS / ASLNS Creator Hub with Emmanuel Cherian's supplied bio, seven interactive contacts and open-source credits.

This is a public testing prerelease. Unit/build verification does not replace device frame profiling or guarantee third-party lyric/translation service availability. Please test artwork expansion/collapse, rapid playback taps, translations and anime modes on your phone.

## Verification

- 394 tests passed across 12 Music modules, including seven new regressions; no failures/errors/skips.
- `:app:assembleRelease`, Compose compatibility, APK integrity, both original activities and three native ABIs passed.
- Same signing certificate as the earlier Test 16 review; manifest is 0.1.0-test.16 / 191.
- All 1,563 frozen files match; 0 Watch Together/shared changes. Frozen MainActivity retains its three approved legacy calls.
- Six real WebPs verified byte-for-byte inside the APK: 391,204 bytes total.
- APK: 264,652,069 bytes; delta versus 264,188,475-byte checkpoint: +463,594 bytes.
- SHA-256: `66af0b9b37e01073deac4748dd2ce6df2033e4dde46d85917cd5b8354d624ebe`

[Download APK](https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-test.16/AMBIO-v0.1.0-test.16.apk) · [Checksum](https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-test.16/AMBIO-v0.1.0-test.16.apk.sha256)
