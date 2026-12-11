# AMBIO - Test 17.7 by Aslns

Version: `0.1.0-test.17.7` · Android version code: `199` · Android 8.0+

- Music video mode first inspects the canonical track's linked YouTube Music counterpart. Search fallback accepts only official music video candidates with matching title, artist, and duration; otherwise the player keeps the canonical album artwork rather than showing an unverified upload.
- Track changes cancel prior video resolution and clear stale player media before resolving the next track.
- Original recording matching now more strongly penalizes unrequested covers, remixes, live, slowed, and other alternate edits.
- Keeps Test 17.6's pure Kotlin PCM resampler, raw updater feed-first fallback ordering, status updates, and live control polling.
- Release APK uses R8 and resource shrinking with explicit keep rules for integration entry points. The universal phone build contains ARM64 and ARMv7 libraries; x86_64 emulator-only libraries were removed.
- Watch Together remains locked at the UI entry points; playback and synchronization core engines remain unchanged (`watchCoreChanges: 0`).
- Master Control configuration continues to use `https://ambio-master-control.vercel.app`; no admin key is shipped in the app.

APK: `AMBIO-v0.1.0-test.17.7.apk` · 163,046,992 bytes · SHA-256 `546c584c2b7fe54e7a0d7816a6f6ce88f4f2eb81ecc797016ce43b0270715821`.

Install the signed APK over your current AMBIO install to preserve local data.
