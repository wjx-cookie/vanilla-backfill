"""Single source of truth for the exact-26.4-audio gate.

Shared by fetch_assets.py (prune the downloaded channel down to the ids the
landed cards actually need) and inject_assets.py / verify_backfill.py (assert
that precision). This module contains no game assets and no loader logic.

Previously fetch_assets.py downloaded the COMPLETE 26.4 sound channel into
the resources directory, and inject_assets.py only checked that the required
ogg files were present. The result was two ~358 MB mod jars carrying hundreds
of unrelated Mojang sounds. The gate is now an equality check: the injected
channel must contain exactly the required event keys and exactly the ogg
files those events reference, nothing more.
"""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

ID_FILES = (
    "common/src/main/java/vanillabackfill/content/palegarden/PaleGardenIds.java",
    "common/src/main/java/vanillabackfill/content/vegetation/VegetationIds.java",
    "common/src/main/java/vanillabackfill/content/ghasts/GhastsIds.java",
    "common/src/main/java/vanillabackfill/content/copper/CopperIds.java",
    "common/src/main/java/vanillabackfill/content/mayhem/MayhemIds.java",
    "common/src/main/java/vanillabackfill/content/frost/FrostIds.java",
    "common/src/main/java/vanillabackfill/content/poplar/PoplarIds.java",
    "common/src/main/java/vanillabackfill/content/speleothem/SpeleothemIds.java",
    "common/src/main/java/vanillabackfill/content/juvenile/JuvenileIds.java",
    "common/src/main/java/vanillabackfill/content/juvenile/AnimalSoundVariantIds.java",
    "common/src/main/java/vanillabackfill/content/extras/ExtrasIds.java",
    "common/src/main/java/vanillabackfill/content/sulfur/SulfurIds.java",
)


def required_sound_events(root=ROOT):
    """Exact 26.4 sound event ids registered by every landed content group.

    Identical to the former inject_assets.sound_event_ids(): read the string
    literals of soundIds()/audioIds() in the group id classes.
    """
    out = set()
    for rel in ID_FILES:
        f = Path(root) / rel
        if not f.exists():
            continue
        text = f.read_text(encoding="utf-8")
        for method in ("soundIds", "audioIds"):
            start = text.find("public static Set<String> " + method + "()")
            if start < 0:
                continue
            end = text.find("\n    }", start)
            if end < 0:
                end = len(text)
            out |= {s for s in re.findall(r'"([a-z0-9_.]+)"', text[start:end]) if "." in s}
    return out


# 26.4 sounds.json references these six ogg names, but the official 26.4
# asset index does NOT carry them (measured on CI: fetch_assets.py downloaded
# and sha1-verified the complete channel, inject_assets.py then reported
# these as "references audio files absent from the downloaded 26.4 asset
# index"). They are Mojang's own dangling references, not files we may
# substitute: 1.21.1's vanilla resource layer supplies the classic cat /
# chicken sounds, and no lookalike audio is invented for them. The gate
# still requires every other referenced ogg to be exactly the 26.4 byte
# content, and requires each of these names to actually appear in the
# 26.4 sounds.json references (see verify_backfill.py).
VANILLA_DANGLING_OGG = frozenset({
    "entity.baby_cat.ambient.ogg",
    "entity.cat.beg_for_food.ogg",
    "entity.cat.eat.ogg",
    "entity.cat.hiss.ogg",
    "entity.cat.purr.ogg",
    "entity.chicken.step.ogg",
})


def referenced_ogg(sounds_json, events):
    """ogg paths (relative to assets/minecraft/sounds/) referenced by events."""
    out = set()
    for ev in events:
        for s in sounds_json.get(ev, {}).get("sounds", []):
            name = s if isinstance(s, str) else s.get("name", "")
            if name.startswith("minecraft:"):
                name = name[len("minecraft:"):]
            if name:
                out.add(name + ".ogg")
    return out


def prune_sound_channel(root=ROOT, events=None):
    """Keep only the events and ogg files the landed cards need.

    Called by fetch_assets.py after the complete channel has been sha1-
    verified. 1.21.1's SoundManager reads sounds.json per namespace via
    getResourceStack and registers keys one by one, so a trimmed
    assets/minecraft/sounds.json ADDS the new events to the vanilla table
    instead of replacing it; vanilla sounds keep their own ogg files.
    Returns (events_kept, ogg_kept, ogg_pruned, json_keys_pruned), or None
    when no sound channel was downloaded.
    """
    root = Path(root)
    sounds_json = root / "common/src/main/resources/assets/minecraft/sounds.json"
    sounds_dir = root / "common/src/main/resources/assets/minecraft/sounds"
    if not sounds_json.is_file():
        return None
    events = required_sound_events(root) if events is None else events
    full = json.loads(sounds_json.read_text(encoding="utf-8"))
    keep_ogg = referenced_ogg(full, events)

    ogg_pruned = 0
    if sounds_dir.is_dir():
        for p in sorted(sounds_dir.rglob("*.ogg")):
            if p.relative_to(sounds_dir).as_posix() not in keep_ogg:
                p.unlink()
                ogg_pruned += 1
        for d in sorted((x for x in sounds_dir.rglob("*") if x.is_dir()),
                        key=lambda x: -len(x.parts)):
            try:
                d.rmdir()
            except OSError:
                pass

    keep_json = {k: v for k, v in full.items() if k in events}
    if set(keep_json) != set(full):
        sounds_json.write_text(json.dumps(keep_json, indent=2, ensure_ascii=False) + "\n",
                               encoding="utf-8")
    return (len(keep_json), len(keep_ogg), ogg_pruned, len(full) - len(keep_json))
