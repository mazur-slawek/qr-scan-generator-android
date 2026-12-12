---
name: qrezzy-compose-ui-review
description: Review or extract Compose UI in QREZZY and BrutalKit. Use for design-system boundaries, direct component adoption, shared tokens, previews, accessibility, and visual regression checks.
---

# QREZZY Compose UI Review

Read [the design-system boundary](../../../docs/architecture.md#design-system-boundary) and the Compose, localization, and accessibility sections of [AGENTS.md](../../../AGENTS.md).

1. Inspect the component and its call sites. Decide whether the behavior belongs to a feature, to shared QREZZY UI, or to the independent BrutalKit library.
2. Search BrutalKit for an existing component, token, or icon. Prefer a direct call. Keep a QREZZY composable when it owns app behavior such as hosting a dialog, choosing copy or artwork, or coordinating a feature.
3. For an extraction, make the shared API accept caller-supplied state, content, and actions where needed. Keep QR business rules, localized copy, illustrations, and app typography in QREZZY. Use `commonMain` for portable library UI and keep real platform integration at its boundary.
4. Check relevant states in light and dark themes. For controls, review labels, selection semantics, enabled state, and touch targets. For motion or rendering changes, verify the fallback used on older supported Android versions and check iOS when changing shared rendering. Add or update the affected BrutalKit previews.
5. Report which components, states, and devices were exercised. Describe visual and behavioral evidence separately from compilation results.
