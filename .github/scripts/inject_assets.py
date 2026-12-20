#!/usr/bin/env python3
"""Local development preparation: inject the 26.4 vanilla asset layer.

Injection boundary:

  * This repository contains NO original Minecraft game files. The paths
    written here are gitignored and exist only in the local/CI workspace.
  * The injected layer is part of the built jar: the assets and data files
    are copied into common resources BEFORE gradle runs, so the mod jar
    carries them. The tree is never removed before or after the build.
  * Sound channels (sounds.json and sounds/*.ogg) are part of the injection,
    not an optional extra: registered sound events must have their audio.

Snapshot identity is pinned twice, never to a moving branch:

  * REF_COMMIT: an exact tree sha of the reference repository (the pinned
    snapshot). /git/trees/<sha>?recursive=1 must return that same sha.
    Do NOT resolve it through /commits/: GitHub resolves an arbitrary sha
    there to the branch head, which is a moving commit, not our snapshot.
  * JAR_SHA1: the sha1 of the 26.4 client jar that produced the decompiled
    sources, identical to BackfillSpec.SOURCE_JAR_SHA1. The reference
    status file is checked against it when present.
"""
import base64
import concurrent.futures
import json
import os
import re
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path
import pale_garden_convert

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "common/src/main/resources"
REPO = "wjx-cookie/vanilla-backfill-ref"
REF_COMMIT = "ec42eb71e9c53d19c54e2cd31b27ac50c03fc06f"
TOKEN = os.environ.get("REF_TOKEN", "")
if not TOKEN:
    sys.exit("REF_TOKEN is not set; the asset layer cannot be injected")

spec_java = (ROOT / "common/src/main/java/vanillabackfill/BackfillSpec.java").read_text(encoding="utf-8")
m = re.search(r'SOURCE_JAR_SHA1\s*=\s*"([0-9a-f]+)"', spec_java)
if not m:
    sys.exit("BackfillSpec.SOURCE_JAR_SHA1 not found; cannot pin the snapshot")
JAR_SHA1 = m.group(1)

HEADERS = {"Authorization": "Bearer " + TOKEN, "Accept": "application/vnd.github+json"}
API = "https://api.github.com/repos/" + REPO


def urlopen(req, timeout=60):
    last = None
    for attempt in range(5):
        try:
            return urllib.request.urlopen(req, timeout=timeout)
        except (urllib.error.URLError, urllib.error.HTTPError) as e:
            last = e
            time.sleep(1.5 * (attempt + 1))
    raise last


def api(path):
    req = urllib.request.Request(API + path, headers=HEADERS)
    return json.load(urlopen(req))


print("Snapshot pin: tree=%s jar_sha1=%s" % (REF_COMMIT, JAR_SHA1))
print("Fetching reference tree ...")
tree = api("/git/trees/" + REF_COMMIT + "?recursive=1")
if tree.get("truncated"):
    sys.exit("reference tree is truncated; refusing to inject a partial asset layer")
if tree.get("sha") != REF_COMMIT:
    sys.exit("pinned tree and fetched tree disagree; refusing to inject")
ENTRIES = {e["path"]: e["sha"] for e in tree["tree"]}
ASSETS = "src/assets/minecraft/"
DATA = "src/data/minecraft/"

# Explicit snapshot identity check against the reference status file.
STATUS_FILE = "status/26.4.json"
if STATUS_FILE in ENTRIES:
    raw = base64.b64decode(json.load(urlopen(urllib.request.Request(
        API + "/git/blobs/" + ENTRIES[STATUS_FILE], headers=HEADERS)))["content"]).decode("utf-8", "replace")
    found = re.findall(r"[0-9a-f]{40}", raw)
    if JAR_SHA1 not in found:
        sys.exit("reference status jar_sha1 does not match the pinned BackfillSpec.SOURCE_JAR_SHA1")
    print("status/26.4.json agrees with the pinned jar_sha1")
else:
    print("NOTE: status/26.4.json absent from pinned snapshot; jar_sha1 pin lives in BackfillSpec only")


def blob(sha, binary=False):
    req = urllib.request.Request(API + "/git/blobs/" + sha, headers=HEADERS)
    raw = base64.b64decode(json.load(urlopen(req))["content"])
    return raw if binary else raw.decode("utf-8", "replace")


def read_asset(rel):
    return blob(ENTRIES[ASSETS + rel])


def read_data(rel):
    return blob(ENTRIES[DATA + rel])


def read_asset_bin(rel):
    return blob(ENTRIES[ASSETS + rel], binary=True)


def asset_exists(rel):
    return (ASSETS + rel) in ENTRIES


def data_exists(rel):
    return (DATA + rel) in ENTRIES


def write(rel, content, binary=False):
    dest = RES / rel
    dest.parent.mkdir(parents=True, exist_ok=True)
    if binary:
        dest.write_bytes(content)
    else:
        dest.write_text(content if content.endswith("\n") else content + "\n", encoding="utf-8")


# ---- ids actually landed in the mod source ---------------------------------
def landed_ids(rel):
    """Ids of content whose card has actually landed in the mod source."""
    f = ROOT / rel
    if not f.exists():
        return []
    return sorted(set(re.findall(r'register\("([a-z0-9_]+)"', f.read_text(encoding="utf-8"))))

def pale_garden_ids(rel):
    """Block ids declared by PaleGardenIds.blockIds(), the group's id list."""
    f = ROOT / rel
    if not f.exists():
        return []
    text = f.read_text(encoding="utf-8")
    start = text.find("public static Set<String> blockIds()")
    end = text.find("public static Set<String> itemIds()", start)
    if start < 0 or end < 0:
        return []
    return sorted(set(re.findall(r'"([a-z0-9_]+)"', text[start:end])))

IDS = sorted(set(landed_ids("common/src/main/java/vanillabackfill/content/BackfillBlocks.java"))
             | set(pale_garden_ids("common/src/main/java/vanillabackfill/content/palegarden/PaleGardenIds.java")))
PARTICLE_IDS = landed_ids("common/src/main/java/vanillabackfill/content/BackfillParticleTypes.java")
print("Backfilled block ids:", len(IDS), "particle ids:", PARTICLE_IDS)

stats = {"assets": 0, "models_item_converted": 0, "lang": 0, "loot": 0, "tags": 0,
         "expected_missing": 0, "particle_defs_skipped": 0, "sound_files": 0,
         "converted_data": 0, "data_gaps": 0}

# 26.4 blocks that 1.21.1 does not have yet. Explicitly declared, never
# silently dropped and never treated as an injector failure. Remove an entry
# once the corresponding block is landed in the mod.
EXPECTED_MISSING = {"minecraft:pale_moss_block"}
unsupported = []

# Asset channels that 1.21.1 actually reads. Nothing outside this list is
# downloaded, so equipment/ and atlases/ are not even in the selection set.
CLIENT_CHANNELS = ("blockstates/", "models/block/", "models/item/",
                   "textures/block/", "textures/item/", "textures/particle/")
# 26.4 particle definitions are a new format 1.21.1 never reads; declared
# explicitly so their absence is visible rather than a silent omission.
PARTICLE_DEF_CHANNEL = "particles/"
# Sound channel: sounds.json + sounds/*.ogg. Mandatory, not optional:
# registered SoundEvents must resolve to real audio in the built jar.
SOUND_CHANNELS = ("sounds.json", "sounds/")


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
for ident in IDS + PARTICLE_IDS:
    all_asset_paths |= asset_paths_for(ident)

# Explicitly accounted-for channels that are NOT written.
particle_defs = [p for p in ENTRIES
                 if p.startswith(ASSETS + PARTICLE_DEF_CHANNEL)
                 and any(p[len(ASSETS + PARTICLE_DEF_CHANNEL):].startswith(i) for i in PARTICLE_IDS)]
stats["particle_defs_skipped"] = len(particle_defs)

sound_entries = [p for p in ENTRIES
                 if p == ASSETS + "sounds.json" or p.startswith(ASSETS + "sounds/")]
if not sound_entries:
    # Explicit gap, never silent and never a fake success: the pinned
    # decompiled-source snapshot carries no audio binaries. The channel is
    # still part of the injection set; the audio source must be supplied.
    print("ASSET GAP: pinned snapshot has no sounds.json / sounds/ audio; "
          "sound events registered by content cards have no playable audio yet",
          file=sys.stderr)
    unsupported.append("sound channel: no audio files in pinned snapshot")
for p in sound_entries:
    rel = p[len(ASSETS):]
    all_asset_paths.add(rel)
stats["sound_files"] = len(sound_entries)


def convert_items_definition(ident, raw):
    d = json.loads(raw)
    model = d.get("model", {})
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
    return rel, read_asset_bin(rel) if rel.endswith((".png", ".ogg")) else read_asset(rel)


with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
    results = list(pool.map(fetch_asset, sorted(all_asset_paths)))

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
]
incremental = pale_garden_convert.lang_entries(lang, IDS, extra_lang_keys)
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
        np = {"bonus_rolls": 0.0, "rolls": float(p.get("rolls", 1))}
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


# ---- 4. mod-owned tags (26.4 originals, 1.21.1-safe ids only) -------------
TAGS = ["supports_vegetation", "supports_dry_vegetation", "substrate_overworld",
        "support_override_cactus_flower", "pale_oak_logs"]
# 1.21.1 side evidence: derive the ids/tags that actually exist there from the
# pinned mc/1.21.1 branch tree, so tag expansion never invents an entry.
t1211 = api("/git/trees/mc/1.21.1?recursive=1")
if t1211.get("truncated"):
    sys.exit("1.21.1 tree is truncated; refusing to expand tags")
ids1211 = set()
tags1211 = set()
for e in t1211["tree"]:
    p = e["path"]
    if p.startswith("src/data/minecraft/tags/block/") and p.endswith(".json"):
        tags1211.add(p.split("/")[-1][:-5])
    if p.startswith("src/data/minecraft/loot_table/blocks/") and p.endswith(".json"):
        ids1211.add(p.split("/")[-1][:-5])


def expand(values):
    out = []
    for v in values:
        if v.startswith("#minecraft:"):
            name = v[len("#minecraft:"):]
            rel = "tags/block/" + name + ".json"
            if name in tags1211:
                out.append(v)  # 1.21.1 defines this tag itself
            elif data_exists(rel):
                out += expand(json.loads(read_data(rel)).get("values", []))
            else:
                unsupported.append("tag ref unresolved: " + v)
        else:
            name = v.split(":", 1)[1] if ":" in v else v
            if name in ids1211 or name in IDS:
                out.append(v)
            elif v in EXPECTED_MISSING:
                stats["expected_missing"] += 1
            else:
                unsupported.append("tag entry not in 1.21.1: " + v)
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
# LivingEntity.PLAYER_NOT_WEARING_DISGUISE_ITEM). Written verbatim from the
# pinned snapshot; no 26.4->1.21.1 expansion needed for item ids.
ITEM_TAG = "tags/item/gaze_disguise_equipment.json"
if data_exists(ITEM_TAG):
    write("data/minecraft/" + ITEM_TAG, read_data(ITEM_TAG))
    stats["tags"] += 1


# ---- 5. 26.4 data channels lowered to the 1.21.1 format --------------------
# recipes, advancement, trim material, biome, configured/placed features.
# The converter reports every shape 1.21.1 cannot express; those are printed
# as explicit gaps and recorded in docs/known_diffs.md, never silently dropped.
converted_data = pale_garden_convert.channels(data_exists, read_data)
for rel, cv in converted_data.items():
    write("data/minecraft/" + rel, cv)
    stats["converted_data"] += 1
if pale_garden_convert.GAPS:
    stats["data_gaps"] = len(pale_garden_convert.GAPS)
    print("DATA GAPS (explicit approximations, documented in docs/known_diffs.md):", file=sys.stderr)
    for g in pale_garden_convert.GAPS:
        print("  - " + g, file=sys.stderr)


print("Injection stats:", stats)
if unsupported:
    print("UNSUPPORTED (not silently dropped):", file=sys.stderr)
    for u in unsupported:
        print("  - " + u, file=sys.stderr)
    sys.exit("asset layer contains shapes this injector does not understand")
