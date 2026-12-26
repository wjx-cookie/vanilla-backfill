#!/usr/bin/env python3
"""Static coexistence probe for the Via cooperation layer.

The runtime "26.4 server + ViaFabric + ViaBackwards + this mod" test cannot
run on the CI runner. This probe checks every prerequisite that IS decidable
from the repository, and writes docs/via/coexist_probe.json so the manual
checklist in coexist_acceptance.md has a machine-checked starting point.
"""
import json
import re
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


def main():
    m = json.loads((ROOT / "docs/via/backfill-id-mappings.json").read_text(encoding="utf-8"))
    plan = (ROOT / "common/src/main/java/vanillabackfill/RegistrationPlan.java").read_text()
    guard = set(re.findall(r'"minecraft:([a-z0-9_.]+)"', plan))
    import sys
    sys.path.insert(0, str(ROOT / ".github/scripts"))
    import sound_gate
    sound = sound_gate.required_sound_events(ROOT)
    checks = {
        "target_protocol_767": m.get("target_protocol") == 767,
        "server_protocol_778": m.get("server_protocol") == 778,
        "blocks_match_registration_plan": sorted(m["unmapped_blocks"]) == sorted(guard),
        "sound_events_match_gate": sorted(m["unmapped_sound_events"]) == sorted(sound),
        "items_nonempty": len(m["unmapped_items"]) > 0,
        "no_via_class_override": not list((ROOT / "common/src/main/java").rglob("*Via*.java")),
        "no_protocol_rewrite": "protocol" not in
            (ROOT / "common/src/main/java/vanillabackfill/BackfillSpec.java").read_text().lower(),
        "middle_layer_runtime_rule": (ROOT / "common/src/main/java/vanillabackfill/content/system/MiddleLayerPackMetadata.java").is_file(),
        "payload_sync_registered": "PostEffectSyncPayload.TYPE" in
            (ROOT / "fabric/src/main/java/vanillabackfill/fabric/BackfillFabric.java").read_text(),
    }
    out = {
        "note": "Static prerequisites only. Runtime coexist acceptance "
                "still requires docs/via/coexist_acceptance.md's manual test.",
        "checks": checks,
        "passed": sum(1 for v in checks.values() if v),
        "total": len(checks),
    }
    (ROOT / "docs/via/coexist_probe.json").write_text(
        json.dumps(out, indent=2, ensure_ascii=False) + "\n")
    print("coexist probe: %d/%d static prerequisites passed" % (out["passed"], out["total"]))
    for k, v in checks.items():
        if not v:
            print("  FAIL:", k)


if __name__ == "__main__":
    main()
