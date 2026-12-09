# Watch Together playback investigation - 9 December 2026

## User-verified results

- Ringtone download recovery works on Preview 9.
- AMBIO naming is correct on Preview 9.
- Headset auto-pause setting works.
- Preview 8 update detection and download work; installer crashed because its FOSS manifest removed REQUEST_INSTALL_PACKAGES. Preview 10 restores that permission and adds guarded handling. The final installer interaction still needs a phone test.

## Unresolved playback reports

The three screenshots supplied at 06:42 show a 4K YouTube demo exposed as a single 640x360 track, ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED, and a KitePlayer invalid-media-data error. A still screenshot does not measure rendering smoothness. The user also reports stuttering in KitePlayer and a previous Drive byte-range error in ExoPlayer.

## Reproduced resolver evidence

Public example: https://www.youtube.com/watch?v=2ezATo8mwdA

A JVM diagnostic used the project's pinned NewPipeExtractor v0.27.1. It returned zero combined progressive streams, 14 video-only formats and five audio formats. Both sampled progressive video and audio endpoints returned HTTP 206 with MP4 headers. The HLS master returned HTTP 200 and contained 720p and 1080p variants, among other resolutions. A sampled 720p HLS child contained H.264 video; the master associates it with a separate audio group.

The existing quality-list mapping includes only combined progressive streams. It does not turn the HLS master's variants and their audio-group relationships into explicit source-quality choices. Native engines that expose only the chosen HLS variant therefore show just one track. The source-quality implementation is incomplete for this example; the claim that the source has no alternate resolutions is incorrect.

A correct selector must retain the HLS audio association when restricting the resolution. Passing only the video child URL risks losing audio. Existing preview builds do not include that correction. The screenshots' container failures still require tracing the resolved source through each affected engine; increased timeouts and seek clamping do not establish that playback works.

No physical-device playback or two-device browser test was performed here. Drive source mapping remains unknown for the latest screenshots; no new Drive link was supplied.

Preview 11 implementation update: HLS master choices now preserve associated audio groups in bounded local manifests. Six tests and a live check of the supplied YouTube link passed, including reachability of both 720p video and audio playlists. Native device playback remains unverified until the APK is installed and tested. The reported single-file 2160p HEVC HDR/Dolby Vision Drive encode remains a separate unresolved compatibility/performance case.

Preview 13 public Drive source: the user-supplied public file returned a real download-confirmation form. Production Kotlin parsing and range streaming were verified on small byte probes, including a 512-byte seek through the adapter. Nine tests passed. Two-phone playback/track selection and 4K HDR decode performance remain unverified. Private files and hosted relay were deferred by the user.
