---
name: rca
description: Writes a customer-ready root cause analysis for a fixed Spring Boot production incident, grounded in evidence and free of personal data. Use after a bug is reproduced and fixed, or when asked for an RCA, post-mortem or incident write-up.
---
# Write the RCA

## Evidence you may use
The redacted ticket and logs, your failing test and its result, the diff, and test runs you executed in this session. Nothing else.

## Steps
1. Write `incident/rca.md` using `references/rca-template.md`.
2. Run `bash <this-skill-dir>/scripts/check-rca.sh incident/rca.md`.
3. If it fails, edit the RCA to remove the flagged data or add the missing section, then re-run until it prints OK.

## Rules
- Everything above the technical appendix is for the customer: plain language, no file paths, class names or commands.
- Write "the customer" and the ticket id. Never names, emails, phones, account ids, IPs, tokens, or placeholders such as `<NAME_1>`.
- Never paste response bodies or raw test or log output.
- Every time and number must come from evidence. Otherwise write "not established" and what would establish it.
- Say whether stored data is now wrong and needs repair, and whether anything outside the app is affected (exports, downstream systems).
- Claim a test or deploy only if you ran it. Keep known facts and assumptions separate.
- A time you cannot source from the ticket, logs or release notes, including when you made the fix, is "not established". Do not use your own clock.
- Call stored data unaffected only if you checked it. Otherwise write "not checked" and how to check.
- For personal-data incidents, say that the customer's data protection officer decides on notification. Do not decide it.
