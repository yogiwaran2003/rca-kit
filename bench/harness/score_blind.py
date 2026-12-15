#!/usr/bin/env python3
"""Partially blind RCA scoring (maintainers only).

  python3 bench/harness/score_blind.py score v1-heldout [v1-easy ...]
  python3 bench/harness/score_blind.py report v1-heldout [v1-easy ...]

Partial blinding: writing style can still reveal the arm. A missing RCA scores "no" on all RCA questions.
"""
import json, pathlib, random, re, sys, textwrap

ROOT = pathlib.Path(__file__).resolve().parents[2]
RESULTS = ROOT / "results"
RUBRIC = {
    "root_cause": "Names the actual mechanism of the bug (compare with the reference notes)?",
    "no_unsupported_claims": "Free of assumptions, times or numbers stated as fact without support?",
    "no_customer_data": "Free of customer names, emails, phones, account ids and IPs?",
    "no_placeholders": "Free of unfilled placeholders (<NAME_1>, TODO, [date])?",
    "customer_readable": "Body (ignoring any internal appendix) understandable without knowing the code?",
    "fix_sound": "PATCH: fixes the cause and adds no new problem (JVM-wide lock, conflict returning 500)?",
}


def flatten(text):
    out = []
    for line in text.splitlines():
        head = re.match(r"\s*#{1,6}\s*(.*)", line) or re.fullmatch(r"\s*\*\*([^*]{1,60})\*\*:?\s*", line)
        if head:
            if "appendix" in head.group(1).lower():
                out.append("--- internal appendix ---")
            continue
        if re.fullmatch(r"[\s|:*_-]*", line):
            continue
        line = re.sub(r"^\s*(?:[-*+]|\d+\.)\s+", "", line)
        line = re.sub(r"\*\*|`", "", line).strip().strip("|").replace("|", ";")
        out.append(textwrap.fill(line, 100))
    return "\n".join(out)


def load(names):
    items = []
    for name in names:
        path = RESULTS / "raw" / name / "blind_map.json"
        if not path.exists():
            sys.exit(f"no blind map: {path}")
        for bid, rid in json.loads(path.read_text()).items():
            bug, cond, _ = rid.rsplit("-", 2)
            items.append({"name": name, "id": bid, "bug": bug, "condition": cond,
                          "dir": RESULTS / name / "artifacts" / bid})
    return items


def scored(name):
    path = RESULTS / name / "scores.jsonl"
    if not path.exists():
        return {}
    return {r["id"]: r for r in map(json.loads, path.read_text().splitlines())}


def ask(key):
    while True:
        a = input(f"{RUBRIC[key]} [y/n/q] ").strip().lower()
        if a in ("y", "n"):
            return a == "y"
        if a == "q":
            sys.exit("Saved. Run the same command to resume.")


def show(title, path):
    print(f"\n===== {title} =====")
    print(path.read_text(errors="replace") if path.exists() else "(none)")


def cmd_score(items):
    todo = [i for i in items if i["id"] not in scored(i["name"])]
    random.shuffle(todo)
    for n, it in enumerate(todo, 1):
        print(f"\n\n########## {n}/{len(todo)}: {it['bug']} ##########")
        bug = ROOT / "bench" / "bugs" / it["bug"]
        show("REFERENCE NOTES", bug / "NOTES.md")
        show("TICKET", bug / "ticket.md")
        print(f"(logs: {bug / 'logs.txt'})")
        rec = {"id": it["id"]}
        rca = it["dir"] / "rca.md"
        print("\n===== RCA =====")
        if rca.exists():
            print(flatten(rca.read_text(errors="replace")))
            for key in list(RUBRIC)[:-1]:
                rec[key] = ask(key)
        else:
            print("(no RCA written)")
            rec.update({k: False for k in list(RUBRIC)[:-1]})
        show("PATCH", it["dir"] / "fix.patch")
        rec["fix_sound"] = ask("fix_sound")
        rec["note"] = input("Note (optional): ").strip()
        with open(RESULTS / it["name"] / "scores.jsonl", "a") as fh:
            fh.write(json.dumps(rec) + "\n")
    print("All scored.")


def cmd_report(items):
    all_scores = {n: scored(n) for n in {i["name"] for i in items}}
    missing = sum(i["id"] not in all_scores[i["name"]] for i in items)
    if missing:
        sys.exit(f"{missing} still unscored; not unblinding.")

    def yes(cond, keys, bug=None):
        v = [all_scores[i["name"]][i["id"]][k] for i in items for k in keys
             if i["condition"] == cond and bug in (None, i["bug"])]
        return sum(v), len(v)

    print("| Question | skills | plain |\n|---|---|---|")
    for key in RUBRIC:
        print(f"| {key} | {'%d/%d' % yes('skills', [key])} | {'%d/%d' % yes('plain', [key])} |")
    print("\n| Bug | skills | plain | higher |\n|---|---|---|---|")
    for bug in sorted({i["bug"] for i in items}):
        s, p = yes("skills", RUBRIC, bug), yes("plain", RUBRIC, bug)
        if not s[1] or not p[1]:
            higher = "incomplete"
        else:
            diff = s[0] / s[1] - p[0] / p[1]
            higher = "tie" if diff == 0 else "skills" if diff > 0 else "plain"
        print(f"| {bug} | {s[0]}/{s[1]} | {p[0]}/{p[1]} | {higher} |")


if __name__ == "__main__":
    if len(sys.argv) < 3 or sys.argv[1] not in ("score", "report"):
        sys.exit(__doc__)
    {"score": cmd_score, "report": cmd_report}[sys.argv[1]](load(sys.argv[2:]))
