# AMBIO original Music upgrade

This layer is applied after the existing `music-ui` and `music-overlays` preparation. Run `build.ps1` with Java 21 and ANDROID_HOME configured. It applies the overlay/artwork repair, then this Music-only expansion, verifies the original 1,563-file snapshot with the two explicitly authorized launcher/updater exceptions, runs all 12 Music module test tasks and `:app:assembleRelease` for universal FOSS, and verifies the boundary again. It neither publishes nor updates feeds.

The external metadata override remains in `integrations/music-overlays/test17.init.gradle`: 0.1.0-test.17 / 192. Original Gradle files and MainActivity remain byte-identical.

New components are original AMBIO implementations. Existing credited Mochy-derived parser/rendering code is retained with its original credits. UX references studied: Mochy Music provider/translation UI and lifecycle; LyricsPlus v2 endpoint and source/forceReload parameters. No new Mochy UI code was copied.

## Runtime changes

- Persistent base artwork and an independent shared animation copy. Last valid URI and successful painter survive metadata gaps and resolution loading; MediaItem IDs identify endpoints. A measured nonzero target is required for the animation anchor. The base is always visible once the shared transition is inactive.
- Provider manager with Local LRC, LyricsPlus, LRCLIB and every existing registered fallback; enablement, primary selection, ordering, capabilities, explicit fresh per-track fetch and local import. Configuration changes invalidate memoized lookup. LyricsPlus source order and explicit server reload are wired. Original mirror racing remains.
- Successful complete translations only: upstream optional auxiliary tracks, bounded Google translation requests and a Lingva endpoint fallback. ICU supplies local romanization when applicable. Existing user-configured AI providers retain their pipeline, with failed/partial responses falling back. Stored invalid translations are rejected, not re-cached. Target locale defaults to device language.
- Cancellation-safe pause/resume ramps for local UI, media session and notification controls, integrated with the existing skip/gapless/crossfade engine. Ramps restore the safe current target, respecting mute/duck state rather than overriding it.
- Music-only update/notice host, read-only GitHub release checks, What's New, preview and persistent notice controls. Test 17 also applies the explicitly approved Hub/updater refresh; Watch Together implementation files are unchanged.
- Six supplied WebPs with all theme modes, custom Photo Picker artwork and UI placements. See docs/AMBIO_ANIME_ASSETS.md.

## Tests and limits

Regression tests run the actual pure artwork retention, provider ordering/selection cache, translation coordinator and volume-ramp classes. They cover settled handoffs, empty metadata, positive target bounds, fresh lookup, disabled ordering, HTTP 429/inner-timeout fallback, Unicode/blank/instrumental alignment, incomplete response caching, rapid pause/resume and skip/seek cancellation with volume restoration.

Physical UI frame profiling and remote-provider uptime are separate from unit/build verification. Google and Lingva are alternative endpoints; Lingva itself is a Google Translate frontend, not a distinct translation model. No guarantee of universal zero-jank playback or third-party uptime is made.

The three frozen MainActivity legacy calls are intentional: 1 Toast, 1 AlertDialog and 1 SnackbarHost. Watch Together is unchanged.

## Test 17

`test17-ui.py` applies the visual-only Listen Together refresh, clean Lyrics Timing menu, shared glass row/search/navigation styling, queue mascot, banner parallax and mini-player progress accent. `AmbioAnimatedAnimeArt.kt` uses layer/draw animation state with visibility/lifecycle/reduced-motion gating. `AnimePreferencesTest.kt` checks the actual Android preferences under Robolectric; pure policy and updater comparison/selection/error tests are also included.

The launcher uses the Music-owned `AmbioGlassHub` with the same Music/Watch launch targets. The main updater queries live Releases with prerelease filtering and retains checksum/certificate/PackageInstaller verification. The exception ledger records the two original-file hashes after explicit user authorization. The original frozen baseline is preserved, not silently reset.

Release presentation follows [the Test 15 style](../../docs/RELEASE_STYLE.md).
