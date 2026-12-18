#!/usr/bin/env python3
"""Extract self-produced reference metadata from the private source repo.

Reads decompiled sources read-only and emits ONLY derived metadata: class
names, method signatures, field declarations and body hashes. No source text,
no game assets and no mapping files ever leave the runner or enter the public
repository.

Usage:
  python tools/extract_signatures.py --token-file /path/to/token --write
  python tools/extract_signatures.py --verify        # CI, no token required
"""
from __future__ import annotations

import argparse
import base64
import hashlib
import json
import re
import sys
import urllib.error
import urllib.request
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parents[2]
DEV = ROOT / "devtools"
API = "https://api.github.com/repos/wjx-cookie/vanilla-backfill-ref"
OUT = DEV / "content-defs" / "signatures" / "26.4.json"

METHOD = re.compile(
    r"^\s*(?:public|protected|private)\s+(?:static\s+|final\s+|abstract\s+|synchronized\s+)*"
    r"(?:<[^>]+>\s+)?([\w<>\[\],.?$]+)\s+(\w+)\s*\(([^)]*)\)",
    re.M,
)
FIELD = re.compile(
    r"^\s*(?:public|protected|private)\s+(?:static\s+|final\s+|transient\s+|volatile\s+)*"
    r"([\w<>\[\],.?$]+)\s+(\w+)\s*(?:=|;)",
    re.M,
)
CLASS = re.compile(r"\b(?:class|interface|enum|record)\s+(\w+)")


def get(token: str | None, url: str) -> dict:
    headers = {"Accept": "application/vnd.github+json", "User-Agent": "vanilla-backfill/0.1"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(url, headers=headers)
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.load(r)


def tree(token: str) -> list[str]:
    d = get(token, f"{API}/git/trees/mc/26.4?recursive=1")
    if d.get("truncated"):
        print("::error::reference tree truncated; cannot guarantee full coverage")
        sys.exit(1)
    return [t["path"] for t in d["tree"] if t["path"].endswith(".java")]


def source(token: str, path: str) -> str:
    d = get(token, f"{API}/contents/{path}?ref=mc/26.4")
    return base64.b64decode("".join(d["content"].splitlines())).decode("utf-8", "replace")


def digest(text: str) -> str:
    return hashlib.sha256(text.encode()).hexdigest()


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--token-file")
    ap.add_argument("--write", action="store_true")
    ap.add_argument("--verify", action="store_true")
    args = ap.parse_args()

    token = Path(args.token_file).read_text().strip() if args.token_file else None
    if args.verify and not OUT.exists():
        print("::error::signatures/26.4.json missing; run extraction before build")
        sys.exit(1)
    if args.verify:
        d = json.loads(OUT.read_text())
        pins = (DEV / "sources" / "pins.yaml").read_text()
        if d["jar_sha1"] not in pins:
            print("::error::signature bundle jar_sha1 disagrees with sources/pins.yaml")
            sys.exit(1)
        ledger = yaml.safe_load((DEV / "content-defs" / "units.yaml").read_text())
        missing = [u["id"] for u in ledger["units"] if u["id"] not in d["units"]]
        if missing:
            print(f"::error::signature bundle misses {len(missing)} ledger units: {missing[:10]}")
            sys.exit(1)
        if d.get("truncated"):
            print("::error::signature bundle is truncated; re-run extraction")
            sys.exit(1)
        total = sum(len(v["classes"]) for v in d["units"].values())
        if total != d["class_count"]:
            print(f"::error::class_count {d['class_count']} disagrees with sum {total}")
            sys.exit(1)
        print(f"signatures: {len(d['units'])} units, {d['class_count']} classes verified")
        return
    if not token:
        print("::error::--token-file required for extraction")
        sys.exit(1)

    paths = tree(token)
    print(f"[signatures] reference tree: {len(paths)} java files")
    result: dict = {
        "source": "26.4",
        "jar_sha1": "4c2bf9e253762186ec9d85a4583ace96caa2a82e",
        "ref_branch": "mc/26.4",
        "note": "derived metadata only; contains no game source text",
        "units": {},
        "class_count": 0,
        "truncated": False,
    }
    ledger = yaml.safe_load((DEV / "content-defs" / "units.yaml").read_text())
    entries = [(u["id"], u["keywords"]) for u in ledger["units"]]
    per_unit_cap = 24
    for unit, kws in entries:
        matched = [p for p in paths if any(k.lower() in Path(p).stem.lower() for k in kws)]
        # De-duplicate arbitration: a content name maps to one canonical class set.
        matched = sorted(set(matched))[:8]
        classes = []
        for p in matched:
            try:
                text = source(token, p)
            except urllib.error.HTTPError as exc:
                print(f"::warning::cannot read {p}: {exc}")
                continue
            m = CLASS.search(text)
            methods = [f"{a} {b}({c.replace(chr(10), ' ')})" for a, b, c in METHOD.findall(text)]
            fields = [f"{a} {b}" for a, b in FIELD.findall(text)]
            classes.append({
                "path": p,
                "name": m.group(1) if m else Path(p).stem,
                "body_sha256": digest(text),
                "methods": methods[:per_unit_cap],
                "method_count": len(methods),
                "fields": fields[:per_unit_cap],
            })
            result["class_count"] += 1
        result["units"][unit] = {"keywords": list(kws), "classes": classes}
        print(f"[signatures] {unit}: {len(classes)} classes")

    if args.write:
        OUT.parent.mkdir(parents=True, exist_ok=True)
        OUT.write_text(json.dumps(result, indent=2, ensure_ascii=False) + "\n")
        print(f"[signatures] wrote {OUT.relative_to(ROOT)}")
    else:
        print(json.dumps({"units": len(result["units"]), "class_count": result["class_count"]}))


if __name__ == "__main__":
    main()
