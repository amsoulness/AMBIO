# Google Drive setup

Project: ambio-517208. Android OAuth identity is recorded in integrations/config/google-drive.json. OAuth client IDs are public configuration; no client secret, access token or refresh token belongs in this file.

The supplied Android client must match package com.aslns.ambientnoise and the signing certificate SHA-1 recorded in the configuration. The local Preview 12 APK certificate was checked previously. Public and private Drive playback integration is not shipped in Preview 12.

## Cloud configuration to complete

1. Enable Google Drive API.
2. Configure Google Auth Platform Branding and External audience, retaining Testing during development.
3. Add both testing Google accounts under Audience > Test users.
4. Under Data Access, add https://www.googleapis.com/auth/drive.file for explicit user-selected file access. This is not whole-Drive read access and requires a picker/open-with authorization flow; a pasted private file ID alone is insufficient.
5. Keep secrets and user login tokens off GitHub. Additional picker client/API configuration may be required by the selected implementation and will be documented before use.

## Integration status

The Android client ID has been supplied and saved. AuthorizationClient, file selection, authenticated range streaming, access revocation and room-safe file identity still need implementation and phone testing. The original device-local draft required each participant to authorize. The user clarified that only the host should authorize; this requires selected-file relay delivery for private files. Host credentials must never be sent in room messages. A standalone additional decoder does not provide Google authorization.

References: https://developer.android.com/identity/authorization and https://developers.google.com/workspace/drive/api/guides/api-specific-auth

## Android Picker integration path

Google's current mobile Picker supports AuthorizationClient directly: request drive.file only, setOptOutIncludingGrantedScopes(true), consent prompt and ResourceParameter.PICKER_OAUTH_TRIGGER. The selected IDs arrive in AuthorizationResult.getTokenResponseParams as picked_file_ids. This avoids an embedded sign-in WebView. Enable Google Picker API in the same project before testing. A web client/API key is not being requested for this native authorization path.

The user reported saving test-user/scope configuration. The user confirmed Picker API enablement. No Drive feature APK has been built from this configuration yet.

Reference: https://developers.google.com/workspace/drive/picker/guides/desktop-mobile-picker

## Clarified host-only requirement

The desired behavior is host authorization and file selection, followed by guest playback without Google login. The unshipped device-local authorization draft does not meet this requirement by itself.

A private-file relay must authenticate the host, confirm download permission and video metadata for the selected file, create a short-lived room-scoped media capability, and support valid byte ranges without buffering whole movies. Google bearer tokens must stay server-side/device-local, never in shared playlist URLs. Guests receive only revocable selected-file access. Stop-sharing, room expiry and quota limits must revoke access. The host must explicitly consent before private file content is made available to guests.

Relay preparation does not authorize paid hosting or unrestricted public file publication. Hosting bandwidth and any transcoding are separate deployment decisions. Prefer compatible provider streams or original-byte delivery; do not claim automatic conversion or universal 4K HDR playback without implementing and testing transcoding.

## Current scope decision

The user chose public links only and deferred private files and hosted relay work. No OAuth flow or private relay is enabled in the APK. The saved public client configuration is retained for later; it is not required for public links. Preview 13 preparation adds public confirmation handling and local byte-range delivery.
