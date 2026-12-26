#!/usr/bin/env python3
"""Local development preparation: inject the 26.4 vanilla asset layer.

Input is the player's own legally obtained 26.4 client jar, placed at the
repository root as `26.4.jar` (or pointed to with BACKFILL_26_4_JAR).
No token, no private repository, no network access, no cloning.

Injection boundary:

  * This repository contains NO original Minecraft game files. The paths
    written here are gitignored and exist only in the local workspace.
  * The injected layer is part of the built jar: assets and data are copied
    into common resources BEFORE gradle runs, so the mod jar carries them.
    The tree is never removed before or after the build.
  * Sound channels (sounds.json and sounds/*.ogg) come from the SAME jar.
    Only exact 26.4 event ids are accepted. There is no substitution, no
    1.21.1 lookalike, no silent replacement and no fallback audio.

Snapshot identity: the jar must be an official 26.4 client jar. Its
version.json is checked (id 26.4.x, resource pack major 104), and its sha1 is
printed alongside BackfillSpec.SOURCE_JAR_SHA1 (the jar that produced the
decompiled sources). Asset jars and source jars are allowed to be different
builds of the same version; a different game version is a hard error.

The audio channel does NOT live in the client jar: like 1.21.1, 26.4 keeps
sounds.json and sounds/*.ogg in the asset index. fetch_assets.py downloads
that complete channel on the build machine, sha1-verifies it, then prunes it
to the exact ids the landed cards need BEFORE this script runs. Only exact
26.4 event ids are accepted here and the channel must contain nothing else;
there is no substitution, no 1.21.1 lookalike, no fallback audio.
"""
import hashlib
import json
import os
import re
import sys
import zipfile
from pathlib import Path
import pale_garden_convert
from sound_gate import (VANILLA_DANGLING_OGG, required_sound_events,
                       referenced_ogg)

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "common/src/main/resources"

jar_arg = os.environ.get("BACKFILL_26_4_JAR", "")
if jar_arg:
    JAR = Path(jar_arg)
    if not JAR.is_absolute():
        JAR = ROOT / JAR
else:
    JAR = next((p for p in (ROOT / "26.4.jar", ROOT / "26.4-client.jar",
                            ROOT / "minecraft-26.4-client.jar") if p.is_file()),
               ROOT / "26.4.jar")
if not JAR.is_file():
    sys.exit("26.4 client jar not found: place it at the repository root as 26.4.jar "
             "or set BACKFILL_26_4_JAR. This project never distributes it.")

spec_java = (ROOT / "common/src/main/java/vanillabackfill/BackfillSpec.java").read_text(encoding="utf-8")
m = re.search(r'SOURCE_JAR_SHA1\s*=\s*"([0-9a-f]+)"', spec_java)
if not m:
    sys.exit("BackfillSpec.SOURCE_JAR_SHA1 not found; cannot pin the snapshot")
JAR_SHA1 = m.group(1)

raw_jar = JAR.read_bytes()
actual_sha1 = hashlib.sha1(raw_jar).hexdigest()
zf = zipfile.ZipFile(JAR)
if "version.json" not in zf.namelist():
    sys.exit("jar has no version.json; refusing an unverified asset layer")
vjson = json.loads(zf.read("version.json"))
vid = vjson.get("id", "")
if not vid.startswith("26.4") or vjson.get("pack_version", {}).get("resource_major") != 104:
    sys.exit("jar version %s is not a 26.4 client jar (resource major 104); refusing" % vid)
print("Snapshot pin: jar=%s version=%s sha1=%s | source jar sha1=%s"
      % (JAR.name, vid, actual_sha1, JAR_SHA1))

ENTRIES = {i.filename: i for i in zf.infolist() if not i.is_dir()}
ASSETS = "assets/minecraft/"
DATA = "data/minecraft/"
if not any(p.startswith(ASSETS) for p in ENTRIES):
    sys.exit("jar has no assets/minecraft/ tree; is this a client jar?")


def read_raw(path):
    return zf.read(ENTRIES[path])


def read_asset(rel):
    return read_raw(ASSETS + rel).decode("utf-8", "replace")


def read_data(rel):
    return read_raw(DATA + rel).decode("utf-8", "replace")


def read_asset_bin(rel):
    return read_raw(ASSETS + rel)


def asset_exists(rel):
    return (ASSETS + rel) in ENTRIES


def data_exists(rel):
    return (DATA + rel) in ENTRIES


def write(rel, content, binary=False):
    dest = RES / rel
    if binary:
        payload = content
    else:
        payload = (content if content.endswith("\n") else content + "\n").encode("utf-8")
    # Idempotent fast path: the injector rewrites the whole resource tree on
    # every run; skipping byte-identical files keeps local verification and
    # CI's repeated injection cheap without changing any output byte.
    if dest.is_file():
        try:
            if dest.read_bytes() == payload:
                return
        except OSError:
            pass
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_bytes(payload)


# ---- ids actually landed in the mod source ---------------------------------
def landed_ids(rel):
    """Ids of content whose card has actually landed in the mod source."""
    f = ROOT / rel
    if not f.exists():
        return []
    return sorted(set(re.findall(r'register\("([a-z0-9_]+)"', f.read_text(encoding="utf-8"))))

def group_block_ids(rel):
    """Block ids declared by a group's Ids.blockIds() list."""
    f = ROOT / rel
    if not f.exists():
        return []
    text = f.read_text(encoding="utf-8")
    start = text.find("public static Set<String> blockIds()")
    if start < 0:
        return []
    # Stop at the method's closing brace, so later lists (soundIds, itemIds)
    # cannot leak their ids into the block selection set.
    end = text.find("\n    }", start)
    if end < 0:
        end = len(text)
    return sorted(set(re.findall(r'"([a-z0-9_]+)"', text[start:end])))


def group_ids(rel, method):
    """String literals declared inside a group's Ids.<method>() body."""
    f = ROOT / rel
    if not f.exists():
        return []
    text = f.read_text(encoding="utf-8")
    start = text.find("public static Set<String> " + method + "()")
    if start < 0:
        return []
    # Stop at the method's closing brace, so later lists cannot leak ids
    # into this selection set.
    end = text.find("\n    }", start)
    if end < 0:
        end = len(text)
    return sorted(set(re.findall(r'"([a-z0-9_]+)"', text[start:end])))


IDS = sorted(set(landed_ids("common/src/main/java/vanillabackfill/content/BackfillBlocks.java"))
             | set(group_block_ids("common/src/main/java/vanillabackfill/content/palegarden/PaleGardenIds.java"))
             | set(group_block_ids("common/src/main/java/vanillabackfill/content/vegetation/VegetationIds.java"))
             | set(group_block_ids("common/src/main/java/vanillabackfill/content/ghasts/GhastsIds.java"))
             | set(group_block_ids("common/src/main/java/vanillabackfill/content/copper/CopperIds.java"))
             | set(group_ids("common/src/main/java/vanillabackfill/content/copper/CopperIds.java",
                            "shelfBlockIds"))
             | set(group_block_ids("common/src/main/java/vanillabackfill/content/frost/FrostIds.java"))
             | set(group_block_ids("common/src/main/java/vanillabackfill/content/sets/SetsIds.java"))
             | set(group_block_ids("common/src/main/java/vanillabackfill/content/poplar/PoplarIds.java"))
             | set(group_block_ids("common/src/main/java/vanillabackfill/content/speleothem/SpeleothemIds.java"))
             | set(group_block_ids("common/src/main/java/vanillabackfill/content/juvenile/JuvenileIds.java")))
PARTICLE_IDS = ["trail", "firefly", "pale_oak_leaves",
                "pause_mob_growth", "reset_mob_growth",
                # card poplar_leaf_particles: 3 definitions, 4 sprites each
                "red_poplar_leaves", "orange_poplar_leaves", "yellow_poplar_leaves",
                # card freezing: 26.4 ParticleTypes.FREEZING, 6 sprites
                "freezing"]
STORAGE_IDS = landed_ids("common/src/main/java/vanillabackfill/content/storage/StorageBannerPatterns.java")
EGG_IDS = landed_ids("common/src/main/java/vanillabackfill/content/vegetation/VegetationEggs.java")
# Cards ghast_harness + music_disc_tears: 16 dyed harnesses and the Tears
# disc. Their item model definitions, textures and lang entries are selected
# only because the card has landed.
GHASTS_IDS = group_ids("common/src/main/java/vanillabackfill/content/ghasts/GhastsIds.java", "itemIds")
# Cards copper_nugget / copper_tools / copper_armor / copper_horse_armor:
# 11 exact 26.4 item ids, selected for asset/data injection only now that
# the cards have landed.
COPPER_IDS = group_ids("common/src/main/java/vanillabackfill/content/copper/CopperIds.java", "itemIds")
# 1.21.11 batch: 7 spear tiers, 5 nautilus armours, netherite horse armour.
# Their models/textures/item definitions are selected only because the
# item-identity cards have landed; behaviour cards are explicit gaps.
MAYHEM_IDS = group_ids("common/src/main/java/vanillabackfill/content/mayhem/MayhemIds.java", "itemIds")
# Card music_disc_flurry (冰封雪原): the disc item definition and texture.
FROST_ITEM_IDS = group_ids("common/src/main/java/vanillabackfill/content/frost/FrostIds.java", "itemIds")
# Card golden_dandelion (幼年与音效变体): the flower's item model/texture.
JUVENILE_ITEM_IDS = group_ids("common/src/main/java/vanillabackfill/content/juvenile/JuvenileIds.java", "itemIds")
# Cards cushion (16 dyed ids) + sulfur_cube_spawn_egg: identity layer only.
EXTRAS_IDS = group_ids("common/src/main/java/vanillabackfill/content/extras/ExtrasIds.java", "itemIds")
print("Backfilled block ids:", len(IDS), "particle ids:", PARTICLE_IDS, "storage item ids:", STORAGE_IDS,
      "egg item ids:", EGG_IDS, "ghasts item ids:", GHASTS_IDS, "copper item ids:", COPPER_IDS,
      "1.21.11 item ids:", MAYHEM_IDS)

stats = {"assets": 0, "models_item_converted": 0, "lang": 0, "loot": 0, "tags": 0,
         "expected_missing": 0, "particle_defs_skipped": 0, "sound_files": 0,
         "converted_data": 0, "data_gaps": 0, "bugfix_overrides": 0}


# 26.4 blocks that 1.21.1 does not have yet. Explicitly declared, never
# silently dropped and never treated as an injector failure. Remove an entry
# once the corresponding block is landed in the mod.
EXPECTED_MISSING = {"minecraft:pale_moss_block"}
unsupported = []

# Asset channels that 1.21.1 actually reads. Nothing outside this list is
# selected, so equipment/ and atlases/ are not even in the selection set.
CLIENT_CHANNELS = ("blockstates/", "models/block/", "models/item/",
                   "textures/block/", "textures/item/", "textures/particle/")
# 1.21.1 DOES read particles/<id>.json sprite lists; the 26.4 trail
# definition is written verbatim below. Other 26.4 particle definitions in
# the new format are accounted for explicitly, not silently omitted.
PARTICLE_DEF_CHANNEL = "particles/"


# ---- 1. client assets ------------------------------------------------------
def asset_paths_for(ident):
    out = set()
    for prefix in CLIENT_CHANNELS:
        for p in ENTRIES:
            if not p.startswith(ASSETS + prefix):
                continue
            name = p[len(ASSETS + prefix):]
            if name == ident + ".json" or name == ident + ".png" or name.startswith(ident + "_") and name.endswith((".json", ".png")):
                out.add(prefix + name)
    # 26.4 items/ definitions -> 1.21.1 models/item/
    if asset_exists("items/" + ident + ".json"):
        out.add("items/" + ident + ".json")
    return out


all_asset_paths = set()
for ident in (IDS + PARTICLE_IDS + STORAGE_IDS + EGG_IDS + GHASTS_IDS
              + COPPER_IDS + MAYHEM_IDS + FROST_ITEM_IDS + JUVENILE_ITEM_IDS
              + EXTRAS_IDS):
    all_asset_paths |= asset_paths_for(ident)
# The "sulfur" landed id prefixes sulfur_spike assets in the same
# channels; sulfur_spike has now landed as a behaviour card, so its asset
# family is selected by its own id. potent_sulfur has NOT landed and is
# still explicitly excluded (the "sulfur" prefix would otherwise pull its
# blockstates/models/textures in as an unlanded card).
UNLANDED_ASSET_PREFIXES = ("potent_sulfur",)
all_asset_paths = {p for p in all_asset_paths
                   if not any(p.split("/")[-1].startswith(x) for x in UNLANDED_ASSET_PREFIXES)}
# The copper-golem-statue item models lower to this 26.4 template parent;
# it is not id-prefixed by any landed id, so select it explicitly.
all_asset_paths.add("models/item/template_copper_golem_statue.json")
# Card shelf: the 7 shared template_shelf_* block models are the parents of
# every <wood>_shelf_* model; no landed id prefixes them, so select them
# explicitly. Without these the injected shelf blockstates render as missing
# models even though every <wood>_shelf_* model is selected by prefix.
SHELF_TEMPLATES = ("models/block/template_shelf_body.json",
                   "models/block/template_shelf_center.json",
                   "models/block/template_shelf_inventory.json",
                   "models/block/template_shelf_left.json",
                   "models/block/template_shelf_right.json",
                   "models/block/template_shelf_unconnected.json",
                   "models/block/template_shelf_unpowered.json")
for rel in SHELF_TEMPLATES:
    if asset_exists(rel):
        all_asset_paths.add(rel)
    else:
        sys.exit("26.4 shelf template missing: " + rel)

# Card breath_of_the_nautilus: the mob-effect icon is not id-prefixed by
# any landed item/block, so select it explicitly (26.4 original asset).
NAUTILUS_EFFECT_ICON = "textures/mob_effect/breath_of_the_nautilus.png"
if asset_exists(NAUTILUS_EFFECT_ICON):
    all_asset_paths.add(NAUTILUS_EFFECT_ICON)
else:
    sys.exit("26.4 mob effect icon missing: " + NAUTILUS_EFFECT_ICON)

# Card freezing: mob-effect icon (26.4 original asset, not id-prefixed by
# any landed item/block).
FREEZING_EFFECT_ICON = "textures/mob_effect/freezing.png"
if asset_exists(FREEZING_EFFECT_ICON):
    all_asset_paths.add(FREEZING_EFFECT_ICON)
else:
    sys.exit("26.4 mob effect icon missing: " + FREEZING_EFFECT_ICON)

# Explicitly accounted-for channels that are NOT written.
particle_defs = [p for p in ENTRIES
                 if p.startswith(ASSETS + PARTICLE_DEF_CHANNEL)
                 and any(p[len(ASSETS + PARTICLE_DEF_CHANNEL):].startswith(i) for i in PARTICLE_IDS)]
stats["particle_defs_skipped"] = len(particle_defs)


# ---- 1b. exact 26.4 sound events (asset-index channel) ---------------------
# 26.4, like 1.21.1, keeps sounds.json and sounds/*.ogg OUTSIDE the client
# jar, in the asset index. fetch_assets.py downloads that complete channel
# into RES on the build machine. Only exact 26.4 event ids are acceptable:
# no 1.21.1 lookalike, no substitution, no silent fallback.
SOUNDS_JSON = RES / "assets/minecraft/sounds.json"
SOUNDS_DIR = RES / "assets/minecraft/sounds"
REQUIRED_SOUND_EVENTS = required_sound_events()
ogg_paths = sorted(SOUNDS_DIR.rglob("*.ogg")) if SOUNDS_DIR.is_dir() else []
stats["sound_files"] = len(ogg_paths) + (1 if SOUNDS_JSON.is_file() else 0)

if not SOUNDS_JSON.is_file() or not ogg_paths:
    print("ASSET GAP: injected sound channel is absent; run fetch_assets.py on "
          "the build machine to download the complete 26.4 asset index. "
          "No audio is substituted.", file=sys.stderr)
    if os.environ.get("BACKFILL_ALLOW_AUDIO_GAP", "") != "1":
        unsupported.append("sound channel: exact 26.4 audio not downloaded by fetch_assets.py")
    else:
        print("AUDIO GAP EXPLICITLY ALLOWED for this build: no playable audio, "
              "no substitute introduced.", file=sys.stderr)
else:
    sounds_json = json.loads(SOUNDS_JSON.read_text(encoding="utf-8"))
    missing_events = sorted(REQUIRED_SOUND_EVENTS - set(sounds_json))
    extra_events = sorted(set(sounds_json) - REQUIRED_SOUND_EVENTS)
    if missing_events:
        sys.exit("sounds.json is missing exact 26.4 event ids: " + ", ".join(missing_events))
    # The gate is an equality check, not a presence check. fetch_assets.py
    # prunes the downloaded channel to these keys; a whole-library
    # sounds.json would overwrite 1.21.1 registrations of shared event ids
    # and drag hundreds of unrelated Mojang sounds into the artifact.
    if extra_events:
        sys.exit("sounds.json carries event ids the landed cards do not need "
                 "(%d extras, first: %s)" % (len(extra_events), ", ".join(extra_events[:8])))
    referenced = referenced_ogg(sounds_json, REQUIRED_SOUND_EVENTS)
    ogg_rel = {p.relative_to(SOUNDS_DIR).as_posix() for p in ogg_paths}
    dangling = referenced & VANILLA_DANGLING_OGG
    if dangling != VANILLA_DANGLING_OGG:
        sys.exit("26.4 dangling-ogg whitelist drifted; still referenced: "
                 + ", ".join(sorted(dangling)))
    missing_ogg = sorted(n for n in referenced - VANILLA_DANGLING_OGG
                         if n not in ogg_rel)
    if missing_ogg:
        sys.exit("sounds.json references audio files absent from the downloaded "
                 "26.4 asset index: " + ", ".join(missing_ogg))
    extra_ogg = sorted(ogg_rel - referenced)
    if extra_ogg:
        sys.exit("sound channel carries ogg files no landed card references "
                 "(%d extras, first: %s)" % (len(extra_ogg), ", ".join(extra_ogg[:8])))
    print("Exact 26.4 sound events verified:", len(REQUIRED_SOUND_EVENTS),
          "| ogg files:", len(ogg_rel), "| pruned by fetch_assets.py before injection")

# 1.21.1 reads sprite lists from assets/<ns>/particles/<id>.json. The 26.4
# trail and firefly definitions have the same shape
# ({"textures":["minecraft:<sprite>"]}), so they are written verbatim; the
# firefly sprite itself is injected via CLIENT_CHANNELS above.
written_particle_defs = 0
for pid in PARTICLE_IDS:
    rel = "particles/" + pid + ".json"
    if not asset_exists(rel):
        continue
    raw = read_asset(rel)
    write("assets/minecraft/" + rel, raw)
    stats["assets"] += 1
    written_particle_defs += 1
    # 26.4 particle defs list sprites by id (e.g. "minecraft:pale_oak_0").
    # 1.21.1 loads them from textures/particle/<name>.png. The ids do not
    # share the particle id as a prefix, so asset_paths_for() cannot find
    # them; inject them explicitly from the definition itself.
    try:
        sprites = json.loads(raw).get("textures", [])
    except ValueError:
        sprites = []
    for sprite in sprites:
        if not isinstance(sprite, str):
            continue
        name = sprite[len("minecraft:"):] if sprite.startswith("minecraft:") else sprite
        tex = "textures/particle/" + name + ".png"
        if asset_exists(tex):
            write("assets/minecraft/" + tex, read_asset_bin(tex), binary=True)
            stats["assets"] += 1
stats["particle_defs_skipped"] = len(particle_defs) - written_particle_defs


def convert_items_definition(ident, raw):
    d = json.loads(raw)
    model = d.get("model", {})
    if model.get("type") == "minecraft:select":
        # 26.4 item-model select (e.g. items/test_block.json): chooses a
        # model by the item's minecraft:block_state component property.
        # 1.21.1's item model resolver has no such driver, so the exact
        # 26.4 fallback model becomes the single 1.21.1 item model. The
        # placed block still uses the injected blockstates/<id>.json
        # variants, which is where 1.21.1 reads the mode. Documented in
        # known_diffs.md; nothing is silently dropped.
        fb = model.get("fallback", {})
        # 26.4 copper-golem-statue items select a minecraft:special model
        # whose "base" is a plain item model; 1.21.1 has no select/special
        # drivers, so the exact fallback base becomes the single item model.
        if fb.get("type") == "minecraft:special":
            base = fb.get("base", "")
            if base.startswith("minecraft:item/"):
                return json.dumps({"parent": base}, indent=2, ensure_ascii=False)
            unsupported.append("items/%s.json: select special fallback %s" % (ident, base))
            return None
        fallback = fb.get("model", "")
        if isinstance(fallback, str) and fallback.startswith("minecraft:block/"):
            return json.dumps({"parent": fallback}, indent=2, ensure_ascii=False)
        unsupported.append("items/%s.json: select fallback %s" % (ident, fallback))
        return None
    if model.get("type") == "minecraft:special":
        # 26.4 special item models (the 8 copper-chest items) carry
        # "base": "minecraft:item/<id>", which is exactly the 1.21.1 item
        # model they render with. 1.21.1 has no special-model system, but
        # the base IS a valid 1.21.1 parent, so {"parent": base} is an exact
        # lowering, not an approximation. Waxed chests have no own
        # models/item/<id>.json, so only those reach this branch; the 4
        # unwaxed ones are injected verbatim from models/item/.
        base = model.get("base", "")
        if base.startswith("minecraft:item/"):
            return json.dumps({"parent": base}, indent=2, ensure_ascii=False)
        unsupported.append("items/%s.json: special base %s" % (ident, base))
        return None
    if model.get("type") != "minecraft:model":
        unsupported.append("items/%s.json: model type %s" % (ident, model.get("type")))
        return None
    target = model.get("model", "")
    if target.startswith("minecraft:block/"):
        return json.dumps({"parent": target}, indent=2, ensure_ascii=False)
    if target.startswith("minecraft:item/"):
        return json.dumps({"parent": "minecraft:item/generated",
                           "textures": {"layer0": target}}, indent=2, ensure_ascii=False)
    unsupported.append("items/%s.json: model target %s" % (ident, target))
    return None


def fetch_asset(rel):
    content = read_raw(ASSETS + rel)
    if not rel.endswith((".png", ".ogg")):
        content = content.decode("utf-8", "replace")
    return rel, content


results = [(rel, fetch_asset(rel)[1]) for rel in sorted(all_asset_paths)]

converted = {}
for rel, content in results:
    if rel.startswith("items/"):
        ident = rel[len("items/"):-5]
        # 1.21.1 has no items/ definition; only synthesise when models/item is absent
        if not asset_exists("models/item/" + ident + ".json"):
            cv = convert_items_definition(ident, content)
            if cv is not None:
                converted["models/item/" + ident + ".json"] = cv
                stats["models_item_converted"] += 1
        continue
    write("assets/minecraft/" + rel, content, binary=rel.endswith((".png", ".ogg")))
    stats["assets"] += 1
# Cards baby_aquatic_mobs: 26.4 uses dedicated baby models and textures;
# 1.21.1 scales the adult model via model.young. The baby textures are
# the 26.4-only observable part: they are injected verbatim into the jar,
# and a client-only guarded mixin in the mod switches getTextureLocation.
BABY_TEXTURES = (
    "textures/entity/axolotl/axolotl_blue_baby.png",
    "textures/entity/axolotl/axolotl_cyan_baby.png",
    "textures/entity/axolotl/axolotl_gold_baby.png",
    "textures/entity/axolotl/axolotl_lucy_baby.png",
    "textures/entity/axolotl/axolotl_wild_baby.png",
    "textures/entity/dolphin/dolphin_baby.png",
    "textures/entity/squid/squid_baby.png",
    "textures/entity/squid/glow_squid_baby.png",
    "textures/entity/turtle/turtle_baby.png",
    "textures/entity/zombie/drowned_baby.png",
    "textures/entity/zombie/drowned_outer_layer_baby.png",
)
for rel in BABY_TEXTURES:
    if not asset_exists(rel):
        sys.exit("26.4 baby texture missing: " + rel)
    write("assets/minecraft/" + rel, read_asset_bin(rel), binary=True)
    stats["assets"] += 1
stats["baby_textures"] = len(BABY_TEXTURES)

# Card sheep_biome_tinting: the client-observable baby sheep texture.
# 26.4's sheep_wool / sheep_wool_baby / sheep_wool_undercoat textures are NOT
# injected: 1.21.1's SheepFurLayer reads sheep_fur.png and has no undercoat
# layer, so copying them would be dead assets pretending at progress.
SHEEP_BABY_TEXTURE = "textures/entity/sheep/sheep_baby.png"
if not asset_exists(SHEEP_BABY_TEXTURE):
    sys.exit("26.4 baby sheep texture missing: " + SHEEP_BABY_TEXTURE)
write("assets/minecraft/" + SHEEP_BABY_TEXTURE, read_asset_bin(SHEEP_BABY_TEXTURE), binary=True)
stats["assets"] += 1

# Card cold_warm_mob_variants: 26.4 cow/pig/chicken temperate/warm/cold
# textures (adult + baby). Every one has a consumer in the three guarded
# client-side getTextureLocation mixins, so these are live assets.
TEMPERATURE_TEXTURES = tuple(
    "textures/entity/%s/%s_%s%s.png" % (animal, animal, variant, baby)
    for animal in ("cow", "pig", "chicken")
    for variant in ("temperate", "warm", "cold")
    for baby in ("", "_baby"))
for rel in TEMPERATURE_TEXTURES:
    if not asset_exists(rel):
        sys.exit("26.4 temperature variant texture missing: " + rel)
    write("assets/minecraft/" + rel, read_asset_bin(rel), binary=True)
    stats["assets"] += 1
stats["temperature_textures"] = len(TEMPERATURE_TEXTURES)

for rel, content in converted.items():
    write("assets/minecraft/" + rel, content)
    stats["assets"] += 1


# ---- 2. lang (mod namespace, additive, no vanilla file overwritten) --------
# 1.21.1 merges assets/<namespace>/lang/<code>.json across all namespaces into
# one key map. Writing assets/backfill/lang/en_us.json therefore ADDS these
# keys; writing assets/minecraft/lang/en_us.json would replace the vanilla
# language table and erase every other translation.
lang = json.loads(read_asset("lang/en_us.json"))
extra_lang_keys = [
    "advancements.adventure.heart_transplanter.title",
    "advancements.adventure.heart_transplanter.description",
    "trim_material.minecraft.resin",
    "item.minecraft.field_masoned_banner_pattern.desc",
    "item.minecraft.bordure_indented_banner_pattern.desc",
    # cards music_disc_tears / advancement_stay_hydrated / locator_bar
    "jukebox_song.minecraft.tears",
    # card music_disc_flurry
    "jukebox_song.minecraft.flurry",
    # card music_disc_bounce
    "jukebox_song.minecraft.bounce",
    # card breath_of_the_nautilus
    "effect.minecraft.breath_of_the_nautilus",
    # card golden_dandelion
    "subtitles.item.golden_dandelion.use",
    "subtitles.item.golden_dandelion.unuse",
    "advancements.husbandry.place_dried_ghast_in_water.title",
    "advancements.husbandry.place_dried_ghast_in_water.description",
    "dataPack.locator_bar.name",
    "dataPack.locator_bar.description",
    "gamerule.locatorBar",
    "gamerule.locatorBar.description",
    # 1.21.11 batch: the spear damage type's death messages. The
    # spear_many_mobs advancement is NOT injected (26.4-only trigger).
    "death.attack.spear",
    "death.attack.spear.item",
    # MC-311966: 1.21.1 calls the Command key "Cmd"; 26.4 uses "Command".
    # Additive backfill namespace lang overrides the vanilla key at runtime.
    "options.quitShortcuts.tooltip",
    # cards freezing / freezing_potions / ice_ball / frostbite / baby_mob_models
    "effect.minecraft.freezing",
    "item.minecraft.potion.effect.freezing",
    "item.minecraft.splash_potion.effect.freezing",
    "item.minecraft.lingering_potion.effect.freezing",
    "item.minecraft.tipped_arrow.effect.freezing",
    "subtitles.event.mob_effect.freezing",
    "entity.minecraft.ice_ball", "item.minecraft.ice_ball",
    "subtitles.entity.ice_ball.throw", "subtitles.entity.ice_ball.break",
    "entity.minecraft.frostbite", "item.minecraft.frostbite_spawn_egg",
    "subtitles.entity.frostbite.throw",
    # seven-card batch #2: nautilus / zombie_nautilus / parched /
    # camel_husk / rabbit_model / straw_bed / explorer_maps
    "entity.minecraft.nautilus", "entity.minecraft.zombie_nautilus",
    "entity.minecraft.parched", "entity.minecraft.camel_husk",
    "item.minecraft.nautilus_spawn_egg",
    "item.minecraft.zombie_nautilus_spawn_egg",
    "item.minecraft.parched_spawn_egg",
    "item.minecraft.camel_husk_spawn_egg",
    "block.minecraft.straw_bed", "item.minecraft.straw_bed",
    "item.minecraft.explorer_pottery_sherd",
    "stat.minecraft.sleep_in_straw_bed", "stat.minecraft.nautilus_one_cm",
    "subtitles.block.straw_bed.break_leave",
    "subtitles.entity.nautilus.ambient", "subtitles.entity.nautilus.hurt",
    "subtitles.entity.nautilus.death",
    "subtitles.entity.parched.ambient", "subtitles.entity.parched.hurt",
    "subtitles.entity.parched.death",
    "subtitles.entity.camel_husk.ambient",
    "subtitles.entity.zombie_nautilus.ambient",
    # card advancement_uh_oh
    "advancements.husbandry.uh_oh.title",
    "advancements.husbandry.uh_oh.description",
    # final seven-card batch: posteffect command feedback (11 exact 26.4 keys)
    "commands.posteffect.add.failed",
    "commands.posteffect.add.success.single",
    "commands.posteffect.add.success.multiple",
    "commands.posteffect.clear.failed",
    "commands.posteffect.clear.success.single",
    "commands.posteffect.clear.success.multiple",
    "commands.posteffect.list.empty",
    "commands.posteffect.list.success",
    "commands.posteffect.remove.failed",
    "commands.posteffect.remove.success.single",
    "commands.posteffect.remove.success.multiple",
    # String / closed-caption bugfixes from the 26.4 development cycle:
    # the exact 26.4 en_us value IS Mojang's fix. Adding these keys to the
    # additive backfill namespace lang overrides the 1.21.1 vanilla string
    # at runtime. Each id is pinned by docs/bugfix_behavior_contract.json's
    # lang_contracts (jar value == overlay value, checked in CI).
    "advancements.nether.distract_piglin.title",          # MC-184161
    "subtitles.block.honey_block.slide",              # MC-206779
    "options.hideMatchedNames.tooltip",               # MC-251754
    "commands.item.source.no_such_slot.unnamed",     # MC-311969
    "options.debugGuiScale.tooltip",                  # MC-311970
    "options.worldOptions.guest.command_access.tooltip",  # MC-311971 / MC-311973
    "subtitles.entity.zombie_nautilus.riding",       # MC-311977
    # Second lang-fix batch: 8 more exact 26.4 en_us keys named by the
    # official Fixes titles. Each is pinned by a lang_contracts entry.
    "gui.friends.error.generic",                     # MC-310237
    "key.keyboard.unknown",                          # MC-311424
    "subtitles.block.poplar_leaves.ambient",         # MC-311963
    "options.fullscreen.unavailable",                # MC-312079
    "telemetry.event.world_loaded.description",      # MC-312080
    "options.fullscreen.entry",                      # MC-312084
    "chat.copy.click",                               # MC-312091
    "mco.configure.world.invite_codes.subtitle",    # MC-312112
]
incremental = pale_garden_convert.lang_entries(
        lang, (IDS + STORAGE_IDS + EGG_IDS + GHASTS_IDS + COPPER_IDS
               + MAYHEM_IDS + FROST_ITEM_IDS + JUVENILE_ITEM_IDS
               + EXTRAS_IDS),
        extra_lang_keys)
missing_lang = sorted({"block.minecraft." + i for i in IDS} - set(incremental))
if missing_lang:
    print("LANG GAP (26.4 has no such key; additive lang is still complete for the rest): "
          + ", ".join(missing_lang), file=sys.stderr)
write("assets/backfill/lang/en_us.json", json.dumps(incremental, indent=2, ensure_ascii=False))
stats["lang"] = len(incremental)


# ---- 3. loot tables (26.4 -> 1.21.1 syntax) --------------------------------
def cond_26_to_121(c):
    if isinstance(c, str):
        if c == "minecraft:tool/can_shear":
            return {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}}
        if c == "minecraft:tool/can_silk_touch":
            return {"condition": "minecraft:match_tool", "predicate": {"predicates": {
                "minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
        unsupported.append("loot condition ref: " + c)
        return None
    if not isinstance(c, dict):
        return None
    t = c.pop("type", None)
    out = dict(c)
    if t == "minecraft:any_of":
        out["condition"] = "minecraft:any_of"
        out["terms"] = [cond_26_to_121(x) for x in c.get("terms", [])]
    elif t == "minecraft:match_block":
        out["condition"] = "minecraft:block_state_property"
        out["block"] = c.get("blocks")
        out["properties"] = c.get("state", {})
        out.pop("blocks", None)
        out.pop("state", None)
    elif t and t.startswith("minecraft:"):
        out["condition"] = t
    else:
        unsupported.append("loot condition type: %s" % t)
        return None
    return out


def func_26_to_121(f):
    t = f.get("type")
    out = {k: v for k, v in f.items() if k != "type"}
    out["function"] = t
    if "condition" in out:
        cv = cond_26_to_121(json.loads(json.dumps(out["condition"])))
        if cv is None:
            return None
        out["conditions"] = [cv]
        out.pop("condition", None)
    if "count" in out and isinstance(out["count"], int):
        out["count"] = float(out["count"])
    return out


def convert_loot(raw):
    d = json.loads(raw)
    pools = []
    for p in d.get("pools", []):
        # 26.4 may encode rolls/bonus_rolls as a NumberProvider object
        # ({"type":"minecraft:uniform",...}) or as a plain number. 1.21.1's
        # LootPool codec reads the same two shapes, so keep objects verbatim
        # and only normalise plain numbers to float.
        rolls = p.get("rolls", 1)
        bonus = p.get("bonus_rolls", 0.0)
        np = {"bonus_rolls": float(bonus) if isinstance(bonus, (int, float)) else bonus,
              "rolls": float(rolls) if isinstance(rolls, (int, float)) else rolls}
        cs = []
        if "condition" in p:
            cv = cond_26_to_121(json.loads(json.dumps(p["condition"])))
            if cv is None:
                return None
            cs.append(cv)
        for c in p.get("conditions", []):
            cv = cond_26_to_121(json.loads(json.dumps(c)))
            if cv is None:
                return None
            cs.append(cv)
        if cs:
            np["conditions"] = cs
        entries = []
        for e in p.get("entries", []):
            ne = {k: v for k, v in e.items()
                  if k not in ("modifier", "functions", "condition", "conditions")}
            entry_conditions = []
            if "condition" in e:
                cv = cond_26_to_121(json.loads(json.dumps(e["condition"])))
                if cv is None:
                    return None
                entry_conditions.append(cv)
            for c in e.get("conditions", []):
                cv = cond_26_to_121(json.loads(json.dumps(c)))
                if cv is None:
                    return None
                entry_conditions.append(cv)
            if entry_conditions:
                ne["conditions"] = entry_conditions
            mods = e.get("modifier", [])
            funcs = e.get("functions", [])
            if isinstance(mods, dict):
                mods = [mods]
            if isinstance(funcs, dict):
                funcs = [funcs]
            for f in mods + funcs:
                nf = func_26_to_121(json.loads(json.dumps(f)))
                if nf is None:
                    return None
                ne.setdefault("functions", []).append(nf)
            entries.append(ne)
        np["entries"] = entries
        pools.append(np)
    out = {"type": d.get("type", "minecraft:block"), "pools": pools}
    if "random_sequence" in d:
        out["random_sequence"] = d["random_sequence"]
    return json.dumps(out, indent=2, ensure_ascii=False)


for ident in IDS:
    rel = "loot_table/blocks/" + ident + ".json"
    if not data_exists(rel):
        continue
    cv = convert_loot(read_data(rel))
    if cv is None:
        unsupported.append("loot conversion failed: " + ident)
        continue
    write("data/minecraft/" + rel, cv)
    stats["loot"] += 1

# Card copper_golem: the entity loot table is read by 1.21.1 from
# data/minecraft/loot_table/entities/copper_golem.json via the entity type's
# loot table key, so lower the 26.4 original with the same converter.
COPPER_GOLEM_ENTITY_LOOT = "loot_table/entities/copper_golem.json"
if data_exists(COPPER_GOLEM_ENTITY_LOOT):
    cv = convert_loot(read_data(COPPER_GOLEM_ENTITY_LOOT))
    if cv is None:
        unsupported.append("loot conversion failed: " + COPPER_GOLEM_ENTITY_LOOT)
    else:
        write("data/minecraft/" + COPPER_GOLEM_ENTITY_LOOT, cv)
        stats["loot"] += 1


# ---- 4. mod-owned tags (26.4 originals, 1.21.1-safe ids only) -------------
# No private 1.21.1 tree is consulted. A tag ref that 26.4 defines is
# expanded; any other #minecraft: ref is kept verbatim (1.21.1 loads its own
# vanilla tag of that name). Concrete ids outside the landed id set are kept
# verbatim too: they are 1.21.1 vanilla ids, not injector-invented entries.
TAGS = ["supports_vegetation", "supports_dry_vegetation", "substrate_overworld",
        "support_override_cactus_flower", "pale_oak_logs",
        "triggers_ambient_desert_dry_vegetation_block_sounds",
        "triggers_ambient_dried_ghast_block_sounds"]


def expand(values):
    out = []
    for v in values:
        if v.startswith("#minecraft:"):
            name = v[len("#minecraft:"):]
            rel = "tags/block/" + name + ".json"
            if data_exists(rel):
                out += expand(json.loads(read_data(rel)).get("values", []))
            else:
                out.append(v)  # 1.21.1 vanilla tag, kept verbatim
        else:
            name = v.split(":", 1)[1] if ":" in v else v
            if name in IDS:
                out.append(v)
            elif v in EXPECTED_MISSING:
                stats["expected_missing"] += 1
            else:
                out.append(v)  # 1.21.1 vanilla id, kept verbatim
    return out


for tag in TAGS:
    rel = "tags/block/" + tag + ".json"
    if not data_exists(rel):
        continue
    d = json.loads(read_data(rel))
    d["values"] = expand(d.get("values", []))
    write("data/minecraft/" + rel, json.dumps(d, indent=2, ensure_ascii=False))
    stats["tags"] += 1

# Item tag used by the creaking's gaze-disguise check (26.4
# LivingEntity.PLAYER_NOT_WEARING_DISGUISE_ITEM). Written verbatim.
ITEM_TAG = "tags/item/gaze_disguise_equipment.json"
if data_exists(ITEM_TAG):
    write("data/minecraft/" + ITEM_TAG, read_data(ITEM_TAG))
    stats["tags"] += 1

# Card ghastling / happy_ghast: 26.4 ItemTags.HAPPY_GHAST_FOOD
# (snowball); 1.21.1 has the item, the tag is written verbatim.
HAPPY_GHAST_FOOD_TAG = "tags/item/happy_ghast_food.json"
if data_exists(HAPPY_GHAST_FOOD_TAG):
    write("data/minecraft/" + HAPPY_GHAST_FOOD_TAG, read_data(HAPPY_GHAST_FOOD_TAG))
    stats["tags"] += 1

# Card sheep_biome_tinting: 26.4 SheepColorSpawnRules reads these two biome
# tags. 1.21.1 has neither tag nor two of the 26.4-only biomes they contain,
# so the injector writes the tags with those ids filtered out. Tag refs
# (#minecraft:...) are kept verbatim, as 1.21.1 has those vanilla tags.
BIOME_TAGS = ["spawns_warm_variant_farm_animals", "spawns_cold_variant_farm_animals"]
NO_SUCH_BIOME_1211 = {"minecraft:dappled_forest", "minecraft:ice_caves"}
for tag in BIOME_TAGS:
    rel = "tags/worldgen/biome/" + tag + ".json"
    if not data_exists(rel):
        continue
    d = json.loads(read_data(rel))
    kept = []
    for v in d.get("values", []):
        if v in NO_SUCH_BIOME_1211:
            stats["expected_missing"] += 1
        else:
            kept.append(v)
    d["values"] = kept
    write("data/minecraft/" + rel, json.dumps(d, indent=2, ensure_ascii=False))
    stats["tags"] += 1


# ---- 5. 26.4 data channels lowered to the 1.21.1 format --------------------
# recipes, advancement, trim material, biome, configured/placed features.
# The converter reports every shape 1.21.1 cannot express; those are printed
# as explicit gaps and recorded in docs/known_diffs.md, never silently dropped.
converted_data = pale_garden_convert.channels(data_exists, read_data)
# Cards sulphur_caves / sulfur_spike / speleothem: the four 26.4-only
# Feature types are carried by four self-researched 1.21.1 Feature
# classes registered under backfill:, so their configured/placed feature
# json can be lowered and injected for real instead of being filtered.
converted_data.update(pale_garden_convert.sulfur_worldgen_channels(
    data_exists, read_data))
# sulphur_caves' six 26.4-only placed features are now injected above
# (data/minecraft/worldgen/placed_feature/), so every feature id in the
# lowered biome resolves natively. Assert that instead of filtering.
_sulfur = "worldgen/biome/sulfur_caves.json"
if _sulfur in converted_data:
    _sb = json.loads(converted_data[_sulfur])
    _landed = {k[len("worldgen/placed_feature/"):-5]
               for k in converted_data if k.startswith("worldgen/placed_feature/")}
    _native = set()
    _pg = json.loads(converted_data["worldgen/biome/pale_garden.json"])
    for _step in _pg.get("features", []):
        _native.update(_step)
    for _step in _sb.get("features", []):
        for _id in _step:
            if _id not in _native and _id.split(":")[-1] not in _landed:
                pale_garden_convert.GAPS.append(
                    "sulfur_caves biome drops unlanded placed feature " + _id)
                unsupported.append("sulfur_caves unlanded placed feature " + _id)

for rel, cv in converted_data.items():
    write("data/minecraft/" + rel, cv)
    stats["converted_data"] += 1
if pale_garden_convert.GAPS:
    stats["data_gaps"] = len(pale_garden_convert.GAPS)
    print("DATA GAPS (explicit approximations, documented in docs/known_diffs.md):", file=sys.stderr)
    for g in pale_garden_convert.GAPS:
        print("  - " + g, file=sys.stderr)


# ---- 5b. 恶魂与坐骑组的数据通道 ---------------------------------------------
# music_disc_tears: 1.21.1 DOES read data/minecraft/jukebox_song/*.json via
# Registries.JUKEBOX_SONG (RegistryDataLoader.java:98/114), so the 26.4
# tears.json is written verbatim. JukeboxSong.txt's 落地注意 claiming 1.21.1
# has no such registry was checked against 1.21.1 source and is wrong.
# music_disc_flurry (冰封雪原): 1.21.1 reads data/minecraft/jukebox_song/
# *.json through Registries.JUKEBOX_SONG, so flurry.json is verbatim too.
GHASTS_VERBATIM = ("jukebox_song/tears.json", "jukebox_song/flurry.json",
                   "jukebox_song/bounce.json")
for rel in GHASTS_VERBATIM:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["converted_data"] += 1

# saddle_recipe: 26.4 recipe/saddle.json + recipe-book unlock advancement.
# advancement_stay_hydrated: the "Stay Hydrated!" advancement is
# husbandry/place_dried_ghast_in_water.json (26.4 lang confirms the title).
GHASTS_CONVERTED = (
    ("recipe/saddle.json", pale_garden_convert.convert_recipe),
    ("advancement/recipes/combat/saddle.json", pale_garden_convert.convert_advancement),
    ("advancement/husbandry/place_dried_ghast_in_water.json", pale_garden_convert.convert_advancement),
)
for rel, fn in GHASTS_CONVERTED:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, fn(read_data(rel)))
    stats["converted_data"] += 1

# name_tag_recipe card (幼年与音效变体): 26.4 adds a name-tag crafting
# recipe and its recipe-book unlock advancement. 1.21.1's native recipe and
# advancement loaders read exactly the lowered shapes produced by
# convert_recipe / convert_advancement, so no behaviour layer is needed.
NAME_TAG_CONVERTED = (
    ("recipe/name_tag.json", pale_garden_convert.convert_recipe),
    ("advancement/recipes/tools/name_tag.json", pale_garden_convert.convert_advancement),
)
for rel, fn in NAME_TAG_CONVERTED:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, fn(read_data(rel)))
    stats["converted_data"] += 1

# The recipe key "#minecraft:metal_nuggets" is a 26.4 item tag; 1.21.1 has
# no such tag, so it must be carried too. All three values resolve on 1.21.1:
# iron_nugget / gold_nugget are vanilla, copper_nugget is registered by the
# already-landed copper_nugget unit. Written verbatim (no value changes).
NAME_TAG_ITEM_TAG = "tags/item/metal_nuggets.json"
if not data_exists(NAME_TAG_ITEM_TAG):
    sys.exit("26.4 data missing: " + NAME_TAG_ITEM_TAG)
write("data/minecraft/" + NAME_TAG_ITEM_TAG, read_data(NAME_TAG_ITEM_TAG))
stats["tags"] += 1

# locator_bar: the 12 HUD sprites are 26.4 original assets. 1.21.1 has no
# locator bar renderer, so they are additive assets in the jar (never
# overwriting a vanilla file); the client-side bar logic is an explicit gap.
LOCATOR_BAR_SPRITES = [p[len(ASSETS):] for p in ENTRIES
                       if p.startswith(ASSETS + "textures/gui/sprites/hud/")
                       and "locator_bar" in p and not p.endswith('/')]
for rel in sorted(LOCATOR_BAR_SPRITES):
    if rel.endswith(".png"):
        write("assets/minecraft/" + rel, read_asset_bin(rel), binary=True)
    else:
        write("assets/minecraft/" + rel, read_asset(rel))
    stats["assets"] += 1

# ---- 5c. 铜器时代组：第 5 步物品卡的数据通道 -------------------------------
# 13 copper recipes + their 13 recipe-book unlock advancements, exactly the
# files 26.4 ships for the landed copper items. convert_recipe lowers the
# 26.4 result {id} -> 1.21.1 {item} and ingredient strings; convert_advancement
# lowers display.icon {id} and location predicates.
COPPER_RECIPES = (
    "copper_nugget", "copper_nugget_from_blasting", "copper_nugget_from_smelting",
    "copper_ingot_from_nuggets",
    "copper_sword", "copper_pickaxe", "copper_shovel", "copper_axe", "copper_hoe",
    "copper_helmet", "copper_chestplate", "copper_leggings", "copper_boots",
    # card copper_chest: base recipe + 4 honeycomb waxing recipes
    "copper_chest",
    "waxed_copper_chest_from_honeycomb", "waxed_exposed_copper_chest_from_honeycomb",
    "waxed_weathered_copper_chest_from_honeycomb", "waxed_oxidized_copper_chest_from_honeycomb",
    # card copper_golem_statue: 4 honeycomb waxing recipes
    "waxed_copper_golem_statue_from_honeycomb",
    "waxed_exposed_copper_golem_statue_from_honeycomb",
    "waxed_weathered_copper_golem_statue_from_honeycomb",
    "waxed_oxidized_copper_golem_statue_from_honeycomb",
)
COPPER_RECIPE_ADVANCEMENTS = (
    ("misc", "copper_nugget"), ("misc", "copper_nugget_from_blasting"),
    ("misc", "copper_nugget_from_smelting"), ("misc", "copper_ingot_from_nuggets"),
    ("combat", "copper_sword"), ("combat", "copper_helmet"),
    ("combat", "copper_chestplate"), ("combat", "copper_leggings"),
    ("combat", "copper_boots"),
    ("tools", "copper_pickaxe"), ("tools", "copper_shovel"),
    ("tools", "copper_axe"), ("tools", "copper_hoe"),
    # card copper_chest
    ("decorations", "copper_chest"),
    ("building_blocks", "waxed_copper_chest_from_honeycomb"),
    ("building_blocks", "waxed_exposed_copper_chest_from_honeycomb"),
    ("building_blocks", "waxed_weathered_copper_chest_from_honeycomb"),
    ("building_blocks", "waxed_oxidized_copper_chest_from_honeycomb"),
    # card copper_golem_statue
    ("building_blocks", "waxed_copper_golem_statue_from_honeycomb"),
    ("building_blocks", "waxed_exposed_copper_golem_statue_from_honeycomb"),
    ("building_blocks", "waxed_weathered_copper_golem_statue_from_honeycomb"),
    ("building_blocks", "waxed_oxidized_copper_golem_statue_from_honeycomb"),
)
for name in COPPER_RECIPES:
    rel = "recipe/" + name + ".json"
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, pale_garden_convert.convert_recipe(read_data(rel)))
    stats["converted_data"] += 1
for folder, name in COPPER_RECIPE_ADVANCEMENTS:
    rel = "advancement/recipes/" + folder + "/" + name + ".json"
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, pale_garden_convert.convert_advancement(read_data(rel)))
    stats["converted_data"] += 1

# 26.4 tags the landed copper items actually consume on 1.21.1:
# copper_tool_materials is referenced by the tool recipes;
# incorrect_for_copper_tool is the Tier's incorrect-for-drops tag.
# copper_chests (block+item) is read by CopperChestBlock.chestCanConnectTo
# and the 26.4 COPPER_CHESTS tag consumers. All contain only landed ids.
COPPER_VERBATIM_TAGS = (
    "tags/item/copper_tool_materials.json",
    "tags/block/incorrect_for_copper_tool.json",
    "tags/block/copper_chests.json",
    "tags/item/copper_chests.json",
    "tags/block/copper_golem_statues.json",
    "tags/item/copper_golem_statues.json",
    "tags/item/shearable_from_copper_golem.json",
)
for rel in COPPER_VERBATIM_TAGS:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["tags"] += 1

# ---- 5d. shelf card (铜器时代 step 4) -------------------------------------
# 13 shelf recipes, their 13 recipe-book unlock advancements, and the two
# wooden_shelves tags that ShelfBlock.isConnectable / chain logic reads.
# Loot tables, lang keys, blockstates, models, textures and item definitions
# are selected through IDS above.
SHELF_IDS = group_ids("common/src/main/java/vanillabackfill/content/copper/CopperIds.java",
                      "shelfBlockIds")
for ident in SHELF_IDS:
    rel = "recipe/" + ident + ".json"
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, pale_garden_convert.convert_recipe(read_data(rel)))
    stats["converted_data"] += 1
    adv = "advancement/recipes/decorations/" + ident + ".json"
    if not data_exists(adv):
        sys.exit("26.4 data missing: " + adv)
    write("data/minecraft/" + adv, pale_garden_convert.convert_advancement(read_data(adv)))
    stats["converted_data"] += 1
# 26.4 BlockTags.WOODEN_SHELVES / BlockItemTags.WOODEN_SHELVES, 13 ids.
# Written verbatim: every id is landed by this card or pale_oak_set.
for rel in ("tags/block/wooden_shelves.json", "tags/item/wooden_shelves.json"):
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["tags"] += 1

# ---- 5e. 1.21.11 batch: spear / nautilus armour / netherite horse armour --
# 9 recipes (7 spear tiers + 2 smithing upgrades) and their 9 recipe-book
# unlock advancements, lowered with the same converter as the copper cards.
MAYHEM_RECIPES = (
    "wooden_spear", "stone_spear", "copper_spear", "iron_spear",
    "golden_spear", "diamond_spear", "netherite_spear_smithing",
    "netherite_horse_armor_smithing", "netherite_nautilus_armor_smithing",
)
for name in MAYHEM_RECIPES:
    rel = "recipe/" + name + ".json"
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, pale_garden_convert.convert_recipe(read_data(rel)))
    stats["converted_data"] += 1
    adv = "advancement/recipes/combat/" + name + ".json"
    if not data_exists(adv):
        sys.exit("26.4 data missing: " + adv)
    write("data/minecraft/" + adv, pale_garden_convert.convert_advancement(read_data(adv)))
    stats["converted_data"] += 1
# The 26.4 tool-material tags the lowered recipes reference. Every value is
# a 1.21.1-native id or an already-existing 1.21.1 tag, so they are verbatim.
# copper_tool_materials is already written in the copper channel above.
MAYHEM_TAGS = (
    "tags/item/wooden_tool_materials.json", "tags/item/stone_tool_materials.json",
    "tags/item/iron_tool_materials.json", "tags/item/gold_tool_materials.json",
    "tags/item/diamond_tool_materials.json", "tags/item/netherite_tool_materials.json",
    "tags/item/spears.json",
)
for rel in MAYHEM_TAGS:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["tags"] += 1
# 26.4 damage_type/spear.json has the same codec fields 1.21.1 reads
# (exhaustion / message_id / scaling); the type is registrable even though
# no landed behaviour deals it yet.
for rel in ("damage_type/spear.json",):
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["converted_data"] += 1

# ---- 5f. 26.4 ice batch: building-set recipes and tags --------------------
# 52 recipes + 52 recipe-book advancements for the 24 landed ice/building
# blocks. Selected by the landed ids in the filename, so no unlanded card's
# recipe (e.g. icicle or 26.4-only sets) is ever pulled in.
FROST_IDS = group_block_ids("common/src/main/java/vanillabackfill/content/frost/FrostIds.java")
FROST_RECIPE_NAMES = sorted(
    p[len(DATA + "recipe/"):-5] for p in ENTRIES
    if p.startswith(DATA + "recipe/") and p.endswith(".json")
    and any(i in p.split("/")[-1][:-5] for i in FROST_IDS))
for name in FROST_RECIPE_NAMES:
    rel = "recipe/" + name + ".json"
    write("data/minecraft/" + rel, pale_garden_convert.convert_recipe(read_data(rel)))
    stats["converted_data"] += 1
    adv = "advancement/recipes/" + name + ".json"
    # The recipe-book unlock advancements are not all in one folder; find
    # the exact file 26.4 ships for this recipe name.
    matches = [p for p in ENTRIES if p.startswith(DATA + "advancement/recipes/")
               and p.endswith("/" + name + ".json")]
    if not matches:
        sys.exit("26.4 recipe-book advancement missing for " + name)
    for p in matches:
        rel = p[len(DATA):]
        write("data/minecraft/" + rel, pale_garden_convert.convert_advancement(read_data(rel)))
        stats["converted_data"] += 1
# 26.4 ambient-sound tag: values are 1.21.1-native (packed_ice), written
# verbatim. IceCrystalBlock's TagKey reads it.
for rel in ("tags/block/triggers_ambient_ice_crystal_sounds.json",):
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["tags"] += 1
# 26.4 does_not_break_brittle_ice carries minecraft:frostbite, an entity
# that has not landed. Lower the tag to 1.21.1-safe ids instead of injecting
# an unbound reference; documented in known_diffs.md.
dnb = "tags/entity_type/does_not_break_brittle_ice.json"
if data_exists(dnb):
    d = json.loads(read_data(dnb))
    d["values"] = [v for v in d.get("values", []) if v != "minecraft:frostbite"]
    write("data/minecraft/" + dnb, json.dumps(d, indent=2, ensure_ascii=False))
    stats["tags"] += 1

# ---- 5g. 26.2/26.3 building sets: recipes, advancements, tags ------------
# Select recipes by their result id (never by filename substrings): a
# landed result whose recipe still consumes an unlanded card is an explicit
# exclusion, not a silent drop. Advancements are selected by the exact
# recipe id they unlock. This keeps the 90 landed block ids and their 26.4
# recipe/advancement chains in lockstep.
SETS_BLOCK_IDS = group_block_ids("common/src/main/java/vanillabackfill/content/sets/SetsIds.java")
# sulfur_from_sulfur_spikes used to be blocked here because its ingredient
# minecraft:sulfur_spike was unlanded; the sulfur_spike behaviour card has
# now landed, so the recipe and its recipe-book advancement are injected.
SETS_RECIPE_BLOCKLIST = set()
SETS_RECIPES = []
for p in ENTRIES:
    if not p.startswith(DATA + "recipe/") or not p.endswith(".json"):
        continue
    rel = p[len(DATA):]
    d = json.loads(read_data(rel))
    result = d.get("result")
    rid = result.get("id", "") if isinstance(result, dict) else ""
    name = rid[len("minecraft:"):] if rid.startswith("minecraft:") else ""
    recipe_name = rel[len("recipe/"):-5]
    if name in SETS_BLOCK_IDS and recipe_name not in SETS_RECIPE_BLOCKLIST:
        SETS_RECIPES.append(recipe_name)
for name in SETS_RECIPES:
    write("data/minecraft/recipe/" + name + ".json",
          pale_garden_convert.convert_recipe(read_data("recipe/" + name + ".json")))
    stats["converted_data"] += 1
SETS_RECIPE_IDS = {"minecraft:" + n for n in SETS_RECIPES}
for p in ENTRIES:
    if not p.startswith(DATA + "advancement/recipes/") or not p.endswith(".json"):
        continue
    rel = p[len(DATA):]
    d = json.loads(read_data(rel))
    rewards = d.get("rewards", {}).get("recipes", [])
    if any(isinstance(r, str) and r in SETS_RECIPE_IDS for r in rewards):
        write("data/minecraft/" + rel, pale_garden_convert.convert_advancement(read_data(rel)))
        stats["converted_data"] += 1
# 26.4 block/item tags whose values are exactly this batch's landed ids.
SETS_VERBATIM_TAGS = (
    "tags/block/wool_stairs.json", "tags/block/wool_slabs.json",
    "tags/block/concrete_stairs.json", "tags/block/concrete_slabs.json",
    "tags/item/wool_stairs.json", "tags/item/wool_slabs.json",
    "tags/item/concrete_stairs.json", "tags/item/concrete_slabs.json",
)
for rel in SETS_VERBATIM_TAGS:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["tags"] += 1
# 26.4 speleothem system tags, written verbatim: every value is either a
# 1.21.1 native id or one of this batch's two landed ids.
SPELEOTHEM_VERBATIM_TAGS = (
    "tags/block/speleothems.json",
    "tags/block/melts_icicle_above.json",
    "tags/block/large_icicle_replaceable.json",
    "tags/block/sulfur_spike_replaceable_blocks.json",
)
for rel in SPELEOTHEM_VERBATIM_TAGS:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["tags"] += 1

# ---- exact 26.4 vanilla bugfixes: A -> B file overrides -------------------
# The user requirement for this batch: every bug Mojang fixed in 26.4 is
# ported, with the 26.4 B replacing the 1.21.1 A wherever that does not
# break the 1.21.1 runtime. Three fixes are resource-level:
#
# MC-310051 "Floating point cancellation artifacts from bits.fsh":
#   1.21.1: fract(texCoord * mosaicInSize)/mosaicInSize + texCoord-fractPix,
#           and rgb - fract(rgb*Resolution)/Resolution (cancellation-prone).
#   26.4:   floor(texCoord * mosaicInSize)/mosaicInSize,
#           and floor(rgb*Resolution)/Resolution.
#   26.4's shader is #version 330 with std140 UBOs and ARB_separate_shader_objects;
#   dropping that whole B into 1.21.1's #version 150 post chain would be a
#   giant incompatibility (uniform names/layout differ), so the exact 26.4
#   arithmetic is applied to the 1.21.1 A structure instead.
BUGFIX_BITS_FSH = """#version 150

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform vec2 InSize;

uniform float Resolution;
uniform float Saturation;
uniform float MosaicSize;

out vec4 fragColor;

void main() {
    vec2 mosaicInSize = InSize / MosaicSize;
    vec2 mosaicTexCoord = floor(texCoord * mosaicInSize) / mosaicInSize;

    vec4 baseTexel = texture(DiffuseSampler, mosaicTexCoord);

    vec3 quantizedTexel = floor(baseTexel.rgb * Resolution) / Resolution;
    float luma = dot(quantizedTexel, vec3(0.3, 0.59, 0.11));
    vec3 chroma = (quantizedTexel - luma) * Saturation;
    baseTexel.rgb = luma + chroma;
    baseTexel.a = 1.0;

    fragColor = baseTexel;
}
"""
write("assets/minecraft/shaders/program/bits.fsh", BUGFIX_BITS_FSH)
stats["bugfix_overrides"] += 1

# MC-311582 "desert pyramid maps have one inconsistent pixel": the 26.4
# texture IS the fix, so inject the exact 26.4 B. 1.21.1 has no such
# decoration (the explorer-map expansion is a later unit), documented in
# docs/bugfix_status.md as "resource staged, no 1.21.1 consumer yet".
if asset_exists("textures/map/decorations/desert_pyramid.png"):
    write("assets/minecraft/textures/map/decorations/desert_pyramid.png",
          read_asset_bin("textures/map/decorations/desert_pyramid.png"), binary=True)
    stats["bugfix_overrides"] += 1

# ---- 5h. golden_dandelion card (幼年与音效变体) ---------------------------
# Exact 26.4 recipe / recipe-book advancement / verbatim entity tag.
# The suspicious-stew recipe is intentionally NOT injected: its result
# carries minecraft:suspicious_stew_effects components, a 26.4-only recipe
# result shape 1.21.1 cannot express. Injecting it would produce a stew
# without the saturation effect (a behaviour difference), so it is an
# explicit gap, not a silent lowering. The villager_trade channel has no
# 1.21.1 registry either (documented in known_diffs.md).
JUVENILE_RECIPES = ("golden_dandelion", "yellow_dye_from_golden_dandelion")
for name in JUVENILE_RECIPES:
    rel = "recipe/" + name + ".json"
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, pale_garden_convert.convert_recipe(read_data(rel)))
    stats["converted_data"] += 1
    # exact recipe-book unlock advancement shipped for this recipe name
    matches = [p for p in ENTRIES if p.startswith(DATA + "advancement/recipes/")
               and p.endswith("/" + name + ".json")]
    if not matches:
        sys.exit("26.4 recipe-book advancement missing for " + name)
    for p in matches:
        rel = p[len(DATA):]
        write("data/minecraft/" + rel, pale_garden_convert.convert_advancement(read_data(rel)))
        stats["converted_data"] += 1
# 26.4 EntityTypeTags.CANNOT_BE_AGE_LOCKED: all three values are 1.21.1
# entity types, so the tag is verbatim and the age-lock check can read it.
JUVENILE_VERBATIM_TAGS = (
    "tags/entity_type/cannot_be_age_locked.json",
    # card note_block_trumpet: 26.4 BlockTags/ItemTags.COPPER, all 8 values
    # are 1.21.1 vanilla block ids (the four weathering copper blocks and
    # their waxed variants). Additive data-layer fidelity; the trumpet
    # carrier itself is the NoteBlock.triggerEvent mixin.
    "tags/block/copper.json",
    "tags/item/copper.json",
)
for rel in JUVENILE_VERBATIM_TAGS:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["tags"] += 1


# ---- 5f. 本轮五卡批量：精确数据/资产层 -----------------------------------
# spear_loot_tables: 26.4 ships spear entries in six vanilla-structure
# chest loot tables. 1.21.1 reads exactly these paths for the same
# structures and every referenced id is vanilla or already landed, so the
# lowered 26.4 tables are live data, not dead copies. The two
# abandoned_camp_* tables reference unlanded 26.4 map items and are NOT
# injected: they would make 1.21.1's loot loader drop the whole table.
SPEAR_CHEST_LOOT = (
    "loot_table/chests/bastion_treasure.json",
    "loot_table/chests/buried_treasure.json",
    "loot_table/chests/end_city_treasure.json",
    "loot_table/chests/underwater_ruin_big.json",
    "loot_table/chests/underwater_ruin_small.json",
    "loot_table/chests/village/village_weaponsmith.json",
)
for rel in SPEAR_CHEST_LOOT:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    cv = convert_loot(read_data(rel))
    if cv is None:
        unsupported.append("loot conversion failed: " + rel)
        continue
    write("data/minecraft/" + rel, cv)
    stats["loot"] += 1

# zombie_horse_spawn: 1.21.1's EntityType.ZOMBIE_HORSE reads this exact
# entity loot table key, so the lowered 26.4 original is live data. The
# item tag has no 1.21.1 consumer (26.4 feeding behaviour) but contains
# only vanilla ids, so it is written verbatim and documented as a gap.
ZOMBIE_HORSE_LOOT = "loot_table/entities/zombie_horse.json"
if not data_exists(ZOMBIE_HORSE_LOOT):
    sys.exit("26.4 data missing: " + ZOMBIE_HORSE_LOOT)
cv = convert_loot(read_data(ZOMBIE_HORSE_LOOT))
if cv is None:
    unsupported.append("loot conversion failed: " + ZOMBIE_HORSE_LOOT)
else:
    write("data/minecraft/" + ZOMBIE_HORSE_LOOT, cv)
    stats["loot"] += 1
ZOMBIE_HORSE_FOOD_TAG = "tags/item/zombie_horse_food.json"
if not data_exists(ZOMBIE_HORSE_FOOD_TAG):
    sys.exit("26.4 data missing: " + ZOMBIE_HORSE_FOOD_TAG)
write("data/minecraft/" + ZOMBIE_HORSE_FOOD_TAG, read_data(ZOMBIE_HORSE_FOOD_TAG))
stats["tags"] += 1

# advancement_uh_oh: 26.4's husbandry/uh_oh.json, lowered by the same
# convert_advancement used by the recipe-book cards. Its two criteria use
# 26.4 entity sub-predicates and the sulfur_cube entity, neither of which
# 1.21.1 has; the advancement loads but cannot be earned naturally. That
# is an explicit gap in known_diffs.md, not a silent substitution.
UH_OH_ADVANCEMENT = "advancement/husbandry/uh_oh.json"
if not data_exists(UH_OH_ADVANCEMENT):
    sys.exit("26.4 data missing: " + UH_OH_ADVANCEMENT)
write("data/minecraft/" + UH_OH_ADVANCEMENT,
      pale_garden_convert.convert_advancement(read_data(UH_OH_ADVANCEMENT)))
stats["converted_data"] += 1

# cushion: 16 shaped recipes from <color>_wool_slab (all landed by the
# wool_stairs_slabs card) + 16 shapeless dye recipes, and their 32
# recipe-book unlock advancements. 1.21.1's native recipe / advancement
# loaders read exactly the lowered shapes, so the crafting chain is live.
CUSHION_COLORS = ("white", "orange", "magenta", "light_blue", "yellow", "lime",
                  "pink", "gray", "light_gray", "cyan", "purple", "blue",
                  "brown", "green", "red", "black")
for color in CUSHION_COLORS:
    for name in (color + "_cushion", "dye_" + color + "_cushion"):
        rel = "recipe/" + name + ".json"
        if not data_exists(rel):
            sys.exit("26.4 data missing: " + rel)
        write("data/minecraft/" + rel, pale_garden_convert.convert_recipe(read_data(rel)))
        stats["converted_data"] += 1
        adv = "advancement/recipes/decorations/" + name + ".json"
        if not data_exists(adv):
            sys.exit("26.4 data missing: " + adv)
        write("data/minecraft/" + adv, pale_garden_convert.convert_advancement(read_data(adv)))
        stats["converted_data"] += 1


# ---- 5g. seven-card batch: behaviour carriers' exact data layer ------------
# freezing_potions: 26.4's seven recipe/brewing/*_ice_ball.json and
# *_freezing_redstone.json files are NOT injected: 1.21.1 has no "brewing"
# recipe serializer. Their exact input/reagent/output triples are carried by
# PotionBrewingFreezingMixin on 1.21.1's public addVanillaMixes(Builder).
# jukebox_playlist: the block/item tags that isInPlaylistMode reads.
JUKEBOX_VERBATIM_TAGS = (
    "tags/block/jukebox_containers.json",
    "tags/item/jukebox_containers.json",
)
for rel in JUKEBOX_VERBATIM_TAGS:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["tags"] += 1

# frostbite: 26.4 entity loot table and preferred-weapon tag. The loot table
# has the same 26.4 -> 1.21.1 shape as copper_golem's (converter above).
FROSTBITE_ENTITY_LOOT = "loot_table/entities/frostbite.json"
if data_exists(FROSTBITE_ENTITY_LOOT):
    cv = convert_loot(read_data(FROSTBITE_ENTITY_LOOT))
    if cv is None:
        unsupported.append("loot conversion failed: " + FROSTBITE_ENTITY_LOOT)
    else:
        write("data/minecraft/" + FROSTBITE_ENTITY_LOOT, cv)
        stats["loot"] += 1
FROSTBITE_WEAPON_TAG = "tags/item/frostbite_preferred_weapons.json"
if data_exists(FROSTBITE_WEAPON_TAG):
    write("data/minecraft/" + FROSTBITE_WEAPON_TAG, read_data(FROSTBITE_WEAPON_TAG))
    stats["tags"] += 1

# baby_mob_models: 71 26.4 baby PNGs whose adult texture exists in the
# pinned 1.21.1 asset list (verified by verify_backfill.py's 5m axis). 1.21.1
# renderers read these through the guarded getTextureLocation mixins.
import importlib.util as _ilu
_spec = _ilu.spec_from_file_location("baby_models_data",
    ROOT / "common/src/main/java/vanillabackfill/client/BabyModelTextures.java")
# Read the declared list straight from the Java source (single source of truth).
_bmt = (ROOT / "common/src/main/java/vanillabackfill/client/BabyModelTextures.java").read_text(encoding="utf-8")
import re as _re
BABY_MODEL_TEXTURES = _re.findall(r'"(textures/entity/[^"]+\.png)"', _bmt)
for rel in BABY_MODEL_TEXTURES:
    if not asset_exists(rel):
        sys.exit("26.4 baby model texture missing: " + rel)
    write("assets/minecraft/" + rel, read_asset_bin(rel), binary=True)
    stats["assets"] += 1
print("baby_mob_models: exact 26.4 baby textures injected:", len(BABY_MODEL_TEXTURES))


# ---- 5h. seven-card batch #2: four entity cards + renderer/bed/map cards ---
# Every path below is present in the pinned 26.4 client jar (checked by
# verify_backfill.py's 5n axis). 1.21.1 has native carriers for each layer:
# entity types/items on BuiltInRegistries, getTextureLocation on the client,
# BedBlock for straw_bed, and VillagerTrades.TreasureMapForEmeralds for the
# two explorer-map listings.
SEVEN2_VERBATIM_ASSETS = (
    # nautilus / zombie_nautilus
    "textures/entity/nautilus/nautilus.png",
    "textures/entity/nautilus/nautilus_baby.png",
    "textures/entity/nautilus/zombie_nautilus.png",
    "textures/entity/nautilus/zombie_nautilus_coral.png",
    "particles/nautilus.json", "textures/particle/nautilus.png",
    "textures/item/nautilus_spawn_egg.png",
    "models/item/nautilus_spawn_egg.json",
    "textures/item/zombie_nautilus_spawn_egg.png",
    "models/item/zombie_nautilus_spawn_egg.json",
    # parched
    "textures/entity/skeleton/parched.png",
    "textures/item/parched_spawn_egg.png",
    "models/item/parched_spawn_egg.json",
    # camel_husk
    "textures/entity/camel/camel_husk.png",
    "textures/entity/equipment/camel_husk_saddle/saddle.png",
    "textures/item/camel_husk_spawn_egg.png",
    "models/item/camel_husk_spawn_egg.json",
    # rabbit_model (8 exact 26.4 baby variants)
    "textures/entity/rabbit/rabbit_black_baby.png",
    "textures/entity/rabbit/rabbit_brown_baby.png",
    "textures/entity/rabbit/rabbit_caerbannog_baby.png",
    "textures/entity/rabbit/rabbit_gold_baby.png",
    "textures/entity/rabbit/rabbit_salt_baby.png",
    "textures/entity/rabbit/rabbit_toast_baby.png",
    "textures/entity/rabbit/rabbit_white_baby.png",
    "textures/entity/rabbit/rabbit_white_splotched_baby.png",
    # straw_bed
    "models/block/straw_bed_foot.json", "models/block/straw_bed_head.json",
    "textures/block/straw_bed.png", "textures/block/straw_bed_particle.png",
    "blockstates/straw_bed.json",
    # explorer_maps (sherd identity + exact assets)
    "models/item/explorer_pottery_sherd.json",
    "textures/item/explorer_pottery_sherd.png",
    "textures/entity/decorated_pot/explorer_pottery_pattern.png",
)
for rel in SEVEN2_VERBATIM_ASSETS:
    if not asset_exists(rel):
        sys.exit("26.4 asset missing: " + rel)
    if rel.endswith(".png"):
        write("assets/minecraft/" + rel, read_asset_bin(rel), binary=True)
    else:
        write("assets/minecraft/" + rel, read_asset(rel))
    stats["assets"] += 1

SEVEN2_VERBATIM_TAGS = (
    "tags/entity_type/can_wear_nautilus_armor.json",
    "tags/entity_type/nautilus_hostiles.json",
    "tags/item/nautilus_bucket_food.json",
    "tags/item/nautilus_food.json",
    "tags/item/nautilus_taming_items.json",
    "tags/item/camel_husk_food.json",
    "tags/block/camel_sand_step_sound_blocks.json",
    "tags/worldgen/biome/spawns_coral_variant_zombie_nautilus.json",
)
for rel in SEVEN2_VERBATIM_TAGS:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["tags"] += 1

SEVEN2_ENTITY_LOOT = (
    "loot_table/entities/nautilus.json",
    "loot_table/entities/zombie_nautilus.json",
    "loot_table/entities/parched.json",
    "loot_table/entities/camel_husk.json",
)
for rel in SEVEN2_ENTITY_LOOT:
    cv = convert_loot(read_data(rel))
    if cv is None:
        unsupported.append("loot conversion failed: " + rel)
        continue
    write("data/minecraft/" + rel, cv)
    stats["loot"] += 1

# straw_bed: 26.4 crafting recipe / block loot / recipe-book advancement are
# all 1.21.1-native shapes; the same converters used by the landed cards
# lower them without inventing anything.
STRAW_BED_RECIPE = "recipe/straw_bed.json"
write("data/minecraft/" + STRAW_BED_RECIPE,
      pale_garden_convert.convert_recipe(read_data(STRAW_BED_RECIPE)))
stats["converted_data"] += 1
STRAW_BED_LOOT = "loot_table/blocks/straw_bed.json"
cv = convert_loot(read_data(STRAW_BED_LOOT))
if cv is None:
    unsupported.append("loot conversion failed: " + STRAW_BED_LOOT)
else:
    write("data/minecraft/" + STRAW_BED_LOOT, cv)
    stats["loot"] += 1
STRAW_BED_ADV = "advancement/recipes/decorations/straw_bed.json"
write("data/minecraft/" + STRAW_BED_ADV,
      pale_garden_convert.convert_advancement(read_data(STRAW_BED_ADV)))
stats["converted_data"] += 1

# explorer_maps: 26.4's villager_trade/*.json (data-driven trade registry) is
# NOT injected: 1.21.1 cannot read that channel. Their exact values are
# carried by ExplorerMapListings on 1.21.1's TreasureMapForEmeralds, and
# pinned by verify_backfill.py's 5n axis.
print("seven-card batch #2: entity/renderer/bed/map exact assets and data injected")


# ---- 5i. seven-card batch #3: sulfur / equipment / cave worldgen -----------
# Channels 1.21.1 actually reads are injected; 26.4-only channels
# (assets/minecraft/items/, data/minecraft/sulfur_cube_archetype/,
# data/minecraft/worldgen/feature|structure|structure_set|template_pool/,
# block_sound_set/, villager_trade/, decorated_pot_pattern/) are NOT injected:
# their exact values are pinned in Java and verify_backfill.py's 5o axis.
SEVEN3_VERBATIM_ASSETS = (
    # baby_equipment_render: 9 exact 26.4 baby humanoid armour textures
    "textures/entity/equipment/humanoid_baby/chainmail.png",
    "textures/entity/equipment/humanoid_baby/copper.png",
    "textures/entity/equipment/humanoid_baby/diamond.png",
    "textures/entity/equipment/humanoid_baby/gold.png",
    "textures/entity/equipment/humanoid_baby/iron.png",
    "textures/entity/equipment/humanoid_baby/leather.png",
    "textures/entity/equipment/humanoid_baby/leather_overlay.png",
    "textures/entity/equipment/humanoid_baby/netherite.png",
    "textures/entity/equipment/humanoid_baby/turtle_scute.png",
    # potent_sulfur
    "blockstates/potent_sulfur.json",
    "models/block/potent_sulfur.json",
    "textures/block/potent_sulfur.png",
    # sulfur_cube
    "particles/sulfur_cube_goo.json",
    "textures/entity/sulfur_cube/sulfur_cube_inner.png",
    "textures/entity/sulfur_cube/sulfur_cube_inner_small.png",
    "textures/entity/sulfur_cube/sulfur_cube_outer.png",
    "textures/entity/sulfur_cube/sulfur_cube_outer_small.png",
    "textures/particle/sulfur_cube_goo.png",
    # sulfur_cube_bucket
    "models/item/sulfur_cube_bucket.json",
    "textures/item/sulfur_cube_bucket.png",
    # abandoned_camp
    "models/item/abandoned_camp_map.json",
    "textures/item/abandoned_camp_map.png",
    "textures/map/decorations/abandoned_camp.png",
)
for rel in SEVEN3_VERBATIM_ASSETS:
    if not asset_exists(rel):
        sys.exit("26.4 asset missing: " + rel)
    if rel.endswith(".png"):
        write("assets/minecraft/" + rel, read_asset_bin(rel), binary=True)
    else:
        write("assets/minecraft/" + rel, read_asset(rel))
    stats["assets"] += 1

SEVEN3_VERBATIM_DATA = ("damage_type/sulfur_cube_hot.json",)
for rel in SEVEN3_VERBATIM_DATA:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["converted_data"] += 1

# 13 exact 26.4 archetype item tags + the food/swallowable/damage-type tags.
SEVEN3_VERBATIM_TAGS = [
    "tags/item/sulfur_cube_archetype/" + a + ".json"
    for a in ("bouncy", "cold", "explosive", "fast_flat", "fast_sliding",
              "high_resistance", "hot", "light", "regular", "slow_bouncy",
              "slow_flat", "slow_sliding", "sticky")]
SEVEN3_VERBATIM_TAGS += [
    "tags/item/sulfur_cube_food.json",
    "tags/item/sulfur_cube_swallowable.json",
    "tags/damage_type/sulfur_cube_with_block_immune_to.json",
    "tags/block/ice_crevasse_replaceables.json",
]
for rel in SEVEN3_VERBATIM_TAGS:
    if not data_exists(rel):
        sys.exit("26.4 data missing: " + rel)
    write("data/minecraft/" + rel, read_data(rel))
    stats["tags"] += 1

# potent_sulfur / sulfur_cube / abandoned_camp loot + recipe/advancement
# use the same 26.4 -> 1.21.1 converters as every landed card. The two
# abandoned_camp_* chest tables are deliberately NOT injected: they name
# 26.4-only map items (abandoned_camp_map, buried_*_map) that 1.21.1's loot
# loader cannot resolve, so injecting them would drop the whole table.
SEVEN3_CONVERTED_LOOT = (
    "loot_table/blocks/potent_sulfur.json",
    "loot_table/entities/sulfur_cube.json",
    "loot_table/barrels/abandoned_camp_barrel.json",
)
for rel in SEVEN3_CONVERTED_LOOT:
    cv = convert_loot(read_data(rel))
    if cv is None:
        unsupported.append("loot conversion failed: " + rel)
        continue
    write("data/minecraft/" + rel, cv)
    stats["loot"] += 1
for rel in ("recipe/potent_sulfur.json",):
    write("data/minecraft/" + rel, pale_garden_convert.convert_recipe(read_data(rel)))
    stats["converted_data"] += 1
for rel in ("advancement/recipes/building_blocks/potent_sulfur.json",):
    write("data/minecraft/" + rel, pale_garden_convert.convert_advancement(read_data(rel)))
    stats["converted_data"] += 1

# Structure templates: 1.21.1's StructureTemplateManager reads
# data/minecraft/structure/**/*.nbt natively. 26.4 NBTs are injected as
# binary so no trailing newline / UTF-8 rewrite can touch a byte.
SEVEN3_NBT = [n[len(DATA):] for n in zf.namelist()
              if n.startswith(DATA + "structure/") and n.endswith(".nbt")
              and ("abandoned_camp/" in n or "spring/sulfur_spring" in n)]
for rel in SEVEN3_NBT:
    write("data/minecraft/" + rel, read_raw(DATA + rel), binary=True)
    stats["assets"] += 1
print("seven-card batch #3: %d exact assets, %d tags, %d lowered data, %d structure nbt injected"
      % (len(SEVEN3_VERBATIM_ASSETS), len(SEVEN3_VERBATIM_TAGS),
         len(SEVEN3_CONVERTED_LOOT) + 3, len(SEVEN3_NBT)))

# Card abandoned_camp: 18 structure variants, REAL worldgen landing.
# 1.21.1's RegistryDataLoader natively reads data/<ns>/worldgen/structure/,
# worldgen/structure_set/, worldgen/template_pool/, tags/worldgen/structure/,
# tags/worldgen/biome/ and data/<ns>/structure/*.nbt (structure templates).
# The 26.4 files are written verbatim (json re-dumped by the injector's
# newline spec, nbt byte-for-byte). Every referenced id was checked against
# the landed id plan and 1.21.1's Blocks.java: no unlanded block remains.
_structure_groups = (
    "worldgen/structure/",
    "worldgen/structure_set/",
    "worldgen/template_pool/abandoned_camp/",
    "tags/worldgen/structure/",
    "tags/worldgen/biome/has_structure/",
)
_struct_json = []
for _prefix in _structure_groups:
    for _n in sorted(ENTRIES):
        if not _n.startswith("data/minecraft/" + _prefix) or not _n.endswith(".json"):
            continue
        # Never overwrite a vanilla 1.21.1 structure/structure_set: the
        # card explicitly requires no change to existing biome generation.
        if "camp" not in _n:
            continue
        _rel = _n[len("data/minecraft/"):]
        write("data/minecraft/" + _rel, read_data(_rel))
        _struct_json.append(_rel)
        stats["assets"] += 1
_struct_nbt = []
for _n in sorted(ENTRIES):
    if not _n.startswith("data/minecraft/structure/abandoned_camp/") or not _n.endswith(".nbt"):
        continue
    _rel = _n[len("data/minecraft/"):]
    write("data/minecraft/" + _rel, read_raw(_n), binary=True)
    _struct_nbt.append(_rel)
    stats["assets"] += 1
print("abandoned_camp worldgen: %d structure/structure_set/pool/tag json, %d exact 26.4 nbt templates injected"
      % (len(_struct_json), len(_struct_nbt)))

# Card posteffect, client rendering layer: 26.4 post_effect/*.json lowered
# deterministically to 1.21.1 shaders/post/*.json shape in the additive
# backfill namespace. 1.21.1 GameRenderer.loadEffect() consumes these with
# its own shaders/program/* chain; the vanilla minecraft table is untouched.
import post_effect_convert as post_effect_convert
_post_effects = post_effect_convert.entries(zf)
for _rel, _text in _post_effects:
    write(_rel, _text)
    stats["assets"] += 1
for _g in post_effect_convert.GAPS:
    print("POST EFFECT GAP (explicit, documented): " + _g, file=sys.stderr)
print("posteffect client layer: %d exact 26.4 post effects lowered to 1.21.1 shaders/post, %d auxiliary-sampler gaps"
      % (len(_post_effects), len(post_effect_convert.GAPS)))

print("Injection stats:", stats)
if unsupported:
    print("UNSUPPORTED (not silently dropped):", file=sys.stderr)
    for u in unsupported:
        print("  - " + u, file=sys.stderr)
    sys.exit("asset layer contains shapes this injector does not understand")
