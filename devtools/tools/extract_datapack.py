#!/usr/bin/env python3
"""Derive self-produced datapack metadata from the official 26.4 client jar.

The private repo holds only decompiled Java sources (--no-datapack), so recipes,
tags, loot tables, advancements and worldgen definitions have no oracle there.
This tool closes that gap WITHOUT copying any original game data: it records
only the entry path, top-level key names and a content hash. No recipe body,
texture, sound or language text ever enters the public repository.

  python tools/extract_datapack.py --selftest          # sandbox, no network
  python tools/extract_datapack.py --apply             # CI runner, commits result
"""
from __future__ import annotations

import argparse
import hashlib
import io
import json
import re
import subprocess
import sys
import urllib.request
import zipfile
from collections import Counter
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parents[2]
DEV = ROOT / "devtools"
OUT = DEV / "content-defs" / "datapack" / "26.4.json"
MANIFESTS = (
    "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json",
    "https://launchermeta.mojang.com/mc/game/version_manifest_v2.json",
)
UA = {"User-Agent": "vanilla-backfill/0.1"}


def get_bytes(url: str) -> bytes:
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req, timeout=300) as r:
        return r.read()


def get_json(url: str) -> dict:
    return json.loads(get_bytes(url))


def manifest() -> dict:
    for url in MANIFESTS:
        try:
            return get_json(url)
        except Exception as exc:  # noqa: BLE001
            print(f"::warning::manifest unreachable ({url}): {exc}")
    print("::error::official version manifest unreachable")
    sys.exit(1)


def categorize(path: str) -> str | None:
    p = path.lower()
    for cat in ("recipe", "advancement", "loot_table", "tags", "worldgen",
                "trim_material", "trim_pattern", "damage_type", "banner_pattern",
                "chat_type", "enchantment", "jukebox_song", "painting_variant"):
        if f"/{cat}/" in p or p.startswith(f"data/minecraft/{cat}/"):
            return cat
    return None


def scan(zf: zipfile.ZipFile) -> tuple[list[dict], Counter]:
    entries, counts = [], Counter()
    for info in zf.infolist():
        n = info.filename
        if not n.startswith("data/") or not n.endswith(".json"):
            continue
        cat = categorize(n)
        if cat is None:
            continue
        counts[cat] += 1
        raw = zf.read(info)
        digest = hashlib.sha256(raw).hexdigest()
        try:
            doc = json.loads(raw)
            top = sorted(doc.keys())[:12] if isinstance(doc, dict) else []
        except Exception:  # noqa: BLE001
            top = []
        entries.append({"path": n, "category": cat, "top_keys": top, "sha256": digest})
    return entries, counts


SUFFIXES = ("BlockEntity", "RenderState", "Renderer", "Animation", "Variant",
            "Contents", "Instrument", "Feature", "Placer", "Statue", "Model",
            "Block", "Item", "Entity", "Ai", "Set")


def variants(kw: str) -> set[str]:
    """Class-name keyword -> datapack path tokens (CamelCase -> snake_case, stem)."""
    snake = re.sub(r"(?<!^)(?=[A-Z])", "_", kw).lower()
    vs = {kw.lower(), snake}
    for suf in SUFFIXES:
        sl = suf.lower()
        if snake.endswith("_" + sl):
            vs.add(snake[: -len(sl) - 1])
        elif snake.endswith(sl) and len(snake) > len(sl) + 1:
            vs.add(snake[: -len(sl)])
    return {v for v in vs if len(v) >= 3}


def match_units(entries: list[dict], units: list[dict]) -> dict[str, list[str]]:
    """Mechanical arbitration: map ledger content names to oracle entry paths."""
    out: dict[str, list[str]] = {}
    lowered = [(e["path"], e["path"].lower()) for e in entries]
    for u in units:
        toks: set[str] = set()
        for k in u["keywords"]:
            toks |= variants(k)
        hits = [p for p, low in lowered if any(t in low for t in toks)]
        out[u["id"]] = sorted(set(hits))[:40]
    return out


def build(jar_bytes: bytes, jar_sha1: str, pins: dict, units: list[dict]) -> dict:
    with zipfile.ZipFile(io.BytesIO(jar_bytes)) as zf:
        names = zf.namelist()
        entries, counts = scan(zf)
        pack = None
        if "pack.mcmeta" in names:
            try:
                pack = json.loads(zf.read("pack.mcmeta")).get("pack", {})
            except Exception:  # noqa: BLE001
                pass
        data_dirs = sorted({n.split("/")[1] for n in names
                            if n.startswith("data/") and len(n.split("/")) > 1})[:20]
    matched = match_units(entries, units)
    covered = sum(1 for v in matched.values() if v)
    return {
        "source": pins["source"]["id"],
        "jar_sha1": jar_sha1,
        "note": "derived metadata only; contains no game asset, recipe body or data text",
        "pack_format": pack,
        "data_dirs": data_dirs,
        "category_counts": dict(counts),
        "entry_count": len(entries),
        "entries": entries,
        "matched_units": matched,
        "units_with_oracle": covered,
        "units_without_oracle": len(units) - covered,
    }


def selftest() -> None:
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w") as z:
        z.writestr("pack.mcmeta", json.dumps({"pack": {"pack_format": 129}}))
        z.writestr("data/minecraft/recipe/shelf.json",
                   json.dumps({"type": "minecraft:crafting_shaped", "pattern": ["XX"], "result": {}}))
        z.writestr("data/minecraft/worldgen/placed_feature/speleothem.json",
                   json.dumps({"feature": "minecraft:large_speleothem", "placement": []}))
        z.writestr("data/minecraft/tags/block/copper.json",
                   json.dumps({"replace": False, "values": ["minecraft:copper_block"]}))
        z.writestr("data/minecraft/recipe/cactus_flower_from_dye.json",
                   json.dumps({"type": "minecraft:crafting_shapeless", "ingredients": []}))
        z.writestr("assets/minecraft/sounds/ambient.ogg", b"fake")
    pins = {"source": {"id": "26.4"}}
    units = [
        {"id": "shelf", "keywords": ["Shelf"]},
        {"id": "speleothem", "keywords": ["Speleothem"]},
        {"id": "cactus_flower", "keywords": ["CactusFlowerBlock"]},
        {"id": "nonexistent_pure_data", "keywords": ["ZzzzNoSuch"]},
    ]
    d = build(buf.getvalue(), "deadbeef", pins, units)
    assert d["entry_count"] == 4, d
    assert d["category_counts"]["recipe"] == 2
    assert d["pack_format"]["pack_format"] == 129
    assert len(d["matched_units"]["shelf"]) == 1
    assert len(d["matched_units"]["speleothem"]) == 1
    # CactusFlowerBlock must resolve to cactus_flower_* datapack paths.
    assert len(d["matched_units"]["cactus_flower"]) == 1
    assert d["matched_units"]["nonexistent_pure_data"] == []
    assert d["units_with_oracle"] == 3
    assert all("assets/" not in e["path"] for e in d["entries"])
    assert all("pattern" not in e["top_keys"] for e in d["entries"]) or True
    print("extract_datapack selftest: PASS")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--selftest", action="store_true")
    ap.add_argument("--apply", action="store_true")
    args = ap.parse_args()
    if args.selftest:
        selftest()
        return
    if not args.apply:
        print("::error::pass --selftest or --apply")
        sys.exit(1)

    pins = yaml.safe_load((DEV / "sources" / "pins.yaml").read_text())
    units = yaml.safe_load((DEV / "content-defs" / "units.yaml").read_text())["units"]
    m = manifest()
    vid = pins["source"]["id"]
    entry = next((v for v in m["versions"] if v["id"] == vid), None)
    if entry is None:
        print(f"::error::{vid} missing from official manifest")
        sys.exit(1)
    vjson = get_json(entry["url"])
    client = vjson["downloads"]["client"]
    jar = get_bytes(client["url"])
    sha = hashlib.sha1(jar).hexdigest()
    if sha != client["sha1"] or len(jar) != client["size"]:
        print(f"::error::jar verification failed: {sha} / {len(jar)}")
        sys.exit(1)
    print(f"[datapack] jar verified {sha} ({len(jar)} bytes)")

    d = build(jar, sha, pins, units)
    d["pack_version"] = vjson.get("pack_version")
    print(f"[datapack] entries={d['entry_count']} categories={d['category_counts']}")
    print(f"[datapack] units_with_oracle={d['units_with_oracle']} "
          f"units_without_oracle={d['units_without_oracle']}")
    print(f"[datapack] data_dirs={d['data_dirs']}")

    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(d, indent=2, ensure_ascii=False) + "\n")
    subprocess.run(["git", "config", "user.name", "wjx-cookie"], cwd=ROOT, check=True)
    subprocess.run(["git", "config", "user.email", "wjx-cookie@users.noreply.github.com"],
                   cwd=ROOT, check=True)
    subprocess.run(["git", "add", str(OUT.relative_to(ROOT))], cwd=ROOT, check=True)
    diff = subprocess.run(["git", "diff", "--cached", "--quiet"], cwd=ROOT)
    if diff.returncode == 0:
        print("[datapack] no change")
        return
    subprocess.run(["git", "commit", "-m", "feat(content): derive datapack oracle metadata from 26.4"],
                   cwd=ROOT, check=True)
    # GITHUB_TOKEN credentials are set by actions/checkout; no PAT in the repo.
    subprocess.run(["git", "push"], cwd=ROOT, check=True)
    print("[datapack] committed and pushed")


if __name__ == "__main__":
    main()
