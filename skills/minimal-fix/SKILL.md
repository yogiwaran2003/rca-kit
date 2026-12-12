---
name: minimal-fix
description: Applies the smallest correct fix to a reproduced Spring Boot bug and proves it with the failing test and the full suite. Use after a failing reproduction test exists and the root cause is understood.
---
# Minimal fix

## Precondition
A test fails for the reported reason. If none does, use the `reproduce` skill first.

## Steps
1. State the root cause in one sentence, then the smallest change that removes it. Find every code path with the same cause and fix the shared cause once, not each symptom.
2. Change `src/main` only. Do not edit, delete, skip or loosen any existing test, and do not alter the reproducing test to make it pass.
3. Run the reproducing test (must pass), then the full suite (must pass).
4. Keep the reproducing test as the regression test.
5. Read your own diff and remove anything the cause does not require: refactors, formatting, renames, dependency or config changes.
6. Report the diff summary, test results, and fixes you considered and rejected, with reasons.

## Stop and ask first if the fix needs
A schema or API contract change, a new dependency, a config change that affects other behaviour, or the correct behaviour is ambiguous.

See `references/wrong-fixes.md`.
