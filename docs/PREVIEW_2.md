# Preview 2 changes

- AMBIO by ASLNS branding in the launcher, welcome dialog, Music home, About, updates, app-icon settings, widgets and watch-together header.
- A new vector app icon, including Android themed-icon support.
- Original developer social and donation promotions replaced with the AMBIO project and Aslns GitHub links. Original authors remain credited under open-source acknowledgements and licenses.
- Exactly one phone launcher entry. Original Echo alternate launcher aliases no longer add extra icons.
- Updates point to AMBIO releases; original-project automatic update downloads are disabled.
- Music scrolling: stop hero auto-advance during vertical scrolling, remove feed item fade animations, and remember per-song database flows across recompositions.
- Lower resolution for optional glass render targets; defer watch initialization until Watch Together opens.
- Pause Music when opening Watch Together from the shared launcher.
- Build a non-debuggable, R8-optimized release using the same testing signing key as preview 1.

Validation: the branded Synkplay Android release library and Android test sources compile. The combined release build and vital lint passed. APK signature (matching preview 1), package/version, single-launcher, non-debuggable and payload checks passed. The APK is 212,870,466 bytes, about 26% smaller than preview 1.

No physical-device frame-time benchmark has been performed. The user reported lag specifically while scrolling in Music and will retest the update.
