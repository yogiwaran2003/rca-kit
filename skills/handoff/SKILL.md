---
name: handoff
description: Writes the deployment handoff for a fixed Spring Boot incident: what changed, risk, rollback, post-deploy checks and data repair. Use after a fix is verified, when the change needs to be handed to whoever deploys it.
---
# Deployment handoff

## Steps
1. Write `incident/handoff.md` using `references/handoff-template.md`, from the diff and test results you actually ran.
2. Run `bash <this-skill-dir>/scripts/check-handoff.sh incident/handoff.md` and fix until it prints OK.

## Rules
- Do not deploy, tag, push or merge. Hand off only.
- No names, emails, phones, account ids, IPs, tokens or placeholders. Say "the customer" and the ticket id.
- Do not invent infrastructure commands or dashboards you were not given. If unknown, write "not provided".
- State whether config, schema or data changes are needed, and whether stored data is wrong and must be repaired.
- Give rollback as a concrete step, and post-deploy checks as expected versus bad signals.
- Claim only tests you ran.
- List immediate mitigations that stop the harm before the fix ships (rollback to a known-good release, a config or log-level change) with their trade-offs.
