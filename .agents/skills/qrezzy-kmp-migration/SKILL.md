---
name: qrezzy-kmp-migration
description: Plan or implement an explicitly scoped QREZZY Kotlin Multiplatform migration slice. Use for Android and iOS source-set boundaries, Domain and Data sharing, Room compatibility, and the Hilt-to-Metro transition.
---

# QREZZY KMP Migration

Read [the current architecture and migration order](../../../docs/architecture.md) and the architecture and persistence sections of [AGENTS.md](../../../AGENTS.md). Confirm the stage and scope in the task brief before editing. A design-system task does not authorize an architecture migration.

1. Map the affected entry points, callers, tests, Gradle dependencies, and platform APIs. Confirm which source sets exist in the checkout. Identify JVM-only types and injection annotations in code proposed for `commonMain`.
2. Begin Domain slices with models, repository contracts, use cases, and portable tests. Preserve behavior and compile the existing Android callers. Keep the DI conversion in a focused change when its boundary allows.
3. For Data, share repository and mapping logic where KMP supports the dependencies. Isolate real platform needs such as database location or device services. Inspect the current Room tables and migrations before choosing a storage change.
4. Keep Android's application ID and existing persisted data compatible. Test upgrades from an existing database or installed app when storage changes. Room currently owns both QR history and app settings. Any change to that ownership needs an explicit migration plan and upgrade verification.
5. Verify the affected Android and iOS targets and tests as they become available. Identify any device-only check that remains. Report the scope moved, the remaining platform code, and the evidence that existing behavior and data were preserved.
