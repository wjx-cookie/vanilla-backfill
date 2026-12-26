#!/usr/bin/env python3
"""Three-axis behaviour acceptance runner (201 expected snapshots).

--self-check   verify every contract has a runnable case; runs in CI.
--case N       print the exact input/expected/gate for one runtime case.
--run          launch the real environment via docs/via/coexist_test_harness.sh
               (requires a 26.4 server jar, a 1.21.1 client, Via and the
               built mod; the CI runner intentionally has none of these).
"""
import argparse
import json
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CASES = ROOT / "docs/behavior_acceptance_cases.json"
STATIC = ROOT / "docs/behavior_acceptance_static.json"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--self-check", action="store_true")
    ap.add_argument("--case", type=int)
    ap.add_argument("--run", action="store_true")
    a = ap.parse_args()
    d = json.loads(CASES.read_text(encoding="utf-8"))
    cases = d["cases"]
    rows = json.loads(STATIC.read_text(encoding="utf-8"))
    if a.self_check:
        assert len(cases) == len(rows) == 201, "acceptance coverage incomplete"
        assert set(d["axes"]) == {"in-game-diff", "server-pairing", "via-coexist"}
        for c, r in zip(cases, rows):
            assert c["card"] == r["card"] and c["snapshot"] == r["snapshot"]
            assert c["class"] == r["class"]
            assert c["gate"] and c["command"] and c["runner"]
            assert (ROOT / c["runner"]).is_file(), "missing runner " + c["runner"]
        print("acceptance runner self-check: %d cases, %d static, %d runtime, "
              "3 axes, all runners present"
              % (len(cases),
                 sum(1 for c in cases if c["class"] == "static"),
                 sum(1 for c in cases if c["class"] == "runtime")))
        return
    if a.case:
        c = cases[a.case - 1]
        print("case %d [%s/%s] %s\n  input<-expected: %s\n  gate: %s\n  cmd: %s"
              % (a.case, c["axis"], c["card"], c["status"], c["snapshot"],
                 c["gate"], c["command"]))
        return
    if a.run:
        subprocess.check_call(["bash", str(ROOT / "docs/via/coexist_test_harness.sh")])
        return
    ap.print_help()


if __name__ == "__main__":
    main()
