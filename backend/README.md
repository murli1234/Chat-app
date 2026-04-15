# AI Powered Secure Real-Time Chat Application
## Phase 1 — Authentication Module

---

## Overview

A Spring Boot REST backend with JWT-based authentication and role-protected endpoints.
Phase 1 covers user registration, login, BCrypt password hashing, and a protected smoke-test route.

| Layer      | Technology                          |
|------------|-------------------------------------|
| Runtime    | Java 17                             |
| Framework  | Spring Boot 3.2.5                   |
| Security   | Spring Security 6 + JWT (jjwt 0.12) |
| Database   | MySQL 8 + Spring Data JPA           |
| Build      | Maven 3.8+                          |

---

## Prerequisites

| Tool      | Version  | Download                              |
|-----------|----------|---------------------------------------|
| Java JDK  | 17+      | https://adoptium.net                  |
| Maven     | 3.8+     | https://maven.apache.org/download.cgi |
| MySQL     | 8.x      | https://dev.mysql.com/downloads/      |
| Postman   | Any      | https://www.postman.com/downloads/    |

Verify installs:
```bash
java -version        # must show 17.x
mvn -version         # must show 3.8+
mysql --version      # must show 8.x
```

---

## Setup Steps

### Step 1 — Create the database

Option A — let Spring auto-create on first run (`ddl-auto: update` is already set).

Option B — run the schema manually:
```bash
mysql -u root -p < schema.sql
```

### Step 2 — Set your MySQL password

Open `src/main/resources/application.yml` and update:
```yaml
spring:
  datasource:
    username: root
    password: YOUR_MYSQL_PASSWORD    # ← change this line
```

Leave everything else as-is.

### Step 3 — Build the project

```bash
cd ai-chat-app/backend
mvn clean package -DskipTests
```

### Step 4 — Run the application

```bash
mvn spring-boot:run
```

Server starts at: `http://localhost:8080`

You should see in the console:
```
Started AiChatApplication in X.XXX seconds
```

---

## Route Security Map

| Method | URL                    | Auth Required | Description                     |
|--------|------------------------|---------------|---------------------------------|
| POST   | /api/auth/register     | No            | Register a new user             |
| POST   | /api/auth/login        | No            | Login and receive a JWT token   |
| GET    | /api/test/secure       | Yes — Bearer  | JWT smoke-test protected route  |
| GET    | /api/user/me           | Yes — Bearer  | Fetch current user profile      |
| GET    | /api/user/all          | Yes — Bearer  | List all other registered users |

---

## API Test Flow

Follow this exact sequence to verify Phase 1 end-to-end.

### 1. Register a user

```
POST http://localhost:8080/api/auth/register
Content-Type: application/json

{
  "name": "John Doe",
  "email": "john@example.com",
  "password": "secret123"
}
```

Expected — `201 Created`:
```json
{
  "success": true,
  "message": "User registered successfully",
  "data": {
    "id": 1,
    "name": "John Doe",
    "email": "john@example.com",
    "token": "<JWT_TOKEN>"
  }
}
```

Copy the `token` value for the next steps.

---

### 2. Login

```
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{
  "email": "john@example.com",
  "password": "secret123"
}
```

Expected — `200 OK`:
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "id": 1,
    "name": "John Doe",
    "email": "john@example.com",
    "token": "<JWT_TOKEN>"
  }
}
```

---

### 3. Call the protected endpoint

Use the token from step 1 or 2 as a Bearer token:

```
GET http://localhost:8080/api/test/secure
Authorization: Bearer <JWT_TOKEN>
```

Expected — `200 OK`:
```json
{
  "success": true,
  "message": "Secure endpoint reached",
  "data": {
    "message": "JWT authentication is working correctly",
    "authenticatedAs": "john@example.com",
    "roles": ["ROLE_USER"],
    "serverTime": "2024-01-15T10:30:00"
  }
}
```

---

### 4. Verify 401 on missing token

```
GET http://localhost:8080/api/test/secure
(no Authorization header)
```

Expected — `401 Unauthorized`.

---

### 5. Verify 401 on bad token

```
GET http://localhost:8080/api/test/secure
Authorization: Bearer this.is.not.valid
```

Expected — `401 Unauthorized`.

---

## Common Errors and Fixes

### 401 — Token missing or not sent correctly

**Symptom:** `401 Unauthorized` even though you have a token.

**Fixes:**
- Make sure the header is exactly: `Authorization: Bearer <token>` (capital B, space after Bearer)
- Check the token has not expired (default TTL is 24 hours)
- Do not include quotes around the token value

---

### 401 — Wrong password on login

**Symptom:** `{"success": false, "message": "Invalid email or password"}`

**Fix:** Re-register or use the exact password you registered with.

---

### 400 — Validation error on register

**Symptom:** `{"success": false, "message": "Validation failed", "data": {...}}`

**Fix:** Ensure `name` is not blank, `email` is a valid format, and `password` is at least 6 characters.

---

### 400 — Duplicate email

**Symptom:** `{"success": false, "message": "Email already registered: ..."}`

**Fix:** Use a different email address, or delete the existing row from the `users` table.

---

### 500 / DB connection refused at startup

**Symptom:** `Communications link failure` or `Access denied for user 'root'@'localhost'`

**Fixes:**
1. Confirm MySQL is running: `mysql -u root -p`
2. Confirm the password in `application.yml` matches your MySQL root password
3. Confirm the port is 3306 (default): `SHOW VARIABLES LIKE 'port';`
4. If using a non-root user, grant privileges:
   ```sql
   GRANT ALL PRIVILEGES ON ai_chat_db.* TO 'youruser'@'localhost';
   FLUSH PRIVILEGES;
   ```

---

### App starts but table is not created

**Symptom:** `Table 'ai_chat_db.users' doesn't exist`

**Fix:** Confirm `spring.jpa.hibernate.ddl-auto: update` is set in `application.yml`,
or run `schema.sql` manually.

---

## Phase 2 Fix Verification

### What was fixed
| # | Issue | Fix |
|---|-------|-----|
| 1 | `convertAndSendToUser` used numeric DB id as principal key | Now uses `senderEmail` / `receiverEmail` — the actual Principal name set by JWT interceptor |
| 2 | JPQL `LIMIT 1` is not part of the JPQL spec (fails on some providers) | Replaced with portable `findTop1By...OrderByTimestampDesc` derived query |

---

### WebSocket manual test (two-user flow)

**Prerequisites:** app running, two users registered — User A (`john@example.com`, id=1) and User B (`jane@example.com`, id=2).

#### Step 1 — Login both users, get tokens
```
POST /api/auth/login  { "email": "john@example.com", "password": "secret123" }  → TOKEN_A
POST /api/auth/login  { "email": "jane@example.com", "password": "secret123" }  → TOKEN_B
```

#### Step 2 — Connect User A (terminal 1)
```bash
wscat -c "ws://localhost:8080/ws/websocket"
```
Send STOMP CONNECT frame:
```
CONNECT
Authorization:Bearer <TOKEN_A>
accept-version:1.2
heart-beat:0,0

^@
```
Expected: `CONNECTED` frame back.

#### Step 3 — Subscribe to private queue (User A)
```
SUBSCRIBE
id:sub-0
destination:/user/queue/messages

^@
```
Note: client subscribes to `/user/queue/messages` — Spring scopes it to the session's
principal automatically. No userId in the path.

#### Step 4 — Subscribe to presence (User A)
```
SUBSCRIBE
id:sub-1
destination:/topic/status

^@
```

#### Step 5 — Connect and subscribe User B (terminal 2)
Repeat Steps 2 and 3 using `TOKEN_B`.
User A should receive a status broadcast on `/topic/status`:
```json
{ "userId": 2, "email": "jane@example.com", "status": "ONLINE" }
```

#### Step 6 — User A sends a message to User B
```
SEND
destination:/app/chat.send
content-type:application/json

{"receiverId":2,"content":"Hello Jane!"}
^@
```

#### Step 7 — Verify delivery
- **User B** (terminal 2) receives on `/user/queue/messages`:
```json
{
  "id": 1,
  "senderId": 1, "senderName": "John Doe", "senderEmail": "john@example.com",
  "receiverId": 2, "receiverName": "Jane Doe", "receiverEmail": "jane@example.com",
  "content": "Hello Jane!",
  "messageType": "TEXT",
  "delivered": true, "read": false
}
```
- **User A** (terminal 1) receives the same payload as a sender echo on `/user/queue/messages`.

#### Step 8 — Verify status on disconnect
Close terminal 2 (User B disconnects).
User A receives on `/topic/status`:
```json
{ "userId": 2, "email": "jane@example.com", "status": "OFFLINE" }
```

#### Step 9 — Verify REST history
```
GET /api/chat/history/2
Authorization: Bearer <TOKEN_A>
```
Expected: array containing the message sent in Step 6.

#### Step 10 — Verify unauthenticated WS is rejected
Connect without a token and send CONNECT frame with no `Authorization` header.
Expected: connection closed immediately with error `Missing JWT token in WebSocket CONNECT headers`.

---

## Phase 3 Final Fix — Initial Send State

**Fix applied:** New messages are created with `delivered=false`, `deliveredAt=null`, `read=false`, `readAt=null`.

> Initial send state is undelivered/unread until receiver updates status.

### Correct message lifecycle

```
SEND (John → Jane)
  └─ delivered=false, deliveredAt=null, read=false, readAt=null

PATCH /api/chat/messages/{id}/delivered  (called by Jane)
  └─ delivered=true, deliveredAt=<now>
  └─ John receives MessageStatusEvent { eventType:"DELIVERED" } on /user/queue/status

PATCH /api/chat/messages/{id}/read  (called by Jane)
  └─ read=true, readAt=<now>  (delivered=true enforced automatically)
  └─ John receives MessageStatusEvent { eventType:"READ" } on /user/queue/status
```

### Quick manual test proving lifecycle

```
# 1. John sends a message to Jane via WebSocket
SEND /app/chat.send  {"receiverId":2,"content":"Hi!"}

# 2. Both John and Jane receive the echo on /user/queue/messages:
#    { "delivered": false, "deliveredAt": null, "read": false, "readAt": null }

# 3. Jane marks delivered
PATCH /api/chat/messages/1/delivered   Authorization: Bearer <TOKEN_B>
# Response: { "delivered": true, "deliveredAt": "...", "read": false, "readAt": null }
# John receives on /user/queue/status: { "eventType": "DELIVERED", "delivered": true }

# 4. Jane marks read
PATCH /api/chat/messages/1/read   Authorization: Bearer <TOKEN_B>
# Response: { "delivered": true, "deliveredAt": "...", "read": true, "readAt": "..." }
# John receives on /user/queue/status: { "eventType": "READ", "read": true }

# 5. Verify final state
GET /api/chat/history/2   Authorization: Bearer <TOKEN_A>
# Message shows delivered=true, read=true, both timestamps populated ✓
```

---

## Phase 4 — Media Upload & Attachments

### Upload Configuration

All keys live in `src/main/resources/application.yml` under `app.storage`:

```yaml
app:
  storage:
    upload-dir: ./uploads          # directory where files are saved on disk
    max-file-size-mb: 10           # reject files larger than this
    allowed-types:                 # accepted MIME types
      - image/jpeg
      - image/png
      - image/gif
      - image/webp
      - application/pdf
      - text/plain
      - application/zip
    base-url: http://localhost:8080/uploads  # prefix prepended to stored filename to build fileUrl
```

To change the upload directory to an absolute path:
```yaml
app:
  storage:
    upload-dir: /var/app/uploads
    base-url: http://your-domain.com/uploads
```

The directory is created automatically on startup if it does not exist.

---

### Phase 4 Step-by-Step Test Flow

#### Step 1 — Login and get token
```
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{ "email": "john@example.com", "password": "secret123" }
```
Copy `data.token` → use as `Bearer <TOKEN>` in all subsequent requests.

---

#### Step 2 — Upload a file
```
POST http://localhost:8080/api/media/upload
Authorization: Bearer <TOKEN>
Content-Type: multipart/form-data

form-data key: file   value: <select any .jpg / .png / .pdf>
```

Expected — `201 Created`:
```json
{
  "success": true,
  "message": "File uploaded successfully",
  "data": {
    "fileName": "3f7a1b2c-uuid.jpg",
    "originalName": "photo.jpg",
    "contentType": "image/jpeg",
    "size": 204800,
    "fileUrl": "http://localhost:8080/uploads/3f7a1b2c-uuid.jpg"
  }
}
```
Copy `data.fileUrl` for the next step.

---

#### Step 3 — Send a media message via WebSocket

Connect with wscat and authenticate (see Phase 2 section for full CONNECT flow), then send:

```
SEND
destination:/app/chat.send
content-type:application/json

{"receiverId":2,"mediaUrl":"http://localhost:8080/uploads/3f7a1b2c-uuid.jpg","mediaType":"IMAGE"}
^@
```

Text + media combined:
```
SEND
destination:/app/chat.send
content-type:application/json

{"receiverId":2,"content":"Check this out!","mediaUrl":"http://localhost:8080/uploads/3f7a1b2c-uuid.jpg","mediaType":"IMAGE"}
^@
```

---

#### Step 4 — Verify receiver gets realtime message

Jane (receiver) receives on `/user/queue/messages`:
```json
{
  "id": 5,
  "senderId": 1, "senderEmail": "john@example.com",
  "receiverId": 2, "receiverEmail": "jane@example.com",
  "content": null,
  "messageType": "TEXT",
  "mediaUrl": "http://localhost:8080/uploads/3f7a1b2c-uuid.jpg",
  "mediaType": "IMAGE",
  "delivered": false,
  "read": false
}
```

---

#### Step 5 — Verify history contains media fields
```
GET http://localhost:8080/api/chat/history/2
Authorization: Bearer <TOKEN>
```

Expected — media message in array:
```json
{
  "id": 5,
  "content": null,
  "mediaUrl": "http://localhost:8080/uploads/3f7a1b2c-uuid.jpg",
  "mediaType": "IMAGE",
  "delivered": false,
  "read": false
}
```
Text-only messages show `"mediaUrl": null, "mediaType": null`.

---

#### Step 6 — Verify direct file access (no auth required)
```
GET http://localhost:8080/uploads/3f7a1b2c-uuid.jpg
```
Expected — `200 OK` with binary file content.

---

### Expected Validation Errors

| Scenario | Expected |
|---|---|
| Upload with no file / empty file | `400` — `"File must not be empty"` |
| Upload unsupported MIME type (e.g. `.exe`) | `400` — `"File type 'application/x-msdownload' is not allowed..."` |
| Upload file exceeding max size | `400` — `"File size X MB exceeds limit of 10 MB"` |
| Upload without JWT token | `401` |
| Send WS message with no `content` and no `mediaUrl` | `400` — `"Message must have content or a media attachment"` |
| Send WS message with `mediaUrl` but no `mediaType` | `400` — `"mediaType is required when mediaUrl is provided (IMAGE or FILE)"` |
| Send WS message with invalid `mediaType` value | `400` — `"Invalid mediaType 'VIDEO'. Use IMAGE or FILE"` |

---

## Phase 5 — AI Smart Reply Suggestions

### Configuration

All keys live under `app.ai` in `application.yml`:

```yaml
app:
  ai:
    enabled: true                        # false = always return fallback, no API calls
    provider: openai-compatible          # label shown in response metadata
    base-url: https://api.openai.com     # any OpenAI-compatible endpoint
    api-key: ${AI_API_KEY:demo-key}      # set env var AI_API_KEY — never hardcode
    model: gpt-3.5-turbo                 # any model the provider supports
    timeout-ms: 5000                     # ms before falling back to static suggestions
```

Spring AI auto-config mirrors these values:
```yaml
spring:
  ai:
    openai:
      api-key: ${AI_API_KEY:demo-key}
      base-url: ${app.ai.base-url:https://api.openai.com}
      chat:
        options:
          model: ${app.ai.model:gpt-3.5-turbo}
          temperature: 0.7
```

### Environment Variables

| Variable | Purpose | Example |
|---|---|---|
| `AI_API_KEY` | API key for the AI provider | `sk-...` |

Set before running:
```bash
# Linux / macOS
export AI_API_KEY=sk-your-key-here
mvn spring-boot:run

# Windows CMD
set AI_API_KEY=sk-your-key-here
mvn spring-boot:run

# Windows PowerShell
$env:AI_API_KEY="sk-your-key-here"
mvn spring-boot:run
```

To use a free/local OpenAI-compatible provider (e.g. Ollama, LM Studio):
```yaml
app:
  ai:
    base-url: http://localhost:11434    # Ollama default
    model: llama3
    api-key: ollama                     # Ollama ignores the key
```

---

### API Reference

#### POST /api/ai/suggestions
JWT required.

**Request:**
```json
{
  "message": "Are you free this evening?",
  "context": "John: Hey!\nJane: Hi, what's up?",
  "language": "en"
}
```

| Field | Required | Constraints | Description |
|---|---|---|---|
| `message` | Yes | 1–500 chars | The message to reply to |
| `context` | No | max 1000 chars | Recent chat lines for context |
| `language` | No | default `"en"` | BCP-47 language tag |

**Response — AI provider active (200):**
```json
{
  "success": true,
  "message": "Suggestions generated",
  "data": {
    "suggestions": ["Yes, I'm free!", "Sure, what time?", "Let me check my schedule."],
    "source": "ai",
    "model": "gpt-3.5-turbo",
    "provider": "openai-compatible"
  }
}
```

**Response — fallback (200):**
```json
{
  "success": true,
  "message": "Suggestions generated",
  "data": {
    "suggestions": ["Sure, sounds good!", "Thanks for letting me know.", "Got it, I'll check that out."],
    "source": "fallback",
    "model": null,
    "provider": "openai-compatible"
  }
}
```

**Validation error (400):**
```json
{
  "success": false,
  "message": "Validation failed",
  "data": { "message": "message must not be blank" }
}
```

---

### Fallback Behavior

The endpoint **always returns 200** with exactly 3 suggestions. Fallback is triggered when:

| Trigger | Behavior |
|---|---|
| `app.ai.enabled: false` | Immediate fallback, no HTTP call made |
| Provider unreachable / timeout | Fallback after timeout-ms |
| Rate limit / 429 from provider | Fallback |
| Invalid API key / 401 from provider | Fallback |
| Model returns malformed JSON | Partial parse + pad with fallback items |
| Model returns fewer than 3 items | Pad remaining slots with fallback items |

The `source` field in the response tells the client which path was taken:
- `"source": "ai"` — live provider response
- `"source": "fallback"` — static defaults used

The API key is **never logged**. Only the error class and message are logged at WARN level.

---

## Phase 6 — Language Translation (Hindi ↔ English)

### Configuration

All keys live under `app.translation` in `application.yml`:

```yaml
app:
  translation:
    enabled: true                          # false = always return original text (fallback)
    provider: libretranslate               # libretranslate | google | custom
    base-url: https://libretranslate.com   # any LibreTranslate-compatible endpoint
    api-key: ${TRANSLATE_API_KEY:}         # optional — set env var TRANSLATE_API_KEY
    timeout-ms: 5000                       # ms before falling back
    fallback-enabled: true                 # return original text on provider failure
    supported-languages:
      - en
      - hi
      - auto                               # auto = provider detects source language
```

### Environment Variables

| Variable | Purpose | Required |
|---|---|---|
| `TRANSLATE_API_KEY` | API key for the translation provider | No (some instances are keyless) |

```bash
# Linux / macOS
export TRANSLATE_API_KEY=your-key-here
mvn spring-boot:run

# Windows CMD
set TRANSLATE_API_KEY=your-key-here
mvn spring-boot:run
```

### Using a Free Local LibreTranslate Instance

```bash
# Run LibreTranslate locally via Docker (no API key needed)
docker run -ti --rm -p 5000:5000 libretranslate/libretranslate
```

Then update `application.yml`:
```yaml
app:
  translation:
    base-url: http://localhost:5000
    api-key:                               # leave blank for local instance
```

---

### API Reference

#### POST /api/translation/translate
JWT required.

**Request:**
```json
{
  "text": "Hello, how are you?",
  "sourceLang": "en",
  "targetLang": "hi"
}
```

| Field | Required | Constraints | Notes |
|---|---|---|---|
| `text` | Yes | 1–1000 chars | Text to translate |
| `sourceLang` | Yes | `en`, `hi`, `auto` | `auto` = provider detects |
| `targetLang` | Yes | `en`, `hi` | Cannot be `auto` |

**Response — provider active (200):**
```json
{
  "success": true,
  "message": "Translation complete",
  "data": {
    "originalText": "Hello, how are you?",
    "translatedText": "नमस्ते, आप कैसे हैं?",
    "sourceLangDetected": "en",
    "targetLang": "hi",
    "source": "provider",
    "provider": "libretranslate"
  }
}
```

**Response — fallback (200):**
```json
{
  "success": true,
  "message": "Translation complete",
  "data": {
    "originalText": "Hello, how are you?",
    "translatedText": "Hello, how are you?",
    "sourceLangDetected": "en",
    "targetLang": "hi",
    "source": "fallback",
    "provider": "libretranslate"
  }
}
```

**Validation error (400):**
```json
{ "success": false, "message": "Unsupported targetLang 'fr'. Supported: [en, hi, auto]" }
```

---

#### POST /api/translation/message-preview
JWT required. Convenience endpoint — auto-detects source, returns translated text only.

**Request:**
```json
{ "text": "See you tomorrow!", "targetLang": "hi" }
```

**Response (200):**
```json
{
  "success": true,
  "message": "Preview ready",
  "data": {
    "translatedText": "कल मिलते हैं!",
    "source": "provider"
  }
}
```

---

### Validation Rules

| Rule | HTTP |
|---|---|
| `text` blank or missing | 400 |
| `text` > 1000 chars | 400 |
| `sourceLang` or `targetLang` missing | 400 |
| Language code not in supported list | 400 |
| `targetLang` = `auto` | 400 |
| No JWT token | 401 |

### Fallback Behavior

The endpoint **always returns 200**. Fallback is triggered when:

| Trigger | Behavior |
|---|---|
| `app.translation.enabled: false` | Immediate fallback, no HTTP call |
| `sourceLang == targetLang` | Immediate fallback, text returned unchanged |
| Provider timeout | Fallback after `timeout-ms` |
| Provider HTTP error (4xx/5xx) | Fallback if `fallback-enabled: true` |
| Network unreachable | Fallback |

The `source` field tells the client which path was taken:
- `"source": "provider"` — live translation
- `"source": "fallback"` — original text returned unchanged

The API key is **never logged**. Only sanitized error messages are written at WARN level.

---

## Phase 7 - Tic-Tac-Toe (Realtime)

The game module is WebSocket-first and uses in-memory session state.

### WebSocket Endpoints

Client sends actions to:
- `/app/game.create`
- `/app/game.join`
- `/app/game.move`
- `/app/game.restart`
- `/app/game.leave`

Client subscribes to:
- `/user/queue/game` (private participant updates)
- `/user/queue/game-errors` (structured error payloads)
- `/topic/game/{gameId}` (optional observer/debug stream)

### Action Payloads

```json
{ "opponentUserId": 2 }
```

```json
{ "gameId": "GAME_ID" }
```

```json
{ "gameId": "GAME_ID", "row": 0, "col": 0 }
```

### REST Helper APIs

- `GET /api/game/{gameId}` - current game state (JWT required)
- `GET /api/game/my-active` - active games for current user (JWT required)

### Rules Enforced

- Only participants can join/move/restart/leave.
- Only current-turn player can move.
- Occupied cells and out-of-range moves are rejected.
- Win/draw is detected automatically.
- Leave action sets status to `CANCELLED`.
