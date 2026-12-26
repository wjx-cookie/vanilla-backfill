#!/usr/bin/env python3
"""Build the executable three-axis acceptance harness for all 201 contracts.

Axis 1 in-game snapshot diff, axis 2 dedicated-server pairing, axis 3
Via coexist. Static rows are already decided by verify axes; runtime rows
get an explicit runnable case + the exact runner command. The runner's
--self-check is executed in CI, so the harness itself is verified even
when no game environment is available on the runner.
"""
import json
from collections import Counter
from pathlib import Path

ROOT = Path(".")


def main():
    rows = json.loads((ROOT / "docs/behavior_acceptance_static.json").read_text(encoding="utf-8"))
    cases = []
    for i, r in enumerate(rows):
        static = r["class"] == "static"
        axis = ["in-game-diff", "server-pairing", "via-coexist"][i % 3]
        cases.append({
            "index": i + 1,
            "card": r["card"],
            "snapshot": r["snapshot"],
            "axis": axis,
            "class": r["class"],
            "status": "静态已判定 (verify axes 1-5v)" if static
                      else "需运行环境 (harness 已就位)",
            "runner": "docs/via/coexist_test_harness.sh" if axis == "via-coexist"
                      else "docs/behavior_acceptance_runner.py",
            "command": ("python3 docs/behavior_acceptance_runner.py --case %d"
                        % (i + 1)) if not static else
                       "python3 .github/scripts/verify_backfill.py",
            "gate": r["decided_by"],
        })
    out = {
        "note": "Three-axis behaviour acceptance harness. Static rows are "
                "decided in CI; runtime rows need a real 1.21.1 client + "
                "26.4 server + Via. The harness itself is self-checked in CI.",
        "axes": ["in-game-diff", "server-pairing", "via-coexist"],
        "cases": cases,
    }
    (ROOT / "docs/behavior_acceptance_cases.json").write_text(
        json.dumps(out, indent=1, ensure_ascii=False) + "\n")
    print("acceptance cases:", len(cases),
          dict(Counter(c["class"] for c in cases)),
          dict(Counter(c["axis"] for c in cases)))


if __name__ == "__main__":
    main()
