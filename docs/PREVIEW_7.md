# Preview 7 — AMBIO by ASLNS and supplied settings preset

Renames the displayed app to AMBIO by ASLNS, applies the latest user-supplied neon AM smile logo, and redesigns the opening screen with Music-style dark rounded cards. The supplied Discord profile is linked from the opening screen, Music welcome/About, and Watch Together About; the copy-handle action remains. The package and signing identity stay unchanged for installation over Preview 6.

Uses the visible selections in the 20 screenshots supplied on December 9, 2026. The reproducible preset is `integrations/config/default-settings.json` (134 typed preference assignments, including the individual language toggles behind lyrics romanization).

- Audio: prefer extensions; JioSaavn and Monochrome enabled; Wi-Fi Lossless, cellular High; YouTube downloads with metadata; Auto playback engine; normalization and spatial audio on; next-song/lyrics preloading on with a 10-song limit. Crossfade, automix, offload, USB bit-perfect, skip silence and automatic downloads off.
- Player and appearance: the screenshot's Apple Music Inspired switch on (internally `UseNewPlayerDesignKey=false`), Apple Music background, Liquid Glass mini player and all shown Glass toggles on, floating/collapsing navigation on, tertiary buttons, wavy slider, animated play/pause, Canvas, codec display, system font and native density. Keep the existing AMBIO logo, black/yellow/red theme and hexagon/glow control.
- Lyrics: left aligned, Vivi Music (Fluid), Apple-style blur, click-to-seek and auto-scroll on; standard blur, lyric swipe, thumbnail play/pause and status-bar hiding off. Romanization on; romanized lyrics as main off.
- Music Flow: all seven shown toggles on. AI: OpenRouter, openrouter/free, English (US), recommendations and Create from Taste on. No API key is bundled; existing credentials are retained.
- Content: force Opus and HTTP/3 on; system content language/country/region; explicit/video hiding off, Shorts hiding on, SponsorBlock and album Canvas off; automatic IP, proxy off; YouTube recommendations, top size 50, Quick Picks, featured carousel and moods on, community off.
- Queue/device: persistent queue, load-more, similar content, remember shuffle/repeat, stop on task clear, LAN sync, screen-off volume controls and MP3 export on; the other shown queue/device toggles off. Automatic download limit 10, history duration 1.

The preset applies once after the earlier theme migration, on both new installs and updates. Later edits survive restarts. It does not reset libraries, downloads, accounts, API credentials, or settings hidden behind unopened dialogs. Numeric Glass effect values, blocked/disliked lists, haptics and provider-order details are not visible and are left unchanged.

Validation: focused regression tests cover a fresh install, upgrading with existing credentials/unshown settings, and keeping subsequent user changes. Release build, UI compatibility, vital lint, signature, single launcher and APK payload checks must also pass before upload. Physical-phone testing is still required.

Reported bug fixes included:
- Ringtone trimming converts the editor's millisecond duration into seconds correctly. The saved AAC clip uses the selected start/end times instead of copying the entire source. Preview errors disable export. Applying the saved ringtone uses Android's Modify system settings permission and then sets the default phone ringtone.
- Watch Together Picture-in-Picture packages the missing ic_play and ic_pause resources named in the supplied Preview 6 crash report.
- Listen Together initializes participant playback state when enabling controls, sends pause actions reliably, preserves false settings in protobuf messages, and allows trusted incoming synchronization through the playback-change guard. The community server and two-device behavior still need a phone test.

Watch playback changes: cap ExoPlayer encoded-data buffering at 48 MiB and 30 seconds, validate saved buffer durations, and use hardware SurfaceView output for video instead of copying every frame through the Glass texture path. Normalize YouTube short URLs and use available HLS/DASH manifests before audio-only fallback. Recognize public Google Drive file-share URLs and pass their download endpoint to the player; Google still enforces access, quota and confirmation requirements. These changes are built and statically checked; the supplied YouTube video, Drive playback, network-share streaming and long-video stability have not been verified on a physical phone. A specific network-share provider and crash trace are still needed if freezes continue.

Packaging fix: include mpv's upstream cacert.pem asset so secure HTTPS media can validate its server certificate. Verify the certificate bundle and all dynamically named Watch Android resources in the final APK.

Notification controls: use the system play/pause, previous and next actions with Like and Repeat as the two additional actions. Remove shuffle/radio from the Music notification layout and use stateful heart/repeat icons. Android/Samsung SystemUI controls the final arrangement.
