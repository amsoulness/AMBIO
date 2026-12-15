# AMBIO v5.0.3 — fix the stale full-screen update lock

versionCode: 308

- Startup control-config requests, telemetry, crash reports, Music update checks, and the full-screen update lock now use the installed package manifest version.
- Removed stale inlined `1.0.1` / build `301` identity values from updater and lock-screen paths.
- Removed the automatic test-build notice on first launch; the What's New notice remains controlled by its setting.
- Preserved the existing package name and signing certificate for in-place updates.

APK size: 168772751 bytes. SHA-256: `93bb3eb261ad17fb5549f43d7a0177dde3d73f36b5bf76eb9ed9924ab7a9cb85`.
