# Tablics announcement broadcasts (Cloudflare polling)

## Architecture
- Cloudflare Worker remains the backend and authorization boundary.
- Broadcast announcements are stored in the existing `Tablics` KV namespace.
- Android clients use WorkManager to poll the Worker; no Firebase Messaging, push distributor, or extra user app is required for announcement delivery.
- Only the administrator Card ID configured on the Worker can submit broadcasts.
- Broadcast history is retained for up to 180 days; the latest 50 entries are indexed for polling.

## Cloudflare Worker configuration
Set this as a **Secret** in the Worker settings (or with `wrangler secret put`):
- `TABLICS_ADMIN_CARD_HASH`: first 32 lowercase hex characters of SHA-256 over UTF-8 text `tablics:` followed by the administrator's normalized 8-character Card ID (uppercase, letters/digits only).

Calculate the administrator hash locally in Termux (the password is not needed):
```sh
python -c 'import hashlib; card="".join(c for c in input("Admin Card ID: ").strip().upper() if c.isalnum()); print(hashlib.sha256(("tablics:"+card).encode()).hexdigest()[:32])'
```

Paste only the resulting hash into the `TABLICS_ADMIN_CARD_HASH` secret. Do not send the Card ID or hash in chat.

No Firebase service-account JSON or FCM secret is required for broadcasts.

## Endpoints
- `POST /api/push/admin-check` — body: `{ "cardId": "...", "password": "..." }`; verifies administrator credentials.
- `POST /api/push/broadcast` — body: `{ "cardId": "...", "password": "...", "title": "...", "body": "...", "url": "https://..." }`; stores the announcement in KV.
- `GET /api/push/updates?since=<unix-ms>` — returns announcements newer than the supplied cursor. This endpoint contains public announcement content only.

The server validates Card ID/password against the existing account record, then separately checks the configured administrator hash. The client-side UI must not be treated as an authorization boundary.

## Delivery behavior and limitations
- Android WorkManager polls at a minimum interval of 15 minutes. Android may run it later due to Doze, battery optimization, or network availability. This is not instant push delivery.
- A one-time/periodic worker runs only after the app has been installed and launched at least once.
- Android 13+ requires the user to grant notification permission for visible notifications.
- If the user force-stops Tablics in Android settings, background work will not resume until the app is launched again.
- Do not use this mechanism for confidential or user-specific messages; announcements are intentionally readable by installed clients.
