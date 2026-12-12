#!/usr/bin/env bash
# Usage: check-handoff.sh incident/handoff.md
set -uo pipefail
f="${1:?usage: check-handoff.sh FILE}"
here="$(cd "$(dirname "$0")" && pwd)"
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
fail=0
java "$here/../../sanitize-logs/scripts/Redact.java" --out "$tmp" "$f" > /dev/null || exit 2
if ! cmp -s "$f" "$tmp/1-$(basename "$f")"; then
  echo "FAIL: personal data or secrets on lines (values not shown):"
  diff "$f" "$tmp/1-$(basename "$f")" | grep -E '^[0-9]' | sed 's/[acd].*//' | sort -un | tr '\n' ' '; echo
  fail=1
fi
for h in "Change summary" "Risk" "Config" "Immediate mitigation" "Deploy order" "Rollback" "Post-deploy" "Data remediation" "Open items"; do
  grep -qiE "^## .*$h" "$f" || { echo "FAIL: missing section: $h"; fail=1; }
done
[ "$fail" -eq 0 ] && echo "OK: handoff checks passed"
exit "$fail"
