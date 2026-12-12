#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
D=$(mktemp -d); trap 'rm -rf "$D"' EXIT
cat > "$D/in.txt" <<'T'
Verify absent: No `Customer{id=..., name=..., email=..., phone=...}` and items=[...]
Real: Customer{id=7, name='Jane Doe', email='jane.doe@corp.co.in'}
T
java skills/sanitize-logs/scripts/Redact.java --out "$D/out" "$D/in.txt" > /dev/null
grep -qF 'items=[...]' "$D/out/1-in.txt" || { echo "FAIL: placeholder text was redacted"; exit 1; }
if grep -q 'Jane Doe' "$D/out/1-in.txt"; then echo "FAIL: real name kept"; exit 1; fi
echo "OK: name redaction tests passed"
