<div align="center">
  <img src="assets/brand/ambio-logo.png" width="230" alt="AMBIO neon AM smile logo"/>
  <h1>AMBIO</h1>
  <p><b>by Aslns</b></p>
  <p><b>Your sound. Your people. One place.</b></p>
  <p>Music and Watch Together, together in one Android app.</p>
  <p>
    <img alt="Android 8.0 and newer" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&amp;logo=android&amp;logoColor=white"/>
    <img alt="Preview 10" src="https://img.shields.io/badge/Release-Preview%2010-FFD52A?style=for-the-badge"/>
    <img alt="Kotlin" src="https://img.shields.io/badge/Built%20with-Kotlin-7F52FF?style=for-the-badge&amp;logo=kotlin&amp;logoColor=white"/>
  </p>
  <p>
    <a href="https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-preview.10/AMBIO-v0.1.0-preview.10.apk"><img alt="Download Android APK" src="https://img.shields.io/badge/Download-Android%20APK-12CFEA?style=for-the-badge&amp;logo=android&amp;logoColor=white"/></a>
    <a href="https://github.com/amsoulness/AMBIO/releases/tag/v0.1.0-preview.10"><img alt="Release notes" src="https://img.shields.io/badge/Read-Release%20notes-FF6A19?style=for-the-badge&amp;logo=github&amp;logoColor=white"/></a>
    <a href="https://discord.com/users/990879802686840842"><img alt="Discord contact amsoulness" src="https://img.shields.io/badge/Discord-amsoulness-5865F2?style=for-the-badge&amp;logo=discord&amp;logoColor=white"/></a>
  </p>
</div>

---

## Overview

**AMBIO by Aslns** combines a full music interface based on Echo Music with a Watch Together interface based on Synkplay. Open one app, choose **Music** or **Watch Together**, and move between listening and watching with friends.

AMBIO has its own identity, logo, opening screen and settings preset. The original projects remain credited, with their source revisions pinned in this repository.

> [!IMPORTANT]
> **This is an Android test preview.** Build and package checks have passed, but phone playback, ringtone application and two-device synchronization still need device testing. Report reproducible problems with the app version and crash report.

## Download & install

| Download | Details |
| --- | --- |
| **[AMBIO Preview 10 APK](https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-preview.10/AMBIO-v0.1.0-preview.10.apk)** | One APK containing Music and Watch Together; approximately 264 MB |
| [Release notes & SHA-256](https://github.com/amsoulness/AMBIO/releases/tag/v0.1.0-preview.10) | Changes, validation and checksum |
| [All releases](https://github.com/amsoulness/AMBIO/releases) | Previous builds and version history |

**Requires Android 8.0 or newer.** Includes `arm64-v8a`, `armeabi-v7a` and `x86_64` native libraries. Android TV and Windows releases are deferred.

1. Download the single APK above on your phone.
2. Open it and allow installation from the browser or file manager when Android asks.
3. Install over Preview 6 to retain app data. The package and signing identity are unchanged.
4. Open **AMBIO**, then choose **Music** or **Watch Together**.

Do not uninstall the previous preview unless you intend to remove its local app data.

---

## Explore

[Music](#music) · [Watch Together](#watch-together) · [What's new](#whats-new-in-preview-10) · [Default settings](#your-default-settings) · [Sources & audio quality](#sources--audio-quality) · [Project status](#project-status) · [Build](#build-from-source) · [Support](#support--feedback) · [Credits](#credits--licenses)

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

Watch Together integrates Synkplay's room experience. Everyone joins the **same server, port and room**, opens the media on their own device, and follows shared playback timing.

1. Open **Watch Together** and connect to a room.
2. Ask friends to join the same room on compatible Syncplay clients.
3. Open the same video from a device file or a supported link.
4. Wait until participants are ready, then start playback.

The room synchronizes playback state; it does **not** distribute your video file or screen. Each participant needs access to the media. An extension or stream URL that works on one connection may not work for another participant.

- Integrated room controls, chat and shared playback features from Synkplay.
- Video engines and native libraries packaged in the same APK as Music.
- Picture-in-Picture controls with the missing Android resources restored.
- Bounded video buffering and hardware video surfaces to reduce memory/GPU pressure.
- YouTube URL normalization and adaptive-manifest fallback; public Google Drive share-link handling.
- Secure mpv HTTPS playback now includes its required certificate bundle.

> [!NOTE]
> YouTube, Google Drive, network-share playback and long-video stability still need phone testing. Private files, quota limits, site changes and unsupported players can prevent playback. **Preview 10 includes an experimental synchronized browser; website compatibility varies.**

## What's new in Preview 10

- Fix the in-app installer crash caused by the FOSS manifest removing the required permission.
- Guard the permission check and installer launch, and add Open APK in browser as a fallback.
- Check the permission in the final APK to prevent the same packaging regression.
- Show the installed app version in Watch Together About and bug reports.

**Preview 8/9 users: install Preview 10 manually once using your browser or Files app.** The old in-app installer cannot apply its own fix. Install over the existing app to retain data.

All Preview 9 improvements are retained, including ringtone download retries, real source-quality choices, KitePlayer rendering changes and the headset auto-pause switch. Drive playback and two-device browser sync still need device testing.

[Full Preview 10 notes](docs/PREVIEW_10.md)

**Watch playback remains under investigation:** user screenshots still show missing YouTube resolution choices and container errors. [Verified results and investigation](docs/WATCH_PLAYBACK_STATUS.md).

## Your default settings

The preset is based on the 23 latest screenshots supplied for this project. It is applied **once** on a fresh install or upgrade, then all settings remain editable.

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

Crossfade defaults to 3 seconds with Automix and short Auto crossmix. **Automix debug overlay is off.** Unopened numeric settings keep their existing values.

## Sources & audio quality

All five requested repositories are pinned under `upstream/`:

| Source | Role in AMBIO |
| --- | --- |
| [Echo Music](https://github.com/EchoMusicApp/Echo-Music) | Original Android music interface and playback foundation |
| [Synkplay](https://github.com/yuroyami/syncplay-mobile) | Original watch-together client and room interface |
| [320 kbps extension](https://github.com/EchoMusicApp/320kbs-extension) | High-bitrate source service integration |
| [Lossless extension](https://github.com/EchoMusicApp/lossless-extension) | Lossless source service integration |
| [Echo Desktop](https://github.com/EchoMusicApp/Desktop) | Retained reference for the deferred Windows release |

The extension repositories are separate network services, not embedded Android libraries. Quality depends on the available source and track; selecting Lossless does not turn a compressed source into lossless audio.

[Extension setup](docs/EXTENSIONS.md) · [Source-service adapters](integrations/servers)

## Interface references

The integrated Music and Watch Together interfaces come from the credited projects below. Their screenshots are **upstream references**, not screenshots of the current AMBIO build:

- [Echo Music interface gallery](https://github.com/EchoMusicApp/Echo-Music#screenshots)
- [Synkplay interface and usage](https://github.com/yuroyami/syncplay-mobile)

## Project status

| Item | Current state |
| --- | --- |
| Combined Android APK | Preview 10 available |
| Source, README & APK downloads | Public GitHub repository |
| Settings migration | Three focused regression tests passed |
| Release build, vital lint & UI compatibility | Passed |
| Signature, selected logo, certificate bundle, Watch resources & single launcher | Checked in the APK |
| Physical-phone and two-device verification | Needs testing |
| Direct in-app updater | Available in Preview 10 |
| General synchronized browser | Experimental in Preview 10 |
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
