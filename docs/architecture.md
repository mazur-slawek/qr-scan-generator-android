# QREZZY architecture

QREZZY scans, generates, and manages QR codes. The migration goal is to ship on Android and iOS,
share code where the platforms allow it, and preserve the behavior and saved data of the released
Android app. BrutalKit provides the shared design system.

## Current architecture baseline

QREZZY is a multi-module Gradle build with three modules configured in
[settings.gradle.kts](../settings.gradle.kts) and the [version catalog](../gradle/libs.versions.toml):

| Module | Source sets | Responsibility |
| --- | --- | --- |
| `:app` | `app/src/main/`, `app/src/test/`, `app/src/androidTest/` | Android application (`software.mazur.qrezzy`), Jetpack Compose UI (`feature/`, `navigation/`), Android platform integrations (`core/`), and Android Metro DI entry points (`di/`). |
| `:shared` | `shared/src/commonMain/`, `androidMain/`, `iosMain/`, `commonTest/`, `androidHostTest/`, `iosTest/` | Kotlin Multiplatform shared module targeting Android, `iosArm64`, and `iosSimulatorArm64`. Owns shared `domain/` (QR and settings models, repository contracts, use cases, language mapping), shared `data/` (Room KMP v4 database, DAOs, entities, mappers, repository implementations), and the iOS Metro graph (`IosAppGraph`). |
| `:shared-test` | `shared-test/src/commonMain/` | Portable multiplatform test doubles (`FakeQrRepository`, `FakeAppSettingsRepository`, `FakeTimeProvider`, `TestQrFactory`) shared by `:shared` and `:app` unit tests. |

### Shared Domain, Data, and Dependency Injection

- **Domain (`:shared`):** QR and settings models, repository contracts, `TimeProvider`,
  `AppLanguageMapper`, and all domain use cases live in `shared/src/commonMain/` with portable unit
  tests in `shared/src/commonTest/`.
- **Persistence (`:shared`):** Room KMP stores both QR history (`qr`) and app settings
  (`app_settings`) in `qrezzy_database` at schema version 4 using `BundledSQLiteDriver`. See
  [QrezzyDatabase](../shared/src/commonMain/kotlin/software/mazur/qrezzy/data/database/QrezzyDatabase.kt),
  [QrezzyDatabaseFactory](../shared/src/commonMain/kotlin/software/mazur/qrezzy/data/database/QrezzyDatabaseFactory.kt),
  [QrezzyDatabaseMigrations](../shared/src/commonMain/kotlin/software/mazur/qrezzy/data/database/QrezzyDatabaseMigrations.kt),
  [AndroidQrezzyDatabaseFactory](../shared/src/androidMain/kotlin/software/mazur/qrezzy/data/database/AndroidQrezzyDatabaseFactory.kt),
  and [IosQrezzyDatabaseFactory](../shared/src/iosMain/kotlin/software/mazur/qrezzy/data/database/IosQrezzyDatabaseFactory.kt).
  The checked-in schema lives at
  [4.json](../shared/schemas/software.mazur.qrezzy.data.database.QrezzyDatabase/4.json); KSP writes
  per-target schema outputs under `shared/build/intermediates/room/schemas/` and Gradle verifies
  parity against `shared/schemas/` via `:shared:verifyAndroidRoomSchemas` and
  `:shared:verifyRoomSchemas`.
- **Dependency injection (Metro):** Hilt has been replaced by Metro across `:shared` and `:app`.
  Shared bindings use `@Inject`, `@ContributesBinding(AppScope::class)`, and
  [SharedDatabaseProviders](../shared/src/commonMain/kotlin/software/mazur/qrezzy/data/database/di/SharedDatabaseProviders.kt).
  Platform dependency graphs live in
  [AndroidAppGraph](../app/src/main/java/software/mazur/qrezzy/di/AndroidAppGraph.kt) (with
  [QrezzyViewModelFactory](../app/src/main/java/software/mazur/qrezzy/di/QrezzyViewModelFactory.kt))
  and [IosAppGraph](../shared/src/iosMain/kotlin/software/mazur/qrezzy/di/IosAppGraph.kt).
- **Android-only integrations (`:app`):** Live camera scanning uses CameraX with ML Kit, static
  image decoding and QR generation use ZXing, crash reporting uses Firebase Crashlytics, and
  Compose UI, navigation, localization, sharing, and vibration currently remain Android-specific in
  `:app`.

## Design system boundary

BrutalKit is an independent Compose Multiplatform library for Android and iOS. QREZZY consumes its
theme, tokens, shared controls, motion components, and `BrutalResources.drawable` assets directly,
including the shared action icons (`ic_*`) and the BrutalQR resource section (shared `qr_*` scanner
frame, QR pattern style, and error-correction icons, plus `qrezzy_*` mascot and onboarding
illustrations). QREZZY retains its logos, launcher icons, slogans, localized strings, Ubuntu Sans
font family, QR-specific behavior, and Android window styling. Keep feature UI with the feature
that owns it. Compose code intended for multiple apps belongs in BrutalKit once its API can work
without QREZZY-specific state or resources.

The [BrutalKit setup](../README.md#brutalkit) describes local builds and the Maven alternative.
Both [Android CI](../.github/workflows/android-ci.yml) and
[iOS KMP CI](../.github/workflows/ios-kmp-ci.yml) pin the BrutalKit checkout to the same commit
containing the BrutalQR resources.

## Migration status and roadmap

### Completed

1. **BrutalKit integration (Android baseline):** BrutalKit is integrated on `develop` and consumed
   directly for shared design-system components.
2. **Domain, Data, and DI KMP migration:**
   - Moved Domain models, contracts, use cases, and portable tests into `:shared` and `:shared-test`.
   - Migrated Room (`qrezzy_database`, v4, incremental migrations v1 → v4) and repositories to Room
     KMP with `BundledSQLiteDriver`, reproducible schema verification, and Android/iOS upgrade tests.
   - Replaced Hilt with Metro (`AndroidAppGraph`, `IosAppGraph`, `QrezzyViewModelFactory`) and
     verified both Android ViewModel wiring and iOS `IosAppGraph` + Room persistence integration.

### Planned

3. **Finish remaining design-system cleanup and migrate screens/native integrations:**
   - Review remaining app-owned UI in `core/designsystem` and keep feature UI with its feature.
   - Share Compose UI, presentation logic, navigation, and resources across Android and iOS.
   - Add the Xcode iOS application target (`iosApp/`) and implement platform-boundary integrations
     for camera and gallery access, permissions, iOS QR scanning, QR rendering, sharing, vibration,
     and localization. Verify both apps on physical devices.
4. **Release QREZZY:** Test an upgrade from the installed Android release, including history and
   settings. Validate the iOS build through TestFlight before publishing, then release on the
   App Store and update Google Play.
5. **Build SkyLens:** Start after the QREZZY release. Reuse BrutalKit as an independent dependency
   for the weather app.
6. **Release SkyLens:** Verify behavior on Android and iOS before publishing to both stores.
7. **Publish BrutalKit as open source:** Stabilize the API, document its components and their usage,
   and publish version `1.0.0` to Maven Central.

## Automated CI verification

| Workflow | Job | Runner | Triggers | Checks |
| --- | --- | --- | --- | --- |
| [Android CI](../.github/workflows/android-ci.yml) | `Build and test` | `ubuntu-latest` | PRs to `main`, `develop`, `release/**`; pushes to `main`, `develop`, `hotfix/**` | `./gradlew detekt`, `./gradlew :shared:verifyAndroidRoomSchemas`, `./gradlew :shared:testAndroidHostTest :app:testDebugUnitTest`, `./gradlew :app:assembleDebug` |
| [Android CI](../.github/workflows/android-ci.yml) | `Android instrumentation tests` | `ubuntu-latest` (Android API 35 emulator) | Same as `Build and test` | `QrezzyDatabaseAndroidUpgradeTest` and `AndroidAppGraphSmokeTest` via `:app:connectedDebugAndroidTest` |
| [iOS KMP CI](../.github/workflows/ios-kmp-ci.yml) | `iOS KMP verification` | `macos-15` (Apple Silicon) | PRs to `main`, `develop`, `release/**` touching `shared/**`, `shared-test/**`, `gradle/**`, `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, or the workflow file; manual `workflow_dispatch` | `./gradlew :shared:verifyRoomSchemas`, `./gradlew :shared:compileKotlinIosArm64`, `./gradlew :shared:iosSimulatorArm64Test` |

Follow [Git Flow](git-flow.md) for branch integration, branch protection, and releases.
