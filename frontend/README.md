# AI Chat Frontend Core

Production-ready Vite React frontend wiring standard REST and WebSockets natively together dynamically alongside Tic-Tac-Toe mapping limits.

## Environment Initialization
1. Duplicate `.env.example` to `.env`.
   - `VITE_API_BASE_URL=http://localhost:8080`
   - `VITE_WS_URL=http://localhost:8080/ws`

## Execution
Ensure dependencies are prepared for the pure JSX environment:
```bash
npm install
npm run dev
```

To build for production safely tracking assets:
```bash
npm run build
```

## Features Complete
- **Full Message Serialization**: STOMP pipeline integration correctly tracking queues across sessions.
- **Message Read/Delivered state**: Real-time DB and UI state hooks updating ticks automatically instantly.
- **AES Fallbacks**: Payload fallback logic resilient to local token corruption or DB restarts natively.
- **UX Implementations**: Smart translation previews, Smart AI generative replies, robust modal loading trackers.

## Troubleshooting
- **Cannot connect to WebSockets**: Ensure the backend Java service is securely loaded on port 8080 with CORS bypass explicitly routing origins correctly, or double-check `.env` values.
- **Missing Token or Login Lockout**: Automatically flushed via standard 401 Interceptors embedded in Axios configuration schemas inside `/src/services/apiClient.js`. Refresh or sign in again.
