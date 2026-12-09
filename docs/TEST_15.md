# AMBIO Test 15

Version: `0.1.0-test.15` · Android version code: `190` · Android 8.0+

## Public Drive playback recovery

- Resume a temporary upstream connection failure from the first byte not yet delivered, preserving the current playback stream and avoiding duplicated bytes.
- Independent bounded streaming workers keep parallel range/seek requests from queuing behind a long read.
- Retry temporary HTTP 429/5xx failures with a bounded backoff.
- Renew an expired public download URL from the original public file link, keeping cookies on the device.
- Retry temporary failures while resolving the public link initially. Private, quota-blocked and download-disabled files remain subject to Google's access rules.

## Lyrics migration

Mochy Music's parser, lyric model, animated word renderer, language-aware provider selection, vocal activity analysis and audio-based offset matching have been ported with GPL credits. Existing AMBIO player, database and provider interfaces are adapted around them.

- Word highlighting, line glow/blur, syllable timing and reading/translation sublines use the new renderer.
- Lyric menu includes four motion styles and **Listen and align lyrics**, with progress and saved-result status.
- Shared lookups and candidate caches avoid repeated provider requests; Refetch bypasses the selected-result cache.
- When no API key is configured, manual lyric translation uses Mochy's Google Translate fallback. Translation handling uses Mochy's job cleanup and compatible service adapters. Automatic caption-translation discovery and Mochy's entire module/pack runtime are not included.
- This is an integration, not a pixel-identical copy of every Mochy screen or share animation. Plain lyrics still require a timed source; audio alignment adjusts timed lyrics rather than inventing timestamps.

## Motion and responsiveness

- Shorter, smaller Music navigation transitions.
- Reduced Watch Together motion on low-memory devices.
- Lyric shaders and blur are reduced on low-memory devices or when Android animations are disabled.
- Existing dialog, room-panel and updater transitions remain. No claim of zero lag on every phone; test on supported Android devices.

## Carried forward

Installer session tracking, copyable diagnostics and **Use Android file installer** fallback from Test 14.3; existing ringtone recovery, notification controls, naming and storage cleanup are retained.

## What to check

1. Update from Test 14.3, confirm Android's installation, then reopen About: it must show Test 15.
2. Play the public Drive file beyond the previous failure point; test seek, audio and subtitles on your chosen engine. Transient recovery is tested locally, not a guarantee against all server/network failures.
3. Open lyrics for the two reported songs, play past 2:39, seek backward and change the motion style. Static source lyrics may remain static.
4. Try Listen and align lyrics, wait for the result and check the saved timing. Best estimates should be checked by ear.
5. Check Music navigation, Watch Together panels and Android's disabled-animation setting.

## Validation

Automated checks: 49 lyrics-module tests and 58 core tests pass, including public HTTP range/recovery tests. Android compilation, UI-library compatibility, packaging and signing checks are also required before upload. No physical phone is connected here; device playback, two-phone sync and Samsung installer completion need your testing. This remains a test release, not a statement that every previously reported issue is resolved.
