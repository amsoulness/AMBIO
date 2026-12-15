# AMBIO Changelog

## 5.0.0 (Build 305)

- Rebuilt from the full AMBIO 1.0.1 APK baseline.
- Updated the app version for an in-place update and changed the support payment link to `https://kulhad.co/amsoulness`.

## 4.0.0 (Build 304) — local preparation

- Restored the AMBIO 1.0.1 Music app baseline and applied the v4.0.0 version identity, retaining the current AMBIO launcher logo.
- Removed Watch Together UI, routes, deep links, telemetry/config hooks, local-room permissions, assets and runtime keep rules from the app package.
- Added native video-frame and playback-clock stall detection plus early-end recovery. This catches the case where a merged audio stream keeps advancing after video frames stop. AMBIO retries another available source; when all sources fail, it returns to artwork and resumes audio at the saved position.
- Kept package identity and release signing compatible with the existing AMBIO installation.

Release build and publication status are recorded in the release metadata.
