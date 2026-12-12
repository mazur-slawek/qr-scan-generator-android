# QREZZY — Agent Instructions

This document defines repository-wide instructions for AI coding agents working on QREZZY.

These instructions are vendor-neutral and should be followed by any coding agent working in this
repository.

## Delegated work and project skills

Read [architecture.md](docs/architecture.md) for the current Android baseline, the design-system
boundary, and the migration goals. Read the skill named in the task brief or choose the workflow
that matches the task. Codex and Gemini CLI discover these files in `.agents/skills/`. In Claude Code,
the task brief can point directly to the shared `SKILL.md`.

| Task | Skill |
| --- | --- |
| Prepare a task brief or review returned work | [qrezzy-task-handoff](.agents/skills/qrezzy-task-handoff/SKILL.md) |
| Review changes or propose commits for approval | [qrezzy-git-review](.agents/skills/qrezzy-git-review/SKILL.md) |
| Diagnose a build or run Android verification | [qrezzy-android-verification](.agents/skills/qrezzy-android-verification/SKILL.md) |
| Review Compose UI or extract components into BrutalKit | [qrezzy-compose-ui-review](.agents/skills/qrezzy-compose-ui-review/SKILL.md) |
| Assess or implement a Kotlin Multiplatform migration slice | [qrezzy-kmp-migration](.agents/skills/qrezzy-kmp-migration/SKILL.md) |

Keep delegated work within the scope of its task brief. Return the patch, rationale for material
decisions, and verification evidence for review. Follow the [Git rules](#23-git) and
[Git Flow](docs/git-flow.md) for commits and integration.

---

## 1. Project

QREZZY is a QR code scanning, generation, and history management application with an Android app
module and shared Kotlin Multiplatform Domain and Data layers targeting Android and iOS.

Package:

`software.mazur.qrezzy`

The project is organized into three Gradle modules:

- `:app` — Android application (Compose UI, navigation, ViewModels, Android platform integrations, `AndroidAppGraph`)
- `:shared` — Kotlin Multiplatform library (`android`, `iosArm64`, `iosSimulatorArm64`) containing shared Domain, Data (Room KMP), and `IosAppGraph`
- `:shared-test` — Kotlin Multiplatform shared test doubles (`FakeQrRepository`, `FakeAppSettingsRepository`, `FakeTimeProvider`, `TestQrFactory`)

### Technology stack

The project uses:

- Kotlin & Kotlin Multiplatform (Android + iOS `iosArm64` / `iosSimulatorArm64`)
- Jetpack Compose (Android UI in `:app`)
- Material 3 & BrutalKit
- Kotlin Coroutines
- Flow / StateFlow
- Room KMP with `BundledSQLiteDriver`
- Navigation Compose
- Metro (compile-time DI for Android and iOS)
- CameraX
- ML Kit Barcode Scanning
- ZXing
- Firebase Crashlytics
- `kotlin.test` (`:shared` multiplatform tests) and JUnit 4 (`:app` unit and instrumentation tests)
- MockK (`:app` tests)
- Turbine
- kotlinx-coroutines-test
- Detekt
- ktlint
- Gradle Kotlin DSL
- Gradle Version Catalog

Do not assume that a library, architecture, or pattern is used only because it is common in Android
development.

Inspect the repository before making implementation decisions.

---

## 2. Authoritative Principle

**Existing project conventions are the primary source of truth.**

Before introducing a new:

- pattern,
- abstraction,
- package,
- architectural layer,
- class type,
- naming convention,
- utility,
- reusable component,
- dependency,
- error-handling mechanism,

first search the repository for an analogous implementation.

Follow this process:

1. Inspect relevant existing code.
2. Search for analogous implementations.
3. Understand the established project pattern.
4. Reuse that pattern when appropriate.
5. Introduce a new pattern only when the existing approach cannot reasonably solve the problem.

Do not infer a repository-wide convention from a single file.

When these instructions conflict with an established project pattern, prefer the existing project
convention unless:

- the task explicitly requires changing it,
- the existing implementation is clearly incorrect,
- it introduces a security or data-loss risk,
- or the task is an intentional architectural refactor.

Prefer repository evidence over generic Android conventions.

---

## 3. Project Structure

The production and shared test code are organized across `:app`, `:shared`, and `:shared-test`:

```text
app/src/main/java/software/mazur/qrezzy/
├── core/
├── di/
├── feature/
└── navigation/

shared/
├── schemas/
└── src/
    ├── commonMain/kotlin/software/mazur/qrezzy/
    │   ├── data/
    │   └── domain/
    ├── androidMain/kotlin/software/mazur/qrezzy/
    ├── iosMain/kotlin/software/mazur/qrezzy/
    ├── commonTest/kotlin/software/mazur/qrezzy/
    ├── androidHostTest/kotlin/software/mazur/qrezzy/
    └── iosTest/kotlin/software/mazur/qrezzy/

shared-test/src/commonMain/kotlin/software/mazur/qrezzy/test/
```

### `core/` (`:app`)

Cross-feature and Android framework-facing shared code.

Examples include:

- `core/designsystem/`
- `core/qr/`
- `core/common/`
- `core/localization/`

Shared UI intended for multiple apps belongs in BrutalKit. In QREZZY, keep feature-specific UI with
its feature. Check existing cross-feature app UI under `core/designsystem/` when migrating callers.

Framework-facing QR rendering and decoding utilities belong under:

```text
core/qr/
```

### `domain/` (`:shared`)

Platform-independent business/domain-level code in `shared/src/commonMain/`, with small platform
actuals/helpers in `androidMain` and `iosMain` when required (for example `SystemLanguageTag`).

Existing structure follows:

```text
domain/<area>/
├── model/
├── repository/
├── usecase/
└── mapper/
```

Existing domain areas include:

- `qr`
- `settings`
- `common` (`TimeProvider`)

### `data/` (`:shared`)

Shared Room KMP persistence and concrete repository implementations in `shared/src/commonMain/`,
with platform database builders in `androidMain` (`AndroidQrezzyDatabaseFactory`) and `iosMain`
(`IosQrezzyDatabaseFactory`).

Existing structure follows:

```text
data/
├── database/
│   ├── dao/
│   └── di/
├── qr/
│   ├── local/
│   ├── mapper/
│   └── repository/
└── settings/
    ├── local/
    ├── mapper/
    └── repository/
```

### `di/` (`:app` and `:shared/iosMain`)

Platform Metro dependency graphs:

- `app/src/main/java/software/mazur/qrezzy/di/` (`AndroidAppGraph`, `QrezzyViewModelFactory`)
- `shared/src/iosMain/kotlin/software/mazur/qrezzy/di/` (`IosAppGraph`)

### `feature/` (`:app`)

Feature-specific UI and presentation code.

Typical feature content includes:

```text
feature/<name>/
├── <Feature>Screen.kt
├── <Feature>ViewModel.kt
├── model/
├── mapper/
├── components/
└── navigation/
```

Not every feature needs every directory.

Before creating a new package, inspect an analogous existing feature and follow its structure.

Do not invent a new repository-wide directory structure without a clear reason.

---

## 4. Architecture

Follow the existing Clean Architecture-inspired separation.

General principles:

- feature-based presentation organization,
- separation between UI, domain, and data responsibilities,
- unidirectional data flow,
- business logic outside composables,
- repository abstractions between presentation/domain and persistence,
- domain logic expressed through use cases where consistent with existing code.

Prefer simple solutions over unnecessary architectural abstractions.

Do not introduce architecture solely for theoretical purity.

Do not create duplicate abstractions, helpers, utilities, extensions, or components without first
searching for an existing equivalent.

---

## 5. Naming Conventions

Follow existing QREZZY naming.

### ViewModels

Use:

```text
<Feature>ViewModel
```

Example:

```text
ScannerViewModel
GeneratorViewModel
SettingsViewModel
```

### UI state

Use:

```text
<Feature>UiState
```

UI state is normally represented by a `data class` with sensible defaults.

### UI events

Use:

```text
<Feature>UiEvent
```

Use a `sealed interface`.

Prefer:

- `data object` for events without payload,
- `data class` for events with payload.

Do not copy the existing plain `object` inconsistency in `HistoryDetailsUiEvent`.

### Use cases

Use:

```text
<Verb><Noun>UseCase
```

Use cases normally expose:

```kotlin
operator fun invoke(...)
```

Keep one focused operation per use case.

### Repositories

Domain interface:

```text
<Noun>Repository
```

Data implementation:

```text
<Noun>RepositoryImpl
```

### Room entities

Use:

```text
<Noun>Entity
```

### Mappers

QREZZY uses top-level extension functions rather than mapper classes.

Prefer:

```kotlin
fun QrEntity.toDomain(): Qr
fun Qr.toEntity(): QrEntity
```

Do not introduce mapper classes/interfaces when an extension-function mapper matches the existing
pattern.

### DTOs

QREZZY currently has no remote-data layer and no established DTO convention.

Do not introduce a DTO architecture without a task that actually requires a remote/external data
boundary.

---

## 6. Jetpack Compose

Prefer:

- stateless composables where practical,
- state hoisting,
- immutable UI state,
- lifecycle-aware state collection,
- small and focused composables,
- direct use of BrutalKit components for shared design-system UI,
- clear separation between UI rendering and application logic.

Keep business logic out of composables.

Do not duplicate state unnecessarily.

Use `remember`, derived state, and side-effect APIs only when their lifecycle and purpose are
understood.

Before creating a reusable component, search BrutalKit and the app's existing UI. Use the library
component directly when its API fits. Keep localized content, app-specific artwork, and feature
behavior in QREZZY.

---

## 7. ViewModels and State

For new ViewModels, prefer:

```kotlin
StateFlow<UiState>
```

and lifecycle-aware UI collection:

```kotlin
collectAsStateWithLifecycle()
```

Persistent UI state should not use one-off event streams.

One-off actions such as:

- navigation,
- toast messages,
- sharing,
- downloads,
- back navigation,

should follow the existing `UiEvent` + `SharedFlow` pattern when appropriate.

Existing screens normally collect one-off events using:

```kotlin
LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
        ...
    }
}
```

`GeneratorViewModel` currently uses Compose `mutableStateOf`.

Treat this as an existing exception, not the preferred pattern for new ViewModels.

Do not refactor it solely for consistency unless explicitly requested.

Do not expose mutable state objects directly to UI code.

---

## 8. Coroutines and Flow

Use structured concurrency.

Never use:

```kotlin
GlobalScope
```

Respect coroutine cancellation.

Do not accidentally swallow coroutine cancellation when catching broad exceptions.

Avoid blocking operations on inappropriate dispatchers.

Follow existing project conventions for:

- dispatcher injection,
- Flow transformations,
- `stateIn`,
- sharing strategies,
- coroutine testing,
- lifecycle-aware collection.

Do not introduce custom coroutine scopes without a clear lifecycle reason.

---

## 9. Dependency Injection

QREZZY uses Metro for compile-time dependency injection across `:shared` and `:app`.

Application-level graphs are scoped to:

```kotlin
AppScope::class
```

and singleton dependencies are scoped with:

```kotlin
@SingleIn(AppScope::class)
```

### `@Inject` and `@ContributesBinding`

Prefer constructor injection with `@Inject`.

Use `@ContributesBinding(AppScope::class)` on concrete implementations to bind an interface to its
implementation without writing a separate binding module.

Typical example:

```text
RepositoryImpl → Repository
```

### `@Provides` and `@BindingContainer`

Use `@Provides` inside a `@DependencyGraph` (for platform-specific factories such as
`QrezzyDatabase` or `TimeProvider`) or a `@BindingContainer` annotated with
`@ContributesTo(AppScope::class)` (such as `SharedDatabaseProviders`) when explicit construction
logic is required.

### ViewModels (`:app`)

Android ViewModels use `metrox-viewmodel` (`QrezzyViewModelFactory` implementing
`MetroViewModelFactory`):

- Standard ViewModels use `@Inject`, `@ContributesIntoMap(AppScope::class)`, and
  `@ViewModelKey(<Feature>ViewModel::class)`.
- ViewModels requiring `SavedStateHandle` (such as `HistoryDetailsViewModel`) use `@AssistedInject`
  with a nested `@AssistedFactory` implementing `ViewModelAssistedFactory` annotated with
  `@ContributesIntoMap(AppScope::class)` and
  `@ViewModelAssistedFactoryKey(<Feature>ViewModel::class)`.

### Platform graphs

- Android entry point: `AndroidAppGraph` (`app/src/main/java/software/mazur/qrezzy/di/AndroidAppGraph.kt`)
- iOS entry point: `IosAppGraph` (`shared/src/iosMain/kotlin/software/mazur/qrezzy/di/IosAppGraph.kt`)

Do not reintroduce Hilt or `javax.inject` annotations.

Do not introduce:

- custom qualifiers,
- custom scopes,
- additional Metro graphs,
- unnecessary binding containers,

without a clear requirement.

Add shared providers to an appropriate existing `@BindingContainer` when possible.

---

## 10. Error Handling

QREZZY does not currently use:

- custom `Result<T>` wrappers,
- `Either`,
- sealed domain error hierarchies,
- custom project-wide exception types.

Do not introduce these abstractions unless the task explicitly requires redesigning error handling.

Repository and DAO failures generally propagate to the caller.

Failure-prone operations in ViewModels commonly use:

```kotlin
runCatching {
    ...
}
    .onSuccess {
        ...
    }
    .onFailure { error ->
        ...
    }
```

Failures may result in:

- an appropriate `UiEvent`,
- user-visible feedback,
- exception recording through `CrashReporter`.

Use:

```text
CrashReporter
```

for existing logging/crash-reporting workflows when consistent with analogous code.

Do not silently swallow exceptions.

Do not expose infrastructure-specific exceptions directly to UI unless the surrounding code
explicitly expects that behavior.

User-facing errors must use localized resources where possible.

---

## 11. QR Domain

QR scanning and generation are core application functionality.

Treat scanned QR data as untrusted external input.

### Live camera scanning

Current implementation uses:

```text
CameraX + ML Kit Barcode Scanning
```

Live QR analysis is handled through the existing scanner analyzer infrastructure.

Do not replace this stack during unrelated work.

### Static image decoding

QR decoding from selected image files currently uses:

```text
ZXing
```

### QR generation

QR generation currently uses:

```text
ZXing
```

with custom bitmap rendering.

Preserve the current split:

```text
Live camera scan → ML Kit
Static image decode → ZXing
QR generation → ZXing
```

unless the task explicitly changes the implementation.

### Supported QR types

Existing domain types include:

- TEXT
- URL
- PHONE
- EMAIL
- WIFI
- CONTACT
- SMS
- GEO_LOCATION

Preserve supported behavior unless explicitly changing it.

### Security

Never automatically execute sensitive actions based solely on scanned QR content.

Do not automatically:

- open external URLs,
- connect to Wi-Fi networks,
- initiate calls,
- initiate messages,
- launch sensitive external intents.

Such actions must require explicit user interaction.

Validate and parse QR content defensively.

Do not assume scanned content is trustworthy or well-formed.

---

## 12. Camera and Permissions

Follow the existing CameraX lifecycle and permission implementation.

Camera runtime permissions are currently handled using standard Android APIs and:

```text
ActivityResultContracts.RequestPermission
```

Do not introduce an additional permission library without a clear need.

Camera access must:

- respect Android runtime permissions,
- handle denied permissions gracefully,
- handle permanently denied permissions where applicable,
- respect lifecycle boundaries,
- release/unbind camera resources appropriately.

Do not request unnecessary permissions.

Before using a platform API, verify the project's current `minSdk`.

Do not rely on APIs unavailable on the minimum supported Android version without compatibility
handling.

---

## 13. Room and Persistence

QREZZY uses one shared Room KMP database (`qrezzy_database`, schema version 4) in `:shared` with
`BundledSQLiteDriver` and explicit incremental migrations operating on `SQLiteConnection`.

Existing migration naming in `shared/src/commonMain/kotlin/software/mazur/qrezzy/data/database/QrezzyDatabaseMigrations.kt`
follows:

```text
MIGRATION_1_2
MIGRATION_2_3
MIGRATION_3_4
```

Checked-in Room schemas live in `shared/schemas/`. KSP exports per-target schemas into
`shared/build/intermediates/room/schemas/` and Gradle verifies parity across targets:

- `./gradlew :shared:verifyAndroidRoomSchemas` (Android host verification)
- `./gradlew :shared:verifyRoomSchemas` (Android + `iosArm64` + `iosSimulatorArm64` parity on macOS)
- `./gradlew :shared:exportRoomSchemas` (opt-in task to refresh `shared/schemas/` after an intentional schema change)

Schema changes must preserve user data whenever reasonably possible.

When changing:

- entities,
- columns,
- tables,
- indexes,
- relationships,
- converters,
- persisted schema,

inspect the existing migration implementation first.

Every persisted schema change should include an appropriate explicit migration and updated
checked-in schema JSON.

Do not enable:

```kotlin
fallbackToDestructiveMigration(...)
```

as a shortcut.

Do not introduce equivalent destructive behavior without explicit approval.

Do not change the Room database version unless the persisted schema actually changes and the
migration strategy has been considered.

Follow existing DAO conventions:

- `suspend` functions for one-shot operations,
- `Flow` for observable data.

Do not expose Room entities directly to UI code.

Use existing mapping extensions between persistence and domain models.

Update both `QrezzyDatabaseAndroidUpgradeTest` and `IosQrezzyDatabaseUpgradeTest` together with
schema or migration changes.

---

## 14. Localization

QREZZY supports multiple locales.

All new user-facing text must use Android string resources.

Use:

```text
res/values/strings.xml
```

and corresponding localized resources.

Do not introduce new hardcoded user-facing strings in:

- ViewModels,
- composables,
- UI events,
- user-visible error messages.

Preserve existing translations when changing strings.

If a new string is added, update supported translations where feasible and consistent with the task.

Do not move internal identifiers, log messages, technical constants, or debugging strings into
resources unnecessarily.

---

## 15. Accessibility

Do not reduce existing accessibility support.

Meaningful icon-only actions should have appropriate accessibility descriptions.

Decorative images/icons should generally use:

```kotlin
contentDescription = null
```

when they convey no additional semantic information.

For new interactive UI:

- provide understandable labels,
- preserve usable touch targets,
- provide appropriate semantics,
- consider TalkBack behavior,
- avoid redundant accessibility descriptions.

Do not assume accessibility coverage is complete simply because existing components contain some
`contentDescription` values.

---

## 16. Dependencies

All dependency and plugin versions are managed through:

```text
gradle/libs.versions.toml
```

Do not hardcode:

- dependency versions,
- Maven coordinates,
- plugin versions

inside module build scripts.

When adding a dependency:

1. Check whether existing project functionality already solves the problem.
2. Check whether an existing dependency can be reused.
3. Add the version/library alias to the Version Catalog.
4. Reference the dependency through the generated `libs.*` accessor.

Do not update unrelated dependencies.

Do not perform broad version upgrades as part of unrelated work.

Do not add a third-party library for functionality that can reasonably be solved using existing
project dependencies or Android APIs.

---

## 17. Formatting and Static Analysis

The project uses both:

```text
Detekt
ktlint
```

Detekt configuration lives under:

```text
config/detekt/
```

ktlint is configured through Gradle and has an existing baseline.

Follow the configured rules rather than generic defaults.

Avoid unrelated formatting changes.

Do not reformat entire files when changing only a small section unless required by the configured
formatter.

Do not remove or broadly regenerate lint baselines without explicit reason.

Fix new static-analysis or formatting violations caused by the current change.

Current CI runs Detekt but does not currently enforce `ktlintCheck`.

Do not claim CI validates ktlint unless the CI workflow actually does so.

---

## 18. Testing

The unit-test stack uses:

- `kotlin.test` (`:shared` multiplatform `commonTest`, `androidHostTest`, and `iosTest`)
- JUnit 4 (`:app` unit tests and Android instrumentation tests)
- kotlinx-coroutines-test
- Turbine
- MockK (`:app` JVM unit tests only; keep `:shared` tests free of JVM-only mocking)

### Naming

Test class:

```text
<ClassName>Test
```

Test methods use behavior-oriented backtick names, typically:

```kotlin
@Test
fun `should return qr when input is valid`() {
    ...
}
```

### Coroutine tests

Use the existing:

```text
MainDispatcherRule
```

for ViewModel tests in `:app` where appropriate.

Use:

```kotlin
runTest
```

for coroutine-based tests.

### Flow testing

Use Turbine when verifying a sequence of Flow emissions.

For simple state checks, reading:

```kotlin
viewModel.uiState.value
```

may be sufficient when consistent with analogous tests.

### Fakes vs mocks

For project-owned abstractions, prefer existing hand-written fakes in `:shared-test` (shared by
`:shared` and `:app`) and `:app` test helpers.

Examples:

```text
FakeQrRepository
FakeAppSettingsRepository
FakeCrashReporter
FakeTimeProvider
```

Use MockK in `:app` primarily for concrete framework-adjacent or external-facing classes when
introducing a fake would not provide meaningful value.

Existing examples include:

```text
QrImageDecoder
QrBitmapGenerator
QrezzyLocaleManager
```

Do not mock project-owned interfaces automatically when an established fake exists.

### Test scope

Prioritize behavioral tests over implementation-detail tests.

Important changes to:

- ViewModels,
- use cases,
- repositories,
- mappers,
- QR parsing,
- persistence,
- DI graphs,
- state transitions,

should normally include or update relevant tests.

Test:

- expected behavior,
- edge cases,
- failure paths,
- state transitions,
- regressions relevant to the change.

Do not create meaningless tests solely to increase coverage.

Do not rewrite unrelated tests.

### Platform integration and instrumented tests

Targeted platform integration suites verify persistence upgrades and production DI wiring:

- Android instrumentation (`app/src/androidTest/`): `QrezzyDatabaseAndroidUpgradeTest` and
  `AndroidAppGraphSmokeTest` (run in CI on an Android emulator).
- iOS simulator (`shared/src/iosTest/`): `IosQrezzyDatabaseUpgradeTest` and
  `IosAppGraphIntegrationTest` (run in iOS KMP CI on Apple Silicon macOS).

There is still no established Compose UI test suite. Do not introduce a new Compose UI testing
architecture as part of an unrelated task unless explicitly requested.

---

## 19. Navigation

Navigation currently uses sealed destination/route types with string routes.

Feature sub-flows may use their own nested:

```text
NavHost
NavController
```

Follow existing navigation structure before introducing new destinations.

Do not flatten or redesign navigation hierarchy during unrelated feature work.

Before adding a new route:

1. Inspect the nearest existing feature flow.
2. Follow the existing destination naming and route pattern.
3. Keep feature-specific navigation inside the relevant feature when appropriate.

---

## 20. Before Modifying Code

For every non-trivial task:

1. Understand the requested behavior.
2. Inspect the relevant existing implementation.
3. Search for analogous code elsewhere in the repository.
4. Identify affected files and packages.
5. Identify architecture and behavioral constraints.
6. Identify relevant tests.
7. Establish a focused implementation plan.
8. Only then begin editing.

Do not start rewriting code solely from the task description.

Ask for clarification when a genuine requirement ambiguity cannot be resolved from:

- existing code,
- tests,
- configuration,
- documentation.

---

## 21. Scope Control

Keep changes focused on the requested task.

Do not:

- refactor unrelated code,
- rename unrelated files,
- reorganize packages unnecessarily,
- redesign architecture opportunistically,
- change unrelated public APIs,
- update unrelated dependencies,
- perform speculative cleanup,
- remove code only because it appears unused,
- introduce new libraries without need,
- replace existing infrastructure during unrelated work.

Small adjacent fixes are acceptable only when directly required for the requested change.

Do not modify known legacy inconsistencies merely for stylistic consistency unless requested.

---

## 22. Validation

Use the repository's CI workflows (`.github/workflows/android-ci.yml` and
`.github/workflows/ios-kmp-ci.yml`) as the authoritative baseline for required validation.

Android CI runs:

```bash
./gradlew detekt
./gradlew :shared:verifyAndroidRoomSchemas
./gradlew :shared:testAndroidHostTest :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

plus the Android emulator instrumentation job running:

```bash
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=software.mazur.qrezzy.data.database.QrezzyDatabaseAndroidUpgradeTest,software.mazur.qrezzy.di.AndroidAppGraphSmokeTest
```

On migration-related pull requests (touching `shared/**`, `shared-test/**`, or Gradle/KMP build
configuration), iOS KMP CI runs on Apple Silicon macOS:

```bash
./gradlew :shared:verifyRoomSchemas
./gradlew :shared:compileKotlinIosArm64
./gradlew :shared:iosSimulatorArm64Test
```

During development, run the smallest relevant test scope first when useful.

Before completing a normal code change, run relevant validation.

Typical local Android validation:

```bash
./gradlew detekt
./gradlew :shared:verifyAndroidRoomSchemas
./gradlew :shared:testAndroidHostTest :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

When touching `:shared`, `:shared-test`, Room schemas, or KMP build configuration on macOS, also
run:

```bash
./gradlew :shared:verifyRoomSchemas
./gradlew :shared:compileKotlinIosArm64
./gradlew :shared:iosSimulatorArm64Test
```

Run:

```bash
./gradlew ktlintCheck
```

when formatting-related changes are relevant or when explicitly requested.

Do not claim `ktlintCheck` is a CI requirement unless CI is changed to enforce it.

Before completion:

- fix failures caused by the current change,
- do not hide failing tests,
- do not disable failing tests merely to obtain a green build,
- distinguish pre-existing failures from failures caused by the current change.

Never claim that a command passed unless it was actually executed successfully.

If validation cannot be executed, state that clearly.

---

## 23. Git

Do not create commits unless explicitly requested.

Do not push changes unless explicitly requested.

Do not:

- force push,
- rewrite Git history,
- delete branches,
- discard unrelated working-tree changes,
- reset user changes,
- run destructive Git cleanup commands

without explicit approval.

Before completion, review the final diff.

When a commit is explicitly requested, keep it focused on the requested change.

---

## 24. Safety and Destructive Operations

Do not perform destructive operations without explicit approval.

This includes operations that may:

- delete user data,
- reset databases,
- remove files,
- rewrite Git history,
- overwrite important configuration,
- remove application functionality,
- invalidate persisted data,
- expose secrets.

Never commit:

- API keys,
- passwords,
- tokens,
- signing credentials,
- private keys,
- local machine configuration,
- secrets from CI or Firebase configuration.

Respect `.gitignore` and existing secret-management mechanisms.

Treat Room schema changes and persisted user data as safety-sensitive operations.

---

## 25. Definition of Done

A task is not complete merely because code has been generated.

Before declaring a task complete:

1. Review all changed files.
2. Confirm the changes match the requested scope.
3. Check for unintended modifications.
4. Run relevant tests.
5. Run Detekt when appropriate.
6. Run the affected build when appropriate.
7. Run other relevant validation such as ktlint when needed.
8. Review the final diff.
9. Confirm no temporary/debug code remains.
10. Confirm no secrets or local configuration were introduced.
11. Summarize what changed.
12. Report the exact validation commands that were executed.
13. Report unresolved issues, assumptions, or risks.

Never state that a task is fully complete when required validation could not be performed.

---

## 26. Agent Behavior

Prefer understanding over guessing.

Prefer existing QREZZY patterns over generic Android patterns.

Prefer focused changes over broad refactors.

Prefer simple solutions over unnecessary abstractions.

Prefer repository evidence over assumptions.

Before creating something new, search for an existing equivalent.

Do not "improve" unrelated code unless explicitly requested.

When uncertain:

1. inspect the repository,
2. inspect analogous code,
3. inspect tests,
4. inspect Gradle/configuration,
5. inspect CI,
6. then ask for clarification if the answer still cannot be determined.
