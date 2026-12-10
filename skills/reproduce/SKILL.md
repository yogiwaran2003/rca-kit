---
name: reproduce
description: Reproduces a Spring Boot production bug as a failing test before any fix. Use when a bug report, customer ticket, stack trace or log needs investigating or fixing in a Java Spring Boot codebase.
---
# Reproduce before fixing

## Gate
Do not edit `src/main` until a test fails for the reported reason.

## Steps
1. Redact the ticket and logs with the `sanitize-logs` skill. Read only the redacted copies.
2. Write down the symptom as: given X, expected Y, got Z. Note release, time and affected endpoint.
3. Run the existing tests. Record anything already failing.
4. Trace the path from entry point to failure, reading the code. Name each class and method.
5. State one hypothesis. Check `references/spring-failure-patterns.md` if the cause is not obvious.
6. Write the test, following `references/writing-repro-tests.md`.
7. Run it. It must fail, and the failure must match the report. A compile error or setup error does not count.

## If you cannot reproduce
After three different hypotheses, stop. List what you tried and the exact evidence still needed. Do not guess a fix.

## Report
- Test file and the command to run it
- The failing assertion output
- Code path from entry point to failure
- Other places with the same flaw
- Known from evidence, versus assumed
