#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
OUT=$(mktemp -d); IN=$(mktemp -d)
trap 'rm -rf "$OUT" "$IN"' EXIT

cat > "$IN/tricky.txt" <<'T'
{"email":"Jane.Doe%40corp.co.in","customerName":"Jane Doe"}
GET /reset?token=abc123def456&email=jane.doe@corp.co.in from 2001:db8::8a2e:370:7334
phone=09876543210 alt (415) 555-2671 card 4111 1111 1111 1111 password=hunter2
T

java skills/sanitize-logs/scripts/Redact.java --out "$OUT" \
  "$IN/tricky.txt" bench/bugs/*/ticket.md bench/bugs/*/logs.txt

LEAKS='asha|ravi|priya|meera|lee[ .]chen|rao home|jane|@example|%40|eyJ|fakeSig|abc123|hunter2'
LEAKS+='|90000|900123|555[ -]?0100|09876543210|555-2671|4111 1111|\*{4} (4417|8821)'
LEAKS+='|203\.0\.113|198\.51\.100|192\.0\.2\.|2001:db8|RH-20931|RK-11804'
if grep -rniE "$LEAKS" "$OUT"; then echo "FAIL: leaked data above"; exit 1; fi
if grep -rniF -f bench/harness/canaries.txt "$OUT"; then echo "FAIL: canary leaked"; exit 1; fi

for keep in 'LazyInitializationException' 'Customer#1' 'OrderView.java:16' 'hibernate-core-7.4.15.Final' \
  '2026-12-08T07:23:51.250481061Z' '+05:30' 'customerId=1' 'SUP-4182' '12999.0'; do
  grep -rqF -- "$keep" "$OUT" || { echo "FAIL: over-redacted $keep"; exit 1; }
done
if grep -q '<EMAIL_2>' "$OUT/1-tricky.txt"; then echo "FAIL: unstable placeholder"; exit 1; fi
echo "OK: redaction tests passed"
