# Android integration status

The active implementation is `integrations/original-apps/`. Echo and Synkplay are built from the pinned source submodules with their existing UI. A native launcher selects the section. The root shared Kotlin app and AMBIENT_DESIGN.md describe an earlier prototype, not this deliverable.

## Verified

- Original Synkplay shared Android library: build successful, including Android test-source compilation.
- Original 320kbps extension tests: 83 passed.
- Original lossless extension tests: 30 passed.
- Local extension service health/manifest smoke checks passed.
- Combined launcher/application/manifest integration source prepared.

## In progress

- Completed: link the original Synkplay AAR and original direct dependencies into Echo.
- Completed: compile both app sections with aligned Kotlin/AGP and compatibility patches.
- Completed: merged APK build, manifest/package/signature and archive-content checks. Test artifact available in the preview release.

## Physical-device acceptance

No phone is connected. Required checks after building: install and cold start; original Echo music search/playback/settings; switch into original Synkplay; join the same room on two devices; synchronize play/pause/seek; local and URL video playback; subtitles/chat; background/foreground and audio focus; return to Music. These have not yet been certified.

The lossless and 320kbps services are independent upstream servers. Keeping their sources in this repository does not mean they run inside Android. Echo's existing extension configuration remains the route to compatible deployed services. No working embedded extension integration is claimed yet.

Windows and Android TV are deferred. Echo Desktop remains pinned for that future work.

## Supplied APK reference check

EchoMusic.apk is Echo 1.4.11, matching the pinned music source. The supplied Synkplay full universal APK is 0.27.0; the integration uses the pinned 0.27.1 source. Both require API 26, contain four native ABIs, and passed apksigner verification. Neither has been installed in this environment.

The apps bundle different FFmpeg builds under identical native library filenames. `isolate-mpv.py` renames mpv's FFmpeg and C++ runtime libraries and updates ELF SONAME/NEEDED entries to prevent Android linker collisions. Runtime mpv and Echo conversion checks are required on a device after this packaging change.

Combined preview: 288,968,634 bytes; Android API 26+; arm64-v8a, armeabi-v7a and x86_64. This is a debug-signed device-test preview, not a production release. Extension hosts still require configuration through Echo settings.

Current download: Preview 2 (0.1.0-preview.2, version code 173), 212,870,466 bytes. It is a non-debuggable R8-optimized release with Ambient Noise branding, a single phone launcher, the same signing key as preview 1, and Music-scrolling changes. The GitHub release has exactly one APK asset. See PREVIEW_2.md for changes and validation. Physical-device scrolling remains to be retested.

Current download is preview 3 (0.1.0-preview.3, version code 174). It addresses the reported Material3/Compose ABI crash, keeps the scrolling improvements, adds black/yellow/red colors and Discord @amsoulness, and updates notification handling. Shrinking is disabled for stability testing. See PREVIEW_3.md for evidence and device-validation limits.

