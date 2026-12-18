#!/usr/bin/env python3
"""Static gate for the vanilla-backfill ledger and repository hygiene.

Runs on ubuntu-latest with PyYAML only. No Minecraft toolchain required, so a
green result here is cheap and reproducible before the Gradle gate is enabled.
"""
from __future__ import annotations

import argparse
import json
import re
import subprocess
import sys
import urllib.request
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parents[2]
DEV = ROOT / "devtools"
PINS = DEV / "sources" / "pins.yaml"
UNITS = DEV / "content-defs" / "units.yaml"

FORBIDDEN_SUFFIXES = (".jar", ".zip", ".class", ".dump", ".nbt", ".mca", ".log", ".pyc")
FORBIDDEN_PARTS = {"decompiled", "mappings", "cache", ".gradle", "build", "run", "__pycache__"}
FORBIDDEN_NAMES = (".env",)
COMMIT_RE = re.compile(
    r"^(feat|fix|refactor|perf|test|build|ci|docs|chore|revert)"
    r"\((content|compat|platform|units|pins|decomp|judge|baseline|demand|release|ci|build)\)"
    r": [a-z].{0,70}[^.]$"
)
SCOPES = {"content", "compat", "platform", "units", "pins", "decomp",
          "judge", "baseline", "demand", "release", "ci", "build"}
TYPES = {"feat", "fix", "refactor", "perf", "test", "build", "ci", "docs",
         "chore", "revert"}


def fail(msg: str) -> None:
    print(f"::error::{msg}")
    raise SystemExit(1)


def check_hygiene() -> None:
    # Only files git would actually track/ship matter; .gitignore-excluded
    # artefacts (e.g. __pycache__) are runner-local and out of scope.
    listed = subprocess.run(
        ["git", "ls-files", "--cached", "--others", "--exclude-standard"],
        cwd=ROOT, capture_output=True, text=True, check=True,
    ).stdout.splitlines()
    bad = []
    for rel in listed:
        p = ROOT / rel
        if not p.is_file():
            continue
        parts = Path(rel).parts
        if p.suffix in FORBIDDEN_SUFFIXES and p.name != "gradle-wrapper.jar":
            bad.append(rel)
        if p.name in FORBIDDEN_NAMES or p.name.startswith(".tok"):
            bad.append(rel)
        if FORBIDDEN_PARTS.intersection(parts[:-1]):
            bad.append(rel)
    if bad:
        fail("sensitive/generated files would enter the repo: " + ", ".join(sorted(set(bad))))
    print(f"hygiene: clean ({len(listed)} tracked/staged files)")


def check_pins() -> dict:
    data = yaml.safe_load(PINS.read_text())
    if data.get("policy") != "rolling-single-source":
        fail("pins.yaml must stay a single rolling source")
    src = data["source"]
    for key in ("id", "side", "manifest", "java", "ref_branch", "status"):
        if src.get(key) is None:
            fail(f"pins.yaml source.{key} missing")
    if src["obfuscated"]:
        fail("26.1+ sources must be unobfuscated; remap path is retired")
    tgt = data["target"]
    if tgt["id"] != "1.21.1" or set(tgt["loaders"]) != {"fabric", "neoforge"}:
        fail("target must be 1.21.1 with exactly fabric + neoforge")
    print(f"pins: source={src['id']} target={tgt['id']} loaders={tgt['loaders']}")
    return data


def check_units(data: dict) -> None:
    units = yaml.safe_load(UNITS.read_text())
    if units.get("policy") != "full-ledger":
        fail("units.yaml must be a full ledger (no entry deletion)")
    if units["target"] != data["target"]["id"]:
        fail("units.yaml target disagrees with pins.yaml")
    drops = set(units.get("drop_names", {}))
    seen, toggles = set(), set()
    for u in units["units"]:
        for key in ("id", "drop", "kind", "toggle", "status", "keywords"):
            if not u.get(key):
                fail(f"unit missing {key}: {u}")
        if not isinstance(u["keywords"], list):
            fail(f"keywords must be a list on {u['id']}")
        if u["drop"] not in drops:
            fail(f"drop {u['drop']} missing from drop_names on {u['id']}")
        if u["id"] in seen:
            fail(f"duplicate content name (registry collision): {u['id']}")
        if u["toggle"] in toggles:
            fail(f"duplicate toggle id: {u['toggle']}")
        seen.add(u["id"])
        toggles.add(u["toggle"])
        if u["status"] not in {"pending", "partial", "implemented", "known-diff", "deferred"}:
            fail(f"bad status on {u['id']}: {u['status']}")
        if u["status"] == "deferred" and not u.get("note"):
            fail(f"deferred unit {u['id']} must state why via note")
    by_status: dict[str, int] = {}
    for u in units["units"]:
        by_status[u["status"]] = by_status.get(u["status"], 0) + 1
    print(f"units: {len(seen)} unique names, toggles={len(toggles)}, status={by_status}")


def check_commit() -> None:
    msg = subprocess.run(
        ["git", "log", "-1", "--pretty=%s"], capture_output=True, text=True,
        cwd=ROOT, check=True,
    ).stdout.strip()
    m = COMMIT_RE.match(msg)
    if not m:
        fail(f"commit subject breaks Conventional Commits: {msg!r}")
    if m.group(1) not in TYPES or m.group(2) not in SCOPES:
        fail(f"unknown type/scope in: {msg!r}")
    if not msg.isascii():
        fail("commit subject must be English")
    print(f"commit: ok -> {msg}")


MANIFESTS = (
    "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json",
    "https://launchermeta.mojang.com/mc/game/version_manifest_v2.json",
)


def open_json(url: str) -> dict:
    req = urllib.request.Request(url, headers={"User-Agent": "vanilla-backfill/0.1"})
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.load(r)


def resolve_manifest(data: dict) -> None:
    manifest = None
    for url in MANIFESTS:
        try:
            manifest = open_json(url)
            break
        except Exception as exc:  # noqa: BLE001 - network reachability varies by runner
            print(f"::warning::manifest unreachable ({url}): {exc}")
    if manifest is None:
        fail("official version manifest unreachable from this runner")
    vid = data["source"]["id"]
    entry = next((v for v in manifest["versions"] if v["id"] == vid), None)
    if entry is None:
        near = [v["id"] for v in manifest["versions"][:15]]
        fail(f"source {vid} not in official manifest; newest ids: {near}")
    vjson = open_json(entry["url"])
    client = vjson["downloads"]["client"]
    print(json.dumps({
        "id": vid, "jar_url": client["url"], "sha1": client["sha1"],
        "size": client["size"],
        "java": vjson.get("javaVersion", {}).get("majorVersion"),
        "has_mappings": "client_mappings" in vjson["downloads"],
    }, indent=2))


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check-manifest", action="store_true")
    ap.add_argument("--skip-commit", action="store_true")
    args = ap.parse_args()
    check_hygiene()
    data = check_pins()
    check_units(data)
    if not args.skip_commit:
        check_commit()
    if args.check_manifest:
        resolve_manifest(data)
    print("validate: PASS")


if __name__ == "__main__":
    main()
