#!/usr/bin/env bash
# Usage: bench/harness/verify-bug.sh 01-lazy-init
# Checks: visible suite green on bugged app, answer key red on bugged app, green after reference fix.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
BUG="$ROOT/bench/bugs/$1"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

cp -r "$ROOT/bench/sample-app/." "$WORK/"
cd "$WORK"
rm -rf target
TEST_DIR=src/test/java/dev/rcakit/sample_app

git apply "$BUG/bug.patch"
echo "== visible suite on bugged app (expect GREEN) =="
./mvnw -q test

cp "$BUG/AnswerKeyTest.java" "$TEST_DIR/"
echo "== answer key on bugged app (expect RED) =="
if ./mvnw -q test -Dtest=AnswerKeyTest > /dev/null 2>&1; then
  echo "FAIL: answer key passes on the bugged app"; exit 1
fi

git apply "$BUG/reference-fix.patch"
echo "== full suite + answer key on fixed app (expect GREEN) =="
./mvnw -q test
echo "OK: $1 verified"
