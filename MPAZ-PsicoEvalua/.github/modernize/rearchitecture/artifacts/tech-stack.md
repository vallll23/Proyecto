# Existing Tech Stack

## Application/runtime

- Language: Kotlin.
- App type: native Android application.
- Android Gradle Plugin: 8.13.2.
- Kotlin Android plugin: 1.9.24.
- Gradle wrapper: 8.13.
- Compile SDK: 34; target SDK: 34; minimum SDK: 24.
- Java source/target compatibility and Kotlin JVM target: 17.

## Frameworks and libraries

- Jetpack Compose UI with Compose BOM 2024.06.00.
- Compose compiler extension 1.5.14.
- AndroidX Activity Compose 1.9.0; Lifecycle Runtime KTX 2.8.3; Core KTX 1.13.1.
- Navigation Compose 2.7.7.
- Retrofit 2.11.0 is present, but no converter, HTTP service interface, interceptor, or request call was found.
- JUnit 4.13.2 for unit tests.
- No Spring, Spring Cloud, JPA, H2, Spring Security, JWT, Swagger/OpenAPI, Maven, or Lombok dependency exists in this frontend repository.

## Persistence and security currently in source

- Android `SQLiteOpenHelper` and direct `SQLiteDatabase` operations.
- Passwords are stored as salted SHA-256 hashes in the local database; this is not BCrypt and is not server-side authentication.
- No Room ORM, JPA entities, or external database client is present.
- No token/session persistence was found. The authenticated `Usuario` is held in Compose navigation state.

## Network readiness constraints

- No Internet permission is declared in the Android manifest.
- Retrofit is only constructed from a configured base URL; no API requests are implemented.
- Several UI operations call synchronous repository methods. Login and registration move local work to `Dispatchers.IO`; converting the remaining operations to network calls requires asynchronous UI state and explicit loading/error handling.
