# AMBIO Changelog

## 3.0.0 (Build 303) — local preparation

- Restored the Music-focused 1.0.1 product baseline and assigned the 3.0.0 version identity.
- Removed the legacy cross-device video client modules, navigation, services, routes, deep links, permissions, assets and packaged runtime from the active repository and Music APK.
- Added Music video playback stall detection. Ended, failed or reset embedded video now falls back to album artwork and resumes native audio at the last reported position; users can retry video.
- Kept package identity and release signing compatible with the existing AMBIO installation.

This build is prepared locally and has not been published.
