# AMBIO Test 17.7 verification

`0.1.0-test.17.7` · build `199` · Android 8.0+

- Public release: https://github.com/amsoulness/AMBIO/releases/tag/v0.1.0-test.17.7
- APK: `outputs/AMBIO-v0.1.0-test.17.7.apk` with adjacent `.sha256` sidecar.
- Signed with the Test 16 release certificate and verified with APK signature schemes v2/v3.
- Includes ARM64 and ARMv7 only; emulator-only x86_64 native libraries are excluded.
- Release shrinker and resource shrinking enabled; APK is checked against previous Test 16 size.
- Official music video fallback accepts only official-video tagged, title/artist/duration-matched results; otherwise artwork remains visible.
- Watch Together playback/sync core engines are unchanged (`watchCoreChanges: 0`).
- Test suite is run via `integrations/test17-2/build.ps1`; exact test counts are recorded in the package verification JSON.

See [release notes](../integrations/test17-2/RELEASE-NOTES-17.7.md).
