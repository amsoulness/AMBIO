# AMBIO Test 17.6 verification

`0.1.0-test.17.6` · build `198`

- Run `powershell -ExecutionPolicy Bypass -File integrations/test17-2/build.ps1` and `integrations/test17-2/package.ps1`.
- The build runs Android unit tests, `:app:assembleRelease`, the Compose compatibility gate, signature comparison with Test 16, and Watch core/native/resource byte checks.
- Confirm Recognize Music at 44.1 kHz on a physical phone, including a repeated record/recognize cycle.
- Confirm the Updates screen exits "Checking for updates" on both an available release and a network failure.
- APK: `outputs/AMBIO-v0.1.0-test.17.6.apk` with adjacent `.sha256` sidecar.
