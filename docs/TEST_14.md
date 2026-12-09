# Test 14 - Music interface, lyrics and Drive playback

## Changes

- Music interface: stop rendering the expanded player's animated background while collapsed. Poll the collapsed player's position once per second instead of five times per second. Replace repeated Bluetooth-device queries during mini-player recomposition with audio-device callbacks. Use a static gradient for the small mini-player glow; the expanded player retains its animated glow.
- Lyrics: use monotonic time for word interpolation, cap extrapolation at 250 ms when playback position does not advance, and restart interpolation for line/offset changes. If a known provider's timed lyrics end before 65% of the track, try alternate enabled sources once and use a substantially longer, duration-compatible result. User-edited sources are excluded and an intervening lyric change is preserved. This recovery cannot supply lyrics that no provider has.
- Drive: reproduce HTTP 502 on the supplied file for HEAD and open-ended requests. Translate HEAD into a bounded GET metadata probe; serve open-ended requests through validated 1 MiB upstream ranges while preserving the player-facing response length and range. No whole-file cache or hosted relay.
- Retain Test 13/13.1 participant controls, direct updater repair and installed-APK cleanup. Storage reclamation still requires the next in-place update check on the phone.

## Verification

Five HTTP adapter tests passed, covering byte ranges, HTML rejection, ignored-range rejection, HEAD metadata and bounded streaming across chunk boundaries. The compiled production adapter was tested on the supplied public Drive file: HEAD returned HTTP 200 with the whole-file size; an open-ended GET returned HTTP 206 and initial bytes; a 512-byte seek returned HTTP 206 with the correct Content-Range. These exact request types failed before the repair. Only small probes were consumed. Watch compilation, Android release build, vital lint, UI compatibility, APK contents, version 186, signature continuity and single-launcher checks passed. APK size: 263,911,051 bytes. No physical-device UI frame-time measurements or confirmed repair of the song-specific 2:39 freeze are claimed.

## Check on your phones

1. Install over AMBIO. Reopen it and check App/Data storage after cleanup; preserve music downloads and settings.
2. Browse Music, Search, Library and Settings while music plays. Expand/collapse the player and compare UI responsiveness; song playback is not the reported lag issue.
3. Play the reported upload https://music.youtube.com/watch?v=cE4atI_v-Z0 beyond 2:39 and seek back/forward. Note the displayed lyric provider if highlighting still stops.
4. In Watch Together with KitePlayer, paste the same public Drive link. Test initial play, seek and track selection. The separate room connection refusal on syncplay.pl:8998 is a server connection failure; use the working server/port (8996 in the supplied screenshot) on both phones.
5. Use Test 14 on both phones for participant playback/queue controls. Toggle access off to verify revocation.

Quality options require alternate streams; a single original Drive file has one encoding. Unsupported codecs/HDR and slow networks can still cause poor playback. Android device behavior and two-phone synchronization require a phone retest.
