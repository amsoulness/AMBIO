# Preview 8 — direct in-app updates

Adds App updates to the opening screen and Music settings. It checks the public `updates/android.json` feed, compares version codes and offers a startup popup when a newer version exists. Download update starts Android DownloadManager with progress and a completion notification.

Before installation, AMBIO verifies the APK SHA-256, package name and signing certificate against the installed app. Android still asks the user to allow installation from AMBIO and confirm the update. The file provider exposes only the updates directory.

The repository is now public at https://github.com/amsoulness/AMBIO, as explicitly requested. Preview 7 branding, settings and bug fixes are retained. Synchronized in-app browsing is not included in this release.

A release is made discoverable only after its APK uploads successfully and the feed is committed with its version, URL and checksum. Preview 7 does not contain this updater; install Preview 8 manually once to receive later in-app update prompts.

Build and package validation do not replace a physical-device check of DownloadManager, special installation permission and installer behavior.
