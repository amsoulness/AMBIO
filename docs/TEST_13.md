# Test 13 - Drive playback, participant controls and Music fixes

## Added in this test

- Add Media > Public Google Drive opens the public-link form. No Google account sign-in, client secret, hosted relay or new native decoder is bundled.
- Preserve public file IDs and resource keys, follow only Google download redirects, and handle the real large-file download-confirmation form. Confirmation forms cannot switch the selected file or submit to an unrelated host.
- Keep public download cookies on each device and stream through a bounded device-loopback range adapter. Video bytes are read on demand; the app does not download or cache the whole movie. No Google credentials, cookie values or local playback endpoints are shared with the room.
- In rooms supporting shared playlists, choosing a public Drive URL adds and selects the original file link. Peers resolve the same original link independently. Server playlist-control restrictions and trusted-domain prompts remain in effect.
- Preserve existing Audio and Subtitles panels and native engine track selection. Embedded tracks appear only when the container and engine expose them; external subtitles remain available through the existing subtitle controls. Quality alternatives appear only when the source supplies alternatives; the original single Drive file does not gain 720p/1080p encodings.

- Music: request 192 px community playlist thumbnails for the 50–56 dp image cells instead of 544 px covers, reducing image loading and decoding work while scrolling. Physical-device frame times have not been measured.

- Listen Together: move the bundled music-room endpoint to the existing compatible community service. The previous server was live-tested and rejected `update_room_settings` as an unknown message. Existing saved selections of that old endpoint migrate on the next connection; custom server choices are retained.
- The host's participant switch now sends host-identified grants. Enabled participants can request play/pause, seek, next/previous, track changes and queue edits through the host. Turning it off rotates the grant and rejects pending requests. Administration, kicking and changing this permission stay host-only. Both phones must use Test 13 and rejoin a new room. Large queue commands are bounded to 100 tracks and 16 KB of encoded data.
- Lyrics: use the latest seek-slider callback and per-song timing offset in the tracking loop, and restart tracking when the displayed lyric lines change. This addresses stale seek state; incomplete or incorrectly timed provider lyrics can still stop early or drift. The reported “Main Rang Sharbaton Ka” freeze around three minutes needs a phone retest.

- Update storage: run cleanup after Android replaces the package and also inspect the legacy Music updater folder. Delete only APK archives identified as this app with an installed or older version. Keep a pending newer update. Downloaded songs, library, settings and browser data are preserved. Android App-size accounting and actual space reclaimed still need a phone check.

## Checks performed

Nine regression tests passed: public link parsing/resource keys, hostile host/user-info rejection, large-file confirmation, refusal of login/quota pages, confirmation host/file consistency, HTTP range/body preservation, HTML rejection, and refusal to return full-file bytes for a range request. The supplied Drive link returned a confirmation page; the production Kotlin confirmation parser produced a media URL. Google returned HTTP 206 for both the initial 512 bytes and a 512-byte seek at 1 MiB. The reported file size was 10,930,373,041 bytes. Only small probes were read, not the full file. A second live test used the compiled production Kotlin resolver and device-loopback adapter; it returned the exact requested 512-byte seek range with HTTP 206.

Four participant-control tests passed: grant/request/revoke, forged grant and non-member rejection, fragmented payload/replay rejection, and room/host reset. A live two-client community-server test delivered the host grant, guest request, host seek broadcast and revocation message. These are protocol checks, not two-phone audio measurements.

Watch library compilation, final Android release build and package/signature checks are recorded with the release. The live probe checks source access and byte ranges, not physical-device decode performance or two-phone synchronization.

## How to check

1. Use Test 13 on each phone and join the same Watch Together room.
2. Set the Drive video to Anyone with the link and leave downloads permitted by the owner.
3. Open Add Media > Public Google Drive, paste the share URL and play. If the room server supports shared playlists, the URL is selected for everyone. Approve a trusted-domain prompt if shown; if the server does not support playlists, open the same public URL on each phone.
4. Mark ready and test playback, pause, seek, Audio and Subtitles. Lower-resolution quality choices require an actual alternate stream or a separately encoded file.

For Music, create a new Listen Together room with Test 13 on both phones. Turn participant control on; test guest play/pause, seek, next/previous and queue edits. Turn it off and verify guest controls are blocked. Check lyric highlighting beyond three minutes and after seeking.

Google can still refuse private files, disabled downloads, expired links or quota-exceeded files. No access restrictions are bypassed. Public sources, network buffering and unsupported HEVC/HDR profiles can still fail. The earlier 4K HDR stutter is not claimed fixed by this source change, and perfect sync/every-video support is not guaranteed.

Private Drive login and a host-only private-file relay were explicitly deferred by the user. Earlier Google OAuth configuration remains saved for later and is not active here.

Public confirmation flow reference: https://github.com/wkentaro/gdown (MIT). AMBIO uses its own Kotlin implementation; Python/gdown is not bundled. Existing open-source video engines handle decoding.
