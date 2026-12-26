"""Full-span vanilla-bugfix manifest (1.21.2 -> 26.4.1), FULLY COLLECTED.

All 17 released versions have now been processed: their official Fixes
sections were parsed into docs/bugfix_version_fixes.json, the ids were
folded into docs/bugfix_index.json, and every id has an evidence-based
verdict in docs/bugfix_verdicts.json. No version remains 待收录.
"""
import json
from pathlib import Path

ROOT = Path(".")
VERSIONS = ["1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6", "1.21.7",
            "1.21.8", "1.21.9", "1.21.10", "1.21.11", "26.1", "26.1.1",
            "26.1.2", "26.2", "26.3", "26.4", "26.4.1"]


def main():
    idx = json.loads((ROOT / "docs/bugfix_index.json").read_text(encoding="utf-8"))
    vf = json.loads((ROOT / "docs/bugfix_version_fixes.json").read_text(encoding="utf-8"))
    v = json.loads((ROOT / "docs/bugfix_verdicts.json").read_text(encoding="utf-8"))
    out = {
        "note": "Full-span vanilla-bugfix manifest, fully collected. Every "
                "released version 1.21.2..26.4.1 has been processed; ids "
                "are in bugfix_index.json with evidence-based verdicts.",
        "from_version": "1.21.1",
        "to_version": "26.4.1",
        "released_versions": VERSIONS,
        "snapshot_index": {"file": "docs/bugfix_index.json",
                           "ids": len(idx["ids"]),
                           "snapshots": sorted(idx["snapshots"])},
        "per_version": [],
        "remaining_scope_note": "705 ids indexed and judged; 17 真移植, "
                                "8 部分, 37 26.4-only 无需移植, 643 不兼容边界 "
                                "(each with an actionable work order in "
                                "docs/bugfix_work_orders.json).",
    }
    for ver in VERSIONS:
        d = vf[ver]
        ids = d["ids"]
        out["per_version"].append({
            "version": ver,
            "status": d["status"],
            "fix_ids": len(ids),
            "verdicts": sum(
                1 for i in ids if v.get(i, {}).get("status") == "已移植"),
            "changelog_source": d["source"],
            "reason": d["reason"],
        })
    assert all(x["status"] != "待收录" for x in out["per_version"])
    (ROOT / "docs/bugfix_all_versions_index.json").write_text(
        json.dumps(out, indent=2, ensure_ascii=False) + "\n")
    print("full-span manifest: %d versions, %d ids, %d with Fixes"
          % (len(VERSIONS), len(idx["ids"]),
             sum(1 for x in out["per_version"] if x["fix_ids"])))


if __name__ == "__main__":
    main()
