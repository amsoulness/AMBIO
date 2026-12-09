**[Download Test 17 APK](https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-test.17/AMBIO-v0.1.0-test.17.apk)**

# AMBIO Test 17

Version: `0.1.0-test.17` · Android version code: `192` · Android 8.0+

## In-app updater recovery

- Both updater paths check live GitHub Releases and include eligible test builds. Drafts and releases without a downloadable APK are ignored.
- Numeric version comparison handles `test.9 → test.10`, `test.16 → test.17`, leading `v` / `V`, and promotion to a stable version.
- Manual checks request fresh data and ignore skipped-version flags. Update available, already current, ahead of the latest published build, and network/API errors now have separate status messages.
- Retry and browser fallback remain available. The Hub updater keeps APK size, checksum, package and signing checks, plus Android's installation confirmation flow.
- The legacy JSON feed is synchronized with this APK so Test 16 can detect Test 17 in its existing updater. Public feed, release asset size, checksum and matching signing identity have been checked.

## Lyrics controls

- The standalone **Timing** shortcut is removed from the main Lyrics screen.
- **Lyrics Timing / Sync Offset** lives inside Lyrics options, alongside provider selection, translation, romanization and `.lrc` tools.
- Existing per-track timing editing, reset, provider priority and **Back to Sync** behavior are retained.

## Anime Obsidian Glass

- Home Hub gains an atmospheric anime header, glass Music / Watch Together cards, press motion and staggered utility actions.
- AMBIO updates gains dynamic version/build information, release notes, an animated mascot and grouped installation options.
- About retains **AMSOULNESS / ASLNS**, Emmanuel Cherian, the exact bio and creator links, with a banner, staggered glass Connect grid, safe copy/open actions and open-source credits.
- Listen Together gains a glass lobby and room header, connection/role pill, listener cards, room now-playing display, copy/share invites and inset-aware room-action sheets. Networking, server URLs, permissions and synchronization are unchanged.
- Shared Music rows, search focus highlights, navigation bounce, empty states, queue mascot and mini-player progress accents use the same visual system.

## Motion and responsiveness

- All six bundled WebP characters are retained. GPU layer transforms and lightweight Canvas effects provide breathing, peek/pop entrances, light motes, banner parallax and chibi feedback.
- **Animate Anime Characters** and **Playback-Reactive Anime Glow** controls are added alongside Off / Subtle / Everywhere, color vibes and custom artwork.
- New character motion respects visibility, lifecycle and reduced-motion policy. No Lottie, GIF decoder, video loop or extended Material icon dependency was added.
- Animation and frame pacing still need device testing; automated checks do not prove zero lag or 120 Hz rendering on every phone.

## Carried forward

The Test 16 persistent artwork fix, lyrics providers and translation/romanization handling, playback ramps/skip transitions, gapless/crossfade controls, notifications, floating lyrics pill, installer diagnostics and file-installer fallback are retained. Watch Together internals and MainActivity remain unchanged. Only the launcher/updater original files changed under explicit authorization.

## What to check

1. From Test 16, open **AMBIO updates → Check for updates**, download and install Test 17, then reopen About and confirm `0.1.0-test.17` / Build `192`.
2. Expand/collapse the player, switch tracks and check that artwork stays visible after transitions.
3. Open Lyrics options, change the source and timing offset, reset it, and try translation, romanization and local `.lrc` tools.
4. Try Off / Subtle / Everywhere and the animation switches. Check disabled Android animations and screen/background transitions.
5. Create/join a Listen Together room on two phones; test host/guest controls, queue sync, copy/share and room actions.
6. Check Hub, About, updater, queue, search and keyboard/navigation insets on your device.

## Validation

**409 tests passed; 0 failures, errors or skips.** Release assembly, UI-library compatibility, APK integrity, both original activities, Watch services/resources, three native ABIs, all six anime assets and matching Test 16 signing certificate passed verification. Watch Together implementation changes: **0**. APK: **264,711,025 bytes** (`+58,956` bytes versus Test 16).

No physical phone is connected here. Actual installation completion, two-phone synchronization, visual rendering and frame profiling still need your testing. This remains a test release.

versionCode: 192

SHA-256: 00e622c163005e6787b05e43214d29927779905b40b4d44b1429e2d1374627bd
