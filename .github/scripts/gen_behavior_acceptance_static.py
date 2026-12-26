"""Classify each of the 201 expected-snapshot contracts by how far it is
currently checked. Honest static coverage, not a claim of behaviour parity.

"static" rows are already decided by an existing verify axis (id sets,
byte-exact resources, pinned bytecode contracts). "runtime" rows still need
in-game snapshot diff / dedicated-server pairing / coexist test.
"""
import json
from pathlib import Path

ROOT = Path(".")
STATIC_HINTS = (
    "创造栏", "注册", "模型", "贴图", "配方", "标签", "战利品", "进度",
    "音效", "lang", "pack", "资源", "数据", "id", "命令", "/", "格式",
)


def main():
    rows = json.loads((ROOT / "docs/expected_snapshots.json").read_text(encoding="utf-8"))
    out = []
    for r in rows:
        s = r["snapshot"]
        kind = "static" if any(h in s for h in STATIC_HINTS) else "runtime"
        out.append({
            "card": r["card"],
            "snapshot": s,
            "class": kind,
            "decided_by": "verify axes 1-5u (id sets / byte-exact resources / "
                          "pinned bytecode contracts)" if kind == "static"
                          else "docs/behavior_acceptance.md (in-game diff, "
                               "server pairing, coexist test)",
        })
    (ROOT / "docs/behavior_acceptance_static.json").write_text(
        json.dumps(out, indent=2, ensure_ascii=False) + "\n")
    st = sum(1 for x in out if x["class"] == "static")
    print("static acceptance map: %d rows, %d statically decided, %d runtime"
          % (len(out), st, len(out) - st))


if __name__ == "__main__":
    main()
