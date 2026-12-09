# Test 14.1 - Android installer and redesigned updates

## Changes

- Replace the file-opening installation intent with an Android PackageInstaller session. Stage the already verified APK, fsync and close its stream, commit with a mutable explicit callback PendingIntent, and require user confirmation on supported Android versions.
- Receive Android's pending-confirmation intent through an app-private receiver. Open the confirmation from the visible update Activity; retain it while that screen is paused. Report actual success, cancellation, storage failure or other installation errors. No automatic consent or silent install.
- Continue to check SHA-256, package identity and signing certificate before installation. Android's Allow from this source permission is still required. Retry abandons the previous app-owned staging session rather than accumulating duplicate sessions.
- Redesign the updater with the selected AMBIO logo, dark cards, orange/coral primary buttons, cyan version/progress details, clear current/available versions, scrollable content, back navigation and release notes.
- Add staggered, short fade/slide entrances and touch feedback to update-page buttons. Respect Android’s disabled-animation setting. Music About and welcome panels fade/slide once on opening; Watch Together About keeps its existing animated modal. No continuous decorative animation loops.
- Includes all Test 14 Music/lyrics/Drive changes and the Test 13.1 direct-download repair.

## Verification and limits

Android release build, vital lint, resolved UI compatibility, package/version/signature and private receiver checks are performed before publication. No physical Samsung installation has been verified; please test the Install button with a later available update after this repair is installed. Current installed versions cannot receive this code until updated, so browser installation may be needed once.

The previous screenshot displayed 0.1.0-test.13.1. Downloading and verification were confirmed by the user; opening Android's installer was not. This repair addresses the installer handoff without claiming a completed phone test.

Official Android reference: https://developer.android.com/reference/android/content/pm/PackageInstaller.Session#commit(android.content.IntentSender)
