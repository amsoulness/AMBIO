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
