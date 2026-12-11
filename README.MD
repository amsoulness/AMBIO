<div align="center">
  <img src="assets/brand/ambio-logo.png" width="230" alt="AMBIO neon AM smile logo"/>
  <h1>AMBIO</h1>
  <p><b>AMSOULNESS / ASLNS · Emmanuel Cherian</b></p>
  <p><b>Your sound. Your people. One place.</b></p>
  <p>Music and shared listening in one Android app.</p>
  <p>
    <img alt="Android 8.0 and newer" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&amp;logo=android&amp;logoColor=white"/>
    <img alt="Test 17.9 · build 201" src="https://img.shields.io/badge/Release-Test%2017.9%20%7C%20201-FFD52A?style=for-the-badge"/>
    <img alt="Kotlin" src="https://img.shields.io/badge/Built%20with-Kotlin-7F52FF?style=for-the-badge&amp;logo=kotlin&amp;logoColor=white"/>
  </p>
  <p>
    <a href="https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-test.17.9/AMBIO-v0.1.0-test.17.9.apk"><img alt="Download Android APK" src="https://img.shields.io/badge/Download-Android%20APK-12CFEA?style=for-the-badge&amp;logo=android&amp;logoColor=white"/></a>
    <a href="https://github.com/amsoulness/AMBIO/releases/tag/v0.1.0-test.17.9"><img alt="Release notes" src="https://img.shields.io/badge/Read-Release%20notes-FF6A19?style=for-the-badge&amp;logo=github&amp;logoColor=white"/></a>
    <a href="https://discord.com/users/990879802686840842"><img alt="Discord contact amsoulness" src="https://img.shields.io/badge/Discord-amsoulness-5865F2?style=for-the-badge&amp;logo=discord&amp;logoColor=white"/></a>
  </p>
</div>

---

> The lyric parser, rendering and timing integration is adapted from [Mochy Music by realidkroo](https://github.com/realidkroo/Mochy-Music), with source and license credits in [CREDITS.md](CREDITS.md).

## Overview

**AMBIO by AMSOULNESS / ASLNS** combines a full music experience based on Echo Music with a Watch Together interface based on Synkplay. Test 17.9 adds consented device-audio music recognition and English/Malayalam maintenance and force-update locks; it retains official song/video matching and connects to the live Master Control receiver and retains the Watch Together lock and Test 17.4 Music fixes.

AMBIO is created by **Emmanuel Cherian**, a BCA student from Kerala, India. [AMSOULNESS / ASLNS](https://aslns.online) builds web projects, explores automation and creates cinematic video edits. AMBIO has its own identity, logo, opening screen and screenshot-based settings preset. Original projects remain credited, with their source revisions pinned in this repository.

> [!IMPORTANT]
> **This is an Android test preview.** Build and package checks have passed, but phone playback, ringtone application and two-device synchronization still need device testing. Report reproducible problems with the app version and crash report.

## Download & install

| Download | Details |
| --- | --- |
| **[AMBIO - Test 17.9 by Aslns](https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-test.17.9/AMBIO-v0.1.0-test.17.9.apk)** | Single signed APK · exact size and SHA-256 are recorded in the release feed |
| [Release notes & SHA-256](https://github.com/amsoulness/AMBIO/releases/tag/v0.1.0-test.17.9) | Changes, validation and checksum |
| [All releases](https://github.com/amsoulness/AMBIO/releases) | Previous builds and version history |

**Requires Android 8.0 or newer.** Includes `arm64-v8a` and `armeabi-v7a` native libraries. Android TV and Windows releases are deferred.

1. Download the single APK above on your phone.
2. Open it and allow installation from the browser or file manager when Android asks.
3. Install over your current AMBIO build to retain app data. The package and signing identity are unchanged.
4. Open **AMBIO** and choose **Music**. Watch Together currently shows its under-construction notice.

Do not uninstall the previous preview unless you intend to remove its local app data.

---

## Explore

[Music](#music) | [Watch Together](#watch-together) | [What's new](#whats-new-in-test-17.9) | [Default settings](#your-default-settings) | [Project status](#project-status) | [Build](#build-from-source) | [Support](#support--feedback) | [Credits](#credits--licenses)

## Music

<details open>
<summary><b>Listening & library</b></summary>

- Search and explore music through the integrated Echo Music interface.
- Background playback, playlists, queue controls and offline downloads.
- Synchronized lyrics, romanization and configurable lyric presentation.
- Music Flow, Canvas artwork and configurable player appearance.
- Separate Wi-Fi and cellular quality preferences.
- Optional extension sources for high-bitrate and lossless audio.

</details>

<details>
<summary><b>Player, appearance & controls</b></summary>

- Dark interface with rounded cards and configurable Liquid Glass surfaces.
- AMBIO's neon AM smile logo and refreshed opening screen.
- Rotating hexagon play/pause control with a soft glow.
- Android media notification with artwork, seek information and transport controls.
- Requested notification actions: **Like · Previous · Play/Pause · Next · Repeat**. Android/Samsung controls the final arrangement.
- Ringtone editor and AAC clip export, with Android's permission flow for applying the ringtone.

</details>

## Watch Together

Watch Together is **temporarily locked under construction** in Test 17.9. Tapping the Hub tile or launching its Activity from a notification, shortcut or invite opens the rotating notice; room creation is not started. Playback and synchronization engines and services are carried forward without core changes.

- Integrated room controls, chat and shared playback features from Synkplay.
- Video engines and native libraries packaged in the same APK as Music.
- Picture-in-Picture controls with the missing Android resources restored.
- Bounded video buffering and hardware video surfaces to reduce memory/GPU pressure.
- YouTube URL normalization and adaptive-manifest fallback; public Google Drive share-link handling.
- Secure mpv HTTPS playback now includes its required certificate bundle.

> [!NOTE]
> YouTube, Google Drive, network-share playback and long-video stability still need phone testing. Private files, quota limits, site changes and unsupported players can prevent playback. **Test 13 includes an experimental synchronized browser; website compatibility varies.**

## What's new in Test 17.9

Test 17.9 / build 201 binds playback resolution to canonical track identity, prioritizes official studio matches with title, artist and duration checks, and keeps the exact canonical video ID throughout stream extraction. Playlist matching now fails closed rather than substituting a different playlist or queue item. Video mode accepts only a linked or verified official music-video counterpart (OMV) and keeps artwork plus studio audio visible when no match is safe. Canonical metadata uses a fixed WEB_REMIX context; the persistent streamed-byte cache is cleared once for schema v201. Master Control blocks versions through build 197 with a bilingual update lock. Watch Together playback/sync core unchanged (`watchCoreChanges: 0`).

See [Test 17.9 release notes](integrations/test17-2/RELEASE-NOTES-17.9.md) and [verification checklist](docs/TEST_17_9.md). Install the signed APK from the release link above. APK: **163,052,464 bytes**, SHA-256 `dd8b7be3b12f75fa9bb3f67be00247e7194c3cae8cbae6fc3b6d63d9f81c86e2`.

## What's new in Test 17.4 (historical)

Test 17.4 / build 196 carries forward original-recording matching and strict word-synced → line-synced → plain lyrics selection, with available lyric providers first. Every Watch Together entry is locked: Hub taps and direct activity/notification/shortcut launches show a rotating, non-repeating humorous construction notice and cannot enter a room. Room playback and synchronization services are unchanged (`watchCoreChanges: 0`). The screenshot-based defaults remain, including crossfade and Automix off by default.

AMBIO updater metadata, documentation and the private Master Control companion target `0.1.0-test.17.4` / code `196`. Master Control source and endpoints are not part of this public repository.

See [Test 17.4 release notes](integrations/test17-2/RELEASE-NOTES.md) and [full verification checklist](docs/TEST_17_4.md). Install the signed APK from the release link above. Phone installation and playback still need device testing.

## What's new in Test 17.1 (historical)

Artwork morph ownership and track identity fixes, cold-start notice hardening, shared prerelease-aware update checks, immediate Listen Together track changes, parallel progressive lyrics selection, and coordinated transition volume restoration. Music update actions use the verified in-app installer; the Hub update prompt uses the same glass notice components.

See [Test 17.1 release notes](docs/TEST_17_1.md) and [build/verification instructions](integrations/test17-1/README.md). 437 Music tests passed; 1,009 Watch JVM tests passed with zero failures and three opt-in live checks aborted. Signing matches Test 15/16. Watch core sources, native libraries and resources are unchanged. The Watch layout is retained. Master Control is reserved for Phase 2.

## What's new in Test 17

Prerelease-aware updates with accurate version states, a refreshed glass Home Hub and updater, cleaner Lyrics options, animated anime themes, and a Music Listen Together visual refresh. The signed APK retains the Test 16 artwork fix and existing playback/sync behavior.

See [Test 17 release notes](docs/TEST_17.md). Only the launcher and updater original files changed under explicit user authorization; Watch Together internals and MainActivity remain unchanged. Device-specific rendering and frame-rate behavior still need phone testing.

## What's new in Test 16

Music artwork now retains a persistent image through transition handoff and metadata gaps. Lyrics options include provider ordering and fresh per-track source selection, translation retries and locale controls. Music gains playback fades, glass notices, a creator hub and a compact anime theme with six supplied images.

See [Test 16 notes](docs/TEST_16.md), [anime assets and controls](docs/AMBIO_ANIME_ASSETS.md), and [Music build preparation](integrations/music-final/README.md). The original 1,563-file snapshot is retained for auditing, with Test 17 recording the two explicitly approved launcher/updater exceptions. This remains a testing prerelease; new UI motion needs device regression and frame profiling.

## What's new in Test 15

Public Drive stream recovery and URL renewal, Mochy-based lyric rendering and timing tools, and lighter navigation motion. [Full changes and device test checklist](docs/TEST_15.md). The lyrics migration does not include Mochy's whole module/pack runtime or every share-screen animation.

## What's new in Test 14

**Test 14.3 installation repair:** session completion tracking, installation diagnostics and a verified-APK file-installer fallback. [Repair notes](docs/TEST_14_3.md).

**Test 14.2 lyrics repair:** prefer timed lyrics over plain text and retry cached plain provider results when duration-compatible timed alternatives exist. Includes Test 14.1. [Lyrics repair notes](docs/TEST_14_2.md).

**Test 14.1 repair:** Android PackageInstaller sessions for the verified APK, actual installer status handling, and a redesigned AMBIO update page. [Repair notes](docs/TEST_14_1.md).

- Music interface: pause hidden player backgrounds, reduce collapsed position updates and use Bluetooth-device callbacks.
- Lyrics: correct word interpolation and attempt recovery from clearly truncated provider lyrics.
- Drive: adapt HEAD and open-ended requests to bounded upstream ranges, addressing a reproduced HTTP 502 path.
- Includes the direct updater repair, participant permission controls and installed update APK cleanup.

[Full Test 14 notes](docs/TEST_14.md) | [Separate release history](docs/RELEASE_HISTORY.md)

UI smoothness, the reported lyric freeze at 2:39, phone storage reclamation and two-device playback still require a phone retest.

## Your default settings

The preset is based on the latest settings archive supplied for this project. It is applied **once** on a fresh install or upgrade, then all settings remain editable.

| Area | Preset highlights |
| --- | --- |
| Audio | Lossless on Wi-Fi; High on cellular; prefer extensions; normalization and spatial audio enabled |
| Preloading | Next-song and lyrics preloading enabled; 10-song limit |
| Player | Apple Music-inspired layout, animated glow background, wavy slider, primary-color buttons, Canvas and codec display |
| Glass | Shown Glass effects, floating navigation and collapse-on-scroll enabled |
| Lyrics | Left aligned, fluid animation, click-to-seek, auto-scroll and romanization |
| Music Flow | All seven shown toggles enabled |
| Content | Opus and HTTP/3 enabled; system language/country; Shorts hidden |
| AI | OpenRouter, `openrouter/free`, English (US); **no API key is bundled** |

Accounts, credentials, libraries, downloads and settings hidden behind unopened dialogs are retained. [Preset source](integrations/config/default-settings.json)

Crossfade, manual-skip smoothing and Automix default to off. **Automix debug overlay is off.** Unopened numeric settings keep their existing values.

## Project status

| Item | Current state |
| --- | --- |
| Combined Android APK | Test 17.9 / build 201 |
| Source, README & APK downloads | Public GitHub repository |
| Settings migration | Included in Test 17.9 build gate |
| Release build, UI compatibility & APK integrity | Test 17.9 verification proof |
| Signature, selected logo, certificate bundle, Watch resources & single launcher | Checked in the APK |
| Physical-phone and two-device verification | Needs testing |
| Direct in-app updater | Prerelease-aware; checks published GitHub releases |
| General synchronized browser | Experimental in Test 13 |
| Android TV / Windows | Deferred |

## Build from source

Use **Windows, JDK 21, Python 3.11+**, Git and an Android SDK with its licenses accepted. Install the native packaging dependency:

```powershell
python -m pip install lief==1.0.0
git submodule update --init upstream/echo-android upstream/synkplay
$env:JAVA_HOME = 'path/to/jdk-21'
$env:ANDROID_HOME = 'path/to/android-sdk'
./integrations/original-apps/build.ps1 -OutputDirectory ./artifacts
```

The build copies pinned upstream sources into ignored `.ambient-build/`, applies AMBIO's integration scripts, builds Synkplay's Android library and links it into the Music app with one launcher. Upstream submodules remain unchanged. The release is non-debuggable; shrinking is disabled during device stability testing.

> Use the integration build above. The root Kotlin app is an earlier prototype and does not produce the current combined release.

For optional source-service development, use Node 22.12+:

```powershell
npm install
npm run sources:test:320
npm run sources:test:lossless
npm run sources:dev
```

The phone must be able to reach the configured source-service host. A computer's `127.0.0.1` is not the phone.

## Support & feedback

- **Discord:** [@amsoulness](https://discord.com/users/990879802686840842)
- **Bugs:** [Open an issue](https://github.com/amsoulness/AMBIO/issues)
- **Downloads:** [GitHub releases](https://github.com/amsoulness/AMBIO/releases)
- **Privacy:** [Privacy policy](PRIVACY_POLICY.md)

For a bug, include your AMBIO version, phone/Android version, the exact action that fails and the crash report if one appears. Share public sample media links without credentials or private access tokens.

## Credits & licenses

AMBIO's branding and integration are by **Aslns**. Original authors and contributors retain credit and ownership of their work.

- Echo Music, Echo Desktop and both audio extensions: [EchoMusicApp](https://github.com/EchoMusicApp).
- Synkplay: [yuroyami and contributors](https://github.com/yuroyami/syncplay-mobile).
- Syncplay protocol and ecosystem: [Syncplay](https://syncplay.pl/).
- The app uses the upstream projects' player, UI and networking dependencies, subject to their licenses.

See [LICENSE](LICENSE), [LICENSES](LICENSES) and the pinned upstream license files. No ownership of upstream code or artwork is claimed.

---

<div align="center">
  <b>AMBIO by Aslns</b><br/>
  <sub>Listen together. Watch together.</sub>
</div>
