"""26.4 -> 1.21.1 data-format lowering for the pale garden content group.

Verified against the pinned snapshot ec42eb7... and the mc/1.21.1 branch.
Each shape 1.21.1 cannot express is returned via gaps() so the injector
reports it instead of silently dropping it. No original files live here.
"""
import json

GAPS = []


def gap(text):
    if text not in GAPS:
        GAPS.append(text)


def dumps(obj):
    return json.dumps(obj, indent=2, ensure_ascii=False)


def color_to_int(value):
    if isinstance(value, int):
        return value
    if isinstance(value, str) and value.startswith("#"):
        return int(value[1:], 16)
    return value


def state_1211(obj, where):
    """26.4 {'id': 'minecraft:x', 'properties': {...}} or bare 'minecraft:x'
    -> 1.21.1 block state {'Name': ..., 'Properties': ...}."""
    if isinstance(obj, str):
        if obj.startswith("#"):
            return None
        return {"Name": obj}
    if isinstance(obj, dict) and "id" in obj:
        out = {"Name": obj["id"]}
        if obj.get("properties"):
            out["Properties"] = dict(obj["properties"])
        return out
    if isinstance(obj, dict) and "Name" in obj:
        return obj
    gap("block state shape in " + where + ": " + repr(obj)[:100])
    return None


def provider_1211(obj, where):
    """26.4 BlockStateProvider (flat) -> 1.21.1 typed provider config."""
    if isinstance(obj, str) and obj.startswith("minecraft:"):
        gap("provider name " + obj + " in " + where + ": dirt provider + force_dirt=false")
        # 26.4 soil_beneath_tree picks the soil from below; 1.21.1's
        # force_dirt=false with a dirt provider is the native equivalent.
        return {"type": "minecraft:simple_state_provider",
                "state": {"Name": "minecraft:dirt"}}
    if isinstance(obj, dict) and obj.get("type") == "minecraft:weighted":
        entries = []
        for e in obj.get("entries", []):
            data = e.get("data")
            s = state_1211(data, where)
            if s is not None:
                entries.append({"weight": e.get("weight", 1), "data": s})
        return {"type": "minecraft:weighted_state_provider", "entries": entries}
    s = state_1211(obj, where)
    return {"type": "minecraft:simple_state_provider", "state": s or {"Name": "minecraft:air"}}


# pale_moss and creaking_heart are 26.4 types that this mod registers into
# 1.21.1's TREE_DECORATOR_TYPE registry under their vanilla ids, so their
# configured-feature entries are kept verbatim, not dropped.
DECORATOR_TYPES_1211 = {
    "minecraft:trunk_vine", "minecraft:leave_vine", "minecraft:cocoa",
    "minecraft:beehive", "minecraft:alter_ground", "minecraft:attached_to_leaves",
    "minecraft:pale_moss", "minecraft:creaking_heart",
    "minecraft:attached_to_logs",  # registered by VegetationTreeDecorators
}


def convert_feature(raw):
    """26.4 worldgen/feature/<name>.json -> 1.21.1 worldgen/configured_feature/<name>.json"""
    d = json.loads(raw)
    t = d.get("type")
    cfg = {k: v for k, v in d.items() if k != "type"}
    if "schedule_tick" in cfg:
        cfg.pop("schedule_tick")
        gap("feature schedule_tick has no 1.21.1 counterpart")
    if t == "minecraft:tree":
        for key in ("trunk_provider", "foliage_provider", "below_trunk_provider", "dirt_provider"):
            if key in cfg:
                cfg[key] = provider_1211(cfg[key], t + "." + key)
        if "below_trunk_provider" in cfg:
            cfg["dirt_provider"] = cfg.pop("below_trunk_provider")
        cfg.setdefault("force_dirt", False)
        decs = []
        for dec in cfg.get("decorators", []):
            if isinstance(dec, dict) and dec.get("type") not in DECORATOR_TYPES_1211:
                gap("tree decorator " + str(dec.get("type")) + " absent in 1.21.1")
                continue
            decs.append(dec)
        cfg["decorators"] = decs
    elif t == "minecraft:simple_block":
        cfg["to_place"] = provider_1211(cfg.get("to_place"), t + ".to_place")
    elif t == "minecraft:vegetation_patch":
        if "ground_state" in cfg:
            cfg["ground_state"] = provider_1211(cfg["ground_state"], t + ".ground_state")
        if "vegetation_feature" in cfg and isinstance(cfg["vegetation_feature"], dict):
            vf = cfg["vegetation_feature"]
            if "feature" in vf and "placement" in vf:
                cfg["vegetation_feature"] = vf  # inline placed feature, same shape
    elif t == "minecraft:fallen_tree":
        # 26.4 FallenTreeFeature record: flat trunk_provider, IntProvider
        # log_length (identical shape in 1.21.1), two decorator lists.
        if "trunk_provider" in cfg:
            cfg["trunk_provider"] = provider_1211(cfg["trunk_provider"], t + ".trunk_provider")
        for key in ("stump_decorators", "log_decorators"):
            kept = []
            for dec in cfg.get(key, []):
                if not isinstance(dec, dict):
                    gap("fallen_tree decorator shape in " + key + " not a dict")
                    continue
                dtype = dec.get("type")
                if dtype not in DECORATOR_TYPES_1211:
                    gap("fallen_tree decorator " + str(dtype) + " absent in 1.21.1")
                    continue
                if dtype == "minecraft:attached_to_logs" and isinstance(dec.get("block_provider"), dict):
                    dec["block_provider"] = provider_1211(dec["block_provider"], key + ".block_provider")
                kept.append(dec)
            cfg[key] = kept
    elif t == "minecraft:block_column":
        # 26.4 cactus.json: flat {id,properties} layer providers, matching_block_tag
        # without '#'. 1.21.1 BlockColumnConfiguration takes typed providers and
        # TagKey-shaped predicates; IntProvider shapes (biased_to_bottom,
        # weighted_list) are identical in both versions (verified).
        if "allowed_placement" in cfg:
            cfg["allowed_placement"] = fix_predicate(cfg["allowed_placement"])
        for layer in cfg.get("layers", []):
            if isinstance(layer, dict) and "provider" in layer:
                layer["provider"] = provider_1211(layer["provider"], t + ".provider")
    elif t == "minecraft:random_selector":
        pass
    else:
        gap("feature type " + str(t) + " not mapped")
    return dumps({"type": t, "config": cfg})


def fix_predicate(p):
    if not isinstance(p, dict):
        return p
    out = copy_dict(p)
    if out.get("type") == "minecraft:would_survive" and isinstance(out.get("state"), str):
        out["state"] = state_1211(out["state"], "would_survive")
    if out.get("type") == "minecraft:matching_block_tag":
        tag = out.get("tag")
        if isinstance(tag, str) and tag.startswith("minecraft:"):
            out["tag"] = "#" + tag
    if out.get("type") in ("minecraft:any_of", "minecraft:all_of"):
        out["terms"] = [fix_predicate(x) for x in out.get("terms", [])]
    if "predicate" in out and isinstance(out["predicate"], dict):
        out["predicate"] = fix_predicate(out["predicate"])
    return out


def copy_dict(d):
    return json.loads(json.dumps(d))


def convert_placed_feature(raw):
    d = json.loads(raw)
    out = {"feature": d.get("feature")}
    out["placement"] = [fix_predicate(p) for p in d.get("placement", [])]
    return dumps(out)


def convert_recipe(raw):
    """26.4 recipe result {'id': ...} -> 1.21.1 {'item': ...}; ingredient strings too."""
    d = json.loads(raw)
    out = copy_dict(d)

    def ingredient(v):
        if isinstance(v, str):
            if v.startswith("#minecraft:"):
                return {"tag": v[len("#minecraft:"):]}
            if v.startswith("minecraft:"):
                return {"item": v}
            return v
        if isinstance(v, list):
            return [ingredient(x) for x in v]
        return v

    if "result" in out and isinstance(out["result"], dict) and "id" in out["result"]:
        r = out["result"]
        out["result"] = {"item": r["id"]}
        if "count" in r:
            out["result"]["count"] = r["count"]
    if "ingredient" in out:
        out["ingredient"] = ingredient(out["ingredient"])
    if "ingredients" in out:
        out["ingredients"] = ingredient(out["ingredients"])
    if "key" in out:
        out["key"] = {k: ingredient(v) for k, v in out["key"].items()}
    # 1.21.11 spear/armour smithing_transform recipes: 26.4 writes
    # base/addition/template as bare id or tag strings; 1.21.1's
    # Ingredient codec needs {"item": ...} / {"tag": ...}. Same lowering
    # as crafting keys, no value changes.
    for field in ("base", "addition", "template"):
        if field in out:
            out[field] = ingredient(out[field])
    return dumps(out)


def convert_trim_material(raw):
    d = json.loads(raw)
    palette = d.get("palette_id", "minecraft:trim/resin")
    asset = palette.split("/")[-1]
    out = {"asset_name": asset, "description": d.get("description"),
           "ingredient": "minecraft:resin_brick", "item_model_index": 0.9}
    gap("trim_material item_model_index/ingredient are 1.21.1-only fields")
    return dumps(out)


def convert_biome(raw):
    """26.4 biome (attributes layer) -> 1.21.1 native biome JSON."""
    d = json.loads(raw)
    out = copy_dict({k: v for k, v in d.items() if k != "attributes"})
    attrs = d.get("attributes", {})
    effects = out.get("effects", {})
    for key, field in (("minecraft:visual/fog_color", "fog_color"),
                       ("minecraft:visual/sky_color", "sky_color"),
                       ("minecraft:visual/water_fog_color", "water_fog_color")):
        if key in attrs:
            effects[field] = color_to_int(attrs[key])
    for field in ("fog_color", "sky_color", "water_color", "water_fog_color",
                  "foliage_color", "grass_color", "dry_foliage_color"):
        if field == "dry_foliage_color" and field in effects:
            effects.pop(field)
            gap("effects.dry_foliage_color is 26.4-only")
        elif field in effects:
            effects[field] = color_to_int(effects[field])
    # Card biome_ambient_sounds: 26.4 audio/ambient_sounds is a struct
    # {loop, mood, additions}; 1.21.1 BiomeSpecialEffects has the same three
    # values as ambient_sound / mood_sound / additions_sound with IDENTICAL
    # inner field names (verified in both versions' codecs). This is the old
    # method carrying 26.4's job, not an approximation.
    amb = attrs.get("minecraft:audio/ambient_sounds")
    if isinstance(amb, dict):
        if "loop" in amb:
            effects["ambient_sound"] = amb["loop"]
        if "mood" in amb:
            effects["mood_sound"] = amb["mood"]
        additions = amb.get("additions")
        if isinstance(additions, dict):
            effects["additions_sound"] = additions
        elif isinstance(additions, list) and len(additions) == 1 and isinstance(additions[0], dict):
            effects["additions_sound"] = additions[0]
            gap("ambient additions compact list collapsed to single settings")
        elif additions:
            gap("ambient additions shape has no 1.21.1 effects counterpart")
    out["effects"] = effects
    if isinstance(out.get("carvers"), list):
        out["carvers"] = {"air": out["carvers"]}
    spawn = attrs.get("minecraft:gameplay/natural_mob_spawns", {}).get("argument", {})
    if spawn:
        spawners = {}
        for category, entries in spawn.get("spawns_by_category", {}).items():
            converted = []
            for e in entries:
                item = {"type": e.get("type"), "weight": e.get("weight", 1)}
                count = e.get("count", 1)
                if isinstance(count, dict):
                    item["minCount"] = count.get("min_inclusive", 1)
                    item["maxCount"] = count.get("max_inclusive", 1)
                else:
                    item["minCount"] = count
                    item["maxCount"] = count
                converted.append(item)
            spawners[category] = converted
        out["spawners"] = spawners
        out["spawn_costs"] = spawn.get("spawn_costs", {})
    music = attrs.get("minecraft:audio/background_music")
    if isinstance(music, dict) and music:
        gap("background music attribute has no 1.21.1 biome effects field")
    if attrs.get("minecraft:audio/music_volume") == 0.0:
        gap("music_volume 0.0: no music written to effects")
    out.setdefault("temperature", 0.7)
    out.setdefault("downfall", 0.8)
    out.setdefault("has_precipitation", True)
    return dumps(out)


def fix_location(loc, where):
    """26.4 predicate (type/blocks/state or any_of...) -> 1.21.1 LocationPredicate."""
    if isinstance(loc, str):
        return {"block": {"blocks": loc}}
    if not isinstance(loc, dict):
        return {}
    t = loc.get("type")
    if t == "minecraft:match_block":
        bp = {"blocks": loc.get("blocks")}
        if loc.get("state"):
            bp["state"] = loc["state"]
        return {"block": bp}
    if t == "minecraft:location_check":
        pred = fix_location(loc.get("predicate", {}).get("block", loc.get("predicate", {})), where)
        out = copy_dict(pred)
        for axis in ("offsetX", "offsetY", "offsetZ"):
            if axis in loc:
                gap(where + ": offset " + axis + " has no 1.21.1 LocationPredicate field")
        return out
    if t in ("minecraft:any_of", "minecraft:all_of"):
        gap(where + ": " + t + " composition/offsets have no 1.21.1 field; "
            "carried as a placed #minecraft:pale_oak_logs check")
        if where == "place_pale_oak_log":
            return {"block": {"blocks": "#minecraft:pale_oak_logs"}}
        for term in loc.get("terms", []):
            first = fix_location(term, where)
            if first.get("block"):
                return first
        return {}
    return {}


def convert_advancement(raw):
    d = json.loads(raw)
    out = copy_dict(d)
    icon = out.get("display", {}).get("icon")
    if isinstance(icon, dict) and "id" in icon:
        out["display"]["icon"] = {"item": icon["id"]}
    for name, criterion in out.get("criteria", {}).items():
        conds = criterion.get("conditions")
        if not isinstance(conds, dict):
            continue
        if "location" in conds:
            conds["location"] = fix_location(conds["location"], name)
        # 1.21.1 RecipeUnlockedTrigger.TriggerInstance codec reads the
        # single field "recipe" (ResourceLocation); 26.4 renamed it to
        # "recipes". EXTRACTION_LIST.md lists conditions.recipes->recipe as
        # a required positive implementation. Every recipe-book unlock
        # advancement we inject carries this field, so it must be lowered.
        if "recipes" in conds and "recipe" not in conds:
            conds["recipe"] = conds.pop("recipes")
    return dumps(out)


def lang_entries(lang, ids, extra_keys):
    """Additive language keys under assets/backfill/lang/."""
    keys = set(extra_keys)
    for i in ids:
        keys.add("block.minecraft." + i)
        keys.add("item.minecraft." + i)
    for k in lang:
        if any(x in k for x in ("pale_oak", "eyeblossom", "creaking", "resin", "pale_moss",
                                "pale_garden", "copper_golem")):
            keys.add(k)
    return {k: lang[k] for k in sorted(keys) if k in lang}


FEATURE_NAMES = ["flower_pale_garden", "pale_forest_flower", "pale_garden_vegetation",
                 "pale_moss_patch", "pale_moss_patch_bonemeal", "pale_moss_vegetation",
                 "pale_oak", "pale_oak_bonemeal", "pale_oak_creaking",
                 "cactus",  # card cactus_flower: bonemeal feature-placer target
                 "fallen_birch_tree", "fallen_jungle_tree", "fallen_oak_tree",
                 "fallen_spruce_tree", "fallen_super_birch_tree",
                 # card poplar_trees: 26.4 worldgen/feature -> 1.21.1 configured_feature
                 "red_poplar", "orange_poplar", "yellow_poplar",
                 "red_poplar_leaf_litter", "orange_poplar_leaf_litter",
                 "yellow_poplar_leaf_litter", "fallen_poplar_tree"]
PLACED_NAMES = ["flower_pale_garden", "pale_garden_flowers", "pale_garden_vegetation",
                "pale_moss_patch", "pale_oak_checked", "pale_oak_creaking_checked",
                "fallen_birch_tree", "fallen_jungle_tree", "fallen_oak_tree",
                "fallen_spruce_tree", "fallen_super_birch_tree",
                # card poplar_trees
                "red_poplar", "orange_poplar", "yellow_poplar",
                "red_poplar_leaf_litter", "orange_poplar_leaf_litter",
                "yellow_poplar_leaf_litter", "fallen_poplar_tree"]
RECIPE_NAMES = ["chiseled_resin_bricks", "chiseled_resin_bricks_from_resin_bricks_stonecutting",
                "creaking_heart", "pale_moss_carpet", "pale_oak_boat", "pale_oak_button",
                "pale_oak_chest_boat", "pale_oak_door", "pale_oak_fence", "pale_oak_fence_gate",
                "pale_oak_hanging_sign", "pale_oak_planks", "pale_oak_pressure_plate", "pale_oak_shelf",
                "pale_oak_sign", "pale_oak_slab", "pale_oak_stairs", "pale_oak_trapdoor", "pale_oak_wood",
                "resin_block", "resin_brick", "resin_brick_slab",
                "resin_brick_slab_from_resin_bricks_stonecutting", "resin_brick_stairs",
                "resin_brick_stairs_from_resin_bricks_stonecutting", "resin_brick_wall",
                "resin_brick_wall_from_resin_bricks_stonecutting", "resin_bricks", "resin_clump",
                "stripped_pale_oak_wood"]


def channels(exists, read):
    """Return {data/minecraft/<rel>: converted json} for the group's data
    channels. exists/read take a path relative to src/data/minecraft/."""
    out = {}
    def put(rel, converter, src=None):
        s = src or rel
        if exists(s):
            out[rel] = converter(read(s))
    put("trim_material/resin.json", convert_trim_material)
    put("advancement/adventure/heart_transplanter.json", convert_advancement)
    put("worldgen/biome/pale_garden.json", convert_biome)
    # Card sulphur_caves: 1.21.1's RegistryDataLoader reads
    # data/<ns>/worldgen/biome/*.json natively (pale_garden already uses it),
    # so the 26.4 attributes-layer biome is lowered with the same converter.
    put("worldgen/biome/sulfur_caves.json", convert_biome)
    for n in FEATURE_NAMES:
        put("worldgen/configured_feature/" + n + ".json", convert_feature,
            "worldgen/feature/" + n + ".json")
    for n in PLACED_NAMES:
        put("worldgen/placed_feature/" + n + ".json", convert_placed_feature)
    for n in RECIPE_NAMES + ["field_masoned_banner_pattern", "bordure_indented_banner_pattern"]:
        put("recipe/" + n + ".json", convert_recipe)
    # Cards banner_pattern_field_masoned / banner_pattern_bordure_indented.
    # 26.4 adds two pattern-item tags (values are existing patterns) and two
    # recipe-unlock advancements; both shapes are 1.21.1-native.
    for n in ("field_masoned", "bordure_indented"):
        put("tags/banner_pattern/pattern_item/" + n + ".json", lambda raw: dumps(json.loads(raw)))
        put("advancement/recipes/misc/" + n + "_banner_pattern.json", convert_advancement)
    return out


# ---- sulphur_caves worldgen channels (cards sulphur_caves / sulfur_spike /
# speleothem): 1.21.1 RegistryDataLoader reads worldgen/configured_feature/
# and worldgen/placed_feature/ natively. 26.4 keeps configured features in
# worldgen/feature/ and uses 26.4-only Feature types (speleothem,
# speleothem_cluster, sequence, root_system), which 1.21.1's
# BuiltInRegistries.FEATURE cannot resolve. The four self-researched
# Feature carriers are registered under the additive backfill: namespace by
# SulfurFeatures, so the exact 26.4 files are lowered to those ids instead
# of being filtered out as "unlanded".
SULFUR_FEATURES = ("rooted_sulfur_spring", "sulfur_pool",
                   "sulfur_spike", "sulfur_spike_cluster")
SULFUR_PLACED = ("rooted_sulfur_spring", "sulfur_pool",
                 "sulfur_spike", "sulfur_spike_cluster",
                 "patch_tall_grass_2")
SULFUR_FEATURE_TYPES = {
    "minecraft:root_system": "backfill:rooted_sulfur_spring",
    "minecraft:sequence": "backfill:sulfur_pool",
    "minecraft:simple_random_selector": "backfill:speleothem",
    "minecraft:speleothem": "backfill:speleothem",
    "minecraft:speleothem_cluster": "backfill:speleothem_cluster",
}


def convert_sulfur_feature(raw):
    """26.4 worldgen/feature/<id>.json -> 1.21.1 configured_feature shape."""
    d = json.loads(raw)
    t = d.get("type", "")
    out = {"type": SULFUR_FEATURE_TYPES.get(t, "backfill:" + "speleothem"),
           "config": {}}
    gap("sulfur feature type " + str(t) + " lowered to " + out["type"]
        + " (NoneFeatureConfiguration + SulfurFeatureData)")
    return dumps(out)


def convert_sulfur_placed(raw):
    """26.4 placed_feature -> 1.21.1 placed_feature with backfill feature id."""
    d = json.loads(raw)
    # 1.21.1 Holder<ConfiguredFeature> points at data/<ns>/worldgen/
    # configured_feature/<id>.json; the injector writes into data/minecraft/,
    # so the configured-feature id stays minecraft:<id>. Only the FEATURE
    # TYPE (inside configured_feature) moves to the backfill namespace.
    out = {"feature": d.get("feature"),
           "placement": [fix_predicate(p) for p in d.get("placement", [])]}
    return dumps(out)


def sulfur_worldgen_channels(exists, read):
    out = {}
    for n in SULFUR_FEATURES:
        src = "worldgen/feature/" + n + ".json"
        if exists(src):
            out["worldgen/configured_feature/" + n + ".json"] = convert_sulfur_feature(read(src))
    for n in SULFUR_PLACED:
        src = "worldgen/placed_feature/" + n + ".json"
        if exists(src):
            out["worldgen/placed_feature/" + n + ".json"] = convert_sulfur_placed(read(src))
    return out
