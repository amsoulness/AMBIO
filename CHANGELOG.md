# AMBIO Changelog

## 4.0.0 (Build 304) — local preparation

- Restored the AMBIO 1.0.1 Music app baseline and applied the v4.0.0 version identity, retaining the current AMBIO launcher logo.
- Removed Watch Together UI, routes, deep links, telemetry/config hooks, local-room permissions, assets and runtime keep rules from the app package.
- Added native video playback stall detection and early-end recovery. A stalled stream retries another available source; when all sources fail, the video surface returns to artwork and resumes audio at the saved position.
- Kept package identity and release signing compatible with the existing AMBIO installation.

Release build and publication status are recorded in the release metadata.
