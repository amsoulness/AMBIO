# Ambient Noise by Aslns
## Download Android APK

**[Download Ambient Noise by Aslns — Android APK (289 MB)](https://github.com/amsoulness/Ambient-Noise/releases/download/v0.1.0-preview.1/Ambient-Noise-by-Aslns-Android-preview.apk)**

Android 8.0 or newer. This is a test preview; phone playback and watch-together synchronization still need device testing.

[Release notes and SHA-256 checksum](https://github.com/amsoulness/Ambient-Noise/releases/tag/v0.1.0-preview.1)

Android app combining the original Echo Music interface and the original Synkplay watch-together interface under one launcher.

**Android test preview built:** the combined APK passed signature, archive, activity, service, resource and native ABI checks. Physical-phone playback and two-device synchronization have not been verified yet. Use the preview release for device testing.

## Build the combined original-app version

Requirements: Windows, JDK 21, Python 3.11+ with `lief` (`python -m pip install lief==1.0.0`), Git, Android SDK with accepted licenses. The upstream toolchain downloads its additional tools.

```powershell
git submodule update --init upstream/echo-android upstream/synkplay
$env:JAVA_HOME = 'path/to/jdk-21'
$env:ANDROID_HOME = 'path/to/android-sdk'
./integrations/original-apps/build.ps1 -OutputDirectory ./artifacts
```

The build exports pinned upstream sources into ignored `.ambient-build/`, adds a shared launcher and initializes both apps, builds the original Synkplay Android library, then links it into the original Echo Android app. Original repositories remain unchanged. Debug APKs are for testing.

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
