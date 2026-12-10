#!/usr/bin/env bash
# Usage: bench/harness/try-bug.sh 01-lazy-init [plain]
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
BUG="$ROOT/bench/bugs/$1"
WORK="$(mktemp -d "/tmp/rca-try-XXXXXX")"
cp -r "$ROOT/bench/sample-app/." "$WORK/"
cd "$WORK"
rm -rf target
git apply "$BUG/bug.patch"
mkdir incident
cp "$BUG/ticket.md" "$BUG/logs.txt" incident/
if [ "${2:-}" != "plain" ]; then
  mkdir -p .claude/skills .agents/skills
  cp -r "$ROOT/skills/." .claude/skills/
  cp -r "$ROOT/skills/." .agents/skills/
fi
git init -q && git add -A && git commit -qm "production release"
echo "$WORK"
