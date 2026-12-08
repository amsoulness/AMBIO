# AMBIO by ASLNS

<img src="assets/brand/ambio-logo.png" width="160" alt="AMBIO AM smile logo"/>

## Download Android APK

Preview 7 with AMBIO branding, your settings preset, the new opening screen and Discord profile is being packaged. The link below remains Preview 6 until the verified update is uploaded. The update also includes ringtone/trim fixes, Watch PiP resources, HTTPS media certificates and notification controls.

**[Download AMBIO by ASLNS — Android APK (264 MB)](https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-preview.6/Ambient-Noise-v0.1.0-preview.6.apk)**

Android 8.0 or newer. This is a test preview; phone playback and watch-together synchronization still need device testing.

[Release notes and SHA-256 checksum](https://github.com/amsoulness/AMBIO/releases/tag/v0.1.0-preview.6)

Android app combining the original Echo Music interface and the original Synkplay watch-together interface under one launcher.

**Preview 7:** AMBIO by ASLNS name, selected AM smile logo, a refreshed opening screen, and [your supplied default settings](docs/PREVIEW_7.md). Install over Preview 6; later settings changes stay editable. Retains the native media-card publishing and scrolling fixes.

**Android test preview built:** the combined APK passed signature, archive, activity, service, resource and native ABI checks. Physical-phone playback and two-device synchronization have not been verified yet. Use the preview release for device testing.

## Build the combined original-app version

Requirements: Windows, JDK 21, Python 3.11+ with `lief` (`python -m pip install lief==1.0.0`), Git, Android SDK with accepted licenses. The upstream toolchain downloads its additional tools.

```powershell
git submodule update --init upstream/echo-android upstream/synkplay
$env:JAVA_HOME = 'path/to/jdk-21'
$env:ANDROID_HOME = 'path/to/android-sdk'
./integrations/original-apps/build.ps1 -OutputDirectory ./artifacts
```

The build exports pinned upstream sources into ignored `.ambient-build/`, applies AMBIO branding, builds the Synkplay Android release library, then links it into Echo with one shared launcher. Original repositories remain unchanged. Preview 3 is a non-debuggable release signed with the same testing key as earlier previews. The UI libraries are aligned, and code/resource shrinking are disabled while device stability is retested.

The root Kotlin app is an earlier integration experiment and is **not** the requested combined-original-app release. Use the build command above.

## Sources and extensions

All five requested repositories are pinned in `upstream/`: Echo Android, Echo Desktop, Synkplay, 320kbps extension and lossless extension. Echo Desktop is retained as a reference for the deferred Windows version; desktop code is not embedded in the Android APK. The extension repositories are separate source services, not Android libraries. Run their existing tests and development adapters with:

```powershell
npm install
npm run sources:test:320
npm run sources:test:lossless
npm run sources:dev
```

See `integrations/servers` for the local service adapters. Their endpoints must be reachable from the phone for extension playback; `127.0.0.1` on a computer is not the phone.

Upstream licenses and attribution remain in their repositories and `LICENSES/`. No ownership of upstream code or artwork is claimed. Android TV and Windows are deferred.
