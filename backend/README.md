# Calculator Secret Chat backend

This is a **not-yet-deployed backend implementation** for the existing Muse app. It is intentionally isolated under `backend/`; it does not replace the Muse UI or alter `main`.

## Components
- Cloudflare Worker API (`src/index.js`)
- Cloudflare D1 schema (`migrations/0001_initial.sql`)
- Firebase Authentication ID-token verification (Firebase project ID is configuration, never a private key)
- Server-side user profiles, opt-in Nearby directory, friend requests/friendships/blocks, direct conversations, encrypted message envelopes, delivery/seen receipts, device tokens and call records.

## Required configuration before deploy
1. Create a dedicated Firebase project and enable Authentication providers.
2. Set Worker variable `FIREBASE_PROJECT_ID`.
3. Create a **new dedicated D1 database** named `calculator-secret-chat`; do not bind an unrelated existing app database.
4. Set D1 binding `DB`, then apply the migration.
5. Set `ALLOWED_ORIGINS` to the exact production app origins.
6. Configure FCM server credentials as Worker secrets only. Never put service-account JSON or private keys in this repository or client app.
7. Deploy to a staging URL and test two accounts before connecting the Muse client.

## API outline
- `GET /health`
- `GET, PUT /v1/me`
- `PUT /v1/discovery`, `GET /v1/nearby`
- `GET, POST /v1/friends`, `POST /v1/friends/requests`, `POST /v1/friends/requests/:id/respond`, `DELETE /v1/friends/:userId`
- `POST, DELETE /v1/blocks/:userId`
- `POST /v1/conversations/direct`, `GET /v1/conversations/:id/messages`, `POST /v1/messages`
- `POST /v1/messages/:id/delivered|seen`
- `POST /v1/devices`
- `POST /v1/calls`, `PATCH /v1/calls/:id`

Authenticated routes require `Authorization: Bearer <Firebase ID token>`. Message bodies are ciphertext supplied by the client; this API does not implement end-to-end encryption or key exchange. The API stores approximate-distance output only; raw coordinates remain server-side and are never returned by Nearby.

## Important limitations
- No Firebase project is connected yet; no real login or push delivery is active.
- FCM data-push sending is implemented as a best-effort Worker hook, but it remains inactive until server secrets and authenticated device-token registration are configured.
- Call records are signaling metadata only; WebRTC media, Android Telecom/CallStyle notifications and full-screen intents are not implemented here.
- The web/PWA cannot guarantee incoming messages or calls after force-stop. Android native FCM and call integration remains required.
- Disappearing-after-seen message deletion/restore policy is not implemented in this initial API migration.
- Admin console, MFA, moderation workflows and audited admin endpoints are a later phase.
