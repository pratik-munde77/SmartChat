# SmartChat

One-to-one Android messaging with Firebase Authentication, Firebase **Realtime Database**, Room, Supabase Free photo storage, and contextual Gemini Smart Reply. This repository uses Realtime Database, not Firestore.

**Photo setup:** follow [Free photo storage setup](docs/FREE_PHOTO_SETUP.md). Create a Supabase Free project, connect Firebase Auth, run [storage.sql](supabase/storage.sql), and configure the public Project URL/publishable key before building. No Firebase Storage billing upgrade is needed for new images. Free-service quotas still apply; no live Supabase project is bundled with this repository.

## Architecture

Repository map:

- `app/`: Android application. `ui/` contains Compose screens, navigation and ViewModels; `domain/` defines models, repository contracts and use cases; `data/` implements Firebase/HTTP repositories and Room caching; `di/` wires dependencies; `service/` handles notifications; `util/` contains request and upload helpers. Unit tests live in `app/src/test/`.
- `backend/`: independently built Spring application with the Gemini AI endpoint, Firebase token verification, and legacy SQL messaging/authentication/WebSocket services. SQL migrations are under `src/main/resources/db/migration/`.
- `firebase/`: Realtime Database and legacy Storage rules, notification/profile Functions, migration script and database rule tests.
- `supabase/`: private photo storage policies and their verification script.
- `docs/`: setup instructions, audit findings and validation records. Root Gradle files build Android; `docker-compose.yml` configures backend dependencies.

Reply flow: `ChatScreen` → `ChatViewModel` (recent context and debounce) → `GetSmartRepliesUseCase` → `AiRepositoryImpl`. Debug test mode selects local templates; backend mode calls `AiApi` → Spring `AiController` → `SmartReplyService` → Gemini.

- Compose + Material 3 render ViewModel StateFlows. Hilt supplies repositories and use cases.
- Firebase Auth owns credentials and token refresh. Email/password and Google Credential Manager sign-in both produce Firebase sessions. Public profiles contain no email address. Profile synchronization runs separately from authentication, with bounded attempts and one-minute retries while the session is observed; an unavailable database cannot turn a valid sign-in into an authentication timeout.
- Realtime Database owns conversations, immutable messages, unread markers, receipts, presence and device tokens.
- Supabase owns new image files in a private bucket. Existing Retrofit/OkHttp handle uploads; Coil loads images with origin-restricted Firebase authentication and account-scoped cache keys. No additional Android library was added.
- Room is the display cache and durable outbox. Outgoing messages have stable IDs; WorkManager retries with network constraints and exponential backoff. Firebase's persisted transport queue and Room use the same IDs.
- The Spring backend verifies Firebase ID tokens for `/api/ai/smart-replies`, authorizes membership, loads only recent context and calls Gemini. Keys remain server-side. Redis provides a five-minute response cache and a per-user request limit.
- Firebase Functions observe new database messages and send data-only FCM notifications. Android suppresses sender/self, wrong-account, active-chat and duplicate notifications.
- The older Spring SQL/JWT/WebSocket implementation remains available for legacy clients. Android does not connect it as a second messaging backend. Its raw broadcasts and STOMP subscriptions now enforce membership.

## Android setup

1. Register `com.example.smartchat` in your Firebase project. Place its `google-services.json` in `app/`. This file is Firebase's public client configuration, not an Admin credential; restrict its API key to the intended Android app/APIs in Google Cloud.
2. Enable Firebase Auth Email/Password and Google providers. Register your debug/release SHA-1 and SHA-256 certificates, configure the OAuth consent screen, then download an updated client config with the web OAuth client ID.
3. Create Realtime Database and ensure the client config contains its correct URL. Configure Supabase photos using `docs/FREE_PHOTO_SETUP.md`; Firebase Storage is no longer used for new uploads.
4. Deploy the rules and functions below. Existing databases need the migration described below first.
5. Set the non-secret Gradle property `SMARTCHAT_API_BASE_URL=https://your-backend.example/api/` in your user Gradle properties or pass `-PSMARTCHAT_API_BASE_URL=...`. HTTPS and a trailing slash are required. The default localhost URL does not provide an AI service.
6. Build with JDK 21/Android SDK 35 using the wrapper:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

Use a trusted HTTPS development endpoint for a physical device or emulator. No Gemini key or server credentials belong in the APK. Allow notification permission when prompted.

## Chat with a friend

1. Install the latest SmartChat APK on both phones. Each person signs up/signs in with their own account using the same Firebase project configuration.
2. Both people open **Profile**, check their display name and save any changes. Keep the app online so public profiles can synchronize. Older profiles missing search fields are repaired when their owner opens the updated app.
3. From the conversation list, tap **New chat** (or **Find a friend**). Browse the directory or type the beginning of your friend's profile name. Search is by name, not phone number or email; device address-book contacts are not imported.
4. Tap your friend's name, type a message and tap Send. Your friend sees the conversation in their conversation list and can reply. Opening and viewing incoming messages marks them read.
5. If no users appear, clear the search and tap **Refresh**. Your friend must have signed in to SmartChat; creating an account only in Firebase Console does not create a public app profile.

If the screen reports database permissions, publish the repository's complete `firebase/database.rules.json` in Firebase Console → Realtime Database → Rules, following the existing-data migration instructions below when applicable. Do not set unrestricted public reads/writes. The app needs its bounded user-directory query, own-profile access, direct-conversation lookup, conversation creation, message and inbox rules together. Alternatively, with Firebase CLI installed and authenticated, deploy the reviewed rules with `firebase deploy --only database --project chatus-eb0b7`.

## Firebase service setup

Authentication timeout diagnosis (2026-09-09): the configured `chatus-eb0b7-default-rtdb` endpoint returned HTTP 423, `The Firebase database 'chatus-eb0b7-default-rtdb' has been deactivated.` Open Firebase Console → project `chatus-eb0b7` → Build → Realtime Database and reactivate the instance, resolving any project/billing restriction shown by the Console. Do not delete/recreate it to fix the timeout. If the project intentionally uses another instance, download the matching `google-services.json` with its database URL and rebuild. Authentication now completes independently, but profiles, discovery and messaging still need an active database and deployed rules.

Use a Firebase CLI authenticated to your own project. Realtime Database rules can be deployed independently. The optional notification/profile Functions deployment needs Node 22 and a billing plan supporting Functions; it is separate from free photo storage.

```powershell
cd firebase/functions
npm ci --legacy-peer-deps
cd ../..
firebase deploy --only database --project YOUR_PROJECT_ID
```

The message/profile triggers default to `us-central1`. Set `FUNCTION_REGION` in the Functions environment to the region compatible with your Realtime Database before deployment. The runtime service account needs database access and permission to send FCM.

Rules deny access by default. Conversation/message reads require membership. Senders cannot forge another sender; only recipients acknowledge delivered/read states. Profiles, presence and device tokens are writable only by their owners. Query indexes are in `firebase/database.rules.json`; there are no Firestore indexes to deploy.

New images use Supabase private paths: `profiles/{owner}/{randomId}` and `chats/{sender}/{recipient}/{randomId}`. Profile images are readable by this Firebase project's signed-in users; chat image policies restrict reads to the declared sender/recipient. Uploads must be smaller than 10 MB. Existing Firebase URLs retain their original bearer-link behavior and are not migrated. `firebase/storage.rules` is retained for legacy files only. Neither storage method is end-to-end encrypted.

## Existing data migration

Export a database backup. Run `firebase/functions/migrate-existing.js` using server-side Application Default Credentials and `FIREBASE_DATABASE_URL`:

```powershell
node firebase/functions/migrate-existing.js
node firebase/functions/migrate-existing.js --apply
```

The first command is a dry run. The migration adds normalized search fields, profile snapshots, timestamps and a canonical pair-to-existing-conversation index; it removes email from public profiles and normalizes legacy message status/type. It does not delete conversations or messages. If the old app created duplicate conversations, one is selected for future starts while all histories remain in the inbox. Old read/unread history cannot be reconstructed because the old app did not record it.

Apply this migration before enabling the new rules for existing data. The script is a maintenance tool that reads existing collections; it is not part of normal app traffic. Test it against an exported copy first.

## Free offline reply test mode

Debug builds now default to offline sample replies. No AI server, API key, subscription, model download or network request is needed for reply generation. Open a chat with existing text messages to see three suggestions; tap one to fill the editable draft, then send when ready. The label **Test replies · Offline samples** identifies this mode.

This is a rule-based test generator, not a language model. It selects templates for greetings, thanks, plans and questions from the latest message, with generic suggestions for other text. Messaging and sign-in still use the existing Firebase setup. Release builds always use the real backend.

To test Gemini in a debug build, explicitly disable sample mode and configure the server:

```powershell
.\gradlew.bat assembleDebug -PSMARTCHAT_REPLY_TEST_MODE=false -PSMARTCHAT_API_BASE_URL=https://YOUR_DEPLOYED_HOST/api/
```

## Gemini backend

The debug build checked on 2026-09-10 still used `https://localhost/api/`. This is an unconfigured placeholder and cannot provide AI replies on a phone. The app now identifies that configuration before making a request. Deploy the backend described below, then rebuild with its real URL:

```powershell
.\gradlew.bat assembleDebug -PSMARTCHAT_REPLY_TEST_MODE=false -PSMARTCHAT_API_BASE_URL=https://YOUR_DEPLOYED_HOST/api/
```

Replace `YOUR_DEPLOYED_HOST` with your own working HTTPS backend host. This URL is not a Gemini API key. Keep the Gemini key and Firebase Admin credentials on the server. No live AI setup can be completed from an APK alone.

The existing Spring application still initializes its legacy PostgreSQL schema and Redis components. Start both dependencies, configure the variables listed in `.env.example` in the server environment, and provide either `FIREBASE_CREDENTIALS_PATH` or Application Default Credentials. Do not commit the credential file.

- `DB_PASSWORD`: PostgreSQL password matching Docker/server configuration.
- `JWT_SECRET`: random secret of at least 32 bytes for legacy JWT routes.
- `GEMINI_API_KEY`: server-side Google AI credential.
- `GEMINI_MODEL`: an enabled Gemini model supporting generateContent JSON structured output; no retired model is hardcoded.
- `FIREBASE_PROJECT_ID` and `FIREBASE_DATABASE_URL`: the same project/database as Android.
- `ALLOWED_ORIGINS`: your web client origin, if you use the legacy web endpoints.

```powershell
docker compose up -d
.\gradlew.bat -p backend test bootJar
.\gradlew.bat -p backend bootRun
```

Serve the backend behind HTTPS, configure database/Redis network isolation and cloud secret management, and set the Android API URL to that deployment. The proxy accepts a Firebase bearer token and a conversation ID. It ignores client-supplied history/identity, reads the last 20 message records to select up to four nonempty text messages, labels Me/Other, and asks for exactly three distinct strings. It rejects malformed, oversized, duplicate or non-string output. Failures never substitute fixed replies or block messaging.

The client debounces context changes, cancels stale generation and caches successful results per account/conversation/context. Chips fill an editable draft. Opening historical pages pauses Smart Reply so old history cannot drive suggestions for the current conversation.

## Photo storage

Follow [Free photo storage setup](docs/FREE_PHOTO_SETUP.md). The client reads less than 10 MB, verifies image metadata without allocating a full bitmap, detects image MIME type, and cancels uploads on coroutine cancellation. Uploads have a two-minute timeout. Missing setup, denied access, unreadable files and real size errors are shown separately. Supabase Free currently includes 1 GB of storage with egress and inactivity limits; the app cannot guarantee an unlimited free service.

## App behavior and limits

- Conversation IDs are deterministic for new pairs; the migration index reuses old conversations.
- The inbox listens to the 100 most recently active conversations. Discovery returns up to 100 matching names using a prefix query. Search/select a participant to reopen another conversation.
- Messages use fixed pages of 100 ordered by server timestamp and ID. Load older pages or return to latest. Only visible incoming messages in a resumed chat are marked read, so older unread messages remain unread until viewed.
- Presence uses per-connection onDisconnect cleanup and activity foreground state. Last seen is approximate, especially during network loss; no periodic polling writes are used.
- Text sends can queue offline in an already cached conversation. Image upload and new-chat creation need connectivity. Up to 100 pending messages per account are accepted. Failed messages can be retried without allocating new IDs.
- Logout clears Room and saved session metadata, purges pending Firebase writes, and resets navigation. Firebase's disk transport cache is SDK-managed and can retain data; account-scoped Room queries and backend rules prevent it from being shown to another account. App backup/device transfer excludes chat/session files.
- FCM is best effort and requires the deployed trigger, permission and Google Play services. Force-stopped apps may not receive notifications until reopened.
- Gemini responses are suggestions for the user to review, not guaranteed facts. Chats are not end-to-end encrypted.

## Validation

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
.\gradlew.bat -p backend test
firebase emulators:exec --only database --project demo-smartchat "npm --prefix firebase/functions test"
```

Tests cover auth validation, message mapping, deterministic pair IDs, Smart Reply parsing, ViewModel context/debounce/send/read behavior, and database authorization. See `docs/VALIDATION.md` for the actual local results and live-device checks still required. See `docs/AUDIT.md` for the initial findings.
