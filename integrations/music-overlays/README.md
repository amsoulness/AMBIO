# AMBIO Music overlay layer

Original Music-only implementation. Apply after `integrations/music-ui/apply.py` and the existing generated Music build preparation:

```powershell
python integrations/music-overlays/apply.py
python integrations/music-overlays/verify.py
```

`apply.py` is repeatable. It copies the original AMBIO components, patches Music call sites, and adds the universalFoss manifest fragment for the opt-in overlay permission and Music lifecycle initializer. It never patches the frozen original manifest, MainActivity, shared dependencies, or Watch Together sources. The adjacent hash baseline preserves the original 1,563-file boundary.

## Behavior

- Single coalescing, accessible feedback pill with swipe dismissal, one-shot icon animation, and optional action. Music Snackbar hosts retain action results through the same pill.
- Rounded framed dialogs and anchored menus; slim sheets, tactile drag handle, calibrated springs, and player depth.
- Mini/full artwork transition keyed by media ID; deferred hairline progress drawing.
- Timed lyrics tools: quick offset/source controls, instrumental pulse, manual-scroll sharpness, Back to Sync, and explicit local LRC import with Custom-source priority.
- Optional notification lyric line, changed-line deduplication, and artist fallback when paused or untimed.
- Optional floating lyrics with explicit permission explanation, drag/lock/close/open controls, pause/screen-off detachment, and service lifecycle cleanup. Both lyric notification and floating overlay default off.

## Limits and verification

The frozen MainActivity retains one platform Toast, one AlertDialog, and one SnackbarHost. Do not remove them without unlocking the shared-file boundary. Material primitives inside the bridge are implementation details, not unconverted call sites.

Android/OEM media surfaces determine their own presentation. This does not promise HyperIsland, Now Bar, or promoted Live Updates. MediaStyle is retained. Physical-device motion, overlay permission behavior, and 120 Hz performance require device testing.

The notification gate is tested with 10,000 duplicate ticks, pause/resume, disabled state, and blank lines. No dependency or icon pack is added.

## Validation record

All 12 Music module test tasks passed: 387 tests, zero failures/errors/skips (including 52 lyrics tests and 61 core tests). The final Music Snackbar host refinement is followed by a separate app test run before clean release assembly. Tests updated for the already configured fallback server and existing fourth spatial-reverb DSP processor; runtime server routing and DSP chain were not changed by those corrections.

## Creator hub

Music Settings → About now contains AMSOULNESS / ASLNS, Emmanuel Cherian, the supplied bio, version/build, seven safe external links, long-press clipboard/haptic feedback, and an original credits sheet. Links use guarded ACTION_VIEW/ACTION_SENDTO; no extended icon dependency. Watch Together About is unchanged.

## Test 16 preparation

Use the dedicated metadata override when building the Music universal FOSS release:

```powershell
$test16init = (Resolve-Path integrations/music-overlays/test16.init.gradle).Path
& ./.ambient-build/echo/gradlew.bat -p .ambient-build/echo -I $test16init :app:assembleUniversalFossRelease :app:ambientVerifyUiCompatibility
```

The override finalizes only the app version as `0.1.0-test.16` / `191`, without rewriting the frozen app Gradle file or updater feed. Ordinary builds without this override retain their existing metadata.

Music menus stagger rows by 18 ms with a 90 ms maximum delay and 140 ms entrance. Animation values are read in row graphics layers; no per-frame whole-screen state is introduced. Reduced motion skips the stagger.

The artwork scope now lives in the non-frozen Music theme, covering full player and floating navigation accessory. The existing floating-tab-bar scope remains separate for its own geometry. Outgoing accessory copies are excluded as artwork sources via their visibility target, avoiding duplicate visible source matches. Artwork renders through the outer shared overlay during bounds animation.

The three frozen MainActivity legacy calls are intentional exceptions under the explicit hard lock. They are not release blockers for this scope. New motion still requires physical-device regression and frame-time measurement before making a 120 Hz/no-jank guarantee.

The Test 16 init script enables only the universal FOSS Debug/Release app variants for this build invocation. `:app:assembleRelease` consequently assembles the distributable universal FOSS release, without changing stored variant definitions or any frozen Gradle source.
