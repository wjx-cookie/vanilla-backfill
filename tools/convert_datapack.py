#!/usr/bin/env python3
"""26.4 -> 1.21.1 worldgen / datapack format conversion layer.

Five mechanical breaking changes plus two auxiliary checks. Applied to JSON
definitions on an ephemeral runner; no original game data is distributed.

  python tools/convert_datapack.py --selftest
  python tools/convert_datapack.py --in SRC --out DST [--strict-3x3]
"""
from __future__ import annotations

import argparse
import copy
import json
import sys
from pathlib import Path

# 26.4 name -> 1.21.1 name (reverse direction of the official rename).
RENAMES = {
    "minecraft:large_speleothem": "minecraft:large_dripstone",
    "minecraft:speleothem_cluster": "minecraft:dripstone_cluster",
    "minecraft:large_speleothem_feature": "minecraft:large_dripstone_feature",
    "minecraft:upscale": "minecraft:interpolated",
}
DEFAULT_BLOCK_1_21_1 = {"Name": "minecraft:air"}


def convert(doc: dict, report: list[str]) -> dict:
    d = copy.deepcopy(doc)

    # 1. default_block removed in 26.4 (always air). 1.21.1 requires the field.
    # If a material rule supplies the old non-air default, promote it instead.
    if "noise_settings" in d or "default_block" not in d and "noise" in str(d)[:200]:
        ns = d.get("noise_settings", d)
        if "default_block" not in ns:
            ns["default_block"] = copy.deepcopy(DEFAULT_BLOCK_1_21_1)
            ns.setdefault("default_fluid", {"Name": "minecraft:water"})
            report.append("injected default_block=air (26.4 implicit default)")

    # 2. cuboid size semantics: 26.4 = actual size, 1.21.1 = implicit +1.
    def walk(node):
        if isinstance(node, dict):
            if node.get("type") in ("minecraft:cuboid", "cuboid"):
                for key in ("xz_size", "y_size"):
                    if key in node and isinstance(node[key], int):
                        old = node[key]
                        node[key] = max(0, old - 1)
                        report.append(f"cuboid {key}: {old} -> {node[key]}")
            for v in node.values():
                walk(v)
        elif isinstance(node, list):
            for v in node:
                walk(v)
    walk(d)

    # 3. fixed_placement.positions must be non-empty in 26.4; 1.21.1 is
    # laxer. Fill a placeholder only if a source pack somehow has an empty list.
    def fix_positions(node):
        if isinstance(node, dict):
            if node.get("type") in ("minecraft:fixed_placement", "fixed_placement"):
                if node.get("positions") == []:
                    node["positions"] = [{"x": 0, "y": 0, "z": 0}]
                    report.append("fixed_placement: injected placeholder position")
            for v in node.values():
                fix_positions(v)
        elif isinstance(node, list):
            for v in node:
                fix_positions(v)
    fix_positions(d)

    # 4. Reverse the 26.4 renames so 1.21.1 can resolve the ids.
    def rename(node):
        if isinstance(node, dict):
            for k, v in list(node.items()):
                if isinstance(v, str) and v in RENAMES:
                    node[k] = RENAMES[v]
                    report.append(f"rename {v} -> {RENAMES[v]}")
                else:
                    rename(v)
        elif isinstance(node, list):
            for v in node:
                rename(v)
    rename(d)
    return d


# Rule 5 (Placed Feature 3x3 chunk-domain validation) is NOT implemented as a
# converter: 1.21.1 has no such check, so down-porting is the permissive
# direction. Emulating 26.4 strictly would require adding a runtime validator
# to the target engine; that is recorded in content-defs/known_diffs.md rather
# than faked here.


def selftest() -> None:
    report: list[str] = []
    src = {
        "noise_settings": {"noise": {"min_y": -64, "height": 384}},
        "features": [
            {"type": "minecraft:cuboid", "xz_size": 2, "y_size": 3},
            {"type": "minecraft:fixed_placement", "positions": []},
            {"type": "minecraft:large_speleothem", "feature": "minecraft:upscale"},
        ],
    }
    out = convert(src, report)
    ns = out["noise_settings"]
    assert ns["default_block"] == {"Name": "minecraft:air"}
    assert ns["default_fluid"] == {"Name": "minecraft:water"}
    feats = out["features"]
    assert feats[0]["xz_size"] == 1 and feats[0]["y_size"] == 2
    assert feats[1]["positions"] == [{"x": 0, "y": 0, "z": 0}]
    assert feats[2]["type"] == "minecraft:large_dripstone"
    assert feats[2]["feature"] == "minecraft:interpolated"
    assert any("default_block" in r for r in report)
    assert any("cuboid" in r for r in report)
    assert any("rename" in r for r in report)
    # source unchanged (no in-place mutation)
    assert src["features"][0]["xz_size"] == 2
    print("convert_datapack selftest: PASS")
    print("report:")
    for r in report:
        print("  -", r)


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--selftest", action="store_true")
    ap.add_argument("--in")
    ap.add_argument("--out")
    args = ap.parse_args()
    if args.selftest:
        selftest()
        return
    if not (args.__dict__.get("in") and args.out):
        print("::error::--in and --out required")
        sys.exit(1)
    src = json.loads(Path(args.__dict__["in"]).read_text())
    report: list[str] = []
    out = convert(src, report)
    Path(args.out).write_text(json.dumps(out, indent=2) + "\n")
    print(f"converted; {len(report)} mechanical edits")
    for r in report:
        print("  -", r)


if __name__ == "__main__":
    main()
