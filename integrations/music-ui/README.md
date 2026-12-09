# AMBIO Music interface integration

This is an original Music-only layer. It does not replace or rebuild Watch Together.

Apply after the existing source preparation, using `python integrations/music-ui/apply.py`. Do not run the original all-app build orchestrator for this change: it rewrites Watch sources and its artifact.

Source files:
- AmbioMusicMotion.kt: independent Music preferences, springs, entrance/depth modifiers and Appearance preview.
- AmbioMusicSurface.kt: bounded artwork LRU, worker-thread colour extraction, cached downsampled image and API-gated effects.
- AmbioMusicOverlays.kt: anchored popup, feedback pill, native haptics and sheet surface.

Generated Music call sites: component/Dialog.kt, component/Menu.kt, component/BottomSheetMenu.kt, player/Player.kt and screens/settings/AppearanceSettings.kt. Existing function signatures remain unchanged.

Off disables image blur. Balanced uses cached image processing on Android 10–11 and RenderEffect on Android 12+. Ultra adds a small AGSL sampling pass on Android 13+. Android 8–9 use artwork colour/tint. Low-memory and system-reduced-motion paths reduce effects.

The popup and feedback pill are reusable primitives; converting every Music menu/action is ongoing. The existing Material sheet owns its drag/dismiss semantics. This pass does not claim a custom sheet physics replacement or 120 Hz performance without device traces.

Use verify_boundary.py with the audit baseline in work/music-boundary-baseline.json. The baseline includes Watch sources, artifact, manifest, launcher, shared runtime catalog and integration scripts. It must never be regenerated to conceal changes.


Pass 2 adds Music-only preset cards and settings labels, preserving the existing search and destinations. Compact Focus hides artwork; it does not claim an entirely new compact layout. The existing player expansion/swipe behaviour remains in use.

Pass 3 application: run `python integrations/music-ui/lyricsplus.py` after apply.py. This updates only the Music LyricsPlus model/converter, lookup order and lyric alignment, and installs timing regression tests. No new networking dependency is added.

Known remaining scope: fully custom sheet drag physics, all menus converted to anchored popups, a new mini/full shared-element morph, lyric instrumental rows and a complete manual touch/offset UX redesign require further implementation and device verification. Whole-app R8 is deliberately not enabled in this Music-only pass because it also transforms frozen Watch classes. Arm64 native libraries alone measured 46.4 MB compressed; a combined APK below 40 MB remains incompatible with the frozen native payload.


Validation recorded during implementation:
- Pass 1 release assembly and UI-runtime compatibility: passed; APK 264,130,403 bytes (baseline Test 15: 264,114,339).
- Pass 2 release assembly: passed; APK 264,137,011 bytes.
- Pass 3: 52 lyric-module tests pass, including three new LyricsPlus conversion regressions; final release assembly, package and signature checks pass; APK 264,141,435 bytes.
- Watch boundary: 1,563 frozen files match after each completed pass.

No phone or emulator frame-time traces have been collected. These checks do not establish 120 Hz behaviour or verify runtime shader appearance on every device. This work has not replaced the public Test 15 release.
