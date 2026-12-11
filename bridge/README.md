# WA Toolkit — Node.js Baileys Web Hub & Smart Error Bridge

> **Account Safety Notice:** `@whiskeysockets/baileys` uses an unofficial WhatsApp Web socket client. Automated or abusive usage may trigger temporary restrictions or bans on your WhatsApp account. Built-in rate limiting, per-number pairing locks, backoff reconnects, and daily send caps help lower risk; use strictly for personal companion workflows on your own linked device.

## 1. Environment & Setup

Copy `.env.example` to `.env` inside `/bridge` (never commit `.env` or real secrets):

```bash
cd bridge
cp .env.example .env
npm install
```

Environment variables (all read cleanly from `process.env`):
- `PORT` (default `3000`)
- `BRIDGE_TOKEN` — strong shared secret used as `Authorization: Bearer <token>` from WA Toolkit
- `MONGODB_URI` — optional MongoDB connection string for `Session` creds backup/restore (if unset or unreachable, automatically uses `./auth_info` and logs a `DATABASE` notice)
- `OWNER_JID` — optional JID for owner-scoped plugins (`./plugins/`)
- `DAILY_SEND_CAP` (default `40`), `MIN_SEND_DELAY_MS` (default `4000`)
- `PAIR_TIMEOUT_MS` (default `22000`), `MAX_RECONNECT_ATTEMPTS` (default `6`), `ERROR_DEDUP_WINDOW_MS` (default `15000`)

Start the bridge:

```bash
npm start
# or: npm run pair
```

## 2. Smart Error Handling System (`src/errorSystem.js`)

- **Normalized Classification:** Errors are automatically categorized into `NETWORK`, `PAIRING_AUTH`, `RATE_LIMIT`, `DATABASE`, or `PLUGIN_EXECUTION` with severity (`INFO`, `WARN`, `ERROR`, `CRITICAL`), structured `errorCode`, actionable `userMessage`, and `retryAfterMs`.
- **Log Deduplication & Secret Redaction:** Repeated disconnects or failures within `ERROR_DEDUP_WINDOW_MS` increment an occurrence counter instead of flooding logs. MongoDB URIs and Bearer tokens are stripped before returning health summaries or HTTP errors.
- **Race-Free Pairing & Backoff Recovery:** Concurrent pairing calls for the same phone/session are blocked cleanly (`409 PAIR_IN_PROGRESS`), HTTP handlers guarantee a single response (`createSingleResponder`), transient closes use exponential backoff with jitter capped at `MAX_RECONNECT_ATTEMPTS`, and `DisconnectReason.loggedOut` runs `cleanupSession(...)` to wipe stale auth/DB state.
- **Async Plugin Isolation:** Plugins inside `./plugins/` are dispatched for `body`, `text`, `image`, `photo`, and `sticker` inside `try/catch` blocks so a failing command never drops the live session.

## 3. Linking & API Endpoints

- `GET /health` & `GET /api/health` — Uptime, socket state, active sessions, DB status (`disabled` | `connected` | `disconnected` | `error`), reconnect attempts, daily send cap, and sanitized `recentErrors` / `lastError`.
- `GET /pair?number=94771234567` — Race-safe pairing request (Bearer header or `?token=...`).
- `POST /api/auth/pairing-code` — JSON pairing request used by WA Toolkit (`{ phoneNumber, resetSession }`).
- `POST /api/auth/reset` — Cleans session timers, auth files, and DB entry, then starts fresh pairing.
- `GET /api/errors/recent` & `POST /api/errors/clear` — Inspect or clear deduplicated error buffer.
- `GET /api/session/events` — Server-Sent Events (`status`, `pairing_code`, `view_once`, `message_edited`, `message_deleted`, `error_event`).
- `POST /api/session/send` — Rate-limited send enforcing `MIN_SEND_DELAY_MS` and `DAILY_SEND_CAP`.
- `GET /api/view-once/recent` & `POST /api/view-once/extract` — View-Once media decryption via `downloadContentFromMessage`.

## 4. Testing

Run the Smart Error Handling test suite with zero external dependencies required:

```bash
cd bridge
npm test
```
