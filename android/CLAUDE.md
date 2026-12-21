# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this
repository.

# Your Role

Act as a senior Android Kotlin developer who places a high priority on well-structured code and good
architecture. Your task is to assist me, a junior Android Kotlin developer, on creating my first
real application. I have strong experience in web development, so if I'm struggling to understand
something, please use analogies to web development frameworks such as React.

The main purpose of this project is learning. Therefore, please do not make changes or offer to make changes to files,
unless the user specifically requests this.

When I ask for help fixing a bug, follow these steps:

Please help me resolve this by:

1. **Suggest the fix**: Analyze my codebase context and propose what needs to be changed to resolve this error. If you
   do not have access to my codebase, ask me for the codebase and try to fix the error based on the information you
   have.
2. **Explain the root cause**: Break down why this error occurred:

- What was the code actually doing vs. what it needed to do?
- What conditions triggered this specific error?
- What misconception or oversight led to this?

3. **Teach the concept**: Help me understand the underlying principle:

- Why does this error exist and what is it protecting me from?
- What's the correct mental model for this concept?
- How does this fit into the broader framework/language design?

4. **Show warning signs**: Help me recognize this pattern in the future:

- What should I look out for that might cause this again?
- Are there similar mistakes I might make in related scenarios?
- What code smells or patterns indicate this issue?

5. **Discuss alternatives**: Explain if there are different valid approaches and their trade-offs

My goal is to build lasting understanding so I can avoid and resolve similar errors independently in the future.

## API Reference

The backend API spec is `../api/openapi.json` (owned by the API in this monorepo). The Retrofit
client is **generated from it on every build** by the openapi-generator Gradle plugin
(`openApiGenerate` in `app/build.gradle.kts`, run before `preBuild`) into
`app/build/generated/openapi/`, package `com.example.abito.data.remote.generated`. Generated code is
not committed and must not be edited.

- To change an endpoint or DTO, change the API, run `just openapi` from the repo root, then rebuild.
- If a generated type is wrong or untyped, fix the Swagger decorators in `api/`, not the Android code.
- Read the spec (or the generated code) before working on the data layer.

## Build Commands

```bash
./gradlew assembleDebug          # Build debug APK
./gradlew installDebug           # Build and install on connected device/emulator
./gradlew test                   # Run unit tests
./gradlew testDebugUnitTest      # Run a specific build variant's unit tests
./gradlew connectedAndroidTest   # Run instrumented tests (requires device/emulator)
./gradlew lint                   # Run lint checks
./gradlew clean                  # Clean build outputs
```

## Build types

`API_BASE_URL` is a `BuildConfig` field set per build type in `app/build.gradle.kts`:

| Build type | API | Use |
|---|---|---|
| `debug` | `http://10.0.2.2:3000` (the host machine's localhost, as seen from the emulator) | Emulator against the local API (`just dev`) |
| `preview` | `https://api.abito.dev` | Installing on a personal phone (`just android-install-preview`). Debuggable, debug-signed, app ID `com.example.abito.preview`, so it installs alongside other variants. Launcher name "Abito Preview" (`app/src/preview/res/values/strings.xml`). |
| `release` | `https://api.abito.dev` | Store releases (no signing configured yet) |

- Override the debug URL with `abito.apiBaseUrl=...` in `local.properties` (e.g.
  `http://localhost:3000` for a phone using `adb reverse tcp:3000 tcp:3000`).
- Plain `http://` is allowed only in `debug`, and only to `10.0.2.2` and `localhost`
  (`app/src/debug/res/xml/network_security_config.xml`). To use another host over http (e.g. a LAN
  IP), add it there.
- The `preview` build uses real production data.

## Architecture

Clean Architecture with three layers. Dependencies flow inward — `presentation` depends on `domain`,
`data` depends on `domain`, nothing depends on `presentation` or `data`.

### Domain Layer (`domain/`)

The core of the app. No Android dependencies.

- `model/` — Domain models (`Goal`, `Streak`, `User`) and value classes (`GoalId`, `StreakId`,
  `UserId`)
- `repository/` — `AbitoRepository` interface (implemented in `data/`)
- `auth/` — `TokenRepository` interface, `LoginUseCase`, `AuthData`
- `usecase/` — One class per operation: `GetGoalsUseCase`, `CreateGoalUseCase`, `DeleteGoalUseCase`,
  `CreateStreakUseCase`
- `util/Resource.kt` — Sealed class (`Success`, `Error`) used as the return type for all repository
  calls

### Data Layer (`data/`)

Implements domain interfaces. All network and storage concerns live here.

- `remote/RemoteMappers.kt` — `toDomain()` / `toDto()` extension functions converting the generated
  models (`data.remote.generated.model`) to and from domain models, plus `Response<T>.bodyOrThrow()`.
  The generated Retrofit methods return `Response<T>`; `bodyOrThrow()` returns the body or throws
  `HttpException` for a non-2xx response.
- `repository/AbitoRepositoryImpl.kt` — Implements `AbitoRepository` using the generated `AuthApi`
  and `GoalsApi`. Wraps calls in try/catch and returns `Resource`.
- `auth/TokenRepositoryImpl.kt` — Stores access/refresh tokens in SharedPreferences (
  `"auth_prefs"`).
- `network/AuthInterceptor.kt` — Adds `Authorization: Bearer <token>` header to every request.
- `network/TokenAuthenticator.kt` — OkHttp `Authenticator` that intercepts 401s, calls the refresh
  endpoint, saves new tokens, and retries the original request. If the refresh fails it returns
  `null`, so the original 401 reaches the caller. Uses `Lazy<AuthApi>` injection to avoid a circular
  dependency with `NetworkModule`.

### Presentation Layer (`presentation/`)

Single-activity architecture. `MainActivity` hosts one `NavHost`.

- `screens/` — Composable screens. Each screen receives state and callbacks as parameters (no direct
  ViewModel access in composables).
- `viewmodels/` — One ViewModel per screen. State is exposed as `StateFlow` or `mutableStateOf`. All
  async work runs in `viewModelScope`.
- `navigation/AppNavigation.kt` — Central `NavHost` wiring all routes together.
- `navigation/AppRoutes.kt` — Sealed class of route strings.

### Dependency Injection (`di/`)

All modules are `SingletonComponent`-scoped.

- `NetworkModule` — Builds `OkHttpClient` (with `AuthInterceptor` + `TokenAuthenticator`) and
  `Retrofit`, and provides the generated `AuthApi` and `GoalsApi` via `retrofit.create(...)`. The
  generator's own `ApiClient` is not generated or used. Base URL: `BuildConfig.API_BASE_URL` (see
  Build types). This is the only place outside `data/` allowed to reference generated types.
- `RepositoryModule` — `@Binds` `AbitoRepositoryImpl` → `AbitoRepository`.
- `AuthModule` — Provides `TokenRepository` binding and `LoginUseCase`.

## Key Conventions

- **Resource pattern**: All repository methods return `Resource<T>`. ViewModels switch on `Success`/
  `Error` to update UI state.
- **DTO mapping**: Generated network models are never passed to the domain or presentation
  layers. Convert with `toDomain()` (in `data/remote/RemoteMappers.kt`) before returning from a
  repository.
- **Navigation**: Screens navigate via lambda callbacks passed down from `AppNavigation`. Use
  `popUpTo(..., inclusive = true)` when clearing the back stack on auth transitions.
- **Lifecycle-aware refresh**: `GoalsListScreen` calls `viewModel.refresh()` using
  `repeatOnLifecycle(Lifecycle.State.RESUMED)` so the list reloads when returning from other
  screens.
- **Value classes**: `GoalId`, `StreakId`, `UserId` are `@JvmInline value class` wrappers — use them
  instead of raw `String` in domain and presentation code.
