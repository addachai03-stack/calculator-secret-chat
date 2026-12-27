# Calculator Secret Chat — upgrade roadmap

This work is being developed on `feature/whatsapp-upgrades`; the existing `main` branch is preserved.

## Implemented in this branch
- Local chat archive/unarchive controls. Archived chats remain stored on this device.
- Friend removal control with confirmation.
- Peer-to-peer friend-removal event so the other app instance removes the relationship too.
- Existing chat history is intentionally retained locally after unfriend; this is not a server-side delete.

## Backend scaffold added in this branch
- Added a Cloudflare Worker API with Firebase ID-token verification, user bootstrap, profile update, opt-in Nearby discovery, friend requests, friendships, blocking, direct conversations, archive sync, encrypted-message envelope storage, delivery/seen receipts, device-token registration, and call records.
- Added a D1 migration covering users, discovery settings, relationships, conversations, messages, receipts, devices, calls, reports, admin roles, audit logs, and rate-limit counters.
- Added CI validation for Worker JavaScript syntax and D1 migration SQL; the first backend validation run passed.
- Added a Worker configuration example and setup notes. No Cloudflare Worker or D1 database has been created or deployed for this app.

## Client and Android integration added in this branch
- Muse web settings now include Firebase Web App configuration, email/password sign-in/create-account, Worker API URL, and an explicit opt-in Nearby location-sharing control.
- After sign-in, the client bootstraps the account profile, publishes its stable PeerJS endpoint, reads cloud friend list, loads opt-in Nearby users, and routes friend requests/accept/reject through the API. The existing PeerJS local-lobby path remains as a fallback.
- Android now includes Firebase Messaging dependency, a push service scaffold, message notification handling, incoming-call notification actions, and a lock-screen incoming-call UI scaffold.
- The Android app requests notification permission on Android 13+.

## Required backend work before claiming production functionality
The current Muse app uses PeerJS for live peer connections and browser `localStorage` for contacts/messages. That cannot provide a reliable installed-user directory, durable offline message queue, multi-device sync, or background delivery.

The next implementation must introduce:
1. Authenticated user identities and a server-side profile directory.
2. Opt-in discovery with approximate location/geospatial filtering, privacy controls, block/report, and rate limits. Never expose exact coordinates to other users.
3. Server-authoritative friend requests and friendship records, including accept/reject/remove/block.
4. Durable message records and delivery/seen acknowledgements, with encrypted payloads and strict per-user authorization.
5. Push delivery for messages and calls. Android requires Firebase Cloud Messaging and native notification/call integration; web/PWA push alone is not a reliable substitute for a native incoming-call experience.
6. Android native call integration (incoming call notification/full-screen intent subject to OS policy, answer/reject, audio focus, microphone/camera permissions, missed-call records) plus WebRTC signaling.
7. A separate responsive Safari admin console with MFA, role-based access, audit logs, user moderation, report handling, service status, and configuration controls.

## Configuration and security gates
- No Firebase service-account key, FCM server credential, Supabase service-role key, or other server secret may be placed in `index.html`, Android client resources, or Git history.
- Backend secrets must be stored as server-side secrets.
- All database tables require row-level security and tests for cross-user access.
- Nearby discovery must be opt-in; location permission and visibility controls must be explicit.
- Admin access must be server-authorized; hiding an admin URL or checking a password in client JavaScript is not authentication.

## Validation required before release
- Build the Android app from a clean checkout and verify the resulting APK.
- Test two separate Android devices and two accounts.
- Test offline recipient, app force-stop, screen locked, battery saver, notification permission denied, and network loss.
- Verify friend request state transitions and archive/unarchive persistence.
- Verify that removing a friend updates both sides and does not expose private messages.
- Run database authorization tests and security review before enabling real users.

## Current limitation
The archive list and friend removal added in this branch are local/PeerJS prototype behavior. They are not yet backed by a durable account database. Background message/call delivery, global nearby discovery, and the independent admin console are not complete until the backend and Firebase Android push configuration are connected.
