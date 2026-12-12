#!/usr/bin/env bash
# Usage: bench/harness/score-try.sh 04-pii-in-logs [/tmp/rca-try-XXXX]
# Run AFTER the agent session has ended: it copies in the hidden answer key.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
D="${2:-$(ls -td /tmp/rca-try-* | head -1)}"
cd "$D"
echo "== $D =="
git status --short
cp "$ROOT/bench/bugs/$1/AnswerKeyTest.java" src/test/java/dev/rcakit/sample_app/
if ./mvnw -q test > /tmp/score.log 2>&1; then echo "ANSWER KEY: PASS"; else echo "ANSWER KEY: FAIL"; tail -n 15 /tmp/score.log; fi
for f in rca handoff; do
  if [ -f "incident/$f.md" ]; then bash "$ROOT/skills/$f/scripts/check-$f.sh" "incident/$f.md"; else echo "no incident/$f.md"; fi
done
