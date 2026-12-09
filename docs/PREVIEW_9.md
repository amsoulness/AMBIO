# Preview 9 - playback and naming corrections

- Ringtone downloads retain playback headers, retry interruptions, resume validated byte ranges and refresh the source after failed attempts. Full responses replace partial files instead of being appended. Temporary files are always removed.
- Watch Together's generated wordmark and app name now use AMBIO, with creator credit by Aslns. Old repository redirects in the Watch interface are updated.
- Glass effects no longer force KitePlayer's Compose video renderer. Native rendering stays selected unless the explicit Compose-renderer preference is enabled.
- Adaptive manifests are preferred and real muxed source-resolution choices are retained when the resolver supplies them. Quality changes reload the source and reanchor room playback.
- ExoPlayer uses longer connection/read timeouts, requests uncompressed byte transfers and clamps seeks to the known duration. Rejected byte-range failures show an explanatory message.
- Music settings > Player and audio includes Headset auto-pause, OFF by default. It controls disconnect pausing and recognized Bluetooth pause commands. Turning it off can also ignore headset pause buttons and allow playback on the speaker. Earbud-specific behavior varies; normal app/notification pause and call audio focus remain available.

## Validation and limits

Four local HTTP tests passed: interrupted transfer recovery with required headers, a server ignoring ranges, malformed range rejection and bounded retries on HTTP errors. Release build and APK checks are recorded with the release.

The user confirmed ringtone download recovery is working on Preview 9. Phone retesting is still required for headset pause behavior and KitePlayer smoothness. ExoPlayer's reported Drive failure is a byte-range access error; the network/seek changes do not prove the original file works. A reproducible file may still be needed if it fails again. Local and ordinary Drive files usually have one encoded resolution, so extra 720p/1080p variants are not invented.

Browser room entry was confirmed by the user on Preview 8. Synchronization between two devices remains unverified; browser sync stays experimental.

The Preview 8 default preset is retained, including Automix debug overlay OFF, without another preset reset. Install over Preview 8 with the same signing key, or use App updates after the feed is published.

User testing update: AMBIO naming was also confirmed correct on Preview 9.

User testing update: headset auto-pause was confirmed working. Later Watch Together screenshots still show only a 360p track on a 4K YouTube demo, an ExoPlayer unsupported-container error, and a KitePlayer invalid-media-data error. Video quality and link playback remain unresolved.
