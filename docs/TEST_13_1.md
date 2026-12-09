# Test 13.1 - in-app download recovery

- New update downloads use the app’s bounded HTTP downloader instead of waiting in Android DownloadManager. Shows Connecting, then downloaded/total MB, retries interrupted responses with validated ranges, and exposes Retry download on failure.
- SHA-256, package identity and signing certificate verification remain mandatory before Install update is enabled.
- Direct downloads open the verified app-owned APK using the existing FileProvider with temporary read permission. Previously completed Android downloads retain their original installer path.
- Leaving/destroying the updater screen cancels its direct transfer and removes the incomplete file; reopen and retry. Keep this screen open until download completes. Background download notifications are not provided for direct transfers in this repair.
- Keeps the Test 13 Drive, participant, lyric and storage changes.

Install this repair through a browser if your currently installed updater is stuck. The old installed code cannot repair itself before installation. Install over AMBIO to preserve data.

Validation: four downloader HTTP tests passed for interrupted transfer/resume, ignored ranges, invalid ranges and retry exhaustion. Android release build, UI compatibility, APK contents, version, signature continuity and single-launcher checks passed. Phone installation and download behavior still need a device check.
