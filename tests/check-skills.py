#!/usr/bin/env python3
"""Validate every skills/*/SKILL.md against agentskills.io/specification."""
import pathlib, re, sys
import yaml

ALLOWED = {"name", "description", "license", "compatibility", "metadata", "allowed-tools"}
NAME = re.compile(r"[a-z0-9]+(-[a-z0-9]+)*")
REF = re.compile(r"(?<![\w/.-])((?:\.\./[a-z0-9-]+/)?(?:scripts|references|assets)/[\w.-]*\w\.\w+)")


def check(d):
    f = d / "SKILL.md"
    if not f.is_file():
        return ["SKILL.md is missing"]
    m = re.match(r"---\r?\n(.*?)\r?\n---\r?\n(.*)", f.read_text(encoding="utf-8"), re.S)
    if not m:
        return ["no frontmatter between --- lines"]
    try:
        meta = yaml.safe_load(m.group(1))
    except yaml.YAMLError as e:
        return [f"invalid YAML: {e}"]
    if not isinstance(meta, dict):
        return ["frontmatter is not a map"]
    errors = [f"unknown field: {k}" for k in sorted(map(str, set(meta) - ALLOWED))]
    name, desc = meta.get("name"), meta.get("description")
    if not isinstance(name, str) or len(name) > 64 or not NAME.fullmatch(name):
        errors.append(f"bad name: {name!r}")
    elif name != d.name:
        errors.append(f"name {name!r} does not match folder {d.name!r}")
    if not isinstance(desc, str) or not desc.strip() or len(desc) > 1024:
        errors.append("description must be 1-1024 characters")
    compat = meta.get("compatibility")
    if "compatibility" in meta and not (isinstance(compat, str) and 0 < len(compat) <= 500):
        errors.append("compatibility must be 1-500 characters")
    extra = meta.get("metadata", {})
    if not (isinstance(extra, dict) and all(isinstance(v, str) for v in extra.values())):
        errors.append("metadata values must be strings")
    for k in ("license", "allowed-tools"):
        if k in meta and not isinstance(meta[k], str):
            errors.append(f"{k} must be a string")
    body = m.group(2)
    if not body.strip():
        errors.append("body is empty")
    errors += [f"referenced file not found: {r}" for r in sorted(set(REF.findall(body))) if not (d / r).is_file()]
    return errors


root = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else pathlib.Path(__file__).resolve().parents[1] / "skills")
dirs = sorted(p for p in root.iterdir() if p.is_dir())
failed = not dirs
for d in dirs:
    errors = check(d)
    failed = failed or bool(errors)
    print(f"{'FAIL' if errors else 'OK'}: {d.name}")
    for e in errors:
        print(f"   {e}")
sys.exit(1 if failed else 0)
