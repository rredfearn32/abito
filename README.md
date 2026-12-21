# Abito

Abito is a habit and streak tracker: set goals, start streaks, and see how long you've kept them going. This monorepo holds the backend API and the client apps.

## Layout

| Folder | What it is |
|---|---|
| `api/` | NestJS 11 API with Prisma 6 and Postgres 15, deployed on Vercel |
| `android/` | Android app in Kotlin with Jetpack Compose, Hilt and Retrofit |
| `web/` | Planned Next.js web app (not created yet) |

## Commands

Commands are run with [`just`](https://github.com/casey/just) from the repo root:

| Command | What it does |
|---|---|
| `just dev` | Start Postgres (Docker) and the API in watch mode |
| `just api <script>` | Run any npm script in `api/`, e.g. `just api test` |
| `just openapi` | Re-export `api/openapi.json` from the Nest app |
| `just android-build` | Build a debug APK |
| `just android-test` | Run Android unit tests |
| `just android-install-preview` | Install the preview build (production API) on a connected phone |

## Local setup

1. Install Docker, Node (version in `api/.node-version`) and `just`.
2. Copy `api/.env.example` to `api/.env` and fill in the values.
3. `cd api && npm ci && npx prisma generate`
4. `just dev`

For Android, open `android/` in Android Studio.

## Releases

Each project is versioned on its own with prefixed tags on `main`:

```sh
git tag api/vX.Y.Z        # or android/vX.Y.Z (matches versionName)
git push origin <tag>
```
