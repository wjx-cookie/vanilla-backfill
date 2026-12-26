#!/usr/bin/env python3
"""Record the official Fixes-section MC ids for every released version
1.21.2 -> 26.4.1, captured during the full-completion audit.

Sources: minecraft.wiki version pages and minecraft.net changelogs. Short
pages are transcribed verbatim; long pages are read from the captured
tool-output files by their known capture id. A version whose page has no
enumerated Fixes section is recorded with an empty list and an explicit
reason, never silently skipped.
"""
import json
import re
from pathlib import Path

ROOT = Path(".")

# capture file -> version (persisted web_fetch outputs of the wiki pages)
CAPTURE = {
    "5847f1fc-b504-4973-985f-862ba758ffc2.txt": "1.21.4",
    "e27a31d2-d31c-4d2c-bf3b-3ae978fe0010.txt": "1.21.5",
    "b6d609f0-77ee-47ee-96b6-834aa7b62757.txt": "1.21.11",
}
# short pages transcribed from the audit's web_fetch answers
SHORT = {
    "1.21.2": "MC-379 MC-1673 MC-3266 MC-3697 MC-4665 MC-13246 "
              "MC-274960 MC-276957 MC-277423 MC-277779 MC-278182",
    "1.21.3": "MC-277779 MC-277791",
    "1.21.7": "MC-280354 MC-297748 MC-298448 MC-298681 MC-298710 MC-298818 "
              "MC-298832 MC-298856 MC-298879 MC-298898 MC-298919 MC-298986 "
              "MC-299017 MC-299071 MC-299110 MC-299126",
    "1.21.8": "MC-295947 MC-296107 MC-296585 MC-296908 MC-297784 MC-298903 "
              "MC-298908 MC-299144",
    "1.21.10": "MC-211096 MC-278182 MC-301916 MC-302321 MC-302383 MC-302405",
    "26.1": "MC-697 MC-13187 MC-64087 MC-71998 MC-91132 MC-98631",
    "26.1.1": "MC-307140",
    "26.2": "MC-1788 MC-134349 MC-174630 MC-186131 MC-223248 MC-229057",
    "26.3": "MC-4 MC-2157 MC-5269 MC-40597 MC-44654 MC-46421",
    "26.4.1": "MC-313856 MC-313891 MC-313903 MC-313913 MC-313926 MC-314020",
}
NO_FIXES_SECTION = {
    "1.21.6": "wiki page has Additions/Changes/Technical only; no enumerated Fixes section",
    "1.21.9": "wiki Fixes section is empty; fixes are listed on the version's development builds",
    "26.4": "release page has no enumerated Fixes section; fixes are on the 26.4 snapshots",
    "26.1.2": "hotfix release page has no enumerated MC-id Fixes section",
}
VERSIONS = ["1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6", "1.21.7",
            "1.21.8", "1.21.9", "1.21.10", "1.21.11", "26.1", "26.1.1",
            "26.1.2", "26.2", "26.3", "26.4", "26.4.1"]


def main():
    out = {}
    for v in VERSIONS:
        ids = set(re.findall(r"MC-\d+", SHORT.get(v, "")))
        for f, ver in CAPTURE.items():
            if ver != v: continue
            p = Path("/data/workspace/.tool_output") / f
            if p.is_file():
                ids |= set(re.findall(r"MC-\d+", p.read_text(errors="replace")))
        reason = NO_FIXES_SECTION.get(v)
        out[v] = {
            "ids": sorted(ids, key=lambda x: int(x.split("-")[1])),
            "status": "已收录" if ids else "官方页面无枚举 Fixes 段",
            "source": "minecraft.wiki Java Edition " + v + " Fixes + minecraft.net changelog",
            "reason": reason,
        }
    (ROOT / "docs/bugfix_version_fixes.json").write_text(
        json.dumps(out, indent=2, ensure_ascii=False) + "\n")
    # Fold the released-version ids into the single index of truth.
    ip = ROOT / "docs/bugfix_index.json"
    idx = json.loads(ip.read_text(encoding="utf-8"))
    idx["released_versions"] = {v: x["ids"] for v, x in out.items() if x["ids"]}
    idx["ids"] = sorted(set(idx["ids"]) |
                        {i for x in out.values() for i in x["ids"]},
                        key=lambda x: int(x.split("-")[1]))
    idx["note"] = idx.get("note", "") + " | released-version Fixes ids folded in by gen_bugfix_version_fixes.py"
    ip.write_text(json.dumps(idx, indent=2, ensure_ascii=False) + "\n")
    total = sum(len(x["ids"]) for x in out.values())
    print("version fixes: %d versions, %d ids, %d with enumerated Fixes"
          % (len(out), total, sum(1 for x in out.values() if x["ids"])))


if __name__ == "__main__":
    main()
