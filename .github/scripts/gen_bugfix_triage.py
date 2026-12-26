"""Regenerate docs/bugfix_triage.json from the single source of truth.

The evidence-based verdicts in bugfix_verdicts.json are now the status
source; the status document is checked against them by the verifier.
"""
import json
import re
from pathlib import Path

ROOT = Path(".")
IDX = ROOT / "docs/bugfix_index.json"
VERDICTS = ROOT / "docs/bugfix_verdicts.json"
STATUS = ROOT / "docs/bugfix_status.md"
OUT = ROOT / "docs/bugfix_triage.json"


def main():
    idx = json.loads(IDX.read_text(encoding="utf-8"))
    v = json.loads(VERDICTS.read_text(encoding="utf-8"))
    snap_of = {i: s for s, arr in idx["snapshots"].items() for i in arr}
    for ver, arr in idx.get("released_versions", {}).items():
        for i in arr: snap_of.setdefault(i, ver)
    text = STATUS.read_text(encoding="utf-8")
    claimed = {m.group(1): m.group(2).strip() for m in
               re.finditer(r"\*\*(MC-\d+)\*\*[^\n]*?—\s*`([^`\n]+)`", text)}
    out = {}
    for i in idx["ids"]:
        st = v.get(i, {}).get("status", claimed.get(i, "待判定"))
        out[i] = {"snapshot": snap_of.get(i, "unknown"), "status": st,
                  "needs_source_review": st == "待判定"}
        if i in claimed and claimed[i] != st:
            raise SystemExit("status doc disagrees with verdict for " + i
                             + ": " + claimed[i] + " vs " + st)
    OUT.write_text(json.dumps(out, indent=1, ensure_ascii=False) + "\n")
    print("triage: %d ids, %d pending" %
          (len(out), sum(1 for x in out.values() if x["needs_source_review"])))


if __name__ == "__main__":
    main()
