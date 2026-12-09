# Test 14.2 - prefer synced lyrics

- Prefer a timestamped lyric result over an earlier plain-text result. Preserve configured ordering among timed sources and keep plain text as a fallback when timed sources fail.
- Do not settle for plain lyrics while a later configured provider is still pending.
- Retry cached plain lyrics from known providers once when opening the lyric view, using the existing duration-compatible alternative-source recovery. Preserve intervening user lyric edits. This cannot create timing when no timed source exists.
- Reported song: Amsham - അംശം by Aksomaniac, https://music.youtube.com/watch?v=V4aDJ4kiSNw. LRCLIB returned timed results, including 281–282-second versions. Actual phone selection and alignment need checking against the upload.
- Includes all Test 14.1 installer-session changes, redesigned updater, entrance/button animations and Music About/welcome transitions; also retains Test 14 Drive and performance changes.

Validation: nine provider-order/selection tests and five adapted ranking tests passed. Android release build, vital lint, UI compatibility, APK contents (including adapted ranking), version 188, signature continuity and single-launcher checks passed. APK size: 263,924,743 bytes. Installer behavior on the user's Samsung and lyric alignment still need a physical-device check. No claim that every song has synchronized lyrics.

Use a browser once if the Install button in your currently installed old build does not open Android's installer. Install over AMBIO to preserve settings/library. Full installer-cycle testing needs a later available update.

## Mochy lyrics integration

Adapted from Mochy Music by realidkroo, GPL-3.0, commit aeda25a089012898f557cb96e4de8412e58dde86: https://github.com/realidkroo/Mochy-Music. Keeps original attribution in the adapted ranking file, CREDITS.md, README, in-app About and this release, with the GPL text in LICENSES.

Enabled providers are queried in waves of three; results are parsed/scored off the UI thread. Rank timing, timeline coverage, metadata script, duet voices, word timing and backing vocals before using provider order as the tie-breaker. Adapted Mochy feature points: duet 4, word timing 3, background vocals 2. AMBIO adds duration coverage so a short timed fragment does not beat a complete timeline. The source picker labels Plain/Line/Word timing and duet/backing features. Existing word animation, romanization, translation and lyric-offset controls remain.

This is an adaptation of Mochy's core lookup/ranking approach to AMBIO's existing sources; Mochy's full dynamic pack/module manager and all of its language heuristics are not ported. No AI model is embedded and no claim is made that an AI can create correct timing for every song. Untimed text stays labeled as untimed when no suitable timed source is available.
