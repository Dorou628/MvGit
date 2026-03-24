# MvGit

`MvGit` is a two-part project:

- `backend/`: a lightweight API service that fetches GitHub Trending, enriches repository data, generates Chinese summaries with DeepSeek, and stores 30 days of snapshots.
- `android-app/`: an Android client that syncs daily snapshots, caches them locally, shows today's top projects, and keeps a 30-day history.

## Backend quick start

1. Copy `backend/.env.example` to `backend/.env`.
2. Fill in the DeepSeek / GitHub API keys you want to use.
3. Run:

```bash
cd backend
npm install
npm run dev
```

The backend exposes:

- `GET /api/v1/daily`
- `GET /api/v1/history`
- `GET /api/internal/refresh`

## Android app quick start

1. Open `android-app/` in Android Studio.
2. Set `BACKEND_BASE_URL` in `android-app/local.properties` if needed.
3. Build and run the `app` module.

## Notes

- The backend persists snapshots in `backend/data/` for local development.
- `backend/vercel.json` includes a daily cron entry for `08:30 Asia/Shanghai` (`00:30 UTC`) if you deploy the backend separately on Vercel.
- The Android app assumes the backend is already deployed and reachable over HTTPS in production.
