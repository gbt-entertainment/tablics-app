# Tablics push broadcasts (FCM)

## Architecture
- Cloudflare Worker remains the backend and authorization boundary.
- Firebase Cloud Messaging is used only as the delivery transport.
- Android clients subscribe to the public broadcast topic `tablics_all`.
- Only the administrator Card ID configured on the Worker can submit broadcasts.
- Broadcast history is retained in the existing `Tablics` KV namespace for up to 180 days (latest 50 entries indexed).

## Firebase setup
1. Open the Firebase project for the Android app (package name: `com.gbtent.tablics`).
2. Register the Android app if it is not already registered.
3. Download that project's `google-services.json` and place it at `app/google-services.json`. Do not commit it if your project policy treats it as private; the Google Services plugin must be able to read it at build time.
4. In Firebase Console, enable the Firebase Cloud Messaging API for the project.
5. Create or select a service account with permission to send FCM messages. Keep its JSON private.

## Cloudflare Worker secrets
Set these secrets on the Worker environment only:
- `TABLICS_ADMIN_CARD_HASH`: first 32 lowercase hex characters of SHA-256 over UTF-8 text `tablics:` followed by the administrator's normalized 8-character Card ID (uppercase, letters/digits only).
- `FCM_SERVICE_ACCOUNT_JSON`: the complete service-account JSON file contents.

Never put the service-account private key or the administrator password in the repository or APK. Do not deploy until the Firebase project and secrets are configured.

## Endpoints
- `POST /api/push/admin-check` — body: `{ "cardId": "...", "password": "..." }`; verifies administrator credentials.
- `POST /api/push/broadcast` — body: `{ "cardId": "...", "password": "...", "title": "...", "body": "...", "url": "https://..." }`; sends to topic `tablics_all`.

The server validates the Card ID/password against the existing account record, then separately checks the configured administrator hash. The client-side UI must not be treated as an authorization boundary.

## Important delivery note
FCM topic delivery is intended for general announcements, not confidential or user-specific content. Topic subscribers are not a private audience. Android may delay delivery under device power/network restrictions. Android 13+ also requires notification permission for visible notifications.
