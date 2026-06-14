# Smart Chat

WhatsApp-like Android chat app with personalized AI smart replies, push notifications, and media sharing.

## Features

- JWT authentication with persistent session
- Real-time messaging (WebSocket + FCM push)
- Image messages via Firebase Storage
- AI smart replies personalized with pgvector embeddings (Gemini)
- Offline-first Room caching

## Architecture

| Layer | Android | Backend |
|-------|---------|---------|
| UI | Jetpack Compose + Material 3 | REST + WebSocket |
| State | MVVM + StateFlow | Spring services |
| Data | Room + Retrofit + Firebase | JPA + PostgreSQL + pgvector |
| Push | Firebase Cloud Messaging | Firebase Admin SDK |
| Media | Firebase Storage | Stores media URLs in PostgreSQL |
| AI | Smart reply chips | Gemini + LangChain4j + vector search |

## Prerequisites

- Android Studio (Ladybug+)
- JDK 21
- Docker Desktop
- Firebase project (FCM + Storage)
- Gemini API key

## Firebase Setup

1. Create a Firebase project at [console.firebase.google.com](https://console.firebase.google.com)
2. Add an Android app with package `com.example.smartchat`
3. Download `google-services.json` and replace `app/google-services.json`
4. Enable **Cloud Messaging** and **Storage**
5. Create a service account key (Project Settings → Service accounts → Generate new private key)
6. Set backend env vars:

```bash
set FIREBASE_CREDENTIALS_PATH=C:\path\to\service-account.json
set FIREBASE_PROJECT_ID=your-project-id
```

## Backend Setup

```bash
docker compose up -d

set GEMINI_API_KEY=your-gemini-key
set JWT_SECRET=your-long-random-secret
set FIREBASE_CREDENTIALS_PATH=C:\path\to\service-account.json
set FIREBASE_PROJECT_ID=your-project-id

cd backend
gradle bootRun
```

## Android Setup

1. Replace `app/google-services.json` with your Firebase config
2. Open project in Android Studio
3. Emulator uses `10.0.2.2:8080` for the backend (configured in `app/build.gradle.kts`)
4. Build and run

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/auth/register` | Create account |
| POST | `/api/auth/login` | Login, returns JWT |
| GET | `/api/conversations` | List conversations |
| POST | `/api/conversations` | Create conversation |
| GET | `/api/conversations/{id}/messages` | Get messages |
| POST | `/api/conversations/{id}/messages` | Send text or media message |
| POST | `/api/conversations/{id}/read` | Mark as read |
| POST | `/api/ai/smart-replies` | Personalized AI reply suggestions |
| POST | `/api/notifications/device-token` | Register FCM device token |
| WS | `/ws/raw?token={jwt}` | Realtime messages |

### Send media message

```json
{
  "content": "Optional caption",
  "mediaUrl": "https://firebasestorage.googleapis.com/...",
  "mediaType": "IMAGE",
  "mimeType": "image/jpeg"
}
```

## pgvector Embedding Pipeline

1. On each message send, the backend asynchronously embeds message text via Gemini `text-embedding-004`
2. Embeddings are stored in `message_embeddings` (768-dim vectors)
3. When generating smart replies, similar past messages from the current user are retrieved via cosine distance
4. Gemini uses those examples as a style guide for personalized suggestions

## Project Structure

```
SmartChat/
├── app/                         # Android (Kotlin, Compose, Clean Architecture)
├── backend/                     # Spring Boot 3 monolith
├── docker-compose.yml           # PostgreSQL (pgvector) + Redis
└── README.md
```
