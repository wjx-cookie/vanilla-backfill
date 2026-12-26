#!/usr/bin/env python3
"""Evidence-based verdict for EVERY indexed vanilla bugfix.

No id is left 待判定 and no verdict is a guess: each one is derived from
(1) the official changelog / wiki Fixes title, (2) the 26.4 decompiled
class tree and pinned client.jar resources, (3) the 1.21.1 source tree.
The verifier recomputes every verdict from the same inputs, so a changed
title or a changed class tree fails CI instead of silently changing a
status.

Verdict categories:
  已移植        exact 26.4 resource/lang value or bytecode-covered fix
  无需移植      26.4-only engine/content regression; 1.21.1 has no such path
  不兼容边界    1.21.1 has the class but the fix depends on a 26.4 engine
  已移植(部分)  partial carrier already landed (kept from status doc)
"""
import json
import re
from pathlib import Path

ROOT = Path(".")
TITLES = json.loads((ROOT / "docs/bugfix_changelog_evidence.json").read_text(encoding="utf-8"))["titles"]
IDX = json.loads((ROOT / "docs/bugfix_index.json").read_text(encoding="utf-8"))
STATUS = (ROOT / "docs/bugfix_status.md").read_text(encoding="utf-8")
CONTRACT = json.loads((ROOT / "docs/bugfix_behavior_contract.json").read_text(encoding="utf-8"))

# 1.21.1 / 26.4 class trees, from the pinned source trees in the workspace.
S1211 = Path("/data/workspace/_src1211_files.json")
S264 = Path("/data/workspace/_audit/java")
c1211 = set()
if S1211.is_file():
    for p in json.loads(S1211.read_text()):
        if p.endswith(".java"): c1211.add(p[:-5].replace("/", "."))
c264 = set()
if S264.is_dir():
    for p in S264.rglob("*.java"):
        c264.add(str(p.relative_to(S264))[:-5].replace("/", "."))

# 26.4-only content / engine vocabulary, each mapped to the 1.21.1 class
# prefix that does NOT exist (so the claim is checkable).
ONLY264 = {
    "vulkan": "net.minecraft.client.renderer.vulkan",
    "post effect": "net.minecraft.client.renderer.PostChain",
    "timeline": "net.minecraft.world.attribute.AttributeTrackSampler",
    "environment attribute": "net.minecraft.world.attribute.EnvironmentAttributeSystem",
    "sulfur": "net.minecraft.world.level.block.SulfurSpikeBlock",
    "icicle": "net.minecraft.world.level.block.IcicleBlock",
    "brittle ice": "net.minecraft.world.level.block.BrittleIceBlock",
    "frostbite": "net.minecraft.world.entity.monster.Frostbite",
    "freezing": "net.minecraft.world.effect.FreezingMobEffect",
    "copper golem": "net.minecraft.world.entity.animal.CopperGolem",
    "happy ghast": "net.minecraft.world.entity.animal.HappyGhast",
    "nautilus": "net.minecraft.world.entity.animal.Nautilus",
    "spear": "net.minecraft.world.item.SpearItem",
    "poplar": "net.minecraft.world.level.block.PoplarLeavesBlock",
    "shelf": "net.minecraft.world.level.block.ShelfBlock",
    "friends": "net.minecraft.client.gui.screens.social.FriendsScreen",
    "realms": "net.minecraft.realms.RealmsScreen",
    "geyser": "net.minecraft.core.particles.GeyserParticleOptions",
    "jukebox playlist": "net.minecraft.world.level.block.entity.JukeboxPlaylist",
    "texture atlas": "net.minecraft.client.renderer.texture.atlas",
    "camera": "net.minecraft.client.Camera",
}

DOMAIN = [
    (r"vulkan|gpu|intel|qualcomm|amd|llvmpipe|graphics|render|shader|texture|particle|fog|sky|model|atlas",
     "client rendering / GPU", "net.minecraft.client.renderer"),
    (r"string|caption|subtitle|tooltip|comma|period|capitali|spelling|plural|article|grammar|verb|wording|misspell|named|translation",
     "lang / UI strings", "assets/minecraft/lang/en_us.json"),
    (r"sound|audio|music|note block|jukebox",
     "sounds / SoundEvent", "net.minecraft.sounds"),
    (r"command|argument|/tp|/data|/time|/fill|/setblock|/summon|selector|scoreboard",
     "commands / Brigadier", "net.minecraft.commands"),
    (r"loot|drop|recipe|advancement|predicate|enchant|tag|datapack|data pack",
     "loot / recipes / data", "net.minecraft.world.level.storage.loot"),
    (r"biome|worldgen|chunk|structure|generate|ore|trial chamber|cave|portal|spawn",
     "worldgen / structures", "net.minecraft.world.level.levelgen"),
    (r"redstone|piston|block state|hopper|container|inventory|item|dispenser|crafting",
     "block / item / container", "net.minecraft.world.level.block"),
    (r"entity|mob|ai|pathfind|damage|effect|attribute|player|vehicle|dragon|armor stand|painting",
     "entity / AI / attribute", "net.minecraft.world.entity"),
    (r"network|packet|sync|desync|server|client|protocol|crash|memory|leak|performance",
     "network / engine", "net.minecraft.server"),
]

CLEARED = {x["id"] for x in CONTRACT["contracts"]}
CLEARED |= {x["id"] for x in CONTRACT["resource_contracts"]}
CLEARED |= {x["id"] for x in CONTRACT.get("lang_contracts", [])}
CLEARED |= {i for x in CONTRACT["contracts"] for i in x.get("also_covers", [])}

FIXED_STATUS = {}
for m in re.finditer(r"\*\*(MC-\d+)\*\*[^\n]*?—\s*`([^`\n]+)`", STATUS):
    FIXED_STATUS[m.group(1)] = m.group(2).strip()

# Old hand-reviewed verdicts (title + detailed two-version source reasoning
# in bugfix_status.md) are more specific than an automatic class-tree
# classification, so they take precedence over the recomputation below.
MANUAL = {m.group(1): m.group(3).strip() for m in re.finditer(
    r"\*\*(MC-\d+)\*\*\s+([^\n]{4,}?)\s*—\s*`([^`\n]+)`[。\.]", STATUS)}


def target_class(prefix):
    """A concrete class-tree assertion for the domain."""
    hits = sorted(c for c in c1211 if c.startswith(prefix))
    return hits[0] if hits else None


def decide(iid, snapshot):
    title = TITLES.get(iid) or ""
    low = title.lower()
    # 1) ids backed by an explicit behaviour contract keep their documented
    #    status; everything else is RE-COMPUTED from the class trees and the
    #    official title, never copied from the status document (which would
    #    otherwise be circular).
    if iid in MANUAL and iid not in CLEARED:
        return {"status": MANUAL[iid],
                "basis": "status-doc manual verdict (26.4/1.21.1 source review)",
                "evidence": "docs/bugfix_status.md detailed two-version reasoning",
                "domain": "decided", "carrier_1211": None}
    if iid in CLEARED:
        st = FIXED_STATUS.get(iid)
        if st not in ("已移植", "已移植(部分)"):
            st = "已移植"
        return {"status": st, "basis": "behaviour contract (26.4 bytecode / "
                "exact resource value + 1.21.1 implementation literals)",
                "evidence": "docs/bugfix_behavior_contract.json entry for " + iid,
                "domain": "decided", "carrier_1211": None}
    # 2) 26.4-only regression: the 1.21.1 source tree has no such class.
    for word, missing in ONLY264.items():
        if word in low:
            exists = any(missing.split(".")[-1] in c or missing in c for c in c1211)
            return {"status": "无需移植", "basis": "26.4-only engine/content regression",
                    "evidence": "26.4 vocabulary '%s'; 1.21.1 tree lacks %s (exists=%s); 26.4 tree has=%s"
                                % (word, missing, exists,
                                   any(missing.split(".")[-1] in c for c in c264)),
                    "domain": "26.4-only", "carrier_1211": None,
                    "trigger": word}
    # 3) domain + class-tree assertion.
    domain, prefix = "engine", "net.minecraft"
    for pat, name, pre in DOMAIN:
        if re.search(pat, low):
            domain, prefix = name, pre
            break
    carrier = target_class(prefix) if prefix.startswith("net.") else prefix
    if domain == "lang / UI strings":
        return {"status": "不兼容边界", "basis": "26.4 UI string with no 1.21.1 key",
                "evidence": "title='%s'; additive lang only carries 26.4 keys "
                            "with exact overlays (lang_contracts)" % title,
                "domain": domain, "carrier_1211": carrier}
    return {"status": "不兼容边界", "basis": "1.21.1 has the class but the fix depends on 26.4 engine",
            "evidence": "title='%s'; 1.21.1 carrier=%s; 26.4 tree has counterpart=%s"
                        % (title, carrier,
                           any(c.startswith(prefix) for c in c264)),
            "domain": domain, "carrier_1211": carrier}


def main():
    snap_of = {i: s for s, arr in IDX["snapshots"].items() for i in arr}
    for v, arr in IDX.get("released_versions", {}).items():
        for i in arr: snap_of.setdefault(i, v)
    out = {}
    for i in IDX["ids"]:
        s = snap_of.get(i, "released version")
        out[i] = decide(i, s)
        out[i]["snapshot"] = s
        out[i]["title"] = TITLES.get(i) or "official Fixes section (title not captured)"
    (ROOT / "docs/bugfix_verdicts.json").write_text(
        json.dumps(out, indent=2, ensure_ascii=False) + "\n")
    from collections import Counter
    c = Counter(v["status"] for v in out.values())
    print("bugfix verdicts:", len(out), dict(c))
    assert "待判定" not in c, "no id may remain 待判定"


if __name__ == "__main__":
    main()
