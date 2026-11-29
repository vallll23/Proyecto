# Project Structure

## Project classification

Native Android frontend application; single Gradle module, not a backend or a full-stack repository. The backend described in the user request does not yet exist in this repository.

## Modules and source packages

- `:app`: Android application module; Jetpack Compose UI and local SQLite persistence.
- Kotlin source count: 16 files, counted under `app/src/main/java/cl/duoc/psicoevalua`.
  - Root package: 1 (`MainActivity.kt`)
  - `ui`: 7
  - `ui/theme`: 1
  - `data`: 3
  - `data/remote`: 2
  - `domain/model`: 1
  - `domain/repository`: 2
  - `domain/usecase`: 2
- Unit tests: 2 JUnit files under `app/src/test`; no `androidTest` files were found.

## Existing layers

- **Entry point:** `MainActivity.onCreate` installs `PsicoEvaluaTheme` and calls `AppNav`.
- **Presentation/navigation:** `ui/AppNav.kt` owns Compose Navigation routes, the in-memory authenticated user, role route guards, and repository construction. Other `ui` files implement the screens and shared components.
- **Domain:** `domain/model` defines users, roles, materials, assignments, states, and results; `domain/usecase` has code redemption and score calculation; `domain/repository` defines repository contracts.
- **Data:** `LocalPsicoEvaluaRepository` adapts domain calls to `DatabaseHelper`; `DatabaseHelper` owns SQLite schema and direct SQL.
- **Remote preparation:** `data/remote` has `RetrofitProvider` and a generic `ApiResult`; there are no Retrofit service interfaces or HTTP calls.

## Functional areas observed

1. Login and student registration; roles are student and psychologist.
2. Role-aware navigation, account profile display, logout, and privacy information.
3. Instrument/material catalog, detail, creation, and modification.
4. Psychologist assignment of a material to a student, course selection, and code generation.
5. Student code redemption, instructions, questionnaire completion, and response submission.
6. Psychologist progress monitoring, response/result review, observations, and reviewed status.
7. Application history and trace/audit display.

## Configuration and runtime wiring

- `settings.gradle.kts` includes only `:app`.
- Root `build.gradle.kts` declares Android Gradle Plugin 8.13.2 and Kotlin Android plugin 1.9.24.
- `app/build.gradle.kts` sets compile/target SDK 34, min SDK 24, and JVM target 17.
- `app/src/main/AndroidManifest.xml` declares the launcher activity. It does not declare `android.permission.INTERNET`, so the current manifest is not ready to make network requests.
- `RetrofitProvider` reads a Gradle property into `BuildConfig.PSICOEVALUA_API_BASE_URL`; an empty value causes client creation to fail. No server URL or endpoint is currently configured.

## Co-location and boundaries

`DatabaseHelper.kt` mixes SQLite schema, persistence, authentication hashing, local role checks, validation, code generation, workflow state changes, and trace writes. `PsicologoScreens.kt` and `AplicacionesScreens.kt` each contain multiple screens in one source file. These are source-module groupings, not final backend service boundaries.

The Android route graph and the individual screen modules are distinct: routes are declared and role-guarded in `ui/AppNav.kt`; screen implementations are in their role-specific UI files.
