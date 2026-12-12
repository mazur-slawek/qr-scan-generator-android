---
name: qrezzy-android-verification
description: Verify or diagnose QREZZY Android builds, tests, Detekt, ktlint, and CI failures. Use for validation of behavior changes, dependency integration, and build or test failures.
---

# QREZZY Android Verification

Read [Android CI](../../../.github/workflows/android-ci.yml) for the active checkout and [the build requirements](../../../README.md#-requirements). For a configuration or dependency failure, identify the first failing task, Gradle JDK, SDK, and BrutalKit version before changing code.

- Use the BrutalKit source checkout selected by `-PbrutalKitSourceDir` or the supported Maven path documented in the README. To reproduce CI, match its pinned BrutalKit commit. QREZZY's default local source path is `../brutalkit` relative to the project root.
- A clean Android build needs the local Firebase configuration and SDK. Report missing inputs without exposing their contents. An available checkout of a different BrutalKit revision can help diagnose a problem. Record the revision so the result is distinguishable from a CI reproduction.
- Run the smallest relevant check first when diagnosing a failure. For normal app code changes, the current CI baseline is below. Use `ktlintCheck` for relevant formatting changes or when requested. A documentation-only change can be checked by reviewing the diff and validating the affected links and skill files.

```bash
./gradlew detekt
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

For changes in BrutalKit itself, use that repository's README and CI workflow to select its Android, preview, lint, Detekt, and iOS checks. An Android app build verifies consumption of the library on Android.

Report the exact commands, checkout or artifact version where it matters, and the result of each check. Distinguish blocked checks, skipped tests, reproducible failures, and retry outcomes.
