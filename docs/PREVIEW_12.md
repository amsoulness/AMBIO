# Preview 12 - browser timing, install handoff and network readers

- Reduce routine browser snapshots to one bounded room-chat frame; avoid resending full URLs every five seconds. Changed pages and controls remain compatible with older packets, but both phones should use Preview 12 for the timing improvement.
- Consume incoming browser state immediately instead of checking once a second. Sample the host every 250 ms while throttling network sends, use round-trip clock-offset estimates, compensate transit at playback speed, gently correct small drift and seek only for larger drift. Ignore stale reordered state and show buffering/tap-to-play feedback.
- Keep website login forms/cookies local. Supported HTML5 video, page navigation and scrolling remain the synchronization scope. Website startup/buffering and network/server delays can still dominate; no fixed latency guarantee is made.
- The Install update button now opens Android's completed DownloadManager URI, matching the notification path the user confirmed can install successfully. It explicitly requests package installation, grants read access and reports returning from the installer. Manual browser/notification fallback remains.
- Move KitePlayer's HTTP byte reads to OkHttp, including IPv4/IPv6 address handling, validated byte ranges, connection retry and HTML rejection. ExoPlayer also uses OkHttp. This targets the Google video hostname resolution error but does not prove the user's network issue is fixed.
- Remove the requested Sources & audio quality and Interface references README sections and their navigation link.

- Remove installed/obsolete AMBIO update APKs from the app-owned update directory on startup, keeping a pending newer update. Remove completed DownloadManager records after the installed version catches up. Music downloads and media caches are not deleted.

## Validation and remaining phone checks

Eight browser framing/timing tests passed, including a worst-case compact snapshot fitting one server message, clock skew, playback-rate transit compensation and malformed input. Watch module and final Android release/package checks are required before publishing.

No two-phone latency measurement or Android installer interaction was performed locally. Test browser Host/Follow on two Preview 12 devices, Install update from the app and the failing YouTube link. Download completion notification installation was confirmed working by the user; the app button path needs retesting.

The single 2160p HEVC HDR10/Dolby Vision Drive file still needs device codec/performance investigation. A single file cannot supply lower-resolution encodings it does not contain. Do not interpret this preview as confirming every Watch Together failure resolved.

Earlier confirmed results: ringtone download recovery, AMBIO naming and headset auto-pause. All Preview 11 source-quality work and Preview 10 install permission protection remain.
