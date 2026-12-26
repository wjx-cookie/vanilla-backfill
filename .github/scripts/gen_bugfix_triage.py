"""Regenerate docs/bugfix_triage.json from the single source of truth.

bugfix_index.json (ids + snapshots) and bugfix_status.md (status lines) are
the only inputs. This makes adding a newly-found official fix a reproducible
operation instead of hand-editing three documents.
"""
import json
import re
from pathlib import Path

ROOT = Path(".")
IDX = ROOT / "docs/bugfix_index.json"
STATUS = ROOT / "docs/bugfix_status.md"
OUT = ROOT / "docs/bugfix_triage.json"


def main():
    idx = json.loads(IDX.read_text(encoding="utf-8"))
    snap_of = {i: s for s, arr in idx["snapshots"].items() for i in arr}
    text = STATUS.read_text(encoding="utf-8")
    statuses = {}
    for m in re.finditer(r"\*\*(MC-\d+)\*\*[^\n]*?—\s*`([^`\n]+)`", text):
        statuses[m.group(1)] = m.group(2).strip()
    out = {}
    for i in idx["ids"]:
        st = statuses.get(i, "待判定")
        out[i] = {
            "snapshot": snap_of.get(i, "unknown"),
            "status": st,
            "needs_source_review": st == "待判定",
        }
    OUT.write_text(json.dumps(out, indent=2, ensure_ascii=False) + "\n")
    print("triage: %d ids, %d pending" %
          (len(out), sum(1 for v in out.values() if v["needs_source_review"])))


if __name__ == "__main__":
    main()
