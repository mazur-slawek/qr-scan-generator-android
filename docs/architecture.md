# QREZZY architecture

QREZZY scans, generates, and manages QR codes. The migration goal is to ship on Android and iOS,
share code where the platforms allow it, and preserve the behavior and saved data of the released
Android app. BrutalKit provides the shared design system.

## Current Android baseline

QREZZY builds one Android module, `:app`. The app ID is `software.mazur.qrezzy`. Main Kotlin sources
are under `app/src/main/java/software/mazur/qrezzy/` and JVM unit tests under `app/src/test/`.
Module and dependency configuration live in [settings.gradle.kts](../settings.gradle.kts) and the
[version catalog](../gradle/libs.versions.toml).

| Area | Responsibility |
| --- | --- |
| `feature/` and `navigation/` | Compose screens, feature state, ViewModels, and Navigation Compose routes. |
| `domain/` | QR and settings models, use cases, and repository contracts. Use cases currently use constructor injection with `javax.inject`. |
| `data/` | Repository implementations, persistence mappings, and Room access. Hilt wires the implementations to their contracts. |
| `core/` | Cross-feature Android integration, including QR rendering and image decoding, localization, and app theme integration. |

Room stores QR history and app settings in `qrezzy_database`. The current database is schema
version 4. See [QrezzyDatabase](../app/src/main/java/software/mazur/qrezzy/data/database/QrezzyDatabase.kt)
and [DatabaseModule](../app/src/main/java/software/mazur/qrezzy/data/database/di/DatabaseModule.kt)
for the entities and incremental migrations. Live camera scanning uses CameraX with ML Kit.
Decoding QR codes from selected images and generating QR codes use ZXing.

## Design system boundary

BrutalKit is an independent Compose Multiplatform library for Android and iOS. QREZZY consumes its
theme, tokens, icons, shared controls, and motion components directly. QREZZY supplies localized
strings, branded illustrations, its Ubuntu Sans font family, QR-specific behavior, and Android
window styling. Keep feature UI with the feature that owns it. Compose code intended for multiple
apps belongs in BrutalKit once its API can work without QREZZY-specific state or resources.

The [BrutalKit setup](../README.md#brutalkit) describes local builds and the Maven alternative.
[Android CI](../.github/workflows/android-ci.yml) pins the library checkout to the exact commit
for the integrated release.

## Migration order

1. **Finish design-system extraction.** BrutalKit is already integrated on `develop`. Review the
   remaining app-owned UI in `core/designsystem`, move it to the appropriate feature or shared UI
   package, and verify QREZZY on Android in both themes. Shared library changes also need Android
   and iOS verification.
2. **Migrate QREZZY architecture.** Move Domain models, use cases, contracts, and portable tests to
   KMP first. Share Data repositories and mappings as dependencies permit. Evaluate Room KMP
   against the current schema and validate Android upgrades. Any move of settings out of Room needs
   a migration plan. Migrate Hilt bindings to Metro in a focused change.
3. **Migrate screens and native integrations.** Share Compose UI, presentation logic, navigation,
   and resources as the target architecture allows. Implement camera and gallery access,
   permissions, iOS QR scanning, and sharing at the platform boundary. Verify both apps on devices.
4. **Release QREZZY.** Test an upgrade from the installed Android release, including history and
   settings. Validate the iOS build through TestFlight before publishing, then release on the
   App Store and update Google Play.
5. **Build SkyLens.** Start after the QREZZY release. Reuse BrutalKit as an independent dependency
   for the weather app.
6. **Release SkyLens.** Verify behavior on Android and iOS before publishing to both stores.
7. **Publish BrutalKit as open source.** Stabilize the API, document its components and their usage,
   and publish version `1.0.0` to Maven Central.

Use the checks in [Android CI](../.github/workflows/android-ci.yml) as the current Android baseline
and follow [Git Flow](git-flow.md) for integration and releases.
