#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
D=$(mktemp -d); trap 'rm -rf "$D"' EXIT
C=skills/handoff/scripts/check-handoff.sh
{ for h in "Change summary" "Risk and blast radius" "Config, data and schema changes" "Immediate mitigation" "Deploy order" Rollback "Post-deploy verification" "Data remediation" "Open items"; do
    printf '## %s\nNone needed.\n\n' "$h"; done; } > "$D/good.md"
bash $C "$D/good.md" > /dev/null || { echo "FAIL: good handoff rejected"; exit 1; }
{ cat "$D/good.md"; echo "Ask jane.doe@corp.co.in."; } > "$D/pii.md"
if bash $C "$D/pii.md" > /dev/null; then echo "FAIL: PII not caught"; exit 1; fi
grep -v '^## Rollback' "$D/good.md" > "$D/missing.md"
if bash $C "$D/missing.md" > /dev/null; then echo "FAIL: missing section not caught"; exit 1; fi
echo "OK: check-handoff tests passed"
