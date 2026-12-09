# Test 14.3 - installation completion and fallback

- Observe PackageInstaller session completion independently of the result broadcast. Keep Install disabled during an active session, compare Android’s installed package version against the target, and report a closed/failed session instead of leaving the confirmation message indefinitely.
- Preserve the expected session ID in the explicit callback intent and retain Android status, legacy status and message. Add Copy installation details for an actionable report when the platform does not finish installation.
- Add Use Android file installer. It opens a verified APK copy in Android Downloads through MediaStore on Android 10+, with the existing FileProvider route on older devices. User confirmation remains required. The app-created fallback copy is removed by installed-update cleanup.
- Retains the updater redesign, animations, Mochy-derived lyric selection and all Test 14.2 changes.

The user confirmed Test 14.1 opened Android’s prompt, but remained on Test 14.1 after tapping Update. The exact platform rejection is not yet known. This build improves result handling and provides an alternate installer route; successful installation on the Samsung phone is not claimed.

Android build, package/version/signature checks and remote asset verification are required before publication. Install this repair once through a browser if your current installed updater cannot complete installation. Install over AMBIO to preserve data. Test the repaired flow with a later update.

Official references: https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionCallback and https://developer.android.com/reference/android/content/pm/PackageInstaller
