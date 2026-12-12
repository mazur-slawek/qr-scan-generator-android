---
name: qrezzy-git-review
description: Review a QREZZY working tree, branch diff, or patch before commit. Use to assess changes, split a patch into commits, or propose commit messages for review.
---

# QREZZY Git Review

Read [AGENTS.md](../../../AGENTS.md) and [Git Flow](../../../docs/git-flow.md). Normal integration targets `develop`. Use the intended target from the brief for release or hotfix work.

1. Check the current branch and working tree. Review staged, unstaged, and untracked changes separately. For branch review, compare from the merge base with the intended target. State the base used if the target is unavailable or unverified.
2. Check that the patch satisfies the task and preserves unrelated changes. Follow affected callers and tests beyond the changed lines when behavior or contracts change. Report concrete findings with a file location, the triggering case, and its impact.
3. Propose cohesive commits that can be reviewed and verified independently. For each, report what changed, why it is grouped that way, and relevant check results. Propose a commit title and body that follow the repository's conventions.
4. Return the proposal for review. For commits and remote actions, follow the repository's Git rules in [AGENTS.md](../../../AGENTS.md).
