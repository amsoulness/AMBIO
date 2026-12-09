# Preview 3: stability and Ambient Ember

The user reported widespread crashes in preview 2 on a Samsung SM-A366E running Android 17, specifically Music settings, Music Together and joining Watch Together. Music scrolling was confirmed improved.

The provided trace identified AbstractMethodError in Style.applyStyle(CustomStyleScope), reached by OutlinedTextFieldDefaults. Preview 2 forced Material3 1.5.0-alpha18 alongside Compose Foundation 1.13.0. The older artifact's OutlinedTextFieldDefaults contains a StyleScope method signature incompatible with the current CustomStyle ABI.

Changes:
- Align Material3 to 1.5.0 and Compose to 1.13.0. Migrate Echo slider, toggle-button, carousel and exposed-menu call sites to current APIs, preserving custom slider tracks/thumbs.
- Check actual resolved artifact versions and binary signatures with ambientVerifyUiCompatibility. This check passed.
- Disable code shrinking and resource shrinking for this conservative, non-debuggable stability preview. Keep the scrolling fixes.
- Add a native Android crash report screen and save the latest report locally. The launcher offers Last crash report when available.
- Black/charcoal surfaces with yellow primary controls and red highlights across Music, Watch Together, icon, launcher and dialogs. Migrate appearance preferences once without touching media data.
- Add Discord @amsoulness to welcome/About with copy-handle action.
- Replace original-project promotional, support, update and sharing links. Share music URLs directly through the music service. Bundle the existing community room-server choice instead of requesting the original project's server-list URL. Community server operation remains external.
- Use a monochrome small notification icon, public playback notification visibility, a new high-importance silent media channel, and a launcher shortcut to notification settings. Permission and Samsung's system notification/Now Bar settings still control whether system effects appear.

Validation passed: Android release-library and test-source compilation, app release build, vital lint, resolved UI compatibility including the reported method signature, APK payload/signature (matching preview 2), single launcher, version code 174 and non-debuggable checks. APK size: 259,773,483 bytes. The broad runtime flow and Samsung notification behavior are not verified on a physical device in this environment; the user will retest.
