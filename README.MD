# Ambient Noise by Aslns

One application for music and synchronized watch-together on Android, Android TV and Windows.

This repository contains an early implementation based on Synkplay. It adds a Music tab,
a saved-track Library, and connections to Echo-compatible 320 kbps and lossless servers.
Watch together retains the upstream Syncplay rooms, chat, shared playlists and native players.

**Status: in development. This is not a complete port of Echo Music.** There are no verified
Ambient Noise installers yet. Dedicated music queues, lyrics, offline music downloads, Echo
Connect and account integrations remain to be built. See [implementation status and build
instructions](docs/AMBIENT_NOISE.md) for the exact scope.

## Development

On Windows:

```powershell
.\kotlin.bat run -m desktopApp
.\kotlin.bat test -m shared -p jvm
.\kotlin.bat build -m androidApp -p android
```

On Linux use `./kotlin`. The wrapper downloads the required JDK and toolchain.
The same Android APK targets both phones and Android TV.
The manual **Ambient Noise builds** workflow checks the code and builds Android and Windows packages.

## Credits and license

Based on [Synkplay](https://github.com/yuroyami/syncplay-mobile) by yuroyami and contributors.
Licensed under [AGPL-3.0](LICENSE) with the retained [app-store exception](APP_STORE_EXCEPTION.md).
Original copyright notices and the [upstream README](docs/SYNKPLAY_README.md) are preserved.

Music features are inspired by [Echo Music](https://github.com/EchoMusicApp/Echo-Music).
The extension client follows the public [320 kbps](https://github.com/EchoMusicApp/320kbs-extension)
and [lossless](https://github.com/EchoMusicApp/lossless-extension) server protocols.
This is an independent project and is not an official Echo Music or Synkplay release.
