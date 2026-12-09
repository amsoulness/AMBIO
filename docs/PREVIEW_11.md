# Preview 11 - HLS quality selection and source handling

- Read HLS master variants instead of listing only the native player's currently selected track. The supplied YouTube demo exposed 144p, 240p, 360p, 480p, 720p, 1080p, 1440p and 2160p during the live probe; choices vary by source.
- Keep the selected variant's audio/subtitle groups in its master playlist. Video-only child playlists are not passed alone to the player. Generated manifests are bounded in memory and delivered only on device loopback; original audio/video segments stay on the provider.
- Start with a source-provided resolution up to 720p. Prefer AVC/H.264, SDR and compatible AAC when alternatives exist, then allow manual selection of other available resolutions.
- Explicitly identify HLS/DASH for ExoPlayer. Recognized website links that fail resolution are stopped before loading rather than passing HTML to the decoder. Source-resolution failures are caught and reported without crashing.
- Check public Drive download responses for HTTP failures or HTML access/confirmation pages before treating them as video.
- Replace the inaccurate no-alternate-resolutions claim with No alternate qualities were loaded when source choices are unavailable.

## Validation

Six automated tests passed for quality/audio association, format preference, invalid or missing audio groups, HTML rejection, forbidden local-file references, loopback HTTP GET/HEAD and registry bounds. A JVM live probe on the exact supplied YouTube link listed the source resolutions, served the generated 720p master and confirmed its associated audio and video playlists returned valid HLS responses. This checks manifest generation and delivery, not physical-device decoding or frame rate.

Public test URL: https://www.youtube.com/watch?v=2ezATo8mwdA

## Device checks still needed

Try that link on ExoPlayer, mpv and KitePlayer. Check that 720p/1080p appear, audio continues after switching, and room playback reanchors. A native engine can still reject a codec or HDR profile. Higher source choices do not establish device decoding support.

The long Drive filename supplied by the user identifies a 2160p x265 HDR10/Dolby Vision encode, but its actual file metadata and playback were not available to reproduce. A single encoded file does not contain lower-resolution alternatives. Its stutter and the earlier Drive byte-range failure are not confirmed fixed by this preview. Browser playback uses Android WebView independently of these engines, and two-device browser sync remains unverified.

Retains the Preview 10 installer permission/guard fix and the user-confirmed ringtone recovery, AMBIO naming and headset auto-pause changes. Install over Preview 10; installation through its updater still needs a phone check.
