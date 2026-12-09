# Preview 10 - in-app installer crash fix

Preview 8 and Preview 9 could download and verify updates, but Install update crashed on Android because the upstream FOSS manifest removed REQUEST_INSTALL_PACKAGES during manifest merging.

- Preserve REQUEST_INSTALL_PACKAGES in the final FOSS APK.
- Check the installed app's declared permissions before calling canRequestPackageInstalls; handle installer/settings failures without crashing.
- Add Open APK in browser as a fallback.
- Verify the installation permission in the actual packaged binary manifest. The new check correctly rejects Preview 9.
- Read the installed Android app version in Watch Together About and bug reports instead of a hardcoded preview number.

## Installing this fix

Preview 8 and Preview 9 still contain the old installer code. Install Preview 10 once from the GitHub APK link using your browser or Files app. Keep the app installed: the package and signing key are unchanged, so Android can update it and retain its data.

After this patch, future in-app installs can open Android's Allow from this source setting when needed, then launch the system installer after you tap Install update again. Android still requires user confirmation.

## Verification

The packaged-permission regression check was exercised against Preview 9 and rejected it as expected. Release build, compiled Watch naming, APK integrity, package/signature, one launcher and non-debuggable checks are required before publishing this APK. No physical phone is connected; the final installer/settings interaction still needs a device retest.

All Preview 9 features and its stated playback/browser limitations remain. This patch does not establish that the reported Drive video plays correctly.

User testing update: ringtone download recovery was confirmed working on Preview 9. The installer patch still requires phone retesting after manual installation.

User testing update: AMBIO naming was also confirmed correct on Preview 9.

User testing update: headset auto-pause was confirmed working. Later Watch Together screenshots still show only a 360p track on a 4K YouTube demo, an ExoPlayer unsupported-container error, and a KitePlayer invalid-media-data error. Video quality and link playback remain unresolved.
