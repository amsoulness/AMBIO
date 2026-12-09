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

The Android client ID has been supplied and saved. AuthorizationClient, file selection, authenticated range streaming, access revocation and room-safe file identity still need implementation and phone testing. Each participant must have file access; host credentials are never sent in room messages. A standalone additional decoder does not provide Google authorization.

References: https://developer.android.com/identity/authorization and https://developers.google.com/workspace/drive/api/guides/api-specific-auth

## Android Picker integration path

Google's current mobile Picker supports AuthorizationClient directly: request drive.file only, setOptOutIncludingGrantedScopes(true), consent prompt and ResourceParameter.PICKER_OAUTH_TRIGGER. The selected IDs arrive in AuthorizationResult.getTokenResponseParams as picked_file_ids. This avoids an embedded sign-in WebView. Enable Google Picker API in the same project before testing. A web client/API key is not being requested for this native authorization path.

The user reported saving test-user/scope configuration. Picker API enablement has not yet been confirmed. No Drive feature APK has been built from this configuration yet.

Reference: https://developers.google.com/workspace/drive/picker/guides/desktop-mobile-picker
