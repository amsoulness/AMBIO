# AMBIO Test 17.5 — Verification checklist

`0.1.0-test.17.5` · Android version code `197` · prerelease

## Release wiring

- The production APK is built with `-PAMBIO_MASTER_API_URL=https://ambio-master-control.vercel.app`.
- Inspect the APK DEX strings to confirm the public backend URL is present and no `MASTER_ADMIN_KEY` is bundled.
- Check `GET /api/health` returns HTTP 200 with Redis ready.
- Check authenticated `GET /api/admin/github-sync` reports the newest published AMBIO prerelease and sums APK downloads across releases.
- Check the updater feed records the final APK byte size, SHA-256 and GitHub download URL.

## Retained Test 17.4 behavior

- Tap Watch Together repeatedly from the Hub and confirm the locked notice cycles without consecutive repeats.
- Try direct activity, notification, shortcut and invite entry points; each remains locked before room initialization.
- Confirm Test 17.3 original-song matching, word-synced → line-synced → plain lyric selection, available-first lyric sources and first-run defaults remain present.
- Compare Watch Together core sources, playback/sync services, native libraries and room resources against the existing Test 17.4 baseline (`watchCoreChanges: 0`).

## Build artifacts

- APK: `outputs/AMBIO-v0.1.0-test.17.5.apk`
- SHA-256 sidecar: `outputs/AMBIO-v0.1.0-test.17.5.apk.sha256`
- Full release notes: [AMBIO - Test 17.5 by Aslns](../integrations/test17-5/RELEASE-NOTES.md)
