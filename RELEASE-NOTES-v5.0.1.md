# AMBIO v5.0.1 — updater identity and About screen fix

Version code: 306

This update keeps the AMBIO 1.0.1 Music app baseline and package identity, while fixing release identity and a Compose resource crash.

- Corrected all embedded app/updater version labels and build comparisons to 5.0.1 / 306, preventing the app from repeatedly offering the build already installed.
- Fixed the About screen crash by loading the raster logo directly in Compose instead of using a bitmap XML alias.
- Preserved the package ID and signing certificate so existing 1.0.1 and 5.0.0 installs can update in place without clearing app data.
- Retained the Kulhad support link.

APK SHA-256: `b73d7ad730e823523d797e2566de80c8a986ff50d30bda37ff0f4ede5b3417e4`
