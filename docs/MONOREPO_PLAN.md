# Abito Monorepo Migration Plan

Combine the two Abito repos into one new repo, `rredfearn32/abito`, keeping the full git history of both.

## For the agent picking this up

- **Read this whole file before doing anything.** Every decision below has already been made with the owner, so don't reopen them. If something in the environment contradicts this plan, stop and ask; don't improvise.
- **Find your place first.** Check the [Progress tracker](#progress-tracker), then confirm it's accurate. For example: does `github.com/rredfearn32/abito` exist? Does `~/abito-migration/` exist? What does `git -C ~/Projects/abito log --oneline -1` show?
- **Steps marked 👤 belong to the owner.** These are anything needing `sudo`, a web dashboard, or an action that can't be undone or is visible to others: creating, archiving or renaming GitHub repos, changing Vercel settings, deleting local folders. Give the owner the exact instructions, then wait for them to confirm.
- **Steps marked 🤖 the agent can do**, but ask before any `git push`.
- **Tick boxes in the Progress tracker** as phases finish, and record anything unexpected under [Log](#log).
- Phase 6 is separate feature work. Don't start it as part of the migration.

## Project context

Abito is a habit and streak tracker built by one developer (the owner). It has these parts:

| Project | Current local path | GitHub repo | Stack |
|---|---|---|---|
| API | `/home/robbie/Projects/abito/abito-nest-api` | `git@github.com:rredfearn32/abito-nestjs-api.git` | NestJS 11, Prisma 6, Postgres 15 (docker-compose locally), Node `v22.12.0` (`.node-version`), deployed on Vercel |
| Android app | `/home/robbie/Projects/abito/abito-android-kotlin-app` | `git@github.com:rredfearn32/abito-android-kotlin-app.git` | Kotlin 2.2, AGP 9.0.1, Compose, Hilt, Retrofit 2.9 + Gson, compileSdk 36, minSdk 29, Java target 11, package `com.example.abito` |
| Web app | none | none | Planned Next.js app. An empty placeholder folder was deleted; it will go in `web/` later. |

Note: the local folder `/home/robbie/Projects/abito` is the parent folder, **not** the API repo. It isn't a git repo itself. Don't confuse it with the GitHub repo name `abito-nestjs-api` (the local folder is `abito-nest-api`).

### Facts checked (2026-12-09)

- Both repos: clean working trees, no stashes, no unpushed commits, **no tags**, no `.github/` folder (so no existing CI).
- API: 99 commits. Only branch `main` (feature branches deleted 2026-12-14).
  - Tracked files include `CLAUDE.MD` (uppercase extension), `AGENTS.md`, `openapi.json` (exported spec), `vercel.json`, `docker-compose.yml`.
  - **Not tracked:** `.env` (gitignored; only `.env.example` is tracked, with keys `JWT_ACCESS_SECRET`, `JWT_REFRESH_SECRET`, `TZ`, `DATABASE_URL`), `/generated` (Prisma client output), `/dist`, `.vercel/`, `/.idea`.
  - `.vercel/project.json` locally links to Vercel project `prj_RK3ETceMgVnC9hDw4IPTvd0FXIkK`.
  - `vercel.json` defines a build command (`npx prisma migrate deploy && npm run vercel-build`), routes, and a daily cron calling `/cron/expire-start-streaks` (`0 23 * * *`).
  - `npm run start:dev` runs `docker-compose up -d` (Postgres) and then `nest start --watch`.
- Android: 37 commits. Only branch `main` (feature branches deleted 2026-12-14).
  - Tracked files include `CLAUDE.md`, `.agents/skills/*`, `.claude/skills/*` (**relative symlinks** to `../../.agents/skills/*`, which still work after moving into a subfolder), and parts of `.idea/`.
  - `local.properties` is **not** tracked.
  - `versionCode = 1`, `versionName = "1.0"`.
  - Base URL is hard-coded as `https://api.abito.dev` in `app/src/main/java/com/example/abito/di/NetworkModule.kt:43`.
- Local tools: `just` installed (`~/.cargo/bin/just`), `docker`, `node` (via fnm), Java 25.
  - **`git-filter-repo` is not installed.**
  - **`gh` (GitHub CLI) is not installed**, so GitHub setup happens in the web UI unless the owner installs it.

## Decisions (final)

| # | Decision |
|---|----------|
| 1 | One monorepo. The future web client goes in `web/` within it. |
| 2 | Keep the full history of both repos using `git filter-repo --to-subdirectory-filter`. Every commit is kept, and `git log -- api/` still shows only API history. |
| 3 | Version each project separately with prefixed tags: `api/vX.Y.Z` and `android/vX.Y.Z` (the Android tag follows `versionName`). No shared version. |
| 4 | Solo developer, so access is not split by project. |
| 5 | One issue tracker with labels `area:api`, `area:android`, `area:web`, `area:infra`, `type:bug`, `type:feature`, `type:chore`, plus one user-level GitHub Project board, "Abito". |
| 6 | `just dev` starts Postgres and the API in watch mode. Android runs from Android Studio, pointed at the local API (after Phase 6). |
| 7 | A **new** GitHub repo `rredfearn32/abito`. The old repos are **archived, not deleted**. |
| 8 | Flat layout: `api/`, `android/`, later `web/`. No `apps/` or `packages/` folders. |
| 9 | Only `main` comes across. The owner deleted all feature branches from both old repos before the migration. |
| 10 | A root `justfile` runs commands. No npm workspaces or Turborepo until `web/` exists and shares dependencies with `api/`. |
| 11 | Each project keeps its own `.gitignore`, `CLAUDE.md`, `.claude/`, `.agents/` and `.idea/` as they are. A short root `CLAUDE.md` describes the layout. |
| 12 | The **existing** Vercel project is reconnected to the new repo with Root Directory `api` and an ignored-build step. Don't create a new Vercel project; that would lose the environment variables, domain and cron. |
| 13 | The migration runs on fresh mirror clones in `~/abito-migration/`. The current local folders stay untouched as a backup until the new repo has been checked. |
| 14 | One GitHub Actions workflow per project, triggered by `paths:` filters. |
| 15 | The Kotlin client is generated by openapi-generator (`kotlin` generator, `jvm-retrofit2` library, `gson`, coroutines) **at build time** by its Gradle plugin, from the committed `api/openapi.json`. Generated code is not committed. CI fails if `api/openapi.json` doesn't match the Nest code. |
| 16 | The generated client replaces `AbitoApi.kt` and the hand-written DTOs. `AbitoRepositoryImpl` converts generated DTOs into domain models, and generated types never appear outside `data/`. |
| 17 | The base URL moves to `BuildConfig`. Debug builds use `http://10.0.2.2:3000` (the emulator's address for the host machine), overridable via `local.properties`. Release builds use `https://api.abito.dev`. |
| 18 | The migration (Phases 0–5) only moves files. Client generation (Phase 6) is a separate branch done afterwards. |

## Progress tracker

- [x] Phase 0: Prepare
- [x] Phase 1: Rewrite histories into subfolders
- [x] Phase 2: Merge into the monorepo and push
- [x] Phase 3: Check the new repo (see Log for findings; fixes in Phase 3b)
- [x] Phase 3b: Post-migration fixes
- [x] Phase 4: Reconnect Vercel, retire old repos, swap local folders
- [x] Phase 5: GitHub labels, Project board and CI
- [x] Phase 6: Generated Kotlin client (separate feature branch)

---

## Phase 0: Prepare

1. 👤 Install filter-repo: `sudo dnf install git-filter-repo` (or `pipx install git-filter-repo`). Check with `git filter-repo --version`.
2. 👤 Freeze the old repos: no pushes to `abito-nestjs-api` or `abito-android-kotlin-app` from now until Phase 4 is done.
3. 🤖 Check again that nothing is unpushed, in both old local folders:
   ```sh
   git status --short
   git log --branches --not --remotes --oneline
   git stash list
   ```
   All three should print nothing.
4. 👤 On github.com, create an **empty**, private repo `rredfearn32/abito`. Don't add a README, `.gitignore` or license.

## Phase 1: Rewrite each history into its subfolder 🤖

filter-repo only runs on fresh clones, so never run it inside the old local folders.

```sh
mkdir -p ~/abito-migration && cd ~/abito-migration

# API → api/
git clone --mirror git@github.com:rredfearn32/abito-nestjs-api.git api-src.git
git -C api-src.git filter-repo --to-subdirectory-filter api

# Android → android/
git clone --mirror git@github.com:rredfearn32/abito-android-kotlin-app.git android-src.git
git -C android-src.git filter-repo --to-subdirectory-filter android
```

filter-repo removes the `origin` remote from each mirror. That's expected, and it means the rewritten mirrors can't be pushed back to the old repos by accident.

**Check:**
- `git -C api-src.git log --stat -3 main` shows paths under `api/` only.
- `git -C android-src.git log --stat -3 main` shows paths under `android/` only.
- `git -C api-src.git branch` and `git -C android-src.git branch` each list only `main`. If any other branch appears, stop and ask the owner.
- The mirrors may also contain `refs/pull/*` from GitHub. Ignore them: Phase 2 only fetches branches.

## Phase 2: Merge into the monorepo 🤖

```sh
cd ~/abito-migration
git init -b main abito && cd abito
git commit --allow-empty -m "chore: initialize abito monorepo"

git remote add api-src ../api-src.git
git remote add android-src ../android-src.git
git fetch api-src
git fetch android-src

git merge --allow-unrelated-histories --no-edit -m "chore: import abito-nestjs-api history into api/" api-src/main
git merge --allow-unrelated-histories --no-edit -m "chore: import abito-android-kotlin-app history into android/" android-src/main

git remote remove api-src
git remote remove android-src
```

Neither merge should conflict, because the two histories touch different folders. If one does conflict, stop: the rewrite in Phase 1 went wrong.

### Root scaffolding (one commit)

Create these files at the repo root:

**`.gitignore`**
```gitignore
/.idea/
```

**`justfile`**
```just
default:
    @just --list

# Postgres (docker) + API in watch mode
dev:
    cd api && npm run start:dev

# Run any npm script in api/, e.g. `just api test`
api *args:
    cd api && npm run {{args}}

# Re-export api/openapi.json from the Nest app
openapi:
    cd api && npm run export:openapi

android-build:
    cd android && ./gradlew assembleDebug

android-test:
    cd android && ./gradlew test
```

**`README.md`**: one paragraph on what Abito is, then:
- a table of the folders (`api/`, `android/`, `web/` planned) with one line on each stack
- the `just` commands
- local setup: copy `api/.env.example` to `api/.env` and fill it in; Docker is required
- tags: `git tag api/vX.Y.Z` or `git tag android/vX.Y.Z` on `main`, then `git push origin <tag>`

**`CLAUDE.md`**: under 30 lines covering:
- the folder layout
- that each project has its own `CLAUDE.md` (the API's is named `CLAUDE.MD`; see the open questions) and `AGENTS.md`, which take priority within that folder
- the `just` commands
- that `api/openapi.json` is the API contract between the projects and must be regenerated with `just openapi` whenever controllers or DTOs change
- commit and branch conventions: branch prefixes `api/`, `android/`, `web/`, `infra/`

Then commit and push:
```sh
git add -A && git commit -m "chore: add monorepo root scaffolding"
git remote add origin git@github.com:rredfearn32/abito.git
# 👤 get the owner's approval before pushing
git push -u origin main
```

## Phase 3: Check the new repo 🤖

Run these in `~/abito-migration/abito`:

- [ ] `git log --oneline -- api/ | wc -l` shows 99. (A few more is fine; fewer is not.)
- [ ] `git log --oneline -- android/ | wc -l` shows 37.
- [ ] `git log --follow --oneline api/src/main.ts | tail -1` is the API's original first commit. Compare it with `git -C /home/robbie/Projects/abito/abito-nest-api log --oneline --reverse | head -1`. The hashes will differ but the messages should match.
- [ ] `find android/.claude -type l -exec test ! -e {} \; -print` prints nothing, which means no broken symlinks.
- [ ] Copy `/home/robbie/Projects/abito/abito-nest-api/.env` to `api/.env`. Then run `cd api && npm ci && npx prisma generate`, and `just dev`. The API starts on port 3000 and Postgres is up. Stop it, then run `just api test`, which should pass.
- [ ] Copy `/home/robbie/Projects/abito/abito-android-kotlin-app/local.properties` to `android/local.properties`, then run `just android-build`, which should succeed.

## Phase 3b: Post-migration fixes 🤖

These come from the Phase 3 checks and the open questions; the owner decided them on 2026-12-15 (see Log). Do them in `~/abito-migration/abito` after the Phase 2 push, as **one commit per item** on `main`, and ask before pushing.

1. **Stub API test.** Add `api/src/app.spec.ts` containing one Jest test that simply passes (e.g. `expect(true).toBe(true)`), so `npm test` stops failing with "No tests found". Check: `just api test` passes.
   Commit: `test(api): add placeholder spec so jest has a test to run`
2. **`docker compose`.** In `api/package.json`, change the `docker:up`, `docker:down` and `docker:restart` scripts from `docker-compose` to `docker compose`. Check: `just dev` starts Postgres and the API; then stop both (`Ctrl-C`, then `cd api && npm run docker:down`).
   Commit: `chore(api): use docker compose v2 in npm scripts`
3. **Delete the old local Postgres data.** The new folder name means local dev now uses the volume `api_postgres-data`. Delete the old one: run `docker volume ls` and confirm the old volume's name (expected `abito-nest-api_postgres-data`); make sure no container uses it, then `docker volume rm <name>`. Don't touch `api_postgres-data`. No commit.
4. **Rename the API's agent file.** `git mv api/CLAUDE.MD api/CLAUDE.md`, then update the reference in the root `CLAUDE.md` (it currently says `api/CLAUDE.MD` with an uppercase-extension note).
   Commit: `chore(api): rename CLAUDE.MD to CLAUDE.md so Claude Code loads it`
5. ~~**`TASKS.md`.**~~ **Dropped by the owner on 2026-12-15; not done.** Add `TASKS.md` at the repo root as a list of outstanding work. First entry: change the Android `applicationId` (and namespace/package) from `com.example.abito` before the first Google Play release, because Play rejects `com.example.*`. The ID stays as it is for now.
   Commit: `docs: add TASKS.md with outstanding applicationId change`

## Phase 4: Reconnect Vercel and retire the old repos

1. 👤 On Vercel, open project `prj_RK3ETceMgVnC9hDw4IPTvd0FXIkK` (the API), then go to **Settings → Git**. Disconnect `abito-nestjs-api` and connect `rredfearn32/abito`.
2. 👤 Under **Settings → Build & Deployment**, set **Root Directory** to `api`. `vercel.json` lives there, so the build command, routes and cron carry over unchanged.
3. 👤 Under the same settings, set **Ignored Build Step** to the custom command `git diff --quiet HEAD^ HEAD -- .`. It runs from the Root Directory, so `.` means `api/`.
4. 🤖 Push a trivial change under `api/` (for example a README tweak) and have the owner confirm on Vercel:
   - the deploy succeeds
   - the cron `/cron/expire-start-streaks` is still listed
   - the production URL `https://api.abito.dev` responds

   Then push a change that only touches `android/` and confirm Vercel **skipped** that deploy.
5. 👤 In each old GitHub repo, replace the README with `Moved to https://github.com/rredfearn32/abito` and push it (this is the one allowed push after the freeze). Then **Settings → Archive this repository**.
6. Swap the local folders:
   - 🤖 Clone the new repo: `git clone git@github.com:rredfearn32/abito.git ~/Projects/abito-new`.
   - 🤖 Copy into the clone: `api/.env`, `api/.vercel/`, `android/local.properties`, and this plan (`/home/robbie/Projects/abito/MONOREPO_PLAN.md` → `~/Projects/abito-new/docs/MONOREPO_PLAN.md`).
   - 🤖 Commit the plan.
   - 👤 After a final check, delete `/home/robbie/Projects/abito` and rename `~/Projects/abito-new` to `~/Projects/abito`.
   - 🤖 Delete `~/abito-migration/` only once the owner confirms.
   - Claude Code memory for this project is stored under the path `/home/robbie/Projects/abito`, so it carries over automatically when the folder name matches.

## Phase 5: GitHub setup

1. 👤 or 🤖 (needs `gh`) Labels: delete the default labels nobody will use, and create the labels listed in decision 5.
2. 👤 Create a user-level Project "Abito" (Board view), link it to `rredfearn32/abito`, and group by the `area:*` labels.
3. 🤖 `.github/workflows/api.yml`:
   - Triggers on `pull_request` and on `push` to `main`, with `paths: ['api/**', '.github/workflows/api.yml']`.
   - Sets `defaults.run.working-directory: api`.
   - Uses `actions/setup-node` with `node-version-file: api/.node-version` and npm cache keyed on `api/package-lock.json`.
   - Steps:
     1. `npm ci`
     2. `npx prisma generate`
     3. `npm run lint -- --no-fix`. The `lint` script passes `--fix`, so check that this actually stops it changing files; if not, run eslint directly without `--fix`.
     4. `npm test`
     5. `npm run build`
     6. Spec check: `npm run export:openapi && git diff --exit-code openapi.json`
   - **About the spec check:** `export-openapi.ts` calls `NestFactory.create(AppModule)` but never `app.init()` or `listen()`. `PrismaService.$connect()` lives in `onModuleInit`, so it probably doesn't run, and **no database should be needed**. Some modules may still read env vars while starting up, so set placeholder env vars matching the keys in `api/.env.example` (`DATABASE_URL=postgresql://x:x@localhost:5432/x`, dummy JWT secrets, `TZ=UTC`). Check locally first by stopping Docker and running `just openapi`. If it does need a database, add a `postgres:15` service container to the job.
4. 🤖 `.github/workflows/android.yml`:
   - Triggers on `paths: ['android/**', 'api/openapi.json', '.github/workflows/android.yml']`.
   - Sets `defaults.run.working-directory: android`.
   - Uses `actions/setup-java` with Temurin **17** (the minimum to run AGP 9; the project targets Java 11 bytecode) and `gradle/actions/setup-gradle`.
   - Steps: `./gradlew assembleDebug testDebugUnitTest`. GitHub runners provide the Android SDK through `ANDROID_HOME`, so no `local.properties` is needed.
5. 🤖 Open the workflows as a PR, check both run, and that a PR touching only one project triggers only its own workflow.

---

## Phase 6 (separate work): Generated Kotlin client 🤖

Do this on branch `android/feat/generated-client`, after Phases 0–5 are done.

**Files involved today** (all under `android/app/src/main/java/com/example/abito/`):
- `data/remote/AbitoApi.kt`: the hand-written Retrofit interface with 10 endpoints:
  - auth: `POST /auth/register`, `POST /auth/login`, `POST /auth/refresh`
  - goals: `GET /goals`, `POST /goals`, `GET /goals/{goalId}`, `DELETE /goals/{goalId}`
  - streaks: `POST /goals/{goalId}/streaks`, `PATCH /goals/{goalId}/streaks/{streakId}`, `DELETE /goals/{goalId}/streaks/{streakId}`
- `data/remote/auth/`: `RegisterRequestDto`, `LoginRequestDto`, `RefreshRequestDto`, `AuthResponseDto`
- `data/remote/goal/`: `GoalDto`, `CreateGoalRequestDto`, `CreateGoalResponseDto`, `GetAllGoalsResponseDto`, `DeleteGoalResponseDto`
- `data/remote/streak/`: `StreakDto`
- `data/repository/AbitoRepositoryImpl.kt`: uses the above
- `di/NetworkModule.kt`: builds OkHttp and Retrofit, base URL at line 43

**Steps:**

1. **Check spec quality first.** In `api/openapi.json`, every endpoint above must have a named request and response schema with typed properties. Where it doesn't, add `@ApiProperty()` to the Nest DTOs and `@ApiOkResponse({ type: X })` / `@ApiCreatedResponse({ type: X })` to the controllers, then run `just openapi`. Commit those API changes first, on their own (`area:api`).
2. **Gradle plugin.** Add `org.openapi.generator` to `android/gradle/libs.versions.toml` (use the latest 7.x release and check the version exists). Apply it in `app/build.gradle.kts`:
   ```kotlin
   openApiGenerate {
       generatorName.set("kotlin")
       inputSpec.set(rootProject.file("../api/openapi.json").path)
       outputDir.set(layout.buildDirectory.dir("generated/openapi").get().asFile.path)
       apiPackage.set("com.example.abito.data.remote.generated.api")
       modelPackage.set("com.example.abito.data.remote.generated.model")
       configOptions.set(mapOf(
           "library" to "jvm-retrofit2",
           "serializationLibrary" to "gson",
           "useCoroutines" to "true",
       ))
   }
   tasks.named("preBuild") { dependsOn("openApiGenerate") }
   ```
   Add `build/generated/openapi/src/main/kotlin` as a main source folder. AGP 9 has built-in Kotlin support and changed the source-set APIs, so use whichever API AGP 9 accepts and check by compiling. Add any runtime dependencies the generated code needs; the compile errors will name them. `build/` is already gitignored.
3. **Wiring.** In `NetworkModule`, provide the generated API interfaces from the existing `Retrofit` instance (`retrofit.create(XApi::class.java)`). Don't use the generated `ApiClient` or `infrastructure` setup classes, because Hilt already provides OkHttp and Retrofit. Keep the existing auth and token-refresh interceptors.
4. **Replace the hand-written layer.** Delete `AbitoApi.kt` and the DTO files listed above. Update `AbitoRepositoryImpl` to call the generated interfaces and convert generated models into the existing domain models. Generated types must not be imported anywhere outside `data/`.
5. **Base URL.**
   - Turn on `buildFeatures { buildConfig = true }`.
   - Debug builds: `buildConfigField("String", "API_BASE_URL", "\"$url\"")`, where `url` is `abito.apiBaseUrl` from `local.properties`, defaulting to `http://10.0.2.2:3000`. Read `local.properties` defensively, because it doesn't exist in CI.
   - Release builds: `https://api.abito.dev`.
   - `NetworkModule` reads `BuildConfig.API_BASE_URL`.
   - Add a debug-only `app/src/debug/res/xml/network_security_config.xml` that allows cleartext traffic to `10.0.2.2`, and reference it from a debug manifest overlay.
6. **Tests.** Run `just android-test`. Then, with `just dev` running, go through every flow on an emulator: register, login, token refresh (wait for the access token to expire, or shorten it in `api/.env`), and goal and streak create, edit and delete.

When `web/` is added later, use the same approach: generate a TypeScript client at build time from `../api/openapi.json` (e.g. `openapi-typescript`). That's the point to consider npm workspaces.

---

## Open questions (don't block the migration)

- ~~The API's agent file is named `CLAUDE.MD`.~~ Resolved 2026-12-15: rename to `CLAUDE.md` (Phase 3b, step 4).
- ~~The Android `applicationId` is still `com.example.abito`.~~ Resolved 2026-12-15: leave it as it is. The owner later decided against a `TASKS.md`, so this isn't tracked anywhere else.

## Log

_Record what happened in each phase here: dates, surprises, anything that differed from the plan._

- 2026-12-14: The owner deleted all feature branches (`feat/testing` in the API repo, `feat/improve-reloading` in the Android repo). `git ls-remote --heads origin` confirmed that only `main` remains in both. The plan was updated to migrate `main` only.
- 2026-12-14: Phase 1 done. filter-repo parsed 99 (API) and 37 (Android) commits; each mirror has only `main`, and every path in its history is under `api/` or `android/`.
- 2026-12-14: Phase 2 done locally in `~/abito-migration/abito`. Both merges were clean, and the root scaffolding is committed (`cd0bb16`). Not pushed yet.
- 2026-12-14: Phase 3 checks were run before the push. Commit counts are 99 and 37. The first commit messages match. There are no broken symlinks. The `api/` and `android/` trees are blob-for-blob identical to the old repos' HEADs. `just android-build` succeeds, and the API starts on :3000. Surprises:
  - **`just api test` fails**: the API has no `*.spec.ts` files, so Jest exits 1 with "No tests found". This was already true in the old repo, and it matters for Phase 5 (CI `npm test` step).
  - **`just dev` fails on this machine**: `docker:up` calls `docker-compose` (v1), which isn't installed; only the `docker compose` plugin is. The check passed by running `docker compose up -d` and `nest start` by hand. This was already true before the migration.
  - **Compose project name changed** from `abito-nest-api` to `api` (it comes from the folder name), so local dev uses a new empty volume `api_postgres-data`. The old volume still exists.
  - `android/docs/openapi.json` is an older, separate copy of the spec (853 lines vs 886). It's relevant to Phase 6.
- 2026-12-15: Owner decisions on the Phase 3 findings and open questions, to be carried out in the new Phase 3b:
  - No API tests: add a stub Jest test that simply passes.
  - `docker-compose` missing: change the npm scripts to `docker compose`.
  - Compose project/volume rename: accepted; delete the old local Postgres volume.
  - `CLAUDE.MD`: rename to `CLAUDE.md`.
  - `applicationId` `com.example.abito`: leave as is; record it as an outstanding task in a new root `TASKS.md`.

- 2026-12-15: **Phase 2 push failed.** GitHub repo `rredfearn32/abito` was created with the SHA-256 object format (`git ls-remote` advertises `object-format=sha256`). The monorepo and both source repos are SHA-1, so git refuses the push ("the receiving end does not support this repository's hash algorithm"). Nothing was pushed. `origin` is added in `~/abito-migration/abito`. Waiting for the owner.
- 2026-12-15: The owner recreated `rredfearn32/abito` as SHA-1. `main` was pushed successfully (`cd0bb16`), and `origin/main` matches local `HEAD`.
- 2026-12-15: Phase 3b done locally as four commits on `main` (`4ebfb90`, `fc1db85`, `b2bcd67`, `5f76252`); not pushed yet. `just api test` passes (1 test). `just dev` starts Postgres and the API. Notes:
  - **Step 3 had nothing to delete.** `docker volume ls` shows only `api_postgres-data` (the new volume); no `abito-nest-api_postgres-data` volume exists anywhere, so there was no old local data. Nothing was removed.
  - **Existing bug: `just dev` can't find `dist/main` on a second run.** `nest-cli.json` sets `deleteOutDir: true` and `tsconfig.json` sets `incremental: true`. Nest deletes `dist/`, but the leftover `api/tsconfig.build.tsbuildinfo` makes tsc think nothing has changed, so nothing is written and the API fails with `Cannot find module .../dist/main`. The old repo has the same stale file. Workaround: `rm api/tsconfig.build.tsbuildinfo`. A permanent fix (e.g. `"tsBuildInfoFile": "./dist/tsconfig.build.tsbuildinfo"` in `api/tsconfig.build.json`, so it is deleted along with `dist/`) needs the owner's decision.
- 2026-12-15: The owner dropped the `TASKS.md` commit (Phase 3b step 5) and pushed the other three commits themselves. `origin/main` is now `b2bcd67`, matching local `main`. Phase 3b is complete. Next up is Phase 4.

- 2026-12-15: Phase 4 steps 1–3 done by the owner (Vercel reconnected to `rredfearn32/abito`, Root Directory `api`, ignored build step set). Step 4: pushed `3f042c4` (touches `api/README.md` only; should deploy), then `4a54643` (adds `android/README.md` only; should be skipped). Waiting for the owner to confirm both on Vercel.
- 2026-12-15: Owner confirmed on Vercel: `3f042c4` deployed successfully from the new repo, and the cron `/cron/expire-start-streaks` is still listed. The android-only skip (`4a54643`) is still unconfirmed.
- 2026-12-15: Phase 4 step 4 done. The owner found no Vercel deployment at all for the android-only `4a54643` (none built, none listed), so the API wasn't rebuilt for a non-API change.
- 2026-12-15: Phase 4 step 5: the owner archived both old repos, but **without** the "Moved to" README. Both `main` branches are still at their pre-migration commits (`190dfb9`, `8de5f4a`).
- 2026-12-15: Phase 4 step 6: cloned the new repo to `~/Projects/abito-new` and copied in `api/.env`, `api/.vercel/` and `android/local.properties` (all gitignored). From now on, this copy in `docs/MONOREPO_PLAN.md` is the plan to update.
- 2026-12-15: Plan committed and pushed (`572db5e`). The owner did the folder swap: `~/Projects/abito` is now the clone of the new repo. `~/abito-migration/` still exists, waiting for the owner's go-ahead to delete it.
  - Android Studio added a `$PROJECT_DIR$/..` Git mapping to `android/.idea/vcs.xml` (uncommitted), because the git root is now the parent folder.
- 2026-12-15: Phase 5 prep on branch `infra/ci`. `gh` is now installed and logged in.
  - `npm run lint -- --no-fix` works: eslint lets the later `--no-fix` win, and no files changed.
  - `just openapi` needs **no database**. It succeeded with `.env` moved aside, placeholder env vars, and `DATABASE_URL` pointing at a closed port.
  - **The committed `api/openapi.json` was stale.** `/cron/expire-start-streaks` is `GET` in the code but `post` in the spec, and `activeStreak` was missing `"type": "object"`. It was regenerated in its own commit (`8517c52`) so the CI spec check passes.
  - Workflows committed as `66e6b2e`.
- 2026-12-15: With the owner's go-ahead, deleted `~/abito-migration/`. Phase 4 is complete.
- 2026-12-15: The owner created the "Abito" Project board and linked it to the repo. Projects can't group by labels (Labels holds several values), so grouping by `area:*` as planned isn't possible. The alternative is a single-select `Area` field.
- 2026-12-15: Phase 5 done.
  - Labels: the 7 `area:*` and `type:*` labels were created, and the GitHub defaults were deleted except `duplicate` and `wontfix`.
  - PR #1 (`infra/ci`): both workflows passed. The owner rebased it onto `main`.
  - Path-filter check: draft PR #2 (only `api/` changed) ran only the API workflow, and Vercel built a preview. Draft PR #3 (only `android/` changed) ran only the Android workflow, and Vercel skipped the build. Both PRs were closed and their branches deleted.
  - **Ignored Build Step limitation:** `git diff --quiet HEAD^ HEAD -- .` only checks the latest commit. On PR #1, Vercel skipped the preview even though the branch changed `api/openapi.json`, because the last commit only touched `docs/`. Production deploys from `main` aren't affected. A more robust alternative is being discussed with the owner.
- 2026-12-15: **Project board organisation is deferred to an unspecified later date, by the owner's decision.** The board exists and is linked to the repo, but it isn't organised by area. Grouping by `area:*` labels isn't possible. Options to pick from later:
  - An account-level **Issue field** "Area" (Settings → Planning → Issue fields) with type Multi Select. It's unknown whether boards can group by it. If used, it overlaps with the `area:*` labels, so keep only one of the two.
  - One board view per area, filtered by label (e.g. `label:area:api`).
- 2026-12-21: **Fixed the `just dev` second-run bug** (the missing `dist/main` noted on 2026-12-15).
  - The fix sets `compilerOptions.tsBuildInfoFile` to `./dist/tsconfig.build.tsbuildinfo` in `api/tsconfig.build.json`. The Nest CLI's `deleteOutDir` now removes the build record along with `dist/`.
  - The first attempt put the key at the top level of the file, outside `compilerOptions`. TypeScript silently ignored it, and the stale file kept coming back.
  - The owner deleted the leftover `api/tsconfig.build.tsbuildinfo` and confirmed that `just dev` works on repeated runs.
  - `api/AGENTS.md` was corrected: `start:dev` was described as using ts-node and never touching `dist/`. A note on `tsBuildInfoFile` was also added.
- 2026-12-21: **Ignored Build Step limitation: closed, not fixed, by the owner's decision.**
  - The 2026-12-15 entry says production deploys from `main` aren't affected. That holds only for merge commits and squash merges. A rebase merge, or a direct push of several commits, is also skipped when the last commit doesn't touch `api/`.
  - The behaviour and the workaround (merge or squash API PRs, redeploy manually if a deploy is skipped) are documented under "Deployment" in `api/README.md`.
  - A possible future fix is to diff against `$VERCEL_GIT_PREVIOUS_SHA` instead of `HEAD^`. Check it against Vercel's docs first.
- 2026-12-21: **Project board organisation: closed by the owner's decision.** It's not a concern, so the board stays as it is: it exists and is linked to the repo, with no grouping by area. Issues are categorised with the `area:*` and `type:*` labels only. The options in the 2026-12-15 entry are kept for reference.
- 2026-12-21: **Phase 6 started** on `android/feat/generated-client`. Steps 1–4 are done.
  - API commits: `2963183` completes the spec. It types `activeStreak` and the streak update/end responses, adds a shared `GoalType` enum, and uses method names as operationIds. `c073b2a` marks streak `updatedAt` as nullable, matching Prisma.
  - Android: openapi-generator 7.14.0 is set up. Only the APIs, the models and `CollectionFormats.kt` are generated, with `dateLibrary=string`. AGP 9 rejects a provider as a source directory, so the resolved `File` is passed instead.
  - The generated Retrofit methods return `Response<T>`. `bodyOrThrow()` in `data/remote/RemoteMappers.kt` keeps the old error handling.
  - Owner decisions: `TokenAuthenticator` now returns `null` when a refresh fails, so the 401 reaches the caller instead of an exception being thrown. `NetworkModule` (in `di/`) may import generated types. `android/CLAUDE.md` was updated, and `android/docs/openapi.json` was deleted.
- 2026-12-21: Phase 6 step 5 done. The owner added a **`preview` build type**, which wasn't in the original plan: debuggable and debug-signed, with app ID `com.example.abito.preview`, using `https://api.abito.dev`. It's for installing on their phone, via `just android-install-preview`.
  - `debug` uses `abito.apiBaseUrl` from `local.properties`, defaulting to `http://10.0.2.2:3000`. `release` uses production.
  - Cleartext traffic is allowed only in `debug`, and only to `10.0.2.2` and `localhost`. The merged manifests confirm that `preview` and `release` have no `networkSecurityConfig`.
- 2026-12-21: Preview builds show the launcher name "Abito Preview" (`android/app/src/preview/res/values/strings.xml`).
- 2026-12-21: **Phase 6 done.** The owner confirmed the app works on the local emulator (`debug`, using the local API) and on their phone (`preview`, using `https://api.abito.dev`). All phases are now complete.
