# AMBIO Test 17

versionCode: 192

Version: 0.1.0-test.17

## Updates that understand test builds

Both updater paths now check live GitHub Releases, including eligible test prereleases. Numeric version comparison handles test.9 → test.10, leading v/V prefixes and promotion to a stable version. Manual checks request fresh data and distinguish update available, already current, ahead of the latest published build, and connection/API errors. Errors offer Retry and a browser fallback. The Hub updater retains APK size, checksum, package and signing verification, plus Android's installer confirmation flow.

## Anime Obsidian Glass

- New Home Hub with atmospheric anime banner, glass Music/Watch Together cards, press motion and staggered utility actions.
- Refreshed updater with dynamic version/build details, release notes, animated update mascot and grouped installation options.
- About creator banner, staggered glass connection grid, safe links/copy feedback, and open-source credits.
- Listen Together glass lobby and room header, connection/role indicator, listener cards, room now-playing display, copy/share invites and inset-aware room action sheets.
- Shared Music surfaces, search focus highlights, navigation bounce, empty-state characters, queue mascot and mini-player progress accent.
- Reusable GPU character motion, banner parallax/light motes, foreground/visibility gating, reduced-motion support, Animate Anime Characters and Playback-Reactive Anime Glow switches. All six existing WebP assets and custom-art controls are retained.

## Cleaner lyrics

The standalone Timing shortcut is removed. Lyrics Timing / Sync Offset is inside Lyrics options alongside provider controls, translation, romanization and LRC tools. Existing per-track timing editing and Back to Sync behavior remain.

## Preserved and verified

The Test 16 persistent artwork fix and playback transition controls are retained. Listen Together transport, server URLs, synchronization and permissions are unchanged. Watch Together internals are unchanged. The launcher/updater original files were edited only after explicit user approval.

The full JVM/Android unit suite, release assembly, APK signing/package checks and combined Music/Watch asset checks are required before this release is published. This is a testing prerelease: actual device installation, visual rendering and 120 Hz frame pacing are not guaranteed by unit tests. Report reproducible issues with version 0.1.0-test.17 / build 192.
