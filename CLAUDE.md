# Abito monorepo

## Layout
- `api/`: NestJS + Prisma API (deployed on Vercel, Root Directory `api`)
- `android/`: Kotlin / Compose Android app
- `web/`: planned Next.js app (not created yet)

Each project has its own agent instructions, which take priority within that folder:
- `api/CLAUDE.md` and `api/AGENTS.md`
- `android/CLAUDE.md`

## Commands (run from the repo root)
- `just dev`: Postgres + API in watch mode
- `just api <script>`: any npm script in `api/`, e.g. `just api test`
- `just openapi`: re-export `api/openapi.json`
- `just android-build`, `just android-test`, `just android-install-preview`

## API contract
`api/openapi.json` is the contract between the API and the clients. Whenever controllers or DTOs change, regenerate it with `just openapi` and commit it alongside the change.

## Conventions
- Branch prefixes: `api/`, `android/`, `web/`, `infra/` (e.g. `api/feat/goal-archiving`).
- Keep each commit to one project where possible.
- Tags: `api/vX.Y.Z`, `android/vX.Y.Z`.
