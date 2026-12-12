---
name: qrezzy-task-handoff
description: Prepare a scoped QREZZY task brief for a coding agent. Use for delegated implementation, investigation, or review and for checking the returned work before integration.
---

# QREZZY Task Handoff

## Prepare the brief

Read [AGENTS.md](../../../AGENTS.md) and the relevant part of [architecture.md](../../../docs/architecture.md). State the repository, intended branch or base commit if known, current migration stage, and the task-specific skill paths. Use repository-relative paths so the brief works in another checkout.

Include the following information in the brief.

1. State the outcome, whether the assignment is read-only or allows local edits, and the in-scope behavior. Name the files or entry points that help locate the work.
2. Give observable acceptance criteria and relevant verification commands. Include constraints that affect the patch, such as preserving saved data or keeping app-specific content out of BrutalKit.
3. Ask the worker to return changed paths, the reasoning for material decisions, exact commands and results, and any assumptions or skipped checks.
4. Ask the worker to return local changes for review. Follow the repository's Git workflow for any requested commit. Keep credentials and ignored local configuration out of the brief.

## Review the returned work

Check the diff against the agreed base and acceptance criteria. Inspect affected callers and run the relevant checks yourself where the environment permits. Distinguish your verification from checks reported by the worker.

Report the result, rationale, findings, and remaining gaps. Use [qrezzy-git-review](../qrezzy-git-review/SKILL.md) when proposing a commit.
