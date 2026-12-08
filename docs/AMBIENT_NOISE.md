# Ambient Noise by Aslns

Ambient Noise is an independent application combining a music workspace with Synkplay's
Syncplay-compatible watch-together rooms. Target platforms are Android phones, Android TV and
Windows. It is not an official release of Echo Music or Synkplay.

## Current implementation

- Music searches YouTube on Android and Windows using the existing NewPipe dependency.
- Play resolves an audio-only stream and opens the app's existing native media player in solo mode.
- Library saves tracks locally and resolves a fresh stream when played again.
- Sources verifies and saves an Echo-compatible extension URL. Both the 320 kbps and lossless
  extension protocols use `manifest.json`, `search?q=...` and `stream/{id}`.
- Watch together opens the upstream room interface, including synchronized video, chat, shared
  playlists, local files, direct links and the built-in server.
- Android TV uses the existing focus-aware controls and safe screen margins.

The music section is an initial implementation. Echo Music's complete Android application has
not been ported. Dedicated music queues, custom music playlists, synchronized lyrics, offline
music downloads, Echo Connect, Google account integration, recommendations and bit-perfect DAC
controls are not implemented in this fork. Music currently uses the existing solo player screen.
Music sources must be deployed separately; the client does not deploy servers or contain secrets.
No claim of audio fidelity is made from the source setting alone.

## Running and building

The upstream Kotlin Toolchain wrapper downloads the JDK and dependencies on first run.
On Windows use `kotlin.bat`; on Linux use `./kotlin`.

```powershell
.\kotlin.bat test -m shared -p jvm
.\kotlin.bat do qualityGates
.\kotlin.bat do detekt
.\kotlin.bat run -m desktopApp
.\kotlin.bat build -m androidApp -p android
.\kotlin.bat do packageDesktop -m desktopApp
```

The Android debug APK is under `build/tasks/_androidApp_buildAndroidDebug/`. It runs on both
phones and TVs and has a separate app ID, `com.aslns.ambientnoise`. Windows installer builds need
WiX as described in the upstream development guide. Desktop packages are written under
`build/desktop/desktopApp/`.

The manual **Ambient Noise builds** GitHub Actions workflow provides verification and platform
build jobs. Debug APKs are development builds, not signed production releases. A production
release needs the owner's signing setup. Keep signing keys and provider secrets outside Git.

## Credits and source references

- [Synkplay](https://github.com/yuroyami/syncplay-mobile): source foundation and native players.
  Existing copyright notices, AGPL-3.0 and app-store exception are retained.
- [Echo Music](https://github.com/EchoMusicApp/Echo-Music): requested music feature reference.
- [Echo 320 kbps extension](https://github.com/EchoMusicApp/320kbs-extension): MIT-licensed server
  protocol reference. Server remains a separate deployment.
- [Echo lossless extension](https://github.com/EchoMusicApp/lossless-extension): GPL-3.0 server
  protocol reference. Server remains a separate deployment.
- [Echo Desktop](https://github.com/EchoMusicApp/Desktop): desktop feature reference. Its Go UI
  is not embedded into this Kotlin application.

The source snapshot and pinned reference revisions are recorded in `UPSTREAM_REVISIONS.txt`.
The original Synkplay README is retained as `docs/SYNKPLAY_README.md`.
