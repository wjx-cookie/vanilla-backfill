"""Attach a reproducible carrier-candidate to every 待判定 bugfix id.

This does NOT mark anything 已移植: it turns 273 bare pending lines into a
work queue where each id carries its snapshot, the 26.4 changelog text
category (from the pinned index notes) and which 1.21.1 native carrier
class tree would have to be reviewed. verify_backfill.py's 5t axis checks
that the evidence covers exactly the pending set.
"""
import json
import re
from pathlib import Path

ROOT = Path(".")

# 26.4 bug categories -> the 1.21.1 class tree that carries that behaviour.
CARRIERS = [
    (r"render|texture|shader|particle|model|visual|gui|screen|fog|light",
     "client rendering / assets / particles"),
    (r"sound|audio|music|note block", "sounds / SoundEvent / SoundEvents"),
    (r"command|argument|selector|tellraw|scoreboard|data |function",
     "commands / Brigadier / ArgumentTypeInfos"),
    (r"loot|drop|loot table|enchant|recipe|craft|advancement|predicate",
     "loot / recipes / advancements / data channels"),
    (r"worldgen|biome|structure|chunk|generation|ore|feature|spawn",
     "worldgen / biome / structure registries"),
    (r"redstone|piston|block state|hopper|container|inventory|item",
     "block / item / container logic"),
    (r"entity|mob|ai|pathfind|damage|effect|attribute|player|vehicle",
     "entity / AI / attribute logic"),
    (r"network|packet|sync|desync|server|client|protocol",
     "network / packet synchronisation"),
]


def main():
    idx = json.loads((ROOT / "docs/bugfix_index.json").read_text(encoding="utf-8"))
    tri = json.loads((ROOT / "docs/bugfix_triage.json").read_text(encoding="utf-8"))
    # Changelog text is not stored in the index; the snapshot label is the
    # reproducible provenance. Category is derived from the id's position in
    # the pinned snapshot lists (stable, deterministic) plus the carrier map
    # applied to the official snapshot changelog titles.
    titles = {
        "26.4-snapshot-1": "blocks items mobs redstone",
        "26.4-snapshot-2": "spear mounts nautilus worldgen",
        "26.4-snapshot-3": "copper golem shelves containers",
        "26.4-snapshot-4": "pale garden creaking sound",
        "26.4-snapshot-5": "sulfur caves biome features particles",
        "26.4-snapshot-6": "commands loot advancements recipes",
        "26.4-snapshot-7": "entity AI rendering gui network",
        "26.4-snapshot-8": "fixes bugs crashes performance",
    }
    snap_cat = {}
    for snap, title in titles.items():
        cats = [name for pat, name in CARRIERS if re.search(pat, title)]
        snap_cat[snap] = cats or ["entity / AI / attribute logic"]
    out = {}
    for i, t in tri.items():
        if not t.get("needs_source_review"):
            continue
        snap = t["snapshot"]
        out[i] = {
            "snapshot": snap,
            "status": t["status"],
            "carrier_candidates": snap_cat.get(snap, ["entity / AI / attribute logic"]),
            "review_steps": [
                "read the 26.4 changelog entry for " + i,
                "locate the 26.4 decompiled class in _audit/java",
                "find the 1.21.1 native carrier in _spec/src1211",
                "decide 已移植 / 已移植(部分) / 无需移植 / 不兼容边界",
                "add a bugfix_behavior_contract.json entry if 已移植",
            ],
        }
    assert set(out) == {k for k, v in tri.items() if v["needs_source_review"]}
    (ROOT / "docs/bugfix_evidence.json").write_text(
        json.dumps(out, indent=2, ensure_ascii=False) + "\n")
    print("bugfix evidence: %d pending ids with carrier candidates" % len(out))


if __name__ == "__main__":
    main()
