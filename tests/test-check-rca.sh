#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
D=$(mktemp -d); trap 'rm -rf "$D"' EXIT
C=skills/rca/scripts/check-rca.sh
{ for h in Summary Impact Timeline "Root cause" Resolution Verification Prevention "Open questions and assumptions"; do
    printf '## %s\nOrders showed the wrong day for the customer.\n\n' "$h"; done; } > "$D/good.md"
bash $C "$D/good.md" > /dev/null || { echo "FAIL: good RCA rejected"; exit 1; }
{ cat "$D/good.md"; echo "Contact jane.doe@corp.co.in or +91 90000 00001."; } > "$D/pii.md"
if bash $C "$D/pii.md" > /dev/null; then echo "FAIL: PII not caught"; exit 1; fi
grep -v '^## Impact' "$D/good.md" > "$D/missing.md"
if bash $C "$D/missing.md" > /dev/null; then echo "FAIL: missing section not caught"; exit 1; fi
echo "OK: check-rca tests passed"
