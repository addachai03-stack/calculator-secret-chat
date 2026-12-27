# Calculator Secret Chat backend

This is the backend for the existing Muse app. Its source is isolated under `backend/`; it does not replace the Muse UI or modify `main`.

The dedicated Cloudflare D1 database and Worker have been created and deployed:
- D1: `calculator-secret-chat` (APAC), ID `8f146afe-59c3-4476-a86d-01cfd2195ab0`
- Worker: `https://calculator-secret-chat-api.addachai03.workers.dev`
- `GET /health` was checked and returned `ok: true`.


## Components
- Cloudflare Worker API (`src/index.js`)
- Cloudflare D1 schema (`migrations/0001_initial.sql`)
- Firebase Authentication ID-token verification (Firebase project ID is configuration, never a private key)
- Server-side user profiles, opt-in Nearby directory, friend requests/friendships/blocks, direct conversations, encrypted message envelopes, delivery/seen receipts, device tokens and call records.

## Required configuration before authenticated use
1. Create a dedicated Firebase project and enable Email/Password Authentication.
2. Add a Firebase Web App. Paste its Web App config into Settings in the Muse app.
3. Set the Worker variable `FIREBASE_PROJECT_ID` to the exact same Firebase project ID. It is currently a placeholder, so authenticated routes will not work until updated.
4. The D1 database and initial migration are already in place; do not create or bind another app's database.
5. Confirm the final hosted app origin and update `ALLOWED_ORIGINS` to that exact origin. Current values are provisional.
6. Configure FCM Worker secrets: `FCM_PROJECT_ID`, `FCM_CLIENT_EMAIL`, and `FCM_PRIVATE_KEY` (PKCS#8 PEM). Never commit service-account JSON or private keys.
7. Authenticated native device-token registration still needs to be connected to the Android Firebase-authenticated app. The Android package name is `com.calculatorsecretchat`; its Firebase Android app config is not added yet.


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
- Call records are signaling metadata only. The Android CallStyle/full-screen notification and lock-screen UI are scaffolded, but live call signalling, WebRTC media and Telecom integration are not implemented.
- The web/PWA cannot guarantee incoming messages or calls after force-stop. Android native FCM and call integration remains required.
- Disappearing-after-seen message deletion/restore policy is not implemented in this initial API migration.
- Admin console, MFA, moderation workflows and audited admin endpoints are a later phase.
