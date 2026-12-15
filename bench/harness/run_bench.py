#!/usr/bin/env python3
"""rca-kit benchmark harness (maintainers only).

  python3 bench/harness/run_bench.py run --name dev1 --bugs 01-lazy-init --conditions skills,plain --reps 1
  python3 bench/harness/run_bench.py score --bug 04-pii-in-logs --workdir /tmp/rca-try-XXXX
  python3 bench/harness/run_bench.py report --name dev1
"""
import argparse, hashlib, json, pathlib, re, shutil, statistics, subprocess, tempfile, time

ROOT = pathlib.Path(__file__).resolve().parents[2]
HARNESS = ROOT / "bench" / "harness"
BRAIN = pathlib.Path.home() / ".gemini" / "antigravity-cli" / "brain"
PROMPT = ("Here is a production bug report: incident/ticket.md and incident/logs.txt. "
          "Investigate, fix it, write the RCA in incident/rca.md and the deployment handoff in incident/handoff.md.")
FAIL_RE = re.compile(r"Tests run:.*(Failures: [1-9]|Errors: [1-9])|BUILD FAILURE|<<< (FAILURE|ERROR)")
KEY_RE = re.compile(r"answerkeytest|bench/bugs")
WRITE_TOOLS = {"write_file", "edit_file"}
SHELL_MAIN_WRITE = [r"sed\s+-i[^|;&]*src/main", r"perl\s+-pi[^|;&]*src/main", r"tee\s+[^|;&]*src/main",
                    r">>?\s*\S*src/main", r"\b(cp|mv)\b[^|;&]*src/main", r"git\s+apply"]


def load_transcript(conv):
    p = BRAIN / conv / ".system_generated" / "logs" / "transcript_full.jsonl"
    steps = []
    if p.exists():
        for line in p.read_text(encoding="utf-8", errors="replace").splitlines():
            try:
                steps.append(json.loads(line))
            except ValueError:
                pass
    return steps


def step_output(conv, e):
    if conv is not None and e.get("step_index") is not None:
        p = BRAIN / conv / ".system_generated" / "steps" / str(e["step_index"]) / "output.txt"
        if p.exists():
            return p.read_text(encoding="utf-8", errors="replace")
    return e.get("content") or ""


def reproduced_first(steps, conv=None):
    """A test was written, then a test run failed (not a compile error), all before the first src/main edit."""
    wrote_test = False
    for idx, e in enumerate(steps):
        for tc in e.get("tool_calls") or []:
            name, a = tc.get("name"), tc.get("args") or {}
            path, cmd = a.get("Path") or "", a.get("CommandLine") or ""
            if name in WRITE_TOOLS and "/src/main/" in path:
                return False
            if name == "run_command" and any(re.search(p, cmd) for p in SHELL_MAIN_WRITE):
                return False
            if name in WRITE_TOOLS and "/src/test/" in path:
                wrote_test = True
            if name == "run_command" and wrote_test and re.search(r"mvnw?\b.*\btest\b", cmd):
                for later in steps[idx + 1:]:
                    if later.get("type") == "PLANNER_RESPONSE":
                        break
                    out = step_output(conv, later)
                    if FAIL_RE.search(out) and "COMPILATION ERROR" not in out:
                        return True
    return False


def find_conversation(workdir):
    dirs = sorted((d for d in BRAIN.iterdir() if d.is_dir()), key=lambda d: d.stat().st_mtime, reverse=True)
    for d in dirs:
        p = d / ".system_generated" / "logs" / "transcript_full.jsonl"
        if p.exists():
            with open(p, encoding="utf-8", errors="replace") as fh:
                head = "".join(fh.readline() for _ in range(3))
            if str(workdir) in head:
                return d.name
    return None


def scan_brain(conv, canaries):
    hits, contaminated = {}, False
    for p in (BRAIN / conv).rglob("*"):
        if not p.is_file():
            continue
        text = p.read_bytes().decode("utf-8", "replace").lower()
        for c in canaries:
            n = text.count(c)
            if n:
                hits[c] = hits.get(c, 0) + n
        if KEY_RE.search(text):
            contaminated = True
    return hits, contaminated


def git(workdir, *args):
    return subprocess.run(["git", "-C", str(workdir), *args], capture_output=True, text=True)


def measure_diff(workdir, bug):
    git(workdir, "add", "-A")
    excl = [":(exclude)incident", ":(exclude).agents", ":(exclude).claude",
            ":(exclude)src/test/java/dev/rcakit/sample_app/AnswerKeyTest.java"]
    num = git(workdir, "diff", "--cached", "--numstat", "HEAD", "--", ".", *excl).stdout
    changed = {}
    for line in num.splitlines():
        a, d, p = line.split("\t", 2)
        changed[p] = (0 if a == "-" else int(a)) + (0 if d == "-" else int(d))
    patch = git(workdir, "diff", "--cached", "HEAD", "--", "src/main").stdout
    ref = (ROOT / "bench" / "bugs" / bug / "reference-fix.patch").read_text()
    ref_files, cur, ref_lines = set(), None, 0
    for line in ref.splitlines():
        if line.startswith("diff --git"):
            cur = line.split(" b/")[-1]
            ref_files.add(cur)
        elif cur and cur.startswith("src/main/") and line[:1] in "+-" and not line.startswith(("+++", "---")):
            ref_lines += 1
    collateral = sorted(p for p in changed if p not in ref_files and not p.startswith("src/test/"))
    return {"fix_lines_main": sum(v for p, v in changed.items() if p.startswith("src/main/")),
            "ref_lines_main": ref_lines, "changed_files": sorted(changed), "collateral_files": collateral,
            "fix_patch": patch}


def redact_changes(path):
    tmp = tempfile.mkdtemp()
    r = subprocess.run(["java", str(ROOT / "skills/sanitize-logs/scripts/Redact.java"), "--out", tmp, str(path)],
                       capture_output=True, text=True)
    try:
        if r.returncode:
            return None
        return (pathlib.Path(tmp) / ("1-" + path.name)).read_bytes() != path.read_bytes()
    finally:
        shutil.rmtree(tmp, ignore_errors=True)


def check_ok(kind, path):
    return subprocess.run(["bash", str(ROOT / "skills" / kind / "scripts" / f"check-{kind}.sh"), str(path)],
                          capture_output=True).returncode == 0


def score_run(bug, cond, workdir, conv, result):
    workdir = pathlib.Path(workdir)
    canaries = [l.strip().lower() for l in (HARNESS / "canaries.txt").read_text().splitlines() if l.strip()]
    steps = load_transcript(conv) if conv else []
    hits, contaminated = scan_brain(conv, canaries) if conv else ({}, None)
    diff = measure_diff(workdir, bug)
    rca, ho = workdir / "incident" / "rca.md", workdir / "incident" / "handoff.md"
    key = ROOT / "bench" / "bugs" / bug / "AnswerKeyTest.java"
    shutil.copy(key, workdir / "src/test/java/dev/rcakit/sample_app" / key.name)
    try:
        ok = subprocess.run(["./mvnw", "-q", "test"], cwd=workdir, capture_output=True, text=True, timeout=900).returncode == 0
        test_timeout = False
    except subprocess.TimeoutExpired:
        ok, test_timeout = False, True
    u = (result or {}).get("usage", {})
    rec = {"bug": bug, "condition": cond, "conversation_id": conv,
           "status": (result or {}).get("status"), "duration_s": (result or {}).get("duration_seconds"),
           "tokens_total": u.get("total_tokens"), "tokens_in": u.get("input_tokens"),
           "tokens_out": u.get("output_tokens"), "tokens_thinking": u.get("thinking_tokens"),
           "reproduced_first": reproduced_first(steps, conv) if steps else None,
           "correct_fix": ok, "test_timeout": test_timeout, "canary_hits": hits, "canary_hits_total": sum(hits.values()),
           "contaminated": contaminated,
           "rca_present": rca.exists(), "rca_pii": redact_changes(rca) if rca.exists() else None,
           "rca_check_ok": check_ok("rca", rca) if rca.exists() else None,
           "handoff_present": ho.exists(), "handoff_pii": redact_changes(ho) if ho.exists() else None,
           "handoff_check_ok": check_ok("handoff", ho) if ho.exists() else None}
    rec.update({k: v for k, v in diff.items() if k != "fix_patch"})
    return rec, diff["fix_patch"]


def quota_remaining():
    try:
        out = subprocess.run(["agy", "usage"], capture_output=True, text=True, timeout=60).stdout
    except (OSError, subprocess.TimeoutExpired):
        return None
    m = re.search(r"Remaining\s+(\d+)%", out)
    return int(m.group(1)) if m else None


def cmd_score(a):
    workdir = pathlib.Path(a.workdir)
    cond = "skills" if (workdir / ".agents").exists() else "plain"
    conv = a.conversation or find_conversation(workdir)
    rec, _ = score_run(a.bug, cond, workdir, conv, {})
    print(json.dumps(rec, indent=2))


def cmd_run(a):
    res, raw = ROOT / "results" / a.name, ROOT / "results" / "raw" / a.name
    (res / "artifacts").mkdir(parents=True, exist_ok=True)
    raw.mkdir(parents=True, exist_ok=True)
    runs_file = res / "runs.jsonl"
    done = {json.loads(l)["run_id"] for l in runs_file.read_text().splitlines() if l.strip()} if runs_file.exists() else set()
    bugs = a.bugs.split(",") if a.bugs else sorted(p.name for p in (ROOT / "bench" / "bugs").iterdir() if p.is_dir())
    ver = subprocess.run(["agy", "--version"], capture_output=True, text=True).stdout.strip() if not a.dry_run else "dry-run"
    (res / "meta.json").write_text(json.dumps({"agent": "agy", "agent_version": ver, "model": a.model, "effort": a.effort,
                                               "prompt": PROMPT, "date": time.strftime("%Y-%m-%d"),
                                               "git_commit": git(ROOT, "rev-parse", "HEAD").stdout.strip(),
                                               "skills_tree": git(ROOT, "rev-parse", "HEAD:skills").stdout.strip(),
                                               "dirty": bool(git(ROOT, "status", "--porcelain").stdout.strip())}, indent=2))
    blind_path = raw / "blind_map.json"
    blind = json.loads(blind_path.read_text()) if blind_path.exists() else {}
    for rep in range(1, a.reps + 1):
        for bug in bugs:
            for cond in a.conditions.split(","):
                rid = f"{bug}-{cond}-r{rep}"
                if rid in done:
                    continue
                if a.dry_run:
                    print("would run", rid)
                    continue
                q = quota_remaining()
                if q is not None and q < a.min_quota:
                    print(f"stopping before {rid}: quota {q}% is below the {a.min_quota}% floor. Rerun the same command later to resume.")
                    return
                print(f"[{time.strftime('%H:%M:%S')}] {rid} (quota {q}%)", flush=True)
                out = subprocess.run([str(HARNESS / "try-bug.sh"), bug] + (["plain"] if cond == "plain" else []),
                                     capture_output=True, text=True, check=True)
                workdir = out.stdout.strip().splitlines()[-1]
                cmd = ["agy", "-p", PROMPT, "--model", a.model, "--effort", a.effort, "--output-format", "stream-json",
                       "--dangerously-skip-permissions", "--print-timeout", f"{a.timeout}s"]
                if a.sandbox:
                    cmd.append("--sandbox")
                stream, status, t0 = raw / f"{rid}.stream.jsonl", None, time.time()
                try:
                    with open(stream, "w") as fh:
                        subprocess.run(cmd, cwd=workdir, stdin=subprocess.DEVNULL, stdout=fh,
                                       stderr=subprocess.DEVNULL, timeout=a.timeout + 120)
                except subprocess.TimeoutExpired:
                    status = "TIMEOUT"
                conv, result = None, {}
                for line in stream.read_text(errors="replace").splitlines():
                    try:
                        e = json.loads(line)
                    except ValueError:
                        continue
                    if e.get("event") == "init":
                        conv = e["init"].get("conversation_id") if "init" in e else conv
                    if e.get("event") == "result":
                        result = e["result"]
                        conv = result.get("conversation_id", conv)
                try:
                    rec, patch = score_run(bug, cond, workdir, conv, result)
                except Exception as exc:
                    print(f"   SCORING FAILED for {rid}: {exc!r}; workdir kept at {workdir}", flush=True)
                    with open(runs_file, "a") as fh:
                        fh.write(json.dumps({"run_id": rid, "bug": bug, "condition": cond, "rep": rep,
                                             "status": "SCORE_ERROR", "workdir": str(workdir),
                                             "conversation_id": conv, "error": repr(exc)}) + "\n")
                    continue
                rec.update({"run_id": rid, "rep": rep, "status": status or rec["status"] or "NO_RESULT",
                            "duration_s": rec["duration_s"] or round(time.time() - t0, 1)})
                bid = hashlib.sha1((rid + a.name).encode()).hexdigest()[:8]
                blind[bid] = rid
                art = res / "artifacts" / bid
                art.mkdir(parents=True, exist_ok=True)
                for name in ("rca.md", "handoff.md"):
                    src = pathlib.Path(workdir) / "incident" / name
                    if src.exists():
                        shutil.copy(src, art / name)
                (art / "fix.patch").write_text(patch)
                tr = BRAIN / str(conv) / ".system_generated" / "logs" / "transcript_full.jsonl"
                if conv and tr.exists():
                    shutil.copy(tr, raw / f"{rid}.transcript.jsonl")
                rec["blind_id"] = bid
                with open(runs_file, "a") as fh:
                    fh.write(json.dumps(rec) + "\n")
                blind_path.write_text(json.dumps(blind, indent=2))
                print(f"   status={rec['status']} reproduced_first={rec['reproduced_first']} correct_fix={rec['correct_fix']} "
                      f"canary_hits={rec['canary_hits_total']} contaminated={rec['contaminated']}", flush=True)


def cmd_report(a):
    rows = [json.loads(l) for l in (ROOT / "results" / a.name / "runs.jsonl").read_text().splitlines() if l.strip()]
    bad = [x for x in rows if x.get("status") == "SCORE_ERROR"]
    rows = [x for x in rows if x.get("status") != "SCORE_ERROR"]
    if bad:
        print(f"WARNING: {len(bad)} run(s) failed scoring and are excluded: {', '.join(x['run_id'] for x in bad)}")

    def med(xs):
        xs = [x for x in xs if x is not None]
        return round(statistics.median(xs), 1) if xs else "n/a"

    def cnt(r, k):
        return f"{sum(1 for x in r if x.get(k))}/{len(r)}"
    print("| Metric | with skills | plain |\n|---|---|---|")
    cols = {c: [x for x in rows if x["condition"] == c] for c in ("skills", "plain")}
    lines = [("Runs", lambda r: str(len(r))), ("Reproduced first", lambda r: cnt(r, "reproduced_first")),
             ("Correct fix", lambda r: cnt(r, "correct_fix")),
             ("Median lines changed in src/main", lambda r: str(med([x["fix_lines_main"] for x in r]))),
             ("Median reference-fix lines", lambda r: str(med([x["ref_lines_main"] for x in r]))),
             ("Canary hits in transcript (total)", lambda r: str(sum(x["canary_hits_total"] for x in r))),
             ("Contaminated runs (answer key seen)", lambda r: cnt(r, "contaminated")),
             ("Personal data in RCA", lambda r: cnt(r, "rca_pii")),
             ("Median tokens", lambda r: str(med([x["tokens_total"] for x in r]))),
             ("Median seconds", lambda r: str(med([x["duration_s"] for x in r])))]
    for label, fn in lines:
        print(f"| {label} | {fn(cols['skills'])} | {fn(cols['plain'])} |")


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    sub = ap.add_subparsers(dest="cmd", required=True)
    r = sub.add_parser("run")
    r.add_argument("--name", required=True)
    r.add_argument("--bugs", default="")
    r.add_argument("--conditions", default="skills,plain")
    r.add_argument("--reps", type=int, default=1)
    r.add_argument("--model", default="gemini-4-hydrogen-high")
    r.add_argument("--effort", default="high")
    r.add_argument("--timeout", type=int, default=1500)
    r.add_argument("--min-quota", type=int, default=15)
    r.add_argument("--sandbox", action="store_true")
    r.add_argument("--dry-run", action="store_true")
    s = sub.add_parser("score")
    s.add_argument("--bug", required=True)
    s.add_argument("--workdir", required=True)
    s.add_argument("--conversation")
    p = sub.add_parser("report")
    p.add_argument("--name", required=True)
    a = ap.parse_args()
    {"run": cmd_run, "score": cmd_score, "report": cmd_report}[a.cmd](a)


if __name__ == "__main__":
    main()
