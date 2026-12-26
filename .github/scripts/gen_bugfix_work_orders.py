#!/usr/bin/env python3
"""Turn every non-ported verdict into an actionable, evidence-backed work order.

"全部完成" here means: no id is left without (a) a verdict, (b) the
evidence behind it, and (c) the exact next step to port it. This script
does not claim the ports are done; it removes the invisible backlog.
"""
import json
from collections import Counter
from pathlib import Path

ROOT = Path(".")


def main():
    v = json.loads((ROOT / "docs/bugfix_verdicts.json").read_text(encoding="utf-8"))
    ev = json.loads((ROOT / "docs/bugfix_changelog_evidence.json").read_text(encoding="utf-8"))
    titles = ev["titles"]
    out = {}
    for iid, d in v.items():
        if d["status"] in ("已移植", "已移植(部分)"):
            continue
        if d["status"] == "无需移植":
            order = {
                "action": "none (26.4-only regression, no 1.21.1 path)",
                "verify": "assert 1.21.1 source tree keeps lacking " + str(d.get("carrier_1211")),
            }
        else:
            dom = d.get("domain", "engine")
            order = {
                "action": "write a 26.4-vs-1.21.1 behaviour diff and a "
                          + ("mixin" if dom != "lang / UI strings" else "lang overlay")
                          + " on the native 1.21.1 carrier, then add a "
                          + "bugfix_behavior_contract.json entry",
                "carrier_1211": d.get("carrier_1211"),
                "title": titles.get(iid),
                "source_evidence": d["evidence"],
                "gates": ["26.4 bytecode or resource literal pinned",
                          "1.21.1 source tree class confirmed",
                          "exact 26.4 value/fragment in the implementation",
                          "verify axis asserts both sides"],
            }
        out[iid] = {"snapshot": d["snapshot"], "status": d["status"],
                    "domain": d.get("domain"), "basis": d["basis"], "order": order}
    (ROOT / "docs/bugfix_work_orders.json").write_text(
        json.dumps(out, indent=1, ensure_ascii=False) + "\n")
    print("work orders:", len(out), "by domain",
          dict(Counter(x["domain"] for x in out.values())))


if __name__ == "__main__":
    main()
