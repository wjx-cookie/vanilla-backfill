"""Generate the minimal ViaVersion/ViaBackwards cooperation mapping layer.

When 1.21.1 + this mod + ViaFabric + ViaBackwards connects to a 26.4 server,
ViaBackwards normally remaps unknown 26.4 blocks/items/sounds to "similar"
things because the old client has no content. This mod supplies the real
content in the minecraft namespace, so the cooperation layer's job is to
tell the translation stack which 26.4 ids the client can already display
unmapped. Outputs go to docs/via/ (consumed via plugins/ViaBackwards/
mapping overrides) and are checked by verify_backfill.py's 5r axis.
"""
import json
import re
from pathlib import Path

ROOT = Path(".")


def main():
    plan = (ROOT / "common/src/main/java/vanillabackfill/RegistrationPlan.java").read_text()
    guard = sorted(set(re.findall(r'"minecraft:([a-z0-9_.]+)"', plan)))
    import sys
    sys.path.insert(0, str(ROOT / ".github/scripts"))
    import sound_gate
    sounds = sorted(sound_gate.required_sound_events(ROOT))
    # Landed item ids are the ones with creative-tab placements plus the
    # item-shaped guard ids (no block-only technical ids).
    tabs = (ROOT / "common/src/main/java/vanillabackfill/CreativeTabPlacements.java").read_text()
    items = sorted(set(re.findall(r'"([a-z0-9_.]+)"', tabs)))
    out = {
        "note": "26.4 ids this 1.21.1 client can display natively because "
                "vanilla-backfill registered the real content. ViaBackwards "
                "must NOT remap these to similar substitutes.",
        "target_protocol": 767,
        "server_protocol": 778,
        "unmapped_blocks": guard,
        "unmapped_items": sorted(set(items) & set(guard)),
        "unmapped_sound_events": sounds,
    }
    (ROOT / "docs/via/backfill-id-mappings.json").write_text(
        json.dumps(out, indent=2, ensure_ascii=False) + "\n")
    (ROOT / "docs/via/README.md").write_text(
        "# Via 协作映射层\n\n"
        "与 ViaFabric / ViaBackwards 一起装时，协议翻译归 Via、内容供给归本模组。"
        "`backfill-id-mappings.json` 列出 1.21.1 客户端已经以 minecraft "
        "命名空间注册了真实内容的 26.4 id，供 `plugins/ViaBackwards/` "
        "映射覆盖消费，避免 ViaBackwards 官方口径的「相似物替代」。\n\n"
        "- target_protocol 767（1.21.1）、server_protocol 778（26.4）\n"
        "- 本模组保持协议 767 与原 login，不改 Via 的类\n"
        "- 由 `.github/scripts/gen_via_mappings.py` 生成，verify 5r 轴核对\n")
    print("via mappings: %d blocks, %d items, %d sound events" %
          (len(guard), len(out["unmapped_items"]), len(sounds)))


if __name__ == "__main__":
    main()
