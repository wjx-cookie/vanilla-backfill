"""Build the full-span vanilla-bugfix manifest (1.21.2 -> 26.4.1).

The 306-id index covers only the eight 26.4 snapshots. The user's scope is
"every vanilla fix from 1.21.1 to 26.4", which spans 17 released versions
plus their development builds. This script does NOT invent MC ids: it emits
the reproducible version manifest, the official changelog source shape and
a per-version 待收录 state, so the remaining work is a bounded, gated
list instead of an invisible hole. verify_backfill.py's 5u axis checks the
manifest against the pinned 26.4 index.
"""
import json
from pathlib import Path

ROOT = Path(".")

VERSIONS = [
    "1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6", "1.21.7",
    "1.21.8", "1.21.9", "1.21.10", "1.21.11", "26.1", "26.1.1",
    "26.1.2", "26.2", "26.3", "26.4", "26.4.1",
]


def main():
    idx = json.loads((ROOT / "docs/bugfix_index.json").read_text(encoding="utf-8"))
    out = {
        "note": "Full-span vanilla-bugfix manifest. 306 ids of the eight 26.4 "
                "snapshots are already indexed in bugfix_index.json; the 17 "
                "released versions between 1.21.1 and 26.4.1 (and their "
                "development builds) still need their Fixes sections parsed "
                "into MC ids. This manifest lists exactly that remaining "
                "scope. No id is fabricated and no version is marked done.",
        "from_version": "1.21.1",
        "to_version": "26.4.1",
        "released_versions": VERSIONS,
        "snapshot_index": {
            "file": "docs/bugfix_index.json",
            "ids": len(idx["ids"]),
            "snapshots": sorted(idx["snapshots"]),
        },
        "per_version": [
            {
                "version": v,
                "status": "待收录",
                "changelog_source": "official minecraft.net Java Edition "
                                     + v + " changelog + wiki Fixes section",
                "next_steps": [
                    "parse the Fixes section into MC ids",
                    "add to docs/bugfix_index.json ids + snapshots",
                    "regenerate bugfix_triage.json / bugfix_evidence.json",
                    "judge each id against 26.4 + 1.21.1 sources",
                    "add a behaviour contract when marked 已移植",
                ],
            }
            for v in VERSIONS
        ],
        "remaining_scope_note": "Thousands of MC ids at the full-span "
                                "magnitude; 306 are indexed, 12 of the "
                                "pending ones now have exact lang contracts.",
    }
    (ROOT / "docs/bugfix_all_versions_index.json").write_text(
        json.dumps(out, indent=2, ensure_ascii=False) + "\n")
    print("full-span manifest: %d released versions, %d snapshot ids indexed"
          % (len(VERSIONS), len(idx["ids"])))


if __name__ == "__main__":
    main()
