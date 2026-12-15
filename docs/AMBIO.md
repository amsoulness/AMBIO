# AMBIO Android build

The current Android integration builds the Music-focused Echo source pinned in `upstream/echo-android`, applies the AMBIO overlays under `integrations/`, runs the Music unit tests, and packages a universal FOSS release APK.

## Local build

On Windows, install Android SDK platform 37.2, Android build tools, Python 3 and JDK 21. Then run:

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
./integrations/original-apps/build.ps1 -AndroidSdk $env:ANDROID_HOME -OutputDirectory .ambient-build/release-v3.0.0
```

The script verifies the release manifest and APK signature and writes an APK plus SHA-256 sidecar under the ignored `.ambient-build/` output directory. It does not publish or upload artifacts.

## Video fallback behavior

The Music video player observes the embedded player state and playback clock. If a video ends, fails, loses its renderer, or stops advancing while marked as playing, the surface is released and the Music player resumes audio from the most recent video position. Users can retry the video source from the player.
