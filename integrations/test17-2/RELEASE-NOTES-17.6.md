# AMBIO - Test 17.6 by Aslns

Version: `0.1.0-test.17.6` · Android version code: `198` · Android 8.0+

- Recognize Music now resamples recorded PCM16 audio in Kotlin, including stereo downmix, without the Media3 processor flush path that crashed on devices.
- Update checks use the verified raw `android.json` feed first, then the Master Control release metadata, with GitHub API as the final fallback. The update status leaves the checking state on success and failure.
- Live announcements refresh while AMBIO is foregrounded and support repeat-on-launch notices.
- The Watch Together entry lock, original recording preference, lyrics ranking and existing Music features remain in place. Watch playback and sync engines are unchanged.

Install the signed `AMBIO-v0.1.0-test.17.6.apk` over your existing AMBIO installation to retain local data.
