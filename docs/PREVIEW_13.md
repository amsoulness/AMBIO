# Preview 13 - public Google Drive watch-together source

## Added in this preview

- Add Media > Public Google Drive opens the public-link form. No Google account sign-in, client secret, hosted relay or new native decoder is bundled.
- Preserve public file IDs and resource keys, follow only Google download redirects, and handle the real large-file download-confirmation form. Confirmation forms cannot switch the selected file or submit to an unrelated host.
- Keep public download cookies on each device and stream through a bounded device-loopback range adapter. Video bytes are read on demand; the app does not download or cache the whole movie. No Google credentials, cookie values or local playback endpoints are shared with the room.
- In rooms supporting shared playlists, choosing a public Drive URL adds and selects the original file link. Peers resolve the same original link independently. Server playlist-control restrictions and trusted-domain prompts remain in effect.
- Preserve existing Audio and Subtitles panels and native engine track selection. Embedded tracks appear only when the container and engine expose them; external subtitles remain available through the existing subtitle controls. Quality alternatives appear only when the source supplies alternatives; the original single Drive file does not gain 720p/1080p encodings.

- Music: request 192 px community playlist thumbnails for the 50–56 dp image cells instead of 544 px covers, reducing image loading and decoding work while scrolling. Physical-device frame times have not been measured.

## Checks performed

Nine regression tests passed: public link parsing/resource keys, hostile host/user-info rejection, large-file confirmation, refusal of login/quota pages, confirmation host/file consistency, HTTP range/body preservation, HTML rejection, and refusal to return full-file bytes for a range request. The supplied Drive link returned a confirmation page; the production Kotlin confirmation parser produced a media URL. Google returned HTTP 206 for both the initial 512 bytes and a 512-byte seek at 1 MiB. The reported file size was 10,930,373,041 bytes. Only small probes were read, not the full file. A second live test used the compiled production Kotlin resolver and device-loopback adapter; it returned the exact requested 512-byte seek range with HTTP 206.

Watch library compilation, final Android release build and package/signature checks are recorded with the release. The live probe checks source access and byte ranges, not physical-device decode performance or two-phone synchronization.

## How to check

1. Use Preview 13 on each phone and join the same Watch Together room.
2. Set the Drive video to Anyone with the link and leave downloads permitted by the owner.
3. Open Add Media > Public Google Drive, paste the share URL and play. If the room server supports shared playlists, the URL is selected for everyone. Approve a trusted-domain prompt if shown; if the server does not support playlists, open the same public URL on each phone.
4. Mark ready and test playback, pause, seek, Audio and Subtitles. Lower-resolution quality choices require an actual alternate stream or a separately encoded file.

Google can still refuse private files, disabled downloads, expired links or quota-exceeded files. No access restrictions are bypassed. Public sources, network buffering and unsupported HEVC/HDR profiles can still fail. The earlier 4K HDR stutter is not claimed fixed by this source change, and perfect sync/every-video support is not guaranteed.

Private Drive login and a host-only private-file relay were explicitly deferred by the user. Earlier Google OAuth configuration remains saved for later and is not active here.

Public confirmation flow reference: https://github.com/wkentaro/gdown (MIT). AMBIO uses its own Kotlin implementation; Python/gdown is not bundled. Existing open-source video engines handle decoding.
