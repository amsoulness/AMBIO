# Developing AMBIO

The Android Music app uses the pinned Echo Music source under `upstream/echo-android` with AMBIO overlays from `integrations/`. The Master Control backend is maintained separately in the private repository.

## Requirements

- Windows 10/11
- JDK 21
- Android SDK platform 37.2 and matching build tools
- Python 3

## Build and verify

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
./integrations/original-apps/build.ps1 -AndroidSdk $env:ANDROID_HOME -OutputDirectory .ambient-build/release-v3.0.0
```

The build script applies the Music integration, runs unit tests, assembles a universal FOSS release, verifies its package contents and signature, and writes the APK and SHA-256 sidecar under the ignored local output folder. It does not publish artifacts.

The app uses Compose and Media3. Video playback recovery logic and its JVM unit tests are in `integrations/test17-2/` and are copied into the generated checkout by the overlay script.
