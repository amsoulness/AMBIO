# Preview 6 — Android media player card

Replaces notification publishing with a native Android MediaStyle notification built directly from the active Music player. It includes the platform session token, track title/artist, asynchronous cover artwork, and like/previous/play-pause/next/shuffle actions. Android and Samsung SystemUI render the expanded card and seek bar from the media session. Their layout can differ from Apple Music.

The notification controller retains its negotiated timeline and transport commands. Updates run on playback, metadata and queue changes, plus artwork completion. Active playback promotes the service to a mediaPlayback foreground service; pausing retains the card, while stopping or clearing playback removes it. Task removal continues to respect the user's existing stop-music preference.

The channel is silent and publicly visible on the lock screen. Notification settings open the same channel used by playback. All previous branding, logo, compatibility and scrolling fixes remain.

Build, UI compatibility, vital lint and APK artifact checks are required before upload. There is no connected Samsung phone here: notification appearance, action buttons, seeking, background playback and two-device synchronization still require device testing.

References: Android MediaSessionService notification customization contract and AndroidX MediaNotificationManager source (https://developer.android.com/reference/androidx/media3/session/MediaSessionService and https://github.com/androidx/media/blob/release/libraries/session/src/main/java/androidx/media3/session/MediaNotificationManager.java).
