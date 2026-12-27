# Calculator Secret Chat — Build Status

## Repository and branch
- Existing Muse app is preserved in `index.html`.
- Upgrade work is isolated on `feature/whatsapp-upgrades`; `main` has not been modified.
- Native Android project remains a separate starter shell.

## Cloud backend deployed
- Cloudflare Worker: `https://calculator-secret-chat-api.addachai03.workers.dev`
- Health endpoint checked live: `GET /health` returns `ok: true`.
- Dedicated Cloudflare D1 database: `calculator-secret-chat` (APAC).
- Initial schema applied and verified; includes users, opt-in discovery, relationships, conversations, messages, receipts, devices, calls, reports, admin roles and audit logs.
- Firebase project ID is still a placeholder; authenticated routes are not production-ready until configured.

## Muse client integration
- Firebase Web SDK configuration and email/password account controls added to Settings.
- Worker URL is prefilled.
- Account profile and PeerJS endpoint sync, cloud Nearby discovery, friend requests, accept/reject, cloud friend list, conversation metadata, archive state, unfriend and block sync are wired in source.
- Nearby discovery is opt-in and can be disabled; exact coordinates are not returned to other users.
- Existing PeerJS/localStorage chat transport remains the current message path. Cloud encrypted-message history sync and E2EE/key exchange are not connected yet.

## Android notification scaffold
- Firebase Messaging dependency and FCM message/call notification service added.
- Incoming-call notification and lock-screen UI scaffold added.
- Android 13+ notification permission request added.
- FCM project config, authenticated device-token registration, native Firebase login, live call signalling, WebRTC media and Telecom integration remain pending.

## Validation
- Backend Worker JavaScript syntax check: passed.
- Muse inline JavaScript syntax check: passed.
- D1 SQL migration validation: passed.
- Android Gradle build: not yet verified successful. The Android SDK setup step now passes; the Gradle assemble step has been failing and must be diagnosed before an APK can be called build-ready.
- No new APK release has been verified; the repository-root APK may be an older build.

## Security and release notes
- Never commit Firebase service-account JSON/private keys. Use Cloudflare Worker secrets for `FCM_CLIENT_EMAIL` and `FCM_PRIVATE_KEY`.
- Do not treat the current starter PIN as secure authentication.
- Do not claim production end-to-end encryption, background delivery or live calling until the remaining work is implemented and tested on two physical Android devices.
