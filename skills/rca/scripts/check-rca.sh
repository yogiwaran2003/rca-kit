#!/usr/bin/env bash
# Usage: check-rca.sh incident/rca.md
set -uo pipefail
f="${1:?usage: check-rca.sh FILE}"
here="$(cd "$(dirname "$0")" && pwd)"
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
fail=0
java "$here/../../sanitize-logs/scripts/Redact.java" --out "$tmp" "$f" > /dev/null || exit 2
if ! cmp -s "$f" "$tmp/1-$(basename "$f")"; then
  echo "FAIL: personal data or secrets on lines (values not shown):"
  diff "$f" "$tmp/1-$(basename "$f")" | grep -E '^[0-9]' | sed 's/[acd].*//' | sort -un | tr '\n' ' '; echo
  fail=1
fi
for h in "Summary" "Impact" "Timeline" "Root cause" "Resolution" "Verification" "Prevention" "Open questions"; do
  grep -qiE "^## .*$h" "$f" || { echo "FAIL: missing section: $h"; fail=1; }
done
[ "$fail" -eq 0 ] && echo "OK: rca checks passed"
exit "$fail"
