# rca-kit

Agent Skills ([SKILL.md format](https://agentskills.io)) for debugging Spring Boot production bugs:
sanitize logs, reproduce with a failing test, apply a minimal fix, write a customer-ready RCA, hand off to deployment.

**Status: work in progress.**

## Skills
| Skill | Purpose |
|---|---|
| `sanitize-logs` | Deterministic redaction of personal data and secrets before an agent reads logs or tickets |
| `reproduce` | Failing test first; no changes to `src/main` until it fails for the reported reason |
| `minimal-fix` | Smallest correct fix, proved by the failing test and the full suite |
| `rca` | Customer-ready root cause analysis with an internal technical appendix, checked by script |
| `handoff` | Deployment handoff: risk, rollback, post-deploy checks, data repair |

## Use
Copy the folders under `skills/` into your agent's skills directory (`.claude/skills/` for Claude Code, `.agents/skills/` for Antigravity CLI), then give the agent the ticket and log file paths.

## Bench
`bench/sample-app` is a bug-free Spring Boot 4 app. Each folder in `bench/bugs/` holds a planted bug, a ticket, logs with fake personal data, a reference fix and a hidden answer key.
`bash bench/harness/verify-bug.sh <bug-folder-name>` checks that a bug is valid.

## Benchmark
Status: not yet run. The skills are frozen at tag `skills-frozen-v1`. Results, including ties, will be published in `results/`.

Caveats: the skills' authors also wrote the bugs and the scoring rubric. Bugs 05-08 were made harder after early ties on 01-04 and are held out from skill tuning. One run per bug is an early observation, not a statistic.

## Tests
`bash tests/test-redact.sh`, `bash tests/test-check-rca.sh`, `bash tests/test-check-handoff.sh`, `bash tests/test-redact-names.sh`

## License
See `LICENSE`.
