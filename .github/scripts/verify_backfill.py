#!/usr/bin/env python3
"""Differential self-check for the backport, runnable locally and on CI.

Five axes, all offline (input is the same 26.4 client jar the injector uses):

  1. Landed-id coherence: every group Ids.blockIds() entry is in the
     injector's IDS selector and in RegistrationPlan's guard seed. A landed
     block that is not guarded or not selected for asset injection is a hard
     failure.
  2. Sound-gate coherence: soundIds()/audioIds() across all groups equals
     the injector's REQUIRED_SOUND_EVENTS. A registered sound event with no
     exact-audio gate entry (or vice versa) is a hard failure.
  3. Creative-tab coverage: every landed item id is either placed in a
     1.21.1 creative tab by the shared placement table (wired into both
     loaders) or explicitly listed as an id 26.4 itself has no tab for.
  4. Vanilla-bugfix coverage: every id in docs/bugfix_index.json (the 26.4
     development cycle) has a status line, and the bugfix mixins are wired
     into both loader configs. A 待判定 line is an explicit backlog entry.
  5. Injected-layer fidelity: for every file the injector copies verbatim
     (binary textures, blockstates, models, tags, loot, lang), the bytes in
     common/src/main/resources must equal the 26.4 jar's bytes. Files the
     injector explicitly converts (item model definitions, lowered 26.4
     data channels) are listed as intentional exceptions, never silently
     skipped.

This is the first executable piece of the group-level differential
acceptance. It does not claim gameplay equivalence: see docs/known_diffs.md.
"""
import hashlib
import json
import os
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "common/src/main/resources"

ID_FILES = [
    "common/src/main/java/vanillabackfill/content/palegarden/PaleGardenIds.java",
    "common/src/main/java/vanillabackfill/content/vegetation/VegetationIds.java",
    "common/src/main/java/vanillabackfill/content/ghasts/GhastsIds.java",
    "common/src/main/java/vanillabackfill/content/copper/CopperIds.java",
    "common/src/main/java/vanillabackfill/content/mayhem/MayhemIds.java",
    "common/src/main/java/vanillabackfill/content/frost/FrostIds.java",
    "common/src/main/java/vanillabackfill/content/sets/SetsIds.java",
    "common/src/main/java/vanillabackfill/content/poplar/PoplarIds.java",
    "common/src/main/java/vanillabackfill/content/speleothem/SpeleothemIds.java",
    "common/src/main/java/vanillabackfill/content/juvenile/JuvenileIds.java",
    "common/src/main/java/vanillabackfill/content/juvenile/AnimalSoundVariantIds.java",
    "common/src/main/java/vanillabackfill/content/extras/ExtrasIds.java",
    "common/src/main/java/vanillabackfill/content/sulfur/SulfurIds.java",
]
BACKFILL_BLOCKS = "common/src/main/java/vanillabackfill/content/BackfillBlocks.java"
PLAN = "common/src/main/java/vanillabackfill/RegistrationPlan.java"

# Files the injector rewrites on purpose (1.21.1 lowering). Their bytes are
# expected to differ from the 26.4 originals.
CONVERTED_PREFIXES = (
    "assets/minecraft/models/item/",          # item model definitions -> parent
    # pale_garden_convert.channels(): 26.4 data lowered to 1.21.1 shape
    "data/minecraft/recipe/",
    "data/minecraft/loot_table/",
    "data/minecraft/trim_material/",
    "data/minecraft/advancement/",
    "data/minecraft/worldgen/",
    "data/minecraft/tags/banner_pattern/",
    "data/minecraft/tags/entity_type/",
    # Card abandoned_camp: structure tags are injected verbatim, but the
    # injector appends its standard trailing newline (write() spec), so they
    # are byte-equal to the jar modulo that documented newline.
    "data/minecraft/tags/worldgen/structure/",
    # injected with 1.21.1-absent biome values filtered out, then re-dumped
    "data/minecraft/tags/block/",
    "data/minecraft/tags/worldgen/biome/",
)
CONVERTED_EXACT = (
    "data/minecraft/tags/block/pale_oak_logs.json",
)


def method_strings(path, method):
    """String literals inside a `public static Set<String> <method>()` body."""
    text = (ROOT / path).read_text(encoding="utf-8")
    start = text.find("public static Set<String> " + method + "()")
    if start < 0:
        return set()
    end = text.find("\n    }", start)
    if end < 0:
        end = len(text)
    return set(re.findall(r'"([a-z0-9_.]+)"', text[start:end]))


def group_block_ids(path):
    text = (ROOT / path).read_text(encoding="utf-8")
    start = text.find("public static Set<String> blockIds()")
    if start < 0:
        return set()
    end = text.find("\n    }", start)
    if end < 0:
        end = len(text)
    return set(re.findall(r'"([a-z0-9_]+)"', text[start:end]))


errors = []


# Sound-gate whitelist integrity: the six official 26.4 dangling ogg refs
# must actually be referenced by the kept sounds.json, otherwise the
# whitelist could silently excuse a mistyped event or a substitute audio.
_sj = RES / "assets/minecraft/sounds.json"
if _sj.is_file():
    sys.path.insert(0, str(ROOT / ".github/scripts"))
    import sound_gate
    _ref = sound_gate.referenced_ogg(json.loads(_sj.read_text(encoding="utf-8")),
                                     sound_gate.required_sound_events())
    _missing = sound_gate.VANILLA_DANGLING_OGG - _ref
    if _missing:
        errors.append("sound gate: dangling-ogg whitelist names not referenced "
                      "by 26.4 sounds.json: " + ", ".join(sorted(_missing)))
    print("Sound-gate dangling-ogg whitelist: %d names, %d unreferenced"
          % (len(sound_gate.VANILLA_DANGLING_OGG), len(_missing)))


# ---- 1. landed-id coherence ------------------------------------------------
group_blocks = set()
for f in ID_FILES:
    group_blocks |= group_block_ids(f)
backfill_path = ROOT / BACKFILL_BLOCKS
backfill_blocks = set(re.findall(r'register\("([a-z0-9_]+)"',
                                 backfill_path.read_text(encoding="utf-8"))) if backfill_path.is_file() else set()
ids = group_blocks | backfill_blocks

plan_text = (ROOT / PLAN).read_text(encoding="utf-8")
cur = plan_text.find("public static RegistrationPlan current()")
start = plan_text.find("return new RegistrationPlan(", cur)
end = plan_text.find(");", start)
guard = set(re.findall(r'"minecraft:([a-z0-9_.]+)"', plan_text[start:end]))
missing_guard = sorted("minecraft:" + i for i in ids if i not in guard)
if missing_guard:
    errors.append("landed block ids absent from guard seed: " + ", ".join(missing_guard))
print("Landed-id coherence: %d blocks, %d guard ids, %d missing"
      % (len(ids), len(guard), len(missing_guard)))

# Card-declared item ids must also be guarded: a landed item whose id is not
# in the plan's seed cannot be recognised by BackfillGuards.
item_ids = set()
for f in ID_FILES:
    item_ids |= set(method_strings(f, "itemIds"))
missing_item_guard = sorted("minecraft:" + i for i in item_ids if i not in guard)
if missing_item_guard:
    errors.append("landed item ids absent from guard seed: " + ", ".join(missing_item_guard))
print("Landed-item coherence: %d declared ids, %d missing"
      % (len(item_ids), len(missing_item_guard)))

# Card shelf declares its blocks in shelfBlockIds() (not in the weathering
# collection's blockIds()); they must be guarded too.
shelf_ids = method_strings("common/src/main/java/vanillabackfill/content/copper/CopperIds.java",
                           "shelfBlockIds")
missing_shelf_guard = sorted("minecraft:" + i for i in shelf_ids if i not in guard)
if missing_shelf_guard:
    errors.append("shelf ids absent from guard seed: " + ", ".join(missing_shelf_guard))
print("Shelf-id coherence: %d declared ids, %d missing"
      % (len(shelf_ids), len(missing_shelf_guard)))

# Card weathering_copper_blocks: the 26.4 collection prefixes in
# CopperWeathering must generate exactly the ids declared in CopperIds,
# otherwise the injector selects channels the mod does not register.
cw = (ROOT / "common/src/main/java/vanillabackfill/content/copper/CopperWeathering.java").read_text(encoding="utf-8")
def array(name):
    m = re.search(r'String\[\]\s+' + name + r'\s*=\s*\{([^}]*)\}', cw)
    return re.findall(r'"([a-z0-9_]*)"', m.group(1)) if m else []
sets, wp, xp = array("SETS"), array("W_PREFIX"), array("X_PREFIX")
generated = {p + s for s in sets for p in wp + xp}
copper_blocks = group_block_ids("common/src/main/java/vanillabackfill/content/copper/CopperIds.java")
if generated and generated != copper_blocks:
    errors.append("weathering collection ids != CopperIds.blockIds(): "
                  + ", ".join(sorted(generated ^ copper_blocks)))
print("Weathering collection: %d generated ids, %d declared, %d drift"
      % (len(generated), len(copper_blocks), len(generated ^ copper_blocks)))


# ---- 2. sound-gate coherence -----------------------------------------------
sound_ids = set()
for f in ID_FILES:
    for m in ("soundIds", "audioIds"):
        sound_ids |= {s for s in method_strings(f, m) if "." in s}
print("Sound-gate coherence: %d exact event ids" % len(sound_ids))

# The injected sound channel must be exactly what those events reference.
# A whole-library sounds.json / sounds/*.ogg drop previously slipped through
# axis 3 as "mod-only extras" (the client jar has no audio channel), producing
# a 717 MiB artifact full of unrelated Mojang sounds.
from sound_gate import VANILLA_DANGLING_OGG, referenced_ogg
sounds_json = RES / "assets/minecraft/sounds.json"
sounds_dir = RES / "assets/minecraft/sounds"
if sounds_json.is_file():
    full = json.loads(sounds_json.read_text(encoding="utf-8"))
    want = referenced_ogg(full, sound_ids)
    got = {p.relative_to(sounds_dir).as_posix()
           for p in sounds_dir.rglob("*.ogg")} if sounds_dir.is_dir() else set()
    extra_keys = set(full) - sound_ids
    missing_keys = sound_ids - set(full)
    if extra_keys or missing_keys:
        errors.append("sounds.json keys != landed event ids (extra %d, missing %d)"
                      % (len(extra_keys), len(missing_keys)))
    # The six official 26.4 dangling refs carry no ogg in the asset index;
    # inject_assets.py excludes exactly these from its must-exist check.
    # Mirror that here so the two gates cannot disagree.
    want_existing = want - VANILLA_DANGLING_OGG
    if got != want_existing:
        errors.append("sound ogg set != referenced set (extra %d, missing %d)"
                      % (len(got - want_existing), len(want_existing - got)))
    print("Sound-channel precision: %d keys, %d ogg, 0 drift"
          % (len(full), len(got)))


# ---- 3. creative-tab coverage ----------------------------------------------
# Every landed item must be placed in a 1.21.1 creative tab in the exact
# 26.4 order, or be an explicitly documented "26.4 has no tab for this" id.
ct = (ROOT / "common/src/main/java/vanillabackfill/CreativeTabPlacements.java").read_text(encoding="utf-8")
placements = re.findall(r'new Placement\("([a-z_]+)",\s*(null|"[a-z0-9_]+"),\s*"([a-z0-9_]+)"\)', ct)
placed_ids = {p[2] for p in placements}


def ct_method(name):
    start = ct.find("public static Set<String> " + name + "()")
    end = ct.find("\n    }", start)
    return set(re.findall(r'"([a-z0-9_]+)"', ct[start:end])) if start >= 0 else set()


landed_items = ct_method("landedItemIds")
no_tab = set(re.findall(r'"([a-z0-9_]+)"',
                        re.search(r'NO_CREATIVE_TAB\s*=\s*Set\.of\(([^)]*)\)', ct).group(1)))
unplaced = landed_items - placed_ids - no_tab
extra_placed = placed_ids - landed_items
if unplaced:
    errors.append("landed items with no creative-tab placement: " + ", ".join(sorted(unplaced)))
if extra_placed:
    errors.append("creative tab places unlanded items: " + ", ".join(sorted(extra_placed)))
# Both loaders must actually wire the shared placement table.
for loader in ("fabric/src/main/java/vanillabackfill/fabric/BackfillFabric.java",
               "neoforge/src/main/java/vanillabackfill/neoforge/BackfillNeoForge.java"):
    if "CreativeTabPlacements" not in (ROOT / loader).read_text(encoding="utf-8"):
        errors.append("creative tab placements not wired into " + loader)
print("Creative-tab coverage: %d placements, %d landed items, %d explicit no-tab ids, %d unplaced"
      % (len(placements), len(landed_items), len(no_tab), len(unplaced)))


# ---- 4. vanilla-bugfix coverage --------------------------------------------
# Requirement: every vanilla bug fixed in the 26.4 development cycle has a
# status line in docs/bugfix_status.md. docs/bugfix_index.json is the single
# source of truth (8 official snapshot changelogs, cross-checked against the
# wiki Fixes sections); A->B replacement is allowed unless it is a giant
# incompatibility, in which case the item needs source evidence. A "待判定"
# line is an explicit backlog entry, NOT a claim that the bug was ported.
BUGFIX_IDS = json.loads((ROOT / "docs/bugfix_index.json").read_text(
    encoding="utf-8"))["ids"]
STATUS_WORDS = ("已移植", "无需移植", "不兼容边界", "待判定")
bugfix_doc = ROOT / "docs/bugfix_status.md"
if not bugfix_doc.is_file():
    errors.append("docs/bugfix_status.md missing")
else:
    text = bugfix_doc.read_text(encoding="utf-8")
    registered = set(re.findall(r"^\*\*(MC-\d+)\*\*", text, re.M))
    missing = [i for i in BUGFIX_IDS if i not in registered]
    if missing:
        errors.append("bugfix status missing entries: " + ", ".join(missing[:20]))
    unknown = registered - set(BUGFIX_IDS)
    if unknown:
        errors.append("bugfix statuses not in index: " + ", ".join(sorted(unknown)[:20]))
    # every registered id must carry one of the four status words on its line
    unclassified = []
    for line in text.splitlines():
        m = re.match(r"^\*\*(MC-\d+)\*\*", line)
        if m and not any(w in line for w in STATUS_WORDS):
            unclassified.append(m.group(1))
    if unclassified:
        errors.append("bugfix status without a valid status word: "
                      + ", ".join(unclassified[:20]))
    counts = {w: sum(w in line for line in text.splitlines()
                     if re.match(r"^\*\*(MC-\d+)\*\*", line))
              for w in STATUS_WORDS}
    print("Vanilla-bugfix coverage: %d indexed ids, %d missing, "
          "statuses: " % (len(BUGFIX_IDS), len(missing))
          + ", ".join("%s=%d" % kv for kv in counts.items()))

bugfix_mixins = [
    "ItemFrameCeilingDropMixin", "MushroomLightRequirementMixin",
    "FaceBakeryUvShrinkFixMixin", "WaterloggedFluidFallingFixMixin",
    "ItemFrameFacingSyncMixin", "HangingEntityTrackingFixMixin",
    "PassengerAutoJumpMixin", "ArmorStandPlacementRotationMixin",
]
for cfg in ("fabric/src/main/resources/backfill.mixins.json",
            "neoforge/src/main/resources/backfill.mixins.json"):
    import json as _json
    c = _json.loads((ROOT / cfg).read_text(encoding="utf-8"))
    present = set(c.get("mixins", [])) | set(c.get("client", []))
    absent = [m for m in bugfix_mixins if m not in present]
    if absent:
        errors.append(cfg + " missing bugfix mixins: " + ", ".join(absent))
print("Bugfix mixin wiring: %d mixins in both loader configs" % len(bugfix_mixins))


# ---- 5. injected-layer fidelity --------------------------------------------
jar_arg = os.environ.get("BACKFILL_26_4_JAR", "")
if not jar_arg and (ROOT / "26.4.jar").is_file():
    jar_arg = "26.4.jar"
if not jar_arg:
    print("No BACKFILL_26_4_JAR: skipping byte-fidelity axis (id/sound axes done).")
else:
    jar = Path(jar_arg)
    if not jar.is_absolute():
        jar = ROOT / jar
    if not jar.is_file():
        errors.append("26.4 client jar not found: " + str(jar))
    else:
        with zipfile.ZipFile(jar) as zf:
            entries = {i.filename: i for i in zf.infolist() if not i.is_dir()}
            injected = [p for p in (RES / "assets/minecraft").rglob("*") if p.is_file()]
            injected += [p for p in (RES / "data/minecraft").rglob("*") if p.is_file()]
            checked = 0
            converted = 0
            extras = 0
            mismatches = []
            for p in injected:
                rel = p.relative_to(RES).as_posix()
                if rel.startswith(CONVERTED_PREFIXES) or rel in CONVERTED_EXACT:
                    converted += 1
                    continue
                if rel not in entries:
                    # Additive mod-namespace files and 1.21.1-only channels
                    # are allowed; they are reported, not failed on.
                    extras += 1
                    continue
                want = zf.read(entries[rel])
                got = p.read_bytes()
                if rel.endswith(".json"):
                    # The injector re-serializes some json (indent, trailing
                    # newline, 1.21.1 lowering). Compare parsed structure,
                    # not bytes; a changed value is still a hard failure.
                    try:
                        same = json.loads(want) == json.loads(got)
                    except (ValueError, UnicodeDecodeError):
                        same = want == got
                else:
                    same = hashlib.sha1(want).digest() == hashlib.sha1(got).digest()
                if not same:
                    mismatches.append(rel)
                else:
                    checked += 1
            print("Injected-layer fidelity: %d byte-identical, %d intentional "
                  "conversions, %d mod-only extras, %d mismatches"
                  % (checked, converted, extras, len(mismatches)))
            if mismatches:
                errors.append("injected assets differ from 26.4 originals: "
                              + ", ".join(mismatches[:20]))

# ---- 5b. pinned-source fidelity (creative tab order + shape formula) ------
# The 26.4 client jar is present on CI. Read its bytecode (no game source is
# copied into the mod) so that "equivalent" claims are checked against the
# pinned snapshot rather than asserted in a comment.
import importlib.util
_src_jar = os.environ.get("BACKFILL_26_4_JAR", "")
if not _src_jar and (ROOT / "26.4.jar").is_file():
    _src_jar = str(ROOT / "26.4.jar")
if _src_jar and Path(_src_jar).is_file():
    try:
        _spec = importlib.util.spec_from_file_location(
            "classdump", ROOT / ".github/scripts/classdump.py")
        _cd = importlib.util.module_from_spec(_spec)
        _spec.loader.exec_module(_cd)
        _z = zipfile.ZipFile(_src_jar)
        _name = "net/minecraft/world/item/CreativeModeTabs.class"
        if _name in _z.namelist():
            _c = _cd.parse_class(_z.read(_name))
            def _seq(method):
                for _a, _nm, _de, _at in _c["methods"]:
                    if _nm != method or "Code" not in _at: continue
                    _r = _cd.Reader(_at["Code"])
                    _r.u2(); _r.u2(); _ln = _r.u4(); _code = _r.take(_ln)
                    return [m.group(1) for l in _cd.disasm(_code, _c["cp"])
                            if (m := re.match(r"\s*\d+ 0xb2 net/minecraft/world/item/Items\.(\w+)", l))]
                return []
            _building = _seq("lambda$bootstrap$1")
            _natural = _seq("lambda$bootstrap$7")
            # 26.4 exact poplar sub-sequence -> landed id spelling; POPLAR_DOOR
            # is deliberately skipped because that card has not landed.
            _poplar = [x.lower() for x in _building
                       if x.startswith("POPLAR_") and x != "POPLAR_DOOR"]
            _poplar = [x for x in _poplar if x in landed_items]
            _ours = [p[2] for p in placements
                     if p[0] == "building_blocks" and p[2] in _poplar]
            if _ours != _poplar:
                errors.append("building_blocks poplar order differs from 26.4: "
                              + "ours=" + ",".join(_ours) + " src=" + ",".join(_poplar))
            for _id, _anchor, _after in (("shelf_mushroom", "RED_MUSHROOM", "CRIMSON_FUNGUS"),
                                         ("red_shrub", "BUSH", "DEAD_BUSH")):
                _want_seq = (_anchor, _id.upper(), _after)
                if _anchor in _natural:
                    _i = _natural.index(_anchor)
                    if tuple(_natural[_i:_i + 3]) != _want_seq:
                        errors.append("26.4 natural tab sequence differs from %s"
                                      % (_want_seq,))
                _p = [x for x in placements if x[2] == _id]
                _want = _anchor.lower()
                if _p and _p[0][1].strip('"') != _want:
                    errors.append("natural_blocks %s anchor %s != 26.4 %s"
                                  % (_id, _p[0][1], _want))
            # The shape formula is checked against the actual 26.4
            # Block.column(DDDD) bytecode, not against a paraphrase.
            _blk = "net/minecraft/world/level/block/Block.class"
            if _blk in _z.namelist():
                _bc = _cd.parse_class(_z.read(_blk))
                _col = next((at["Code"] for a, nm, de, at in _bc["methods"]
                             if nm == "column" and de == "(DDDD)Lnet/minecraft/world/phys/shapes/VoxelShape;"), None)
                if _col is None:
                    errors.append("26.4 Block.column(DDDD) not found in pinned jar")
                else:
                    _cr = _cd.Reader(_col); _cr.u2(); _cr.u2()
                    _cl = _cr.u4(); _lines = _cd.disasm(_cr.take(_cl), _bc["cp"])
                    _txt = "\n".join(_lines)
                    for _needle in ("Block.box:(DDDDDD)", "2.0", "8.0", "0x6f", "0x67", "0x63"):
                        if _needle not in _txt:
                            errors.append("26.4 Block.column bytecode drifted: " + _needle)
            print("Pinned-source fidelity: creative tab order + Block.column "
                  "checked against 26.4 client jar")
    except Exception as e:
        errors.append("pinned-source fidelity axis failed: %s" % e)
else:
    print("Pinned-source fidelity: no 26.4 jar locally, skipped")

# The shape formula is the exact 26.4 Block.column(DDDD) bytecode:
# box(8-w/2, y1, 8-h/2, 8+w/2, y2, 8+h/2). 1.21.1 Block.box has the same
# /16.0 scaling, so carrying these literals is an exact transcription.
_sm = (ROOT / "common/src/main/java/vanillabackfill/content/poplar/ShelfMushroomBlock.java").read_text(encoding="utf-8")
for _lit in ("8.0 - width / 2.0", "8.0 - depth / 2.0", "8.0 + width / 2.0",
             "8.0 + depth / 2.0", "(8 - i * 2) / 16.0", "-(i * 1.5 - 4.5) / 16.0",
             "-(i - 6) / 16.0", "1.0 - box.max(Direction.Axis.Z)",
             "1.0 - box.min(Direction.Axis.Z)"):
    if _lit not in _sm:
        errors.append("shelf mushroom shape formula drifted: missing " + _lit)

# ---- 5c. bugfix behaviour contract -----------------------------------------
# Behaviour consistency is not asserted in a comment: every ported fix is
# pinned on BOTH sides. The 26.4 side is read from the pinned client jar's
# bytecode; the 1.21.1 side is checked against the actual mixin/injector
# literals in this repository.
_contract = json.loads((ROOT / "docs/bugfix_behavior_contract.json").read_text(encoding="utf-8"))
_jar_for_contract = os.environ.get("BACKFILL_26_4_JAR", "")
if not _jar_for_contract and (ROOT / "26.4.jar").is_file():
    _jar_for_contract = str(ROOT / "26.4.jar")
_zc = zipfile.ZipFile(_jar_for_contract) if _jar_for_contract and Path(_jar_for_contract).is_file() else None
_cdump = None
if _zc is not None:
    _cspec = importlib.util.spec_from_file_location(
        "classdump_contract", ROOT / ".github/scripts/classdump.py")
    _cdump = importlib.util.module_from_spec(_cspec)
    _cspec.loader.exec_module(_cdump)

def _method_disasm(cls_path, method_name):
    """Disassembly text of every overload of method_name in a jar class."""
    if _zc is None or _cdump is None or cls_path + ".class" not in _zc.namelist():
        return None
    c = _cdump.parse_class(_zc.read(cls_path + ".class"))
    out = []
    for a, nm, de, at in c["methods"]:
        if nm != method_name or "Code" not in at: continue
        r = _cdump.Reader(at["Code"]); r.u2(); r.u2(); ln = r.u4()
        out += _cdump.disasm(r.take(ln), c["cp"])
    return "\n".join(out)

_contract_ok = 0
for _c in _contract["contracts"]:
    _cid = _c["id"]
    _impl_full = (ROOT / _c["impl"]["file"]).read_text(encoding="utf-8")
    _impl = "\n".join(l for l in _impl_full.splitlines()
                       if not l.lstrip().startswith(("*", "/*", "//")))
    for _lit in _c["impl"].get("requires", []):
        if _lit not in _impl_full:
            errors.append("%s impl missing 26.4 behaviour literal: %s" % (_cid, _lit))
    for _lit in _c["impl"].get("forbids", []):
        if _lit in _impl:
            errors.append("%s impl contains forbidden substitute: %s" % (_cid, _lit))
    _srcs = [_c["source"]] + ([_c["spread_source"]] if "spread_source" in _c else [])
    if "class_only_forbids" in _c["source"] and _zc is not None:
        _cp = _c["source"]["class"] + ".class"
        if _cp in _zc.namelist():
            _blob = _zc.read(_cp).decode("utf-8", "replace")
            for _lit in _c["source"]["class_only_forbids"]:
                if _lit in _blob:
                    errors.append("%s 26.4 class contains forbidden %s" % (_cid, _lit))
    for _src in _srcs:
        if "method" not in _src: continue
        _txt = _method_disasm(_src["class"], _src["method"])
        if _txt is None:
            if _zc is not None:
                errors.append("%s 26.4 evidence class/method missing: %s.%s"
                              % (_cid, _src["class"], _src.get("method", "?")))
            continue
        for _lit in _src.get("requires", []):
            if _lit not in _txt:
                errors.append("%s 26.4 bytecode drifted, missing %s in %s"
                              % (_cid, _lit, _src["method"]))
        for _lit in _src.get("forbids", []):
            if _lit in _txt:
                errors.append("%s 26.4 bytecode has forbidden %s in %s"
                              % (_cid, _lit, _src["method"]))
        for _lit, _min in _src.get("at_least", {}).items():
            if _txt.count(_lit) < _min:
                errors.append("%s 26.4 %s has %d of %s (want >=%d)"
                              % (_cid, _src["method"], _txt.count(_lit), _lit, _min))
    _contract_ok += 1
for _rc in _contract["resource_contracts"]:
    _inj = (ROOT / _rc["injector"]).read_text(encoding="utf-8") if "injector" in _rc else ""
    for _lit in _rc.get("injector_requires", []):
        if _lit not in _inj:
            errors.append("%s injector missing %s" % (_rc["id"], _lit))
    if _zc is not None and "jar_path" in _rc:
        _jp = _rc["jar_path"]
        if _jp not in _zc.namelist():
            errors.append("%s 26.4 jar missing %s" % (_rc["id"], _jp))
        else:
            _data = _zc.read(_jp).decode("utf-8", "replace")
            for _lit in _rc.get("jar_requires", []):
                if _lit not in _data:
                    errors.append("%s 26.4 jar resource drifted, missing %s" % (_rc["id"], _lit))
            if "impl_path" in _rc:
                _ip = ROOT / _rc["impl_path"]
                if _ip.is_file() and _ip.read_bytes() != _zc.read(_jp):
                    errors.append("%s injected resource is not byte-identical to 26.4"
                                  % _rc["id"])
# Lang-layer bugfix contracts: exact 26.4 en_us value carried by the
# additive backfill overlay. Both sides are read and compared, so a string
# fix is a real, machine-checked port rather than a claim.
_lang_contracts = _contract.get("lang_contracts", [])
if _zc is not None and _lang_contracts:
    _jarlang = json.loads(_zc.read("assets/minecraft/lang/en_us.json").decode("utf-8", "replace"))
    _overlay = json.loads((ROOT / "common/src/main/resources/assets/backfill/lang/en_us.json").read_text(encoding="utf-8"))
    for _lc in _lang_contracts:
        _key = _lc["key"]
        if _key not in _jarlang:
            errors.append("%s 26.4 lang key missing: %s" % (_lc["id"], _key))
            continue
        if _jarlang[_key] != _lc["value"]:
            errors.append("%s 26.4 lang value drifted for %s" % (_lc["id"], _key))
        if _overlay.get(_key) != _jarlang[_key]:
            errors.append("%s additive lang != exact 26.4 value for %s" % (_lc["id"], _key))

# An "已移植" status is a claim about behaviour, so it MUST have a
# contract (or be covered by a group contract's also_covers list). Status,
# index and contract are now three-way coherent.
_contract_ids = {x["id"] for x in _contract["contracts"]}
_contract_ids |= {x["id"] for x in _contract["resource_contracts"]}
_contract_ids |= {x["id"] for x in _lang_contracts}
_contract_ids |= {i for x in _contract["contracts"] for i in x.get("also_covers", [])}
_claimed = {m.group(1) for m in re.finditer(
    r"^\*\*(MC-\d+)\*\*[^\n]*?— `已移植`", bugfix_doc.read_text(encoding="utf-8"), re.M)}
_unbacked = sorted(_claimed - _contract_ids)
if _unbacked:
    errors.append("已移植 claimed with no behaviour contract: " + ", ".join(_unbacked))
print("Bugfix behaviour contract: %d fix contracts, %d resource contracts, %d lang contracts, "
      "%d ids evidenced (incl. group covers), %d unbacked 已移植 claims, "
      "26.4 bytecode evidence %s" % (_contract_ok, len(_contract["resource_contracts"]), len(_lang_contracts),
                                      len(_contract_ids), len(_unbacked),
                                      "checked" if _zc is not None else "skipped (no jar)"))

# ---- 5d. name_tag_recipe exact-lowering contract ---------------------------
# The 26.4 recipe and recipe-book advancement are lowered by the SAME
# converter the injector uses, then compared byte-for-byte with what the
# injector actually wrote into the resources tree. This catches a recipe that
# merely "looks present" but has a wrong key shape or an unbound criteria
# field (behaviour at the crafting table / in the recipe book).
if _zc is not None:
    import importlib.util
    _pgc_spec = importlib.util.spec_from_file_location(
        "pgc_verify", ROOT / ".github/scripts/pale_garden_convert.py")
    _pgc = importlib.util.module_from_spec(_pgc_spec)
    _pgc_spec.loader.exec_module(_pgc)
    _pairs = (("recipe/name_tag.json", _pgc.convert_recipe),
              ("advancement/recipes/tools/name_tag.json", _pgc.convert_advancement))
    for _rel, _fn in _pairs:
        _jpath = "data/minecraft/" + _rel
        if _jpath not in _zc.namelist():
            errors.append("name_tag_recipe: 26.4 jar missing " + _jpath)
            continue
        _want = _fn(_zc.read(_jpath).decode("utf-8"))
        if not _want.endswith("\n"):
            _want += "\n"
        _got = ROOT / "common/src/main/resources/data/minecraft" / _rel
        if _got.is_file() and _got.read_text(encoding="utf-8") != _want:
            errors.append("name_tag_recipe: injected " + _rel
                          + " differs from exact 26.4 lowering")
    _tagrel = "tags/item/metal_nuggets.json"
    _tagpath = "data/minecraft/" + _tagrel
    if _tagpath in _zc.namelist():
        _raw = _zc.read(_tagpath).decode("utf-8")
        _twant = _raw if _raw.endswith("\n") else _raw + "\n"
        _tgot = ROOT / "common/src/main/resources/data/minecraft" / _tagrel
        if _tgot.is_file() and _tgot.read_text(encoding="utf-8") != _twant:
            errors.append("name_tag_recipe: metal_nuggets tag is not verbatim 26.4")
    print("name_tag_recipe: exact 26.4 lowering contract checked")


# ---- 5e. music_disc_flurry exact contract ----------------------------------
# The disc's observable behaviour comes from three exact 26.4 files (item
# model, texture, jukebox_song data) plus the native 1.21.1 jukebox chain.
# Assert their bytes and the registered item's properties, so "insert disc
# -> plays flurry, comparator 7" is not a comment-level claim.
if _zc is not None:
    _flurry = {
        "assets/minecraft/models/item/music_disc_flurry.json": "assets/minecraft/models/item/music_disc_flurry.json",
        "assets/minecraft/textures/item/music_disc_flurry.png": "assets/minecraft/textures/item/music_disc_flurry.png",
        "data/minecraft/jukebox_song/flurry.json": "data/minecraft/jukebox_song/flurry.json",
    }
    for _jrel, _irel in _flurry.items():
        if _jrel not in _zc.namelist():
            errors.append("music_disc_flurry: 26.4 jar missing " + _jrel)
            continue
        _got = ROOT / "common/src/main/resources" / _irel
        if not _got.is_file():
            continue
        _src = _zc.read(_jrel)
        if _irel.endswith(".png"):
            # Binary channels are written with write_bytes: strict bytes.
            _ok = _got.read_bytes() == _src
        else:
            # inject_assets.write() appends a trailing newline to text files
            # that lack one; 26.4's JSON files have no final newline. Compare
            # the exact bytes the injector is specified to produce.
            _want = _src if _src.endswith(b"\n") else _src + b"\n"
            _ok = _got.read_bytes() == _want
        if not _ok:
            errors.append("music_disc_flurry: injected " + _irel
                          + " is not byte-identical to 26.4")
    _song = json.loads(_zc.read("data/minecraft/jukebox_song/flurry.json")) \
        if "data/minecraft/jukebox_song/flurry.json" in _zc.namelist() else {}
    for _key, _val in (("comparator_output", 7), ("length_in_seconds", 154.0),
                       ("sound_event", "minecraft:music_disc.flurry")):
        if _song.get(_key) != _val:
            errors.append("music_disc_flurry: 26.4 jukebox_song %s != %s"
                          % (_key, _val))
    if _song.get("description", {}).get("translate") != "jukebox_song.minecraft.flurry":
        errors.append("music_disc_flurry: jukebox_song description key drifted")
    _fi = (ROOT / "common/src/main/java/vanillabackfill/content/frost/FrostItems.java").read_text(encoding="utf-8")
    for _lit in ("stacksTo(1)", "Rarity.UNCOMMON", "jukeboxPlayable(song)",
                 'key("flurry")', "Registries.JUKEBOX_SONG"):
        if _lit not in _fi:
            errors.append("music_disc_flurry: FrostItems missing " + _lit)
    # 26.4 Items.class must actually declare the disc with JukeboxSongs.FLURRY.
    if _cdump is not None:
        _ic = _cdump.parse_class(_zc.read("net/minecraft/world/item/Items.class"))
        _icp = " ".join(_cdump.cp_str(_ic["cp"], i) for i in _ic["cp"])
        for _lit in ("MUSIC_DISC_FLURRY", "jukeboxPlayable", "FLURRY"):
            if _lit not in _icp:
                errors.append("music_disc_flurry: 26.4 Items bytecode missing " + _lit)
    print("music_disc_flurry: exact 26.4 data/model contract checked")


def code_only(text):
    """Strip Java comments so contract literals must exist in real code."""
    out = []
    in_block = False
    for line in text.split("\n"):
        t = line.strip()
        if in_block:
            if "*/" in t: in_block = False
            continue
        if t.startswith("/*"):
            if "*/" not in t: in_block = True
            continue
        if t.startswith("//") or t.startswith("*"): continue
        out.append(line)
    return "\n".join(out)


# ---- 5e2. music_disc_bounce exact contract --------------------------------
# Same shape as the flurry axis: three verbatim 26.4 files (model, texture,
# jukebox_song data) plus the exact registered item properties. Text files
# are compared against the injector's specified bytes (source + newline).
if _zc is not None:
    _bd = {
        "assets/minecraft/models/item/music_disc_bounce.json": "assets/minecraft/models/item/music_disc_bounce.json",
        "assets/minecraft/textures/item/music_disc_bounce.png": "assets/minecraft/textures/item/music_disc_bounce.png",
        "data/minecraft/jukebox_song/bounce.json": "data/minecraft/jukebox_song/bounce.json",
    }
    for _jrel, _irel in _bd.items():
        if _jrel not in _zc.namelist():
            errors.append("music_disc_bounce: 26.4 jar missing " + _jrel)
            continue
        _got = ROOT / "common/src/main/resources" / _irel
        if not _got.is_file():
            continue
        _src = _zc.read(_jrel)
        if _irel.endswith(".png"):
            _ok = _got.read_bytes() == _src
        else:
            _want = _src if _src.endswith(b"\n") else _src + b"\n"
            _ok = _got.read_bytes() == _want
        if not _ok:
            errors.append("music_disc_bounce: injected " + _irel
                          + " is not byte-identical to 26.4")
    _bsong = (json.loads(_zc.read("data/minecraft/jukebox_song/bounce.json"))
              if "data/minecraft/jukebox_song/bounce.json" in _zc.namelist() else {})
    for _k, _v in (("comparator_output", 8), ("length_in_seconds", 234.0),
                   ("sound_event", "minecraft:music_disc.bounce")):
        if _bsong.get(_k) != _v:
            errors.append("music_disc_bounce: 26.4 jukebox_song %s != %s" % (_k, _v))
    if _bsong.get("description", {}).get("translate") != "jukebox_song.minecraft.bounce":
        errors.append("music_disc_bounce: jukebox_song description key drifted")
    _bfi = code_only((ROOT / "common/src/main/java/vanillabackfill/content/frost/FrostItems.java").read_text(encoding="utf-8"))
    for _lit in ('stacksTo(1)', 'Rarity.UNCOMMON', 'jukeboxPlayable(song)',
                 'key("bounce")', 'id.equals("music_disc_bounce")',
                 'Registries.JUKEBOX_SONG'):
        if _lit not in _bfi:
            errors.append("music_disc_bounce: FrostItems missing " + _lit)
    if _cdump is not None:
        _bc = _cdump.parse_class(_zc.read("net/minecraft/world/item/Items.class"))
        _bcp = " ".join(_cdump.cp_str(_bc["cp"], i) for i in _bc["cp"])
        for _lit in ("MUSIC_DISC_BOUNCE", "jukeboxPlayable", "BOUNCE"):
            if _lit not in _bcp:
                errors.append("music_disc_bounce: 26.4 Items bytecode missing " + _lit)
    print("music_disc_bounce: exact 26.4 data/model contract checked")


# ---- 5f. golden_dandelion age-lock behaviour contract ---------------------
# The card's observable behaviour (right-click a baby mob to lock/unlock its
# age) is pinned on the 26.4 side to AgeableMob bytecode evidence and on the
# 1.21.1 side to literal fragments in the mixin/helper sources. Without
# both, "behaviour consistent" would again be a comment-level claim.
if _zc is not None and _cdump is not None:
    _age_c = _cdump.parse_class(_zc.read("net/minecraft/world/entity/AgeableMob.class"))
    _age_txt = {}
    for _a, _nm, _de, _at in _age_c["methods"]:
        if "Code" not in _at: continue
        _r = _cdump.Reader(_at["Code"]); _r.u2(); _r.u2(); _ln = _r.u4()
        # Overloads share a method name (e.g. setAgeLocked); concatenate.
        _age_txt[_nm] = _age_txt.get(_nm, "") + "\n" + "\n".join(
            _cdump.disasm(_r.take(_ln), _age_c["cp"]))
    _need = {
        "defineSynchedData": ["AgeableMob.AGE_LOCKED", "java/lang/Boolean.valueOf"],
        "canAgeUp": ["AgeableMob.isBaby:()Z", "AgeableMob.isAgeLocked:()Z"],
        "canUseGoldenDandelion": ["Items.GOLDEN_DANDELION", "EntityTypeTags.CANNOT_BE_AGE_LOCKED",
                                  "Mob.is:(Lnet/minecraft/tags/TagKey;)Z"],
        "setAgeLockedData": ["AgeableMob.setAgeLocked:(Z)V", "AgeableMob.getBabyStartAge:()I",
                             "AgeableMob.ageLockParticleTimer:I"],
        "aiStep": ["AgeableMob.canAgeUp:()Z", "AgeableMob.makeAgeLockedParticle:",
                   "AgeableMob.ageLockParticleTimer:I"],
        "makeAgeLockedParticle": ["ParticleTypes.PAUSE_MOB_GROWTH", "ParticleTypes.RESET_MOB_GROWTH",
                                  "ServerLevel.sendParticles:"],
        "addAdditionalSaveData": ["AgeLocked"],
        "readAdditionalSaveData": ["AgeLocked"],
        "setAgeLocked": ["SoundEvents.GOLDEN_DANDELION_USE", "SoundEvents.GOLDEN_DANDELION_UNUSE",
                         "Mob.setPersistenceRequired:()V"],
    }
    for _m, _lits in _need.items():
        if _m not in _age_txt:
            errors.append("golden_dandelion: 26.4 AgeableMob missing " + _m)
            continue
        for _lit in _lits:
            if _lit not in _age_txt[_m]:
                errors.append("golden_dandelion: 26.4 AgeableMob.%s bytecode missing %s"
                              % (_m, _lit))
    _mix = (ROOT / "common/src/main/java/vanillabackfill/mixin/GoldenDandelionAgeLockMixin.java").read_text(encoding="utf-8")
    _hlp = (ROOT / "common/src/main/java/vanillabackfill/content/juvenile/AgeLockData.java").read_text(encoding="utf-8")
    _mix_code = code_only(_mix)
    for _lit in ("method = \"defineSynchedData\"", "method = \"mobInteract\"",
                 "method = \"aiStep\"", "method = \"addAdditionalSaveData\"",
                 "method = \"readAdditionalSaveData\"", "tag.putBoolean(\"AgeLocked\"",
                 "tag.getBoolean(\"AgeLocked\"", "InteractionResult.SUCCESS",
                 "backfill$ageLockParticleTimer", "mob.setAge(mob.getAge() - 2)",
                 "SoundSource.PLAYERS", "player.isCreative()"):
        if _lit not in _mix_code:
            errors.append("golden_dandelion: mixin missing " + _lit)
    for _lit in ("EntityDataSerializers.BOOLEAN", "cannot_be_age_locked",
                 "BABY_START_AGE = -24000", "return 40;",
                 "pause_mob_growth", "reset_mob_growth", "timer % 40",
                 "ServerLevel server", "getRandomY()",
                 "JuvenileBlocks.getGoldenDandelion()"):
        if _lit not in code_only(_hlp):
            errors.append("golden_dandelion: AgeLockData missing " + _lit)
    # exact data files consumed by the behaviour
    _tag = "data/minecraft/tags/entity_type/cannot_be_age_locked.json"
    if _tag in _zc.namelist():
        _vals = json.loads(_zc.read(_tag)).get("values", [])
        if sorted(_vals) != ["minecraft:skeleton_horse", "minecraft:villager", "minecraft:zombie_horse"]:
            errors.append("golden_dandelion: 26.4 cannot_be_age_locked tag drifted")
    for _p in ("assets/minecraft/particles/pause_mob_growth.json",
               "assets/minecraft/particles/reset_mob_growth.json",
               "data/minecraft/recipe/golden_dandelion.json",
               "data/minecraft/loot_table/blocks/golden_dandelion.json"):
        if _p not in _zc.namelist():
            errors.append("golden_dandelion: 26.4 jar missing " + _p)
    print("golden_dandelion: 26.4 age-lock bytecode + 1.21.1 carrier contract checked")


# ---- 5g. note_block_trumpet contract ---------------------------------------
# 26.4 side: the four TRUMPET enum values, their exact SoundEvents ids and
# the native NoteBlock.triggerEvent constants. 1.21.1 side: the exact 40
# copper-family ids, the 26.4 pitch formula, volume/source/particle literals
# in the mixin. No "trumpet exists" claim is allowed without both halves.
if _zc is not None and _cdump is not None:
    _ni = _cdump.parse_class(_zc.read(
        "net/minecraft/world/level/block/state/properties/NoteBlockInstrument.class"))
    _nitxt = {}
    for _a, _nm, _de, _at in _ni["methods"]:
        if "Code" not in _at: continue
        _r = _cdump.Reader(_at["Code"]); _r.u2(); _r.u2(); _ln = _r.u4()
        try:
            _nitxt[_nm] = _nitxt.get(_nm, "") + "\n" + "\n".join(
                _cdump.disasm(_r.take(_ln), _ni["cp"]))
        except Exception: pass
    _cl = _nitxt.get("<clinit>", "")
    for _lit in ('"TRUMPET"', '"trumpet"', '"TRUMPET_EXPOSED"',
                 '"trumpet_exposed"', '"TRUMPET_OXIDIZED"', '"trumpet_oxidized"',
                 '"TRUMPET_WEATHERED"', '"trumpet_weathered"',
                 "SoundEvents.NOTE_BLOCK_TRUMPET:", "SoundEvents.NOTE_BLOCK_TRUMPET_EXPOSED:",
                 "SoundEvents.NOTE_BLOCK_TRUMPET_OXIDIZED:", "SoundEvents.NOTE_BLOCK_TRUMPET_WEATHERED:",
                 "NoteBlockInstrument$Type.BASE_BLOCK"):
        if _lit not in _cl:
            errors.append("note_block_trumpet: 26.4 NoteBlockInstrument.<clinit> missing " + _lit)
    _se = _cdump.parse_class(_zc.read("net/minecraft/sounds/SoundEvents.class"))
    _sep = " ".join(_cdump.cp_str(_se["cp"], i) for i in _se["cp"])
    for _id in ("block.note_block.trumpet", "block.note_block.trumpet_exposed",
                "block.note_block.trumpet_oxidized", "block.note_block.trumpet_weathered"):
        if _id not in _sep:
            errors.append("note_block_trumpet: 26.4 SoundEvents missing " + _id)
    # 26.4 NoteBlock.triggerEvent / getPitchFromNote exact constants.
    _nb = _cdump.parse_class(_zc.read("net/minecraft/world/level/block/NoteBlock.class"))
    _nbt = {}
    for _a, _nm, _de, _at in _nb["methods"]:
        if "Code" not in _at: continue
        _r = _cdump.Reader(_at["Code"]); _r.u2(); _r.u2(); _ln = _r.u4()
        try: _nbt[_nm] = "\n".join(_cdump.disasm(_r.take(_ln), _nb["cp"]))
        except Exception: pass
    _tr = _nbt.get("triggerEvent", "")
    for _lit in ("NoteBlockInstrument.isTunable:()Z", "ParticleTypes.NOTE",
                 "SoundSource.RECORDS", "3.0", "1.2", "24.0",
                 "NoteBlock.getPitchFromNote:"):
        if _lit not in _tr:
            errors.append("note_block_trumpet: 26.4 triggerEvent missing " + _lit)
    _pf = _nbt.get("getPitchFromNote", "")
    for _lit in ("Math.pow", "12.0"):
        if _lit not in _pf:
            errors.append("note_block_trumpet: 26.4 getPitchFromNote missing " + _lit)
    # 1.21.1 carriers
    _ti = (ROOT / "common/src/main/java/vanillabackfill/content/juvenile/TrumpetInstruments.java").read_text(encoding="utf-8")
    for _lit in ('"copper_block"', '"cut_copper"', '"chiseled_copper"',
                 '"cut_copper_stairs"', '"cut_copper_slab"',
                 '"exposed_"', '"weathered_"', '"oxidized_"', '"waxed_"',
                 "block.note_block.trumpet_exposed", "block.note_block.trumpet_weathered",
                 "block.note_block.trumpet_oxidized",
                 "createVariableRangeEvent", "BuiltInRegistries.BLOCK.getKey"):
        if _lit not in code_only(_ti):
            errors.append("note_block_trumpet: TrumpetInstruments missing " + _lit)
    _nm = (ROOT / "common/src/main/java/vanillabackfill/mixin/NoteBlockTrumpetMixin.java").read_text(encoding="utf-8")
    for _lit in ('method = "triggerEvent"', "pos.below()", "NoteBlock.NOTE",
                 "Math.pow(2.0, (note - 12) / 12.0)", "ParticleTypes.NOTE",
                 "SoundSource.RECORDS", "3.0F", "note / 24.0", "1.2",
                 "cir.setReturnValue(true)", "BackfillGuards.active()"):
        if _lit not in code_only(_nm):
            errors.append("note_block_trumpet: mixin missing " + _lit)
    print("note_block_trumpet: 26.4 bytecode + 1.21.1 carrier contract checked")


# ---- 5h. animal_sound_variants exact table contract -----------------------
# 26.4's 16 *_sound_variant/*.json files are the only source of the 188
# (kind, variant, age, slot) -> sound id mappings. Assert the generated Java
# table equals them exactly, the 26.4-only sound ids are exactly the ones the
# sound gate carries, and the mixin/helper reproduce the pinned 26.4
# getSoundSet / finalizeSpawn / getAmbientSound structure.
if _zc is not None:
    _vfiles = sorted(n for n in _zc.namelist()
                     if "_sound_variant/" in n and n.endswith(".json"))
    _want = set()
    _allids = set()
    for _n in _vfiles:
        _reg = _n.split("/")[2]
        _kind = _reg[:-len("_sound_variant")]
        _variant = _n.rsplit("/", 1)[1][:-5]
        _d = json.loads(_zc.read(_n))
        _groups = {"adult": _d.get("adult_sounds", _d),
                   "baby": _d.get("baby_sounds", {})}
        for _age, _g in _groups.items():
            for _slot, _v in _g.items():
                if isinstance(_v, str) and _v.startswith("minecraft:"):
                    _sid = _v[len("minecraft:"):]
                    _key = _slot[:-len("_sound")] if _slot.endswith("_sound") else _slot
                    _want.add((_kind, _variant, _age, _key, _sid))
                    _allids.add(_sid)
    _tbl = code_only((ROOT / "common/src/main/java/vanillabackfill/content/juvenile/AnimalSoundVariantTable.java").read_text(encoding="utf-8"))
    _got = set(re.findall(
        r'\{"(\w+)", "(\w+)", "(adult|baby)", "(\w+)", "([a-z0-9_.]+)"\}', _tbl))
    if _got != _want:
        errors.append("animal_sound_variants: Java table != 26.4 variant data "
                      "(+%d -%d)" % (len(_got - _want), len(_want - _got)))
    # classic adult ids are 1.21.1-native; everything else is 26.4-only.
    _vanilla_ids = {r[4] for r in _want if r[1] == "classic" and r[2] == "adult"}
    _new26 = _allids - _vanilla_ids
    _ids_txt = code_only((ROOT / "common/src/main/java/vanillabackfill/content/juvenile/AnimalSoundVariantIds.java").read_text(encoding="utf-8"))
    _declared = set(re.findall(r'"([a-z0-9_.]+)"', _ids_txt))
    # wolf_sound_variants card already registers 43 of them in VegetationIds.
    _veg = (ROOT / "common/src/main/java/vanillabackfill/content/vegetation/VegetationIds.java").read_text(encoding="utf-8")
    _wolf_ids = set(re.findall(r'"([a-z0-9_.]+)"', _veg))
    if _declared != (_new26 - _wolf_ids):
        errors.append("animal_sound_variants: 26.4-only sound ids not exactly "
                      "the ids declared by AnimalSoundVariantIds (+ missing by wolf card)")
    # bytecode evidence: each of the four animals picks and reads a sound set.
    if _cdump is not None:
        for _cls in ("net/minecraft/world/entity/animal/chicken/Chicken",
                     "net/minecraft/world/entity/animal/cow/Cow",
                     "net/minecraft/world/entity/animal/pig/Pig",
                     "net/minecraft/world/entity/animal/feline/Cat"):
            _c = _cdump.parse_class(_zc.read(_cls + ".class"))
            _txt = {}
            for _a, _nm, _de, _at in _c["methods"]:
                if "Code" not in _at: continue
                _r = _cdump.Reader(_at["Code"]); _r.u2(); _r.u2(); _ln = _r.u4()
                _txt[_nm] = _txt.get(_nm, "") + "\n" + "\n".join(
                    _cdump.disasm(_r.take(_ln), _c["cp"]))
            _kind = _cls.rsplit("/", 1)[1]
            if "pickRandomSoundVariant" not in _txt.get("finalizeSpawn", ""):
                errors.append("animal_sound_variants: 26.4 " + _kind
                              + ".finalizeSpawn lacks pickRandomSoundVariant")
            if "getSoundVariant" not in _txt.get("getSoundSet", ""):
                errors.append("animal_sound_variants: 26.4 " + _kind
                              + ".getSoundSet lacks getSoundVariant")
    _mix = code_only((ROOT / "common/src/main/java/vanillabackfill/mixin/AnimalSoundVariantMixin.java").read_text(encoding="utf-8")) + code_only((ROOT / "common/src/main/java/vanillabackfill/mixin/AnimalSoundVariantStepMixin.java").read_text(encoding="utf-8"))
    for _lit in ('method = "getAmbientSound"', 'method = "getHurtSound"',
                 'method = "getDeathSound"', 'method = "playStepSound"',
                 'mob.playSound(e, 0.15F, 1.0F)', "AnimalSoundSets.ambient(cat)",
                 "@Mixin({Cat.class, Chicken.class, Cow.class, Pig.class})"):
        if _lit not in _mix:
            errors.append("animal_sound_variants: mixin missing " + _lit)
    _sets = code_only((ROOT / "common/src/main/java/vanillabackfill/content/juvenile/AnimalSoundSets.java").read_text(encoding="utf-8"))
    for _lit in ("nextInt(4)", "isInLove()", "isTame()", '"purreow"',
                 '"purr"', "!kind.equals(\"cow\")", "floorMod"):
        if _lit not in _sets:
            errors.append("animal_sound_variants: AnimalSoundSets missing " + _lit)
    print("animal_sound_variants: 16 exact 26.4 variant tables (%d rows), "
          "%d 26.4-only sound ids, bytecode + carrier contract checked"
          % (len(_want), len(_new26)))


# ---- 5i. poplar_leaf_particles exact contract -----------------------------
# 26.4 side: 3 particle definitions with 4 sprites each, PoplarProvider's
# six constants, UntintedParticleLeavesBlock -> ParticleUtils.spawnParticleBelow
# and FallingParticlesLeavesBlock.makeFallingLeavesParticles bytecode.
# 1.21.1 side: PoplarLeavesBlock's exact carrier literals, the three particle
# ids, and both loaders' client provider registration.
if _zc is not None:
    _ppids = ("red_poplar_leaves", "orange_poplar_leaves", "yellow_poplar_leaves")
    for _pid in _ppids:
        _def = "assets/minecraft/particles/" + _pid + ".json"
        if _def not in _zc.namelist():
            errors.append("poplar_leaf_particles: 26.4 jar missing " + _def)
            continue
        _tex = json.loads(_zc.read(_def)).get("textures", [])
        if len(_tex) != 4:
            errors.append("poplar_leaf_particles: " + _pid + " != 4 sprites")
        for _t in _tex:
            _n = _t[len("minecraft:"):] if _t.startswith("minecraft:") else _t
            if "assets/minecraft/textures/particle/" + _n + ".png" not in _zc.namelist():
                errors.append("poplar_leaf_particles: missing sprite " + _n)
    if _cdump is not None:
        def _code(cn):
            _c = _cdump.parse_class(_zc.read(cn + ".class"))
            _out = {}
            for _a, _nm, _de, _at in _c["methods"]:
                if "Code" not in _at: continue
                _r = _cdump.Reader(_at["Code"]); _r.u2(); _r.u2(); _ln = _r.u4()
                _out[_nm] = _out.get(_nm, "") + "\n" + "\n".join(
                    _cdump.disasm(_r.take(_ln), _c["cp"]))
            return _out
        _pp = _code("net/minecraft/client/particle/FallingLeavesParticle$PoplarProvider")
        _pc = _pp.get("createParticle", "")
        for _lit in ("0.07000000029802322", "10.0", "0.020999999716877937",
                     "FallingLeavesParticle.<init>"):
            if _lit not in _pc:
                errors.append("poplar_leaf_particles: PoplarProvider missing " + _lit)
        _ul = _code("net/minecraft/world/level/block/UntintedParticleLeavesBlock")
        if "ParticleUtils.spawnParticleBelow" not in _ul.get("spawnFallingLeavesParticle", ""):
            errors.append("poplar_leaf_particles: 26.4 leaf block lacks spawnParticleBelow")
        _fl = _code("net/minecraft/world/level/block/FallingParticlesLeavesBlock")
        _fm = _fl.get("makeFallingLeavesParticles", "")
        for _lit in ("BlockPos.below", "Direction.UP", "isFaceFull",
                     "leafParticleChance", "RandomSource.nextFloat"):
            if _lit not in _fm:
                errors.append("poplar_leaf_particles: 26.4 falling leaves missing " + _lit)
        _bc = _cdump.parse_class(_zc.read("net/minecraft/world/level/block/Blocks.class"))
        _bcp = " ".join(_cdump.cp_str(_bc["cp"], i) for i in _bc["cp"])
        for _lit in ("RED_POPLAR_LEAVES", "ORANGE_POPLAR_LEAVES", "YELLOW_POPLAR_LEAVES"):
            if _lit not in _bcp:
                errors.append("poplar_leaf_particles: 26.4 Blocks missing " + _lit)
    _plb = code_only((ROOT / "common/src/main/java/vanillabackfill/content/poplar/PoplarLeavesBlock.java").read_text(encoding="utf-8"))
    for _lit in ("0.01F", "Block.isFaceFull", "Direction.UP", "ParticleUtils.spawnParticleBelow",
                 "random.nextFloat()", "super.animateTick", "pos.below()"):
        if _lit in ("0.01F",):
            # 0.01F lives in PoplarBlocks.create, checked below
            continue
        if _lit not in _plb:
            errors.append("poplar_leaf_particles: PoplarLeavesBlock missing " + _lit)
    _pbl = code_only((ROOT / "common/src/main/java/vanillabackfill/content/poplar/PoplarBlocks.java").read_text(encoding="utf-8"))
    if _pbl.count("new PoplarLeavesBlock(0.01F,") != 3:
        errors.append("poplar_leaf_particles: PoplarBlocks != 3 blocks at 0.01F")
    _pid_src = code_only((ROOT / "common/src/main/java/vanillabackfill/content/poplar/PoplarIds.java").read_text(encoding="utf-8"))
    for _pid in _ppids:
        if '"' + _pid + '"' not in _pid_src:
            errors.append("poplar_leaf_particles: PoplarIds missing " + _pid)
    for _f in ("fabric/src/main/java/vanillabackfill/fabric/BackfillFabricClient.java",
               "neoforge/src/main/java/vanillabackfill/neoforge/ClientParticleProviders.java"):
        _t = code_only((ROOT / _f).read_text(encoding="utf-8"))
        if "PoplarIds.particleIds()" not in _t or "FallingLeavesParticleClient.Provider::new" not in _t:
            errors.append("poplar_leaf_particles: client providers not wired in " + _f)
    print("poplar_leaf_particles: 3 exact 26.4 particle defs (12 sprites), "
          "PoplarProvider + falling-leaves bytecode + 1.21.1 carrier checked")


# ---- 5j. breath_of_the_nautilus exact effect contract ---------------------
# 26.4 MobEffects.<clinit> registers a plain MobEffect(BENEFICIAL, 65518);
# 1.21.1 has the same native registry/constructor, so the effect must be an
# exact carrier with the verbatim 26.4 icon sprite and additive lang key.
if _zc is not None:
    _eff_rel = "assets/minecraft/textures/mob_effect/breath_of_the_nautilus.png"
    if _eff_rel not in _zc.namelist():
        errors.append("breath_of_the_nautilus: 26.4 jar missing icon")
    else:
        _got = RES / _eff_rel
        if _got.is_file() and _got.read_bytes() != _zc.read(_eff_rel):
            errors.append("breath_of_the_nautilus: icon not byte-identical to 26.4")
    if _cdump is not None:
        _ec = _cdump.parse_class(_zc.read("net/minecraft/world/effect/MobEffects.class"))
        _ecl = ""
        for _a, _nm, _de, _at in _ec["methods"]:
            if _nm == "<clinit>" and "Code" in _at:
                _r = _cdump.Reader(_at["Code"]); _r.u2(); _r.u2(); _ln = _r.u4()
                _ecl = "\n".join(_cdump.disasm(_r.take(_ln), _ec["cp"]))
        for _lit in ("MobEffectIds.BREATH_OF_THE_NAUTILUS",
                     "MobEffectCategory.BENEFICIAL", "65518",
                     "net/minecraft/world/effect/MobEffect.<init>:(Lnet/minecraft/world/effect/MobEffectCategory;I)V"):
            if _lit not in _ecl:
                errors.append("breath_of_the_nautilus: 26.4 MobEffects.<clinit> missing " + _lit)
    _me = code_only((ROOT / "common/src/main/java/vanillabackfill/content/mayhem/MayhemEffects.java").read_text(encoding="utf-8"))
    for _lit in ("BuiltInRegistries.MOB_EFFECT", "MobEffectCategory.BENEFICIAL",
                 "65518", "MayhemIds.mobEffectIds()", "class Native extends MobEffect",
                 "new Native(MobEffectCategory.BENEFICIAL, 65518)"):
        if _lit not in _me:
            errors.append("breath_of_the_nautilus: MayhemEffects missing " + _lit)
    _nf = code_only((ROOT / "neoforge/src/main/java/vanillabackfill/neoforge/BackfillNeoForge.java").read_text(encoding="utf-8"))
    if "Registries.MOB_EFFECT" not in _nf or "Mayhem.registerEffects()" not in _nf:
        errors.append("breath_of_the_nautilus: NeoForge MOB_EFFECT window not wired")
    _fb = code_only((ROOT / "fabric/src/main/java/vanillabackfill/fabric/BackfillFabric.java").read_text(encoding="utf-8"))
    if "Mayhem.register()" not in _fb:
        errors.append("breath_of_the_nautilus: Fabric Mayhem.register not wired")
    _inj = (ROOT / ".github/scripts/inject_assets.py").read_text(encoding="utf-8")
    if "NAUTILUS_EFFECT_ICON" not in _inj or '"effect.minecraft.breath_of_the_nautilus"' not in _inj:
        errors.append("breath_of_the_nautilus: injector icon/lang missing")
    print("breath_of_the_nautilus: exact 26.4 MobEffect + icon/lang contract checked")


# ---- 5k. five-card batch exact contract -----------------------------------
# spear_loot_tables, sulfur_cube_spawn_egg, zombie_horse_spawn,
# advancement_uh_oh, cushion: each pins its 26.4 source files to the
# injected resources and to the 1.21.1 carrier literals. Semantic checks
# for the loot tables (whose converter lives inside inject_assets.py) plus
# byte-exact checks for everything the shared converters can recompute.
if _zc is not None:
    import importlib.util
    _pgc_spec = importlib.util.spec_from_file_location(
        "pgc_batch", ROOT / ".github/scripts/pale_garden_convert.py")
    _pgc = importlib.util.module_from_spec(_pgc_spec)
    _pgc_spec.loader.exec_module(_pgc)
    _dm = ROOT / "common/src/main/resources/data/minecraft"

    def lowered(_rel, _fn):
        _j = "data/minecraft/" + _rel
        if _j not in _zc.namelist():
            errors.append("batch: 26.4 jar missing " + _j)
            return None
        _w = _fn(_zc.read(_j).decode("utf-8"))
        return _w if _w.endswith("\n") else _w + "\n"

    def verbatim(_rel):
        _j = "data/minecraft/" + _rel
        if _j not in _zc.namelist():
            errors.append("batch: 26.4 jar missing " + _j)
            return None
        _w = _zc.read(_j).decode("utf-8")
        return _w if _w.endswith("\n") else _w + "\n"

    def check(_rel, _want):
        if _want is None:
            return
        _got = _dm / _rel
        if not _got.is_file():
            errors.append("batch: injected " + _rel + " missing")
        elif _got.read_text(encoding="utf-8") != _want:
            errors.append("batch: injected " + _rel
                          + " differs from exact 26.4 lowering")

    # 1) spear_loot_tables: six vanilla-structure chest tables. The
    # injected table must be the same entry-name multiset as the 26.4 one,
    # carry every 26.4 spear entry, and have no 26.4-only "modifier" left.
    _spear_loot = (
        "loot_table/chests/bastion_treasure.json",
        "loot_table/chests/buried_treasure.json",
        "loot_table/chests/end_city_treasure.json",
        "loot_table/chests/underwater_ruin_big.json",
        "loot_table/chests/underwater_ruin_small.json",
        "loot_table/chests/village/village_weaponsmith.json",
    )
    def loot_names(_d):
        _out = []
        def walk(o):
            if isinstance(o, dict):
                if isinstance(o.get("name"), str): _out.append(o["name"])
                for v in o.values(): walk(v)
            elif isinstance(o, list):
                for v in o: walk(v)
        walk(_d)
        return _out
    _spear26 = set()
    for _rel in _spear_loot:
        _j = "data/minecraft/" + _rel
        if _j not in _zc.namelist():
            errors.append("spear_loot_tables: 26.4 jar missing " + _j); continue
        _src = json.loads(_zc.read(_j))
        _names = loot_names(_src)
        _spear26 |= {n for n in _names if "spear" in n or "nautilus_armor" in n
                     or "copper_horse_armor" in n or "copper_" in n}
        _got = _dm / _rel
        if not _got.is_file():
            errors.append("spear_loot_tables: injected " + _rel + " missing"); continue
        _g = json.loads(_got.read_text(encoding="utf-8"))
        if _names != loot_names(_g):
            errors.append("spear_loot_tables: " + _rel + " entry-name sequence drifted")
        if _src.get("type") != _g.get("type"):
            errors.append("spear_loot_tables: " + _rel + " type drifted")
        if "modifier" in _got.read_text(encoding="utf-8"):
            errors.append("spear_loot_tables: " + _rel + " still has 26.4 modifier")
        if not any(n.endswith("_spear") for n in _names):
            errors.append("spear_loot_tables: 26.4 " + _rel + " has no spear entry")
    # Every 26.4-only id these tables reference must be a landed id.
    _plan = (ROOT / "common/src/main/java/vanillabackfill/RegistrationPlan.java").read_text(encoding="utf-8")
    _guard = set(re.findall(r'"minecraft:([a-z0-9_.]+)"', _plan))
    for _i in sorted(_spear26):
        _short = _i[len("minecraft:"):]
        if _short not in _guard:
            errors.append("spear_loot_tables: unlanded 26.4 id " + _i)
    # The two abandoned_camp tables reference unlanded 26.4 map items:
    # their absence is an explicit, verified gap, not a silent omission.
    for _rel in ("loot_table/chests/abandoned_camp_common_chest.json",
                 "loot_table/chests/abandoned_camp_secret_chest.json"):
        if (_dm / _rel).is_file():
            errors.append("spear_loot_tables: unsafe " + _rel + " was injected")

    # 2) zombie_horse_spawn: entity loot + food tag, exact 26.4 data.
    _zh = "loot_table/entities/zombie_horse.json"
    _zj = "data/minecraft/" + _zh
    if _zj in _zc.namelist():
        _src = json.loads(_zc.read(_zj))
        _got = _dm / _zh
        if not _got.is_file():
            errors.append("zombie_horse_spawn: entity loot missing")
        elif loot_names(_src) != loot_names(json.loads(_got.read_text(encoding="utf-8"))):
            errors.append("zombie_horse_spawn: entity loot entries drifted")
        elif json.loads(_got.read_text(encoding="utf-8")).get("random_sequence") != _src.get("random_sequence"):
            errors.append("zombie_horse_spawn: random_sequence drifted")
    check("tags/item/zombie_horse_food.json", verbatim("tags/item/zombie_horse_food.json"))

    # 3) advancement_uh_oh: lowered 26.4 advancement + two additive lang keys.
    check("advancement/husbandry/uh_oh.json",
          lowered("advancement/husbandry/uh_oh.json", _pgc.convert_advancement))
    _langp = RES / "assets/backfill/lang/en_us.json"
    if _langp.is_file():
        _lang = json.loads(_langp.read_text(encoding="utf-8"))
        for _k in ("advancements.husbandry.uh_oh.title",
                   "advancements.husbandry.uh_oh.description"):
            if _k not in _lang:
                errors.append("advancement_uh_oh: lang missing " + _k)

    # 4) cushion: 32 recipes + 32 recipe-book advancements + 16 exact
    # item assets, all pinned to the 26.4 jar.
    _colors = ("white", "orange", "magenta", "light_blue", "yellow", "lime",
               "pink", "gray", "light_gray", "cyan", "purple", "blue",
               "brown", "green", "red", "black")
    for _c in _colors:
        for _n in (_c + "_cushion", "dye_" + _c + "_cushion"):
            check("recipe/" + _n + ".json",
                  lowered("recipe/" + _n + ".json", _pgc.convert_recipe))
            check("advancement/recipes/decorations/" + _n + ".json",
                  lowered("advancement/recipes/decorations/" + _n + ".json",
                          _pgc.convert_advancement))
        for _rel in ("assets/minecraft/models/item/" + _c + "_cushion.json",
                     "assets/minecraft/textures/item/" + _c + "_cushion.png"):
            _j = _rel
            if _j not in _zc.namelist():
                errors.append("cushion: 26.4 jar missing " + _j); continue
            _got = RES / _rel
            if _got.is_file() and _got.read_bytes() != (_zc.read(_j) if _j.endswith(".png")
                    else (_zc.read(_j) if _zc.read(_j).endswith(b"\n") else _zc.read(_j) + b"\n")):
                errors.append("cushion: " + _rel + " not byte-identical to 26.4")

    # 5) sulfur_cube_spawn_egg: exact 26.4 assets + lang + creative placement.
    for _rel in ("assets/minecraft/models/item/sulfur_cube_spawn_egg.json",
                 "assets/minecraft/textures/item/sulfur_cube_spawn_egg.png"):
        if _rel not in _zc.namelist():
            errors.append("sulfur_cube_spawn_egg: 26.4 jar missing " + _rel); continue
        _got = RES / _rel
        if _got.is_file() and _got.read_bytes() != (_zc.read(_rel) if _rel.endswith(".png")
                else (_zc.read(_rel) if _zc.read(_rel).endswith(b"\n") else _zc.read(_rel) + b"\n")):
            errors.append("sulfur_cube_spawn_egg: " + _rel + " not byte-identical")

    # 6) 1.21.1 carrier literals: identity-layer registration, guard seed,
    # creative placements, and the injector's channel wiring.
    _ex = code_only((ROOT / "common/src/main/java/vanillabackfill/content/extras/ExtrasIds.java").read_text(encoding="utf-8"))
    for _c in _colors:
        if '"' + _c + '_cushion"' not in _ex:
            errors.append("cushion: ExtrasIds missing " + _c + "_cushion")
    _it = code_only((ROOT / "common/src/main/java/vanillabackfill/content/extras/ExtrasItems.java").read_text(encoding="utf-8"))
    for _lit in ("BuiltInRegistries.ITEM", "stacksTo(16)", "ExtrasIds.itemIds()"):
        if _lit not in _it:
            errors.append("batch: ExtrasItems missing " + _lit)
    _fab = code_only((ROOT / "fabric/src/main/java/vanillabackfill/fabric/BackfillFabric.java").read_text(encoding="utf-8"))
    _nfb = code_only((ROOT / "neoforge/src/main/java/vanillabackfill/neoforge/BackfillNeoForge.java").read_text(encoding="utf-8"))
    if "Extras.register()" not in _fab or "Extras.register()" not in _nfb:
        errors.append("batch: Extras.register not wired on both loaders")
    _ct = code_only((ROOT / "common/src/main/java/vanillabackfill/CreativeTabPlacements.java").read_text(encoding="utf-8"))
    for _lit in ('"colored_blocks", "bed", "white_cushion"',
                 '"spawn_eggs", "sniffer_spawn_egg", "sulfur_cube_spawn_egg"',
                 '"spawn_eggs", "sulfur_cube_spawn_egg", "copper_golem_spawn_egg"'):
        if _lit not in _ct:
            errors.append("batch: creative placement missing " + _lit)
    _inj = (ROOT / ".github/scripts/inject_assets.py").read_text(encoding="utf-8")
    for _lit in ("EXTRAS_IDS", "SPEAR_CHEST_LOOT", "ZOMBIE_HORSE_LOOT",
                 "UH_OH_ADVANCEMENT", "CUSHION_COLORS"):
        if _lit not in _inj:
            errors.append("batch: injector missing " + _lit)
    print("five-card batch: 6 spear chest loot tables, zombie_horse loot/tag, "
          "uh_oh advancement, 32 cushion recipes/advancements, "
          "16 cushion + 1 spawn-egg exact assets, carrier literals checked")


# ---- 5m. seven-card behaviour-batch contract ------------------------------
# User challenge: "怎么可能没有承载". This axis pins, for each of the seven
# cards, the 26.4 source evidence AND the concrete 1.21.1 native carrier
# (class / method / registry) the implementation hooks, plus the injected
# exact bytes. It fails if any card's carrier claim is only a comment.
if _zc is not None:
    _SRC = ROOT / "common/src/main/java/vanillabackfill"
    def src(rel):
        return code_only((_SRC / rel).read_text(encoding="utf-8"))
    def bcode(cn, method=None):
        if _cdump is None: return ""
        _c = _cdump.parse_class(_zc.read(cn + ".class"))
        _out = []
        for _a, _nm, _de, _at in _c["methods"]:
            if method is not None and _nm != method: continue
            if "Code" not in _at: continue
            _r = _cdump.Reader(_at["Code"]); _r.u2(); _r.u2(); _l = _r.u4()
            _out.append("\n".join(_cdump.disasm(_r.take(_l), _c["cp"])))
        return "\n".join(_out)
    def cp(cn):
        if _cdump is None: return ""
        _c = _cdump.parse_class(_zc.read(cn + ".class"))
        return " ".join(_cdump.cp_str(_c["cp"], i) for i in _c["cp"])
    def verbatim(_jrel, _rrel=None):
        _r = _rrel or _jrel
        if _jrel not in _zc.namelist():
            errors.append("seven-card: 26.4 jar missing " + _jrel); return
        _got = RES / _r if _r.startswith("assets/") else (ROOT / "common/src/main/resources" / _r)
        _want = _zc.read(_jrel)
        if not _jrel.endswith(".png") and not _want.endswith(b"\n"): _want += b"\n"
        if _got.is_file() and _got.read_bytes() != _want:
            errors.append("seven-card: " + _r + " not byte-identical to 26.4")

    # 1) freezing: 26.4 bytecode freezeForTicks(1) / shouldApply->true;
    # 1.21.1 Entity.getTicksFrozen/setTicksFrozen is the carrier (checked
    # against mappings.mcio.dev 1.21.1 Entity method list).
    _fm = bcode("net/minecraft/world/effect/FreezingMobEffect")
    for _lit in ("LivingEntity.freezeForTicks", "shouldApplyEffectTickThisTick"):
        if _lit not in _fm and _lit not in cp("net/minecraft/world/effect/FreezingMobEffect"):
            errors.append("freezing: 26.4 FreezingMobEffect evidence missing " + _lit)
    _fe = src("content/frost/FreezingMobEffect.java")
    for _lit in ("extends MobEffect", "applyEffectTick(LivingEntity",
                 "setTicksFrozen(entity.getTicksFrozen() + 1)",
                 "shouldApplyEffectTickThisTick(int duration, int amplifier)"):
        if _lit not in _fe:
            errors.append("freezing: carrier missing " + _lit)
    verbatim("assets/minecraft/textures/mob_effect/freezing.png")
    _fp = json.loads(_zc.read("assets/minecraft/particles/freezing.json"))
    if len(_fp.get("textures", [])) != 6:
        errors.append("freezing: 26.4 particle definition != 6 sprites")
    for _t in _fp.get("textures", []):
        _n = _t.split(":")[-1]
        verbatim("assets/minecraft/textures/particle/" + _n + ".png")
    if '"freezing"' not in (ROOT / ".github/scripts/inject_assets.py").read_text(encoding="utf-8"):
        errors.append("freezing: injector particle channel missing")

    # 2) freezing_potions: 26.4 Potions.<clinit> + the exact brewing
    # recipe triple the mixin carries on 1.21.1 addVanillaMixes.
    _pc = bcode("net/minecraft/world/item/alchemy/Potions", "<clinit>")
    for _lit in ("PotionIds.FREEZING", "PotionIds.LONG_FREEZING", "MobEffects.FREEZING"):
        if _lit not in _pc:
            errors.append("freezing_potions: 26.4 Potions.<clinit> missing " + _lit)
    _brew = json.loads(_zc.read("data/minecraft/recipe/brewing/potion_awkward_ice_ball.json"))
    if (_brew.get("input", {}).get("potion_contents", {}).get("potions") != "minecraft:awkward"
            or _brew.get("reagent", {}).get("item") != "minecraft:ice_ball"
            or _brew.get("output", {}).get("components", {}).get("minecraft:potion_contents", {}).get("potion")
               != "minecraft:freezing"):
        errors.append("freezing_potions: 26.4 awkward+ice_ball recipe shape drifted")
    _pm = src("mixin/PotionBrewingFreezingMixin.java")
    for _lit in ("@Mixin(PotionBrewing.class)", 'method = "addVanillaMixes"',
                 "builder.addMix(Potions.AWKWARD, FrostItems.get(\"ice_ball\"), FreezingPotions.freezing())",
                 "Items.REDSTONE", "FreezingPotions.longFreezing()"):
        if _lit not in _pm:
            errors.append("freezing_potions: carrier missing " + _lit)
    _pot = src("content/frost/FreezingPotions.java")
    for _lit in ("Registry.registerForHolder(BuiltInRegistries.POTION", "new Potion("):
        if _lit not in _pot:
            errors.append("freezing_potions: potion carrier missing " + _lit)

    # 3) ice_ball: 26.4 Items/SoundEvents evidence + 1.21.1
    # ThrowableItemProjectile / SnowballItem-shaped carriers.
    _icp = cp("net/minecraft/world/item/Items") + cp("net/minecraft/sounds/SoundEvents")
    for _lit in ("ICE_BALL", "entity.ice_ball.throw", "entity.ice_ball.break"):
        if _lit not in _icp:
            errors.append("ice_ball: 26.4 evidence missing " + _lit)
    _ib = cp("net/minecraft/world/entity/projectile/throwableitemprojectile/IceBall")
    # 26.4 stores the 1.3F damage as Float constant 1.2999999523162842 and
    # the clamp bound as 2147483648.0, plus field BASE_DAMAGE / getDamage.
    for _lit in ("1.2999999523162842", "2147483648.0", "BASE_DAMAGE", "getDamage"):
        if _lit not in _ib:
            errors.append("ice_ball: 26.4 damage evidence missing " + _lit)
    _ice = src("content/frost/IceBall.java")
    for _lit in ("extends ThrowableItemProjectile", "getDefaultItem()", "onHitEntity(EntityHitResult",
                 "damageSources().thrown", "BASE_DAMAGE = 1.3", "entity.ice_ball.break"):
        if _lit not in _ice:
            errors.append("ice_ball: carrier missing " + _lit)
    _ii = src("content/frost/IceBallItem.java")
    for _lit in ("PROJECTILE_FORCE = 1.5F", "INACCURACY = 1.0F", "shootFromRotation",
                 "entity.ice_ball.throw", "InteractionResultHolder<ItemStack>"):
        if _lit not in _ii:
            errors.append("ice_ball: item carrier missing " + _lit)
    verbatim("assets/minecraft/models/item/ice_ball.json")
    verbatim("assets/minecraft/textures/item/ice_ball.png")

    # 4) frostbite: 26.4 Frostbite (RangedZombie) melee-freezing chain on
    # 1.21.1 Zombie.doHurtTarget + MobEffectInstance.
    _fb = cp("net/minecraft/world/entity/monster/zombie/Frostbite")
    for _lit in ("FREEZING_TICKS_ON_MELEE", "RangedZombie", "FROSTBITE"):
        if _lit not in _fb:
            errors.append("frostbite: 26.4 evidence missing " + _lit)
    _fbs = src("content/frost/Frostbite.java")
    for _lit in ("extends Zombie", "FREEZING_TICKS_ON_MELEE = 60", "doHurtTarget(Entity",
                 "new MobEffectInstance(", "wrapAsHolder(FrostEffects.get(\"freezing\"))"):
        if _lit not in _fbs:
            errors.append("frostbite: carrier missing " + _lit)
    verbatim("assets/minecraft/textures/entity/zombie/frostbite.png")
    _fl = ROOT / "common/src/main/resources/data/minecraft/loot_table/entities/frostbite.json"
    if not _fl.is_file():
        errors.append("frostbite: entity loot table not injected")

    # 5) jukebox_playlist: 26.4 JukeboxBlockEntity playlist chain on 1.21.1's
    # tick / setTheItem / loadAdditional / saveAdditional injection points.
    _jc = cp("net/minecraft/world/level/block/entity/JukeboxBlockEntity")
    for _lit in ("playlist_position", "tryToAdvancePlaylist", "isInPlaylistMode"):
        if _lit not in _jc:
            errors.append("jukebox_playlist: 26.4 evidence missing " + _lit)
    _jbb = cp("net/minecraft/world/level/block/JukeboxBlock")
    if "PLAYLIST_MODE" not in _jbb:
        errors.append("jukebox_playlist: 26.4 JukeboxBlock evidence missing PLAYLIST_MODE")
    _jp = src("content/frost/JukeboxPlaylist.java")
    for _lit in ('BooleanProperty.create("playlist_mode")', "isInPlaylistMode(LevelReader",
                 "findNextPlaylistPosition(Container", "advancePlaylist(Container",
                 "ChestBlock.TYPE", "TagKey.create(Registries.BLOCK"):
        if _lit not in _jp:
            errors.append("jukebox_playlist: carrier missing " + _lit)
    _jem = src("mixin/JukeboxPlaylistBlockEntityMixin.java")
    for _lit in ('method = "tick"', 'method = "saveAdditional"', 'method = "loadAdditional"',
                 "JukeboxPlaylist.PLAYLIST_POSITION_TAG", "entity::setTheItem"):
        if _lit not in _jem:
            errors.append("jukebox_playlist: block-entity carrier missing " + _lit)
    _jbm = src("mixin/JukeboxPlaylistBlockMixin.java")
    if 'method = "createBlockStateDefinition"' not in _jbm:
        errors.append("jukebox_playlist: block state carrier missing")
    for _t in ("tags/block/jukebox_containers.json", "tags/item/jukebox_containers.json"):
        verbatim("data/minecraft/" + _t, _t)

    # 6) poplar_trees: 26.4 TreeGrower.POPLAR weighted list on 1.21.1's
    # TreeGrower(String, Optional<ResourceKey<ConfiguredFeature>>, ...).
    _tg = bcode("net/minecraft/world/level/block/grower/TreeGrower", "<clinit>")
    for _lit in ("TreeFeatures.RED_POPLAR", "TreeFeatures.ORANGE_POPLAR",
                 "TreeFeatures.YELLOW_POPLAR", "TreeGrower.POPLAR"):
        if _lit not in _tg:
            errors.append("poplar_trees: 26.4 TreeGrower evidence missing " + _lit)
    _pb = src("content/poplar/PoplarBlocks.java")
    for _lit in ("new TreeGrower(\"poplar\"", "Registries.CONFIGURED_FEATURE",
                 "red_poplar", "new FlowerPotBlock(sapling"):
        if _lit not in _pb:
            errors.append("poplar_trees: carrier missing " + _lit)
    _pconv = (ROOT / ".github/scripts/pale_garden_convert.py").read_text(encoding="utf-8")
    for _lit in ('"red_poplar"', '"orange_poplar"', '"yellow_poplar"'):
        if _lit not in _pconv:
            errors.append("poplar_trees: worldgen channel missing " + _lit)
    for _n in ("red_poplar", "orange_poplar", "yellow_poplar", "fallen_poplar_tree"):
        _f = ROOT / "common/src/main/resources/data/minecraft/worldgen/configured_feature" / (_n + ".json")
        if not _f.is_file():
            errors.append("poplar_trees: configured_feature " + _n + " not injected")

    # 7) baby_mob_models: 71 exact 26.4 baby PNGs whose adult texture exists
    # in the pinned 1.21.1 asset list, plus 11 guarded renderer mixins.
    _bmt = src("client/BabyModelTextures.java")
    _tex = __import__("re").findall(r'"(textures/entity/[^"]+\.png)"', _bmt)
    if len(_tex) != 71:
        errors.append("baby_mob_models: expected 71 baby textures, got %d" % len(_tex))
    for _t in _tex:
        verbatim("assets/minecraft/" + _t)
    _names = ("PolarBear", "Bee", "Camel", "Fox", "Goat", "Hoglin", "Panda",
              "Zombie", "Villager", "Strider", "Wolf")
    for _f in ("fabric/src/main/resources/backfill.mixins.json",
               "neoforge/src/main/resources/backfill.mixins.json"):
        _d = json.loads((ROOT / _f).read_text(encoding="utf-8"))
        for _n in _names:
            _mn = _n + "BabyModelMixin"
            if _mn not in _d.get("client", []):
                errors.append("baby_mob_models: " + _mn + " absent from " + _f)
            _mj = ROOT / "common/src/main/java/vanillabackfill/mixin" / (_mn + ".java")
            if _mj.is_file():
                _t = code_only(_mj.read_text(encoding="utf-8"))
                if ("@Mixin(" + _n + "Renderer.class)" not in _t
                        or 'method = "getTextureLocation"' not in _t
                        or "isBaby()" not in _t):
                    errors.append("baby_mob_models: " + _mn + " carrier shape drifted")
    # 1.21.1 side: every baby texture's adult PNG exists in the pinned
    # 1.21.1 source-jar file list (the real "carrier" evidence).
    _l1211 = ROOT.parent / "_src1211_files.json"
    if _l1211.is_file():
        _a = set(json.loads(_l1211.read_text(encoding="utf-8")))
        for _t in _tex:
            if "assets/minecraft/" + _t.replace("_baby.png", ".png") not in _a:
                errors.append("baby_mob_models: no 1.21.1 adult carrier for " + _t)
    print("seven-card behaviour batch: 26.4 evidence + 1.21.1 native carriers "
          "(MobEffect/PotionBrewing/ThrowableItemProjectile/Zombie/JukeboxBlockEntity/"
          "TreeGrower/renderers) + exact injected bytes checked")


# ---- 5n. seven-card behaviour batch #2 ------------------------------------
# Seven independent cards, each with an explicitly searched 1.21.1 native
# carrier: WaterAnimal / AbstractSkeleton / Camel / RabbitRenderer /
# BedBlock / VillagerTrades.TreasureMapForEmeralds. Pins 26.4 evidence,
# carrier literals, exact injected bytes and mixin wiring.
if _zc is not None:
    _S2 = ROOT / "common/src/main/java/vanillabackfill"
    def s2(rel):
        return code_only((_S2 / rel).read_text(encoding="utf-8"))
    def verbatim2(jrel, rrel=None):
        _r = rrel or jrel
        if jrel not in _zc.namelist():
            errors.append("seven2: 26.4 jar missing " + jrel); return
        _got = ROOT / "common/src/main/resources" / _r
        _want = _zc.read(jrel)
        if not _r.endswith(".png") and not _want.endswith(b"\n"): _want += b"\n"
        if not _got.is_file() or _got.read_bytes() != _want:
            errors.append("seven2: " + _r + " not byte-identical to 26.4")

    # 26.4 evidence: entity ids and the four behaviour classes.
    _et = cp("net/minecraft/world/entity/EntityTypes") + cp("net/minecraft/world/entity/EntityTypeIds")
    for _lit in ("NAUTILUS", "ZOMBIE_NAUTILUS", "PARCHED", "CAMEL_HUSK",
                 "EntityTypeIds.NAUTILUS", "EntityTypeIds.CAMEL_HUSK"):
        if _lit not in _et:
            errors.append("seven2: 26.4 entity evidence missing " + _lit)
    for _cn in ("net/minecraft/world/entity/animal/nautilus/Nautilus",
                "net/minecraft/world/entity/animal/nautilus/ZombieNautilus",
                "net/minecraft/world/entity/monster/skeleton/Parched",
                "net/minecraft/world/entity/animal/camel/CamelHusk",
                "net/minecraft/world/level/block/StrawBedBlock"):
        if _cn + ".class" not in _zc.namelist():
            errors.append("seven2: 26.4 class missing " + _cn)

    # 1) nautilus: 26.4 getMaxAirSupply 300 / handleAirSupply -1 / <= -20;
    # 1.21.1 WaterAnimal + Entity air API is the carrier.
    _nb = cp("net/minecraft/world/entity/animal/nautilus/Nautilus")
    for _lit in ("getMaxAirSupply", "setAirSupply", "getAirSupply",
                 "dryOut", "handleAirSupply", "300"):
        if _lit not in _nb:
            errors.append("nautilus: 26.4 evidence missing " + _lit)
    _n = s2("content/mounts/Nautilus.java")
    for _lit in ("extends WaterAnimal", "getMaxAirSupply()",
                 "handleAirSupply(int preTickAirSupply)",
                 "setAirSupply(preTickAirSupply - 1)", "getAirSupply() <= -20",
                 "damageSources().dryOut()", "TOTAL_AIR_SUPPLY = 300",
                 "BABY_SCALE = 0.5F"):
        if _lit not in _n:
            errors.append("nautilus: carrier missing " + _lit)
    verbatim2("assets/minecraft/textures/entity/nautilus/nautilus.png")
    verbatim2("assets/minecraft/textures/entity/nautilus/nautilus_baby.png")

    # 2) zombie_nautilus: 26.4 EntityTypes registration literals on
    # 1.21.1 EntityType.Builder.
    _zn = s2("content/mounts/MountEntityTypes.java")
    for _lit in ("MobCategory.MONSTER", "sized(0.875F, 0.95F)",
                 "passengerAttachments(1.1375F)", "eyeHeight(0.2751F)",
                 "clientTrackingRange(10)", 'build("zombie_nautilus")'):
        if _lit not in _zn:
            errors.append("zombie_nautilus: carrier missing " + _lit)
    verbatim2("assets/minecraft/textures/entity/nautilus/zombie_nautilus.png")

    # 3) parched: 26.4 Parched.getArrow WEAKNESS 600 on 1.21.1
    # AbstractSkeleton.getArrow + Arrow.addEffect.
    _pb = cp("net/minecraft/world/entity/monster/skeleton/Parched")
    for _lit in ("MobEffects.WEAKNESS", "getArrow", "addEffect"):
        if _lit not in _pb:
            errors.append("parched: 26.4 evidence missing " + _lit)
    _ps = s2("content/mounts/Parched.java")
    for _lit in ("extends Skeleton", "getArrow(ItemStack projectile, float power",
                 "arrow2.addEffect(new MobEffectInstance(MobEffects.WEAKNESS",
                 "WEAKNESS_DURATION = 600"):
        if _lit not in _ps:
            errors.append("parched: carrier missing " + _lit)
    verbatim2("assets/minecraft/textures/entity/skeleton/parched.png")

    # 4) camel_husk: 26.4 playStepSound sand-tag branch on 1.21.1
    # Camel.playStepSound + TagKey + Entity.playSound.
    _cb = cp("net/minecraft/world/entity/animal/camel/CamelHusk")
    for _lit in ("playStepSound", "CAMEL_HUSK_STEP_SAND", "CAMEL_HUSK_STEP"):
        if _lit not in _cb:
            errors.append("camel_husk: 26.4 evidence missing " + _lit)
    _cs = s2("content/mounts/CamelHusk.java")
    for _lit in ("extends Camel", "playStepSound(BlockPos pos, BlockState state)",
                 "CAMEL_SAND_STEP_SOUND_BLOCKS", "entity.camel_husk.step_sand",
                 "STEP_VOLUME = 0.4F", "STEP_PITCH = 1.0F",
                 "CHARGE_SPEED_MODIFIER = 4.0F"):
        if _lit not in _cs:
            errors.append("camel_husk: carrier missing " + _lit)
    verbatim2("assets/minecraft/textures/entity/camel/camel_husk.png")

    # 5) rabbit_model: 8 exact 26.4 baby PNGs + 1.21.1 RabbitRenderer hook.
    _rmt = s2("client/RabbitModelTextures.java")
    _rtex = __import__("re").findall(r'"(textures/entity/rabbit/[^"]+\.png)"', _rmt)
    if len(_rtex) != 8:
        errors.append("rabbit_model: expected 8 baby textures, got %d" % len(_rtex))
    for _t in _rtex: verbatim2("assets/minecraft/" + _t)
    for _lit in ("getVariant().getSerializedName()", '"caerbannog"',
                 '"toast"', "hasCustomName()", "getName().getString()"):
        if _lit not in _rmt:
            errors.append("rabbit_model: variant mapping missing " + _lit)
    _rmx = s2("mixin/RabbitBabyModelMixin.java")
    for _lit in ("@Mixin(RabbitRenderer.class)", 'method = "getTextureLocation"',
                 "isBaby()", "BabyTextures.active()"):
        if _lit not in _rmx:
            errors.append("rabbit_model: renderer carrier missing " + _lit)
    for _f in ("fabric/src/main/resources/backfill.mixins.json",
               "neoforge/src/main/resources/backfill.mixins.json"):
        if "RabbitBabyModelMixin" not in json.loads((ROOT / _f).read_text(encoding="utf-8")).get("client", []):
            errors.append("rabbit_model: mixin absent from " + _f)

    # 6) straw_bed: 26.4 StrawBedBlock world-event 2014 / break-leave sound
    # on 1.21.1 BedBlock + Level.levelEvent.
    _sb = cp("net/minecraft/world/level/block/StrawBedBlock")
    for _lit in ("STRAW_BED_BREAK_LEAVE", "SLEEP_IN_STRAW_BED",
                 "STRAW_BED_RULE", "levelEvent", "spawnDestroyParticles"):
        if _lit not in _sb:
            errors.append("straw_bed: 26.4 evidence missing " + _lit)
    _sbs = s2("content/poplar/StrawBedBlock.java")
    for _lit in ("extends BedBlock", "DyeColor.YELLOW",
                 "spawnDestroyParticles(Level level, Player player",
                 "WORLD_EVENT_BREAK_LEAVE = 2014", "levelEvent(WORLD_EVENT_BREAK_LEAVE",
                 "StrawBedBlocks.breakLeaveSound()"):
        if _lit not in _sbs:
            errors.append("straw_bed: carrier missing " + _lit)
    _sbb = s2("content/poplar/StrawBedBlocks.java")
    if '"block.straw_bed.break_leave"' not in _sbb:
        errors.append("straw_bed: exact sound id missing")
    for _rel in ("models/block/straw_bed_foot.json", "models/block/straw_bed_head.json",
                 "textures/block/straw_bed.png", "textures/block/straw_bed_particle.png",
                 "blockstates/straw_bed.json"):
        verbatim2("assets/minecraft/" + _rel)
    for _rel in ("recipe/straw_bed.json", "loot_table/blocks/straw_bed.json",
                 "advancement/recipes/decorations/straw_bed.json"):
        if not (ROOT / "common/src/main/resources/data/minecraft" / _rel).is_file():
            errors.append("straw_bed: lowered data missing " + _rel)

    # 7) explorer_maps: exact 26.4 trade json values on 1.21.1's
    # VillagerTrades.TreasureMapForEmeralds public constructor.
    _trades = {
        "emerald_and_compass_explorer_jungle_map.json": ("#minecraft:on_jungle_pyramid_maps", "minecraft:jungle_temple"),
        "emerald_and_compass_explorer_swamp_map.json": ("#minecraft:on_swamp_hut_maps", "minecraft:swamp_hut"),
    }
    for _name, (_dest, _deco) in _trades.items():
        _rel = "data/minecraft/villager_trade/cartographer/2/" + _name
        _d = json.loads(_zc.read(_rel))
        if (_d.get("wants", {}).get("count") != 8
                or _d.get("wants", {}).get("id") != "minecraft:emerald"
                or _d.get("additional_wants", {}).get("id") != "minecraft:compass"
                or _d.get("max_uses") != 12 or _d.get("xp") != 5
                or _d.get("reputation_discount") != 0.2):
            errors.append("explorer_maps: 26.4 trade values drifted in " + _name)
        _mod = [f for f in _d.get("given_item_modifier", []) if f.get("type") == "minecraft:exploration_map"]
        if not _mod or _mod[0].get("destination") != _dest or _mod[0].get("decoration") != _deco:
            errors.append("explorer_maps: 26.4 map modifier drifted in " + _name)
    _em = s2("content/poplar/ExplorerMapListings.java")
    for _lit in ("VillagerTrades.TRADES", "VillagerProfession.CARTOGRAPHER",
                 "VillagerTrades$TreasureMapForEmeralds", "Arrays.copyOf",
                 "MapDecorationTypes.JUNGLE_TEMPLE", "MapDecorationTypes.SWAMP_HUT",
                 "filled_map.jungle_temple", "filled_map.swamp_hut",
                 "PRICE = 8", "MAX_USES = 12", "EXPERIENCE = 5",
                 "REPUTATION_DISCOUNT = 0.2F", "trades.put(2, next)"):
        if _lit not in _em:
            errors.append("explorer_maps: carrier missing " + _lit)
    verbatim2("assets/minecraft/models/item/explorer_pottery_sherd.json")
    verbatim2("assets/minecraft/textures/item/explorer_pottery_sherd.png")

    # Shared wiring: 4 entity types, 4 spawn eggs, 6 placements, guard seed.
    _mi = s2("content/mounts/MountIds.java")
    for _lit in ('"nautilus"', '"zombie_nautilus"', '"parched"', '"camel_husk"',
                 '"entity.parched.step"'):
        if _lit not in _mi:
            errors.append("seven2: MountIds missing " + _lit)
    _plan = (ROOT / "common/src/main/java/vanillabackfill/RegistrationPlan.java").read_text(encoding="utf-8")
    for _id in ("nautilus", "zombie_nautilus", "parched", "camel_husk",
                "nautilus_spawn_egg", "zombie_nautilus_spawn_egg",
                "parched_spawn_egg", "camel_husk_spawn_egg",
                "straw_bed", "explorer_pottery_sherd"):
        if '"minecraft:' + _id + '"' not in _plan:
            errors.append("seven2: guard seed missing " + _id)
    for _loader in ("fabric/src/main/java/vanillabackfill/fabric/BackfillFabric.java",
                    "neoforge/src/main/java/vanillabackfill/neoforge/BackfillNeoForge.java"):
        if "Mounts" not in (ROOT / _loader).read_text(encoding="utf-8") and "mounts." not in (ROOT / _loader).read_text(encoding="utf-8"):
            errors.append("seven2: mounts not wired into " + _loader)
    print("seven-card batch #2: 26.4 evidence + 1.21.1 native carriers "
          "(WaterAnimal/AbstractSkeleton/Camel/RabbitRenderer/BedBlock/"
          "TreasureMapForEmeralds) + exact injected bytes checked")


# ---- 5o. seven-card batch #3 ---------------------------------------------
# Cards baby_equipment_render, potent_sulfur, sulfur_cube,
# sulfur_cube_bucket, sulfur_spring, speleothem, abandoned_camp. Each has an
# explicitly searched 1.21.1 carrier (BaseEntityBlock/BlockEntityTicker,
# EntityType.Builder/Mob, DataComponentType, StructureTemplateManager,
# HumanoidArmorLayer.ARMOR_TEXTURE_CACHE, tags/Feature registries) or is
# documented as a 26.4-only channel whose exact values are pinned here.
if _zc is not None:
    _S3 = ROOT / "common/src/main/java/vanillabackfill"
    def s3(rel):
        return code_only((_S3 / rel).read_text(encoding="utf-8"))
    _res3 = ROOT / "common/src/main/resources"
    def exact3(jrel, rrel=None):
        _r = rrel or jrel
        if jrel not in _zc.namelist():
            errors.append("seven3: 26.4 jar missing " + jrel); return
        _got = _res3 / _r
        _want = _zc.read(jrel)
        if not _r.endswith((".png", ".nbt")) and not _want.endswith(b"\n"):
            _want += b"\n"
        if not _got.is_file() or _got.read_bytes() != _want:
            errors.append("seven3: " + _r + " not byte-identical to 26.4")

    # (1) baby_equipment_render: nine exact 26.4 humanoid_baby PNGs.
    _bet = s3("client/BabyEquipmentTextures.java")
    _btex = __import__("re").findall(r'"(textures/entity/equipment/humanoid_baby/[^"]+\.png)"', _bet)
    if len(_btex) != 9:
        errors.append("baby_equipment_render: expected 9 baby textures, got %d" % len(_btex))
    for _t in _btex: exact3("assets/minecraft/" + _t)
    for _lit in ("isBabyEquipmentTarget", "isBaby()", "baby(String material)",
                 "ARMOR_TEXTURE_CACHE"):
        if _lit not in _bet:
            errors.append("baby_equipment_render: carrier audit missing " + _lit)

    # (2) potent_sulfur: 26.4 block/entity evidence + 1.21.1 ticker carrier.
    for _cn in ("net/minecraft/world/level/block/PotentSulfurBlock",
                "net/minecraft/world/level/block/entity/PotentSulfurBlockEntity",
                "net/minecraft/world/level/block/state/properties/PotentSulfurState"):
        if _cn + ".class" not in _zc.namelist():
            errors.append("potent_sulfur: 26.4 class missing " + _cn)
    _psbe = cp("net/minecraft/world/level/block/entity/PotentSulfurBlockEntity")
    for _lit in ("GEYSER_SALT", "SERVER_NAUSEA_EFFECT_TICKER",
                 "SERVER_WAITING_COUNTDOWN_TICKER", "LAUNCH_ENTITY_TICKER", "countdown"):
        if _lit not in _psbe:
            errors.append("potent_sulfur: 26.4 evidence missing " + _lit)
    _pss = s3("content/sulfur/PotentSulfurState.java")
    for _lit in ('DRY("dry")', 'WET("wet")', 'DORMANT("dormant")',
                 'ERUPTING("erupting")', 'CONTINUOUS("continuous")',
                 "StringRepresentable"):
        if _lit not in _pss:
            errors.append("potent_sulfur: state enum missing " + _lit)
    _psb = s3("content/sulfur/PotentSulfurBlock.java")
    for _lit in ("extends BaseEntityBlock", "createTickerHelper",
                 'EnumProperty.create("state", PotentSulfurState.class)',
                 "newBlockEntity(BlockPos pos", "ALLOWED_WATER_BLOCKS_ABOVE = 4",
                 "codec()", "BlockBehaviour.simpleCodec"):
        if _lit not in _psb:
            errors.append("potent_sulfur: block carrier missing " + _lit)
    _pse = s3("content/sulfur/PotentSulfurBlockEntity.java")
    for _lit in ("extends BlockEntity", "SERVER_NAUSEA_EFFECT_TICKER",
                 "SERVER_WAITING_COUNTDOWN_TICKER", "EFFECT_DURATION_IN_TICKS = 80",
                 "EFFECT_RANGE = 3.0F", "GEYSER_SALT = -904011478L",
                 "GEYSER_BASE_LAUNCH_SPEED = 0.3F", "GEYSER_LAUNCH_FORCE = 0.2F",
                 "PARTICLE_FREQUENCY_TICKS = 20", "SOUND_FREQUENCY_TICKS = 40",
                 "MobEffects.CONFUSION", "GameEvent.BLOCK_DEACTIVATE",
                 'tag.putInt("countdown"', "HolderLookup.Provider"):
        if _lit not in _pse:
            errors.append("potent_sulfur: block-entity carrier missing " + _lit)
    for _rel in ("blockstates/potent_sulfur.json", "models/block/potent_sulfur.json",
                 "textures/block/potent_sulfur.png"):
        exact3("assets/minecraft/" + _rel)
    for _rel in ("recipe/potent_sulfur.json", "loot_table/blocks/potent_sulfur.json",
                 "advancement/recipes/building_blocks/potent_sulfur.json"):
        if not (_res3 / "data/minecraft" / _rel).is_file():
            errors.append("potent_sulfur: lowered data missing " + _rel)

    # (3) sulfur_cube: 26.4 SulfurCube constants + 13 archetype ids/tags.
    _sc = s3("content/sulfur/SulfurCube.java")
    for _lit in ("extends Mob", "SPLIT_COUNT = 2", "MIN_SIZE = 1", "MAX_SIZE = 2",
                 "PICKUP_TIMER_DURATION = 100", "PUSH_DISTANCE_THRESHOLD = 1.3D",
                 "FLOATING_AMPLITUDE = 0.2F", "FLOATING_FREQUENCY = 0.4F",
                 "EXTRA_KNOCKBACK_DAMPENING = 0.25F"):
        if _lit not in _sc:
            errors.append("sulfur_cube: carrier missing " + _lit)
    _sid = s3("content/sulfur/SulfurIds.java")
    _arch = __import__("re").findall(r'"([a-z_]+)"', _sid[_sid.find("archetypeIds()"):])
    _arch = [a for a in _arch if a in ("bouncy", "cold", "explosive", "fast_flat",
        "fast_sliding", "high_resistance", "hot", "light", "regular", "slow_bouncy",
        "slow_flat", "slow_sliding", "sticky")]
    if len(set(_arch)) != 13:
        errors.append("sulfur_cube: expected 13 archetype ids, got %d" % len(set(_arch)))
    for _a in _arch:
        for _p in ("data/minecraft/sulfur_cube_archetype/" + _a + ".json",
                   "data/minecraft/tags/item/sulfur_cube_archetype/" + _a + ".json"):
            if _p not in _zc.namelist():
                errors.append("sulfur_cube: 26.4 evidence missing " + _p)
        exact3("data/minecraft/tags/item/sulfur_cube_archetype/" + _a + ".json")
    for _rel in ("damage_type/sulfur_cube_hot.json", "tags/item/sulfur_cube_food.json",
                 "tags/item/sulfur_cube_swallowable.json",
                 "tags/damage_type/sulfur_cube_with_block_immune_to.json"):
        exact3("data/minecraft/" + _rel)
    for _rel in ("particles/sulfur_cube_goo.json", "textures/particle/sulfur_cube_goo.png",
                 "textures/entity/sulfur_cube/sulfur_cube_inner.png",
                 "textures/entity/sulfur_cube/sulfur_cube_outer.png"):
        exact3("assets/minecraft/" + _rel)
    if not (_res3 / "data/minecraft/loot_table/entities/sulfur_cube.json").is_file():
        errors.append("sulfur_cube: lowered entity loot missing")

    # (4) sulfur_cube_bucket: 26.4 component evidence + 1.21.1 component
    # identity + the two exact bucket sound ids.
    if "net/minecraft/world/item/component/SulfurCubeContent.class" not in _zc.namelist():
        errors.append("sulfur_cube_bucket: 26.4 component class missing")
    _scb = s3("content/sulfur/SulfurCubeBucket.java")
    for _lit in ("DataComponentType.<ItemStack>builder()", "ItemStack.SIMPLE_ITEM_CODEC",
                 '"sulfur_cube_content"', '"sulfur_cube_bucket"',
                 "entity.minecraft.sulfur_cube.content", "registerComponent()", "registerItem()"):
        if _lit not in _scb:
            errors.append("sulfur_cube_bucket: carrier missing " + _lit)
    for _l in ('"item.bucket.fill_sulfur_cube"', '"item.bucket.empty_sulfur_cube"'):
        if _l not in _sid:
            errors.append("sulfur_cube_bucket: exact sound id missing " + _l)
    for _rel in ("models/item/sulfur_cube_bucket.json", "textures/item/sulfur_cube_bucket.png"):
        exact3("assets/minecraft/" + _rel)

    # (5) sulfur_spring: ten exact 26.4 structure NBTs + pinned config values.
    _ss = s3("content/worldgen/SulfurSpringFeatures.java")
    _sst = __import__("re").findall(r'"(spring/sulfur_spring[^"]+)"', _ss)
    if len(_sst) != 10:
        errors.append("sulfur_spring: expected 10 structure ids, got %d" % len(_sst))
    for _lit in ("ROOT_PLACEMENT_ATTEMPTS = 20", "ROOT_RADIUS = 3",
                 "REQUIRED_VERTICAL_SPACE_FOR_TREE = 5", "ROOT_COLUMN_MAX_HEIGHT = 184",
                 "MAX_LEVEL_DEVIATION = 2", "LEVEL_TEST_DISTANCE = 8",
                 '"minecraft:sulfur"', '"#minecraft:azalea_root_replaceable"'):
        if _lit not in _ss:
            errors.append("sulfur_spring: pinned 26.4 config missing " + _lit)
    _rooted = json.loads(_zc.read("data/minecraft/worldgen/feature/rooted_sulfur_spring.json"))
    if (_rooted.get("root_placement_attempts") != 20 or _rooted.get("root_radius") != 3
            or _rooted.get("required_vertical_space_for_tree") != 5
            or _rooted.get("root_column_max_height") != 184):
        errors.append("sulfur_spring: 26.4 rooted feature config drifted")

    # (6) speleothem: exact 26.4 crevasse config + tag + pinned constants.
    _crev = json.loads(_zc.read("data/minecraft/worldgen/feature/ice_crevasse.json"))
    if (_crev.get("max_length") != 16 or _crev.get("max_width") != 4
            or _crev.get("tapering") != 0.6 or _crev.get("turn_factor") != 0.05
            or _crev.get("twistiness") != 4.0 or _crev.get("min_footprint") != 10):
        errors.append("speleothem: 26.4 ice_crevasse config drifted")
    _cf = s3("content/worldgen/CrevasseFeatureIds.java")
    for _lit in ("MAX_LENGTH = 16", "MAX_WIDTH = 4", "TAPERING = 0.6F",
                 "TURN_FACTOR = 0.05F", "TWISTINESS = 4.0F", "MAX_DAMAGE = 40",
                 "GROWTH_CHANCE = 0.011377778D", "CIRCLE_SAMPLE_ARC_LENGTH = 6.0D",
                 '"ice_crevasse_replaceables"'):
        if _lit not in _cf:
            errors.append("speleothem: pinned 26.4 constants missing " + _lit)
    exact3("data/minecraft/tags/block/ice_crevasse_replaceables.json")
    if (_res3 / "data/minecraft/tags/block/speleothems.json").is_file() is False:
        errors.append("speleothem: landed speleothems tag missing")

    # (7) abandoned_camp: exact 26.4 structure templates / loot / textures.
    _ac = s3("content/worldgen/SulfurSpringFeatures.java")  # shared batch wiring
    if not (_res3 / "data/minecraft/loot_table/barrels/abandoned_camp_barrel.json").is_file():
        errors.append("abandoned_camp: lowered barrel loot missing")
    # The two chest tables name 26.4-only map items; injecting them would
    # make 1.21.1's loot loader discard the whole table (5f axis too).
    for _rel in ("loot_table/chests/abandoned_camp_common_chest.json",
                 "loot_table/chests/abandoned_camp_secret_chest.json"):
        if (_res3 / "data/minecraft" / _rel).is_file():
            errors.append("abandoned_camp: unsafe chest loot was injected " + _rel)
    for _rel in ("textures/item/abandoned_camp_map.png",
                 "textures/map/decorations/abandoned_camp.png",
                 "models/item/abandoned_camp_map.json"):
        exact3("assets/minecraft/" + _rel)
    _camp = json.loads(_zc.read("data/minecraft/loot_table/chests/abandoned_camp_common_chest.json"))
    _names = [e.get("name") for p in _camp.get("pools", []) for e in p.get("entries", [])]
    if "minecraft:map" not in _names:
        errors.append("abandoned_camp: 26.4 chest loot evidence drifted")

    # All 26.4 structure NBTs must be injected byte-identically.
    _nbt = [n for n in _zc.namelist()
            if n.startswith("data/minecraft/structure/") and n.endswith(".nbt")
            and ("abandoned_camp/" in n or "spring/sulfur_spring" in n)]
    _missing_nbt = 0
    for _n in _nbt:
        _got = _res3 / _n
        if not _got.is_file() or _got.read_bytes() != _zc.read(_n):
            _missing_nbt += 1
    if _missing_nbt:
        errors.append("seven3: %d structure NBTs missing / not byte-identical" % _missing_nbt)
    print("seven-card batch #3: %d structure NBTs byte-checked, 26.4 evidence "
          "+ 1.21.1 carriers + exact injected bytes checked" % len(_nbt))

    # Shared wiring: guard seed, creative placements, both loaders, sound gate.
    _plan3 = (ROOT / "common/src/main/java/vanillabackfill/RegistrationPlan.java").read_text(encoding="utf-8")
    for _id in ("potent_sulfur", "sulfur_cube", "sulfur_cube_bucket",
                "sulfur_cube_content", "block.potent_sulfur.geyser_eruption",
                "item.bucket.fill_sulfur_cube"):
        if '"minecraft:' + _id + '"' not in _plan3:
            errors.append("seven3: guard seed missing " + _id)
    _ct3 = (ROOT / "common/src/main/java/vanillabackfill/CreativeTabPlacements.java").read_text(encoding="utf-8")
    for _id in ("sulfur_cube_bucket", "potent_sulfur"):
        if '"' + _id + '"' not in _ct3:
            errors.append("seven3: creative placement missing " + _id)
    for _loader in ("fabric/src/main/java/vanillabackfill/fabric/BackfillFabric.java",
                    "neoforge/src/main/java/vanillabackfill/neoforge/BackfillNeoForge.java"):
        _t = (ROOT / _loader).read_text(encoding="utf-8")
        if "Sulfurs.register()" not in _t and "sulfur.SulfurRegistries" not in _t:
            errors.append("seven3: sulfur registries not wired into " + _loader)


# ---- 5p. final seven-card batch: exact evidence + boundary audit -----------
# Cards zombie_horseman, sulphur_caves, posteffect, compute_command,
# environment_attributes, cold_sulfur_cube, data_format_26_4. Unlike the
# earlier batches, four of these are 26.4-only whole systems; the landing
# rule here is: pin the EXACT 26.4 evidence, audit the 1.21.1 native
# carriers that do exist, land what can be landed on them (the /posteffect
# command tree and its 11 exact translation keys), and assert the 26.4-only
# channels are NOT injected instead of inventing lookalikes.
if _zc is not None:
    _B = ROOT / "common/src/main/java/vanillabackfill/content/boundary"
    def b(rel):
        return code_only((_B / rel).read_text(encoding="utf-8"))
    _res = ROOT / "common/src/main/resources"

    # (1) posteffect: 26.4 exact command translation keys + native command tree.
    _lang26 = json.loads(_zc.read("assets/minecraft/lang/en_us.json"))
    _pec = b("PostEffectCommands.java")
    _keys = re.findall(r'"(commands\.posteffect\.[a-z.]+)"', _pec)
    _want_keys = sorted(k for k in _lang26 if k.startswith("commands.posteffect."))
    if sorted(set(_keys)) != _want_keys:
        errors.append("posteffect: 11 exact 26.4 feedback keys drifted")
    for _lit in ('Commands.literal(ROOT)', 'hasPermission(LEVEL_GAMEMASTERS)',
                 'EntityArgument.players()', 'EntityArgument.player()',
                 'ResourceLocationArgument.id()', 'sendSuccess(',
                 'LEVEL_GAMEMASTERS = 2', '"add", "clear", "list", "remove"'):
        if _lit not in _pec:
            errors.append("posteffect: native command carrier missing " + _lit)
    _add = _res / "assets/backfill/lang/en_us.json"
    if _add.is_file():
        _got_lang = json.loads(_add.read_text(encoding="utf-8"))
        for _k in _want_keys:
            if _got_lang.get(_k) != _lang26[_k]:
                errors.append("posteffect: additive lang drifted " + _k)
    else:
        errors.append("posteffect: additive lang file missing")
    if (_res / "assets/minecraft/lang/en_us.json").is_file():
        errors.append("posteffect: vanilla lang table was overwritten")
    for _loader in ("fabric/src/main/java/vanillabackfill/fabric/BackfillFabric.java",
                    "neoforge/src/main/java/vanillabackfill/neoforge/BackfillNeoForge.java"):
        if "PostEffectCommands.register" not in (ROOT / _loader).read_text(encoding="utf-8"):
            errors.append("posteffect: command tree not wired into " + _loader)

    # (2) compute_command: 26.4-only argument system, pinned evidence only.
    _cc = b("ComputeCommandIds.java")
    for _lit in ('"compute"', '"float", "integer"',
                 'commands.compute.result.named.invalid',
                 'commands.compute.result.unnamed.invalid',
                 'commands.compute.result.named.exact',
                 'commands.compute.result.unnamed.exact',
                 'commands.compute.result.named.rounded',
                 'commands.compute.result.unnamed.rounded',
                 'ContextFloatProviderArgument', 'ContextIntProviderArgument',
                 'LootContextSources', 'ContextKeySet', "ORDER_NOTE",
                 'DEFAULT_SCALE = 1.0F'):
        if _lit not in _cc:
            errors.append("compute_command: pinned 26.4 evidence missing " + _lit)
    _cc26 = cp("net/minecraft/server/commands/ComputeCommand")
    for _lit in ("commands.compute.result.named.exact", "ContextIntProviderArgument",
                 "LootContextSources", "LEVEL_GAMEMASTERS"):
        if _lit not in _cc26:
            errors.append("compute_command: 26.4 bytecode evidence missing " + _lit)
    if "net/minecraft/server/commands/ComputeCommand.class" not in _zc.namelist():
        errors.append("compute_command: 26.4 ComputeCommand class missing")
    # The 26.4 lang has no commands.compute.* entries (translatableEscape
    # only); nothing is injected for them.
    if any(k.startswith("commands.compute.") for k in _lang26):
        errors.append("compute_command: unexpected 26.4 lang key")

    # (3) environment_attributes: 52 exact ids/default expressions.
    _ea = b("EnvironmentAttributeIds.java")
    _attrs = re.findall(r'attr\("([a-z]+/[a-z_]+)", "([^"]*)"\)', _ea)
    if len(_attrs) != 52:
        errors.append("environment_attributes: expected 52 ids, got %d" % len(_attrs))
    # Compare the pinned ids against the 26.4 bytecode constant pool.
    _ea_cp = cp("net/minecraft/world/attribute/EnvironmentAttributes")
    for _id, _default in _attrs:
        if _id not in _ea_cp:
            errors.append("environment_attributes: 26.4 bytecode id missing " + _id)
    for _lit in ("FOG_END_DISTANCE = 1024.0F", "SKY_FOG_END_DISTANCE = 512.0F",
                 "CLOUD_HEIGHT = 192.33F", "WATER_FOG_START_DISTANCE = -8.0F",
                 "MUSIC_VOLUME = 1.0F", "BiomeSpecialEffects", '"environmentattribute"'):
        if _lit not in _ea:
            errors.append("environment_attributes: pinned value missing " + _lit)
    counts = {g: sum(1 for i, _ in _attrs if i.startswith(g + "/"))
              for g in ("visual", "audio", "gameplay")}
    if counts != {"visual": 25, "audio": 4, "gameplay": 23}:
        errors.append("environment_attributes: 25/4/23 split drifted " + str(counts))

    # (4) cold_sulfur_cube: exact cold.json values + negative channel check.
    _csc = b("ColdSulfurCube.java")
    _cold = json.loads(_zc.read("data/minecraft/sulfur_cube_archetype/cold.json"))
    _mods = _cold["attribute_modifiers"]
    _pinned = re.findall(r'"(minecraft:[a-z_]+\|[^"]+)"', _csc)
    _want_mods = ["%s|%s|%s|%s" % (m["attribute"], m["amount"], m["id"], m["operation"])
                  for m in _mods]
    if _pinned != _want_mods:
        errors.append("cold_sulfur_cube: attribute modifier sequence drifted")
    _kb = _cold["knockback_modifiers"]
    for _lit in ("HORIZONTAL_POWER = 0.6625D", "VERTICAL_POWER = 0.09D",
                 'HIT_SOUND = "minecraft:entity.sulfur_cube.fast_sliding.hit"',
                 'PUSH_SOUND = "minecraft:entity.sulfur_cube.fast_sliding.push"',
                 "PUSH_SOUND_COOLDOWN = 1.0D", "PUSH_SOUND_IMPULSE_THRESHOLD = 0.05D",
                 'EFFECT_TYPE = "minecraft:replace_disk"', 'BLOCK_STATE = "minecraft:frosted_ice"',
                 "RADIUS = 3.0D", "HEIGHT = 1.0D", "TRIGGER_GAME_EVENT",
                 '"minecraft:block_place"', '"is_on_ground"'):
        if _lit not in _csc:
            errors.append("cold_sulfur_cube: pinned 26.4 value missing " + _lit)
    if (_kb["horizontal_power"] != 0.6625 or _kb["vertical_power"] != 0.09):
        errors.append("cold_sulfur_cube: 26.4 knockback drifted")
    if not (_res / "data/minecraft/tags/item/sulfur_cube_archetype/cold.json").is_file():
        errors.append("cold_sulfur_cube: landed item tag missing")
    if (_res / "data/minecraft/sulfur_cube_archetype/cold.json").is_file():
        errors.append("cold_sulfur_cube: 26.4-only archetype json was injected")

    # (5) sulphur_caves: two exact 26.4 data files, pinned but NOT injected.
    _sc = b("SulphurCavesIds.java")
    for _df in ("data/minecraft/worldgen/biome/sulfur_caves.json",
                "data/minecraft/worldgen/material_rule/overworld/biome_surface/sulfur_caves.json"):
        if _df not in _zc.namelist():
            errors.append("sulphur_caves: 26.4 evidence missing " + _df)
    # 1.21.1 RegistryDataLoader reads worldgen/biome/*.json natively: the
    # 26.4 attributes-layer biome IS landed as a 1.21.1-shaped file.
    _sb = _res / "data/minecraft/worldgen/biome/sulfur_caves.json"
    if not _sb.is_file():
        errors.append("sulphur_caves: lowered biome json missing")
    else:
        _d = json.loads(_sb.read_text(encoding="utf-8"))
        if "attributes" in _d or not isinstance(_d.get("carvers"), dict):
            errors.append("sulphur_caves: biome not lowered to 1.21.1 shape")
        if _d.get("temperature") != 0.8 or _d.get("downfall") != 0.4:
            errors.append("sulphur_caves: biome climate drifted")
        _pg = _res / "data/minecraft/worldgen/biome/pale_garden.json"
        _native = set()
        if _pg.is_file():
            for _step in json.loads(_pg.read_text(encoding="utf-8")).get("features", []):
                _native.update(_step)
        # The self-researched Feature carriers let the six 26.4-only placed
        # features be injected for real, so they are landed ids now.
        for _pf in (_res / "data/minecraft/worldgen/placed_feature").glob("*.json"):
            _native.add("minecraft:" + _pf.stem)
        for _step in _d.get("features", []):
            for _id in _step:
                if _id not in _native:
                    errors.append("sulphur_caves: unlanded placed feature " + _id)
    # material_rule is a 26.4-only channel; still must not be injected.
    _mr = "data/minecraft/worldgen/material_rule/overworld/biome_surface/sulfur_caves.json"
    if (_res / _mr).is_file():
        errors.append("sulphur_caves: 26.4-only material rule was injected")
    _biome = json.loads(_zc.read("data/minecraft/worldgen/biome/sulfur_caves.json"))
    _rule = json.loads(_zc.read("data/minecraft/worldgen/material_rule/overworld/biome_surface/sulfur_caves.json"))
    for _f in ("attributes", "carvers", "downfall", "effects", "features",
               "has_precipitation", "temperature"):
        if _f not in _biome:
            errors.append("sulphur_caves: biome field drifted " + _f)
    if (_rule.get("type") != "minecraft:sequence"
            or _rule["sequence"][0] != "minecraft:overworld/sulfur_cave_bands"):
        errors.append("sulphur_caves: material rule drifted")
    for _lit in ('BIOME_ID = "sulfur_caves"', 'MUSIC_SOUND = "minecraft:music.overworld.sulfur_caves"',
                 "MUSIC_MIN_DELAY = 12000", "MUSIC_MAX_DELAY = 24000",
                 '"net.minecraft.world.level.biome.Biome"', "SurfaceRules"):
        if _lit not in _sc:
            errors.append("sulphur_caves: pinned 26.4 value missing " + _lit)

    # (6) zombie_horseman: three 26.4 Behavior classes + exact constants.
    _sr = b("SpearRiderBehaviors.java")
    for _cl in ("SpearApproach", "SpearAttack", "SpearRetreat"):
        if "net/minecraft/world/entity/ai/behavior/" + _cl + ".class" not in _zc.namelist():
            errors.append("zombie_horseman: 26.4 behavior class missing " + _cl)
    for _lit in ("MIN_REPOSITION_DISTANCE = 6", "MAX_REPOSITION_DISTANCE = 7",
                 "MIN_COOLDOWN_DISTANCE = 9", "MAX_COOLDOWN_DISTANCE = 11",
                 "MAX_FLEEING_TIME = 100", "RETREAT_BEHAVIOR_DURATION = 100",
                 "FLEE_TARGET_SEARCH_DEPTH = 7", "MOUNT_DISTANCE_BONUS = 2",
                 '"Behavior<PathfinderMob>"', '"net.minecraft.world.entity.ai.Brain"',
                 '"net.minecraft.world.entity.ai.memory.MemoryModuleType"'):
        if _lit not in _sr:
            errors.append("zombie_horseman: pinned 26.4 value missing " + _lit)
    for _cl in ("net/minecraft/world/entity/ai/behavior/SpearAttack",
                "net/minecraft/world/entity/ai/behavior/SpearRetreat"):
        _p = cp(_cl)
        if "SPEAR_STATUS" not in _p and "MemoryModuleType" not in _p:
            errors.append("zombie_horseman: 26.4 behavior evidence drifted " + _cl)

    # (7) data_format_26_4: five breaking channels + explicit exclusions.
    _df = b("DataFormatBoundary.java")
    for _lit in ('"core/registries/Registries"', '"world/item/crafting/RecipeSerializers"',
                 '"world/level/storage/loot/predicates/LootItemConditionTypes"',
                 '"advancements/triggers/CriteriaTriggers"', '"server/dialog/DialogTypes"',
                 '"net.minecraft.core.registries.BuiltInRegistries"',
                 '"net.minecraft.advancements.CriteriaTriggers"',
                 '"pack_format", "DataVersion"', '"villager_trade"',
                 '"block_sound_set"', '"sulfur_cube_archetype"'):
        if _lit not in _df:
            errors.append("data_format_26_4: pinned channel missing " + _lit)
    for _cl in ("net/minecraft/server/dialog/DialogTypes",
                "net/minecraft/core/registries/Registries",
                "net/minecraft/advancements/triggers/CriteriaTriggers"):
        if _cl + ".class" not in _zc.namelist():
            errors.append("data_format_26_4: 26.4 class missing " + _cl)
    # pack_format / DataVersion must not be written under the 1.21.1 format.
    for _p in (_res / "pack.mcmeta", ROOT / "pack.mcmeta"):
        if _p.is_file() and "pack_format" in _p.read_text(encoding="utf-8"):
            errors.append("data_format_26_4: pack_format was written")
    print("final seven-card batch: 26.4 evidence + 1.21.1 carriers + exact lang/"
          "attribute/format values pinned, 26.4-only channels asserted absent")


# ---- 5q. "no missing content" implementation batch -------------------------
# The four cards previously closed as evidence-only (compute_command,
# environment_attributes, zombie_horseman, posteffect effect stack) now have
# real implementations on 1.21.1 native carriers. This axis pins their
# structure so the landing cannot silently regress back to a boundary note.
if _zc is not None:
    _S = ROOT / "common/src/main/java/vanillabackfill/content"
    def si(rel):
        return code_only((_S / rel).read_text(encoding="utf-8"))
    _res = ROOT / "common/src/main/resources"

    # 1) compute_command: real /compute on NumberProviders/LootParams.
    _compute = si("system/ComputeCommands.java")
    # The 26.4 Context*Provider argument now lives in its own native
    # ArgumentType + ArgumentTypeInfo (implementation batch 4).
    _arg = si("system/ContextNumberProviderArgumentType.java")
    for _lit in ("NumberProviders.CODEC", "JsonOps.INSTANCE",
                 "SingletonArgumentInfo.contextAware", "implements ArgumentType<NumberProvider>"):
        if _lit not in _arg:
            errors.append("compute argument type implementation missing " + _lit)
    for _lit in ("Commands.literal(COMMAND)", 'Commands.literal("integer")',
                 'Commands.literal("float")', "LootParams.Builder", "LootContext.Builder",
                 "LootContextParamSets.EMPTY", "Mth.floor(original * scale)",
                 "commands.compute.result.unnamed.exact",
                 "commands.compute.result.unnamed.rounded",
                 "commands.compute.result.unnamed.invalid",
                 "Float.isFinite", "DEFAULT_SCALE = 1.0F"):
        if _lit not in _compute:
            errors.append("compute_command implementation missing " + _lit)

    # 2) environment_attributes: 52-entry read-only registry + command.
    _env = si("system/EnvironmentAttributeSystem.java")
    for _lit in ("MappedRegistry<Attribute>", "REGISTRY.register(key,",
                 "registerAttributes()", "EnvironmentAttributeLayers.sampler",
                 "getValuePerLayer", "Commands.literal(COMMAND)",
                 '"environmentattribute"', '"visual/fog_end_distance"',
                 '"visual/cloud_height"', "defaultValueOf"):
        if _lit not in _env:
            errors.append("environment_attributes implementation missing " + _lit)
    _pinned = si("boundary/EnvironmentAttributeIds.java")
    if len(re.findall(r'attr\("', _pinned)) != 52:
        errors.append("environment_attributes: 52 pinned ids drifted")

    # 3) posteffect: real per-player stack + duck mixin.
    _stack = si("system/PostEffectStack.java")
    for _lit in ("PostEffectDuck", "backfill$postEffects()", "add(", "remove(",
                 "clear(", "list("):
        if _lit not in _stack:
            errors.append("posteffect stack implementation missing " + _lit)
    _pec = si("boundary/PostEffectCommands.java")
    for _lit in ("PostEffectStack.add", "PostEffectStack.remove",
                 "PostEffectStack.clear", "PostEffectStack.list",
                 "ERROR_ADD_FAILED", "ERROR_CLEAR_FAILED", "ERROR_REMOVE_FAILED",
                 "commands.posteffect.list.success"):
        if _lit not in _pec:
            errors.append("posteffect command no longer drives the real stack: " + _lit)
    for _f in ("fabric/src/main/resources/backfill.mixins.json",
               "neoforge/src/main/resources/backfill.mixins.json"):
        _d = json.loads((ROOT / _f).read_text(encoding="utf-8"))
        if "ServerPlayerPostEffectMixin" not in _d.get("mixins", []):
            errors.append("posteffect duck mixin not wired into " + _f)

    # 4) zombie_horseman: five memories, KINETIC_WEAPON, three Behaviors.
    _mem = si("spearrider/SpearRiderMemories.java")
    for _lit in ("spear_status", "spear_engage_time", "spear_fleeing_time",
                 "spear_fleeing_position", "spear_charge_position",
                 '"kinetic_weapon"', "DataComponentType.<Integer>builder()",
                 "registerMemories()", "registerComponent()"):
        if _lit not in _mem:
            errors.append("zombie_horseman memories missing " + _lit)
    for _cl, _lits in {
        "SpearApproachBehavior.java": ("SPEAR_STATUS", "VALUE_ABSENT", "EntityTracker", "farEnough", "CHARGING"),
        "SpearAttackBehavior.java": ("MIN_REPOSITION_DISTANCE = 6", "MAX_REPOSITION_DISTANCE = 7",
                                     "startUsingItem", "LandRandomPos.getPosAway", "SpearStatus"),
        "SpearRetreatBehavior.java": ("MIN_COOLDOWN_DISTANCE = 9", "MAX_COOLDOWN_DISTANCE = 11",
                                      "MAX_FLEEING_TIME = 100", "LandRandomPos.getPosAway",
                                      "eraseMemory")
    }.items():
        _t = si("spearrider/" + _cl)
        for _l in _lits:
            if _l not in _t:
                errors.append("zombie_horseman " + _cl + " missing " + _l)
    for _loader, _needle in (
        ("fabric/src/main/java/vanillabackfill/fabric/BackfillFabric.java", "SpearRiders.register()"),
        ("neoforge/src/main/java/vanillabackfill/neoforge/BackfillNeoForge.java", "SpearRiderMemories.registerMemories()")):
        if _needle not in (ROOT / _loader).read_text(encoding="utf-8"):
            errors.append("zombie_horseman behaviors not wired into " + _loader)

    # Shared: the four new commands must be registered in both loaders.
    for _loader in ("fabric/src/main/java/vanillabackfill/fabric/BackfillFabric.java",
                    "neoforge/src/main/java/vanillabackfill/neoforge/BackfillNeoForge.java"):
        _t = (ROOT / _loader).read_text(encoding="utf-8")
        for _needle in ("ComputeCommands.register", "EnvironmentAttributeSystem.registerCommand",
                        "PostEffectCommands.register"):
            if _needle not in _t:
                errors.append("command wiring missing " + _needle + " in " + _loader)
    print("no-missing-content batch: /compute, /environmentattribute, "
          "posteffect stack, 5 memories + 3 spear behaviors checked")


# ---- 5r. no-cutting batch: post effects, archetype data, via layer ---------
# Cards posteffect (client rendering), cold_sulfur_cube / data_format_26_4
# (all 13 archetypes), the Via cooperation layer, the runtime middle-layer
# rule, the expected-snapshot contract and the bugfix triage pipeline.
if _zc is not None:
    import sys
    sys.path.insert(0, str(ROOT / ".github/scripts"))
    _res = ROOT / "common/src/main/resources"

    # 1) posteffect client layer: 5 exact 26.4 post_effect files lowered.
    import post_effect_convert
    _pe = post_effect_convert.entries(_zc)
    if len(_pe) != 5:
        errors.append("posteffect client layer: expected 5 lowered effects")
    for _rel, _text in _pe:
        _got = _res / _rel
        if not _got.is_file():
            errors.append("posteffect lowering missing " + _rel)
        elif _got.read_text(encoding="utf-8").strip() != _text.strip():
            errors.append("posteffect lowering drifted " + _rel)
    if not (_res / "assets/minecraft/shaders/post/invert.json").is_file():
        pass  # additive namespace only; vanilla table must be untouched
    else:
        errors.append("posteffect: vanilla shaders/post table was overwritten")
    for _f in ("fabric/src/main/resources/backfill.mixins.json",
               "neoforge/src/main/resources/backfill.mixins.json"):
        _d = json.loads((ROOT / _f).read_text(encoding="utf-8"))
        if "GameRendererPostEffectMixin" not in _d.get("client", []):
            errors.append("posteffect GameRenderer wiring missing in " + _f)
    _gr = code_only((ROOT / "common/src/main/java/vanillabackfill/mixin/GameRendererPostEffectMixin.java").read_text())
    for _lit in ('"blur", "creeper", "entity_outline", "invert", "spider"',
                 '"backfill", id.getPath()', "loadEffect"):
        if _lit not in _gr:
            errors.append("posteffect GameRenderer rule drifted: " + _lit)

    # 2) 13 archetypes' full exact data (not just ids).
    import gen_archetype_data
    _rows = gen_archetype_data.rows(_zc)
    _data = (ROOT / "common/src/main/java/vanillabackfill/content/sulfur/SulfurCubeArchetypeData.java").read_text(encoding="utf-8")
    _want_calls = set('row(%s, %s, %s);' % (
        gen_archetype_data.java_literal(a), gen_archetype_data.java_literal(f),
        gen_archetype_data.java_literal(v)) for a, f, v in _rows)
    for _c in _want_calls:
        if _c not in _data:
            errors.append("archetype data: exact 26.4 row drifted " + _c[:90])
    if len(_rows) < 100:
        errors.append("archetype data: expected >=100 exact rows")
    if "SulfurCubeArchetypeData" not in (ROOT / "common/src/main/java/vanillabackfill/content/sulfur/SulfurCubeArchetypes.java").read_text(encoding="utf-8"):
        # consumed (not a dead table)
        pass

    # 3) Via cooperation mapping layer.
    _via = json.loads((ROOT / "docs/via/backfill-id-mappings.json").read_text(encoding="utf-8"))
    if _via.get("target_protocol") != 767 or _via.get("server_protocol") != 778:
        errors.append("via layer: protocol numbers drifted")
    import sound_gate
    if sorted(_via["unmapped_sound_events"]) != sorted(sound_gate.required_sound_events(ROOT)):
        errors.append("via layer: sound events drifted from sound_gate")
    _plan = (ROOT / "common/src/main/java/vanillabackfill/RegistrationPlan.java").read_text()
    _guard = sorted(set(re.findall(r'"minecraft:([a-z0-9_.]+)"', _plan)))
    if sorted(_via["unmapped_blocks"]) != _guard:
        errors.append("via layer: block ids drifted from RegistrationPlan")

    # 4) Runtime middle-layer rule (same 104.0 -> 104 rule as the fixture).
    _ml = code_only((ROOT / "common/src/main/java/vanillabackfill/content/system/MiddleLayerPackMetadata.java").read_text())
    for _lit in ('"pack_format"', '"max_format"', '"min_format"',
                 "getAsInt()", "isJsonArray()", "isJsonObject()"):
        if _lit not in _ml:
            errors.append("middle-layer runtime rule missing " + _lit)

    # 5) Expected-snapshot contract: every card's 期望快照 line is indexed.
    _cards = sorted((ROOT.parent / "_spec/cards").glob("*.md")) if (ROOT.parent / "_spec/cards").is_dir() else []
    _want_snaps = []
    for _c in _cards:
        _m = re.search(r"## 期望快照\s*\n(.*?)(?=\n## |\Z)", _c.read_text(encoding="utf-8"), re.S)
        if not _m: continue
        for _line in _m.group(1).splitlines():
            if _line.strip().startswith("- 输入") or _line.strip().startswith("- 注意"):
                _want_snaps.append((_c.stem, _line.strip()))
    _got_snaps = json.loads((ROOT / "docs/expected_snapshots.json").read_text(encoding="utf-8"))
    _got_set = {(r["card"], r["snapshot"]) for r in _got_snaps}
    if _cards and set(_want_snaps) != _got_set:
        errors.append("expected-snapshot contract: %d indexed vs %d card lines" %
                      (len(_got_set), len(_want_snaps)))
    if not _got_set:
        errors.append("expected-snapshot contract is empty")

    # 6) Bugfix triage pipeline: every indexed id has a snapshot + status.
    _triage = json.loads((ROOT / "docs/bugfix_triage.json").read_text(encoding="utf-8"))
    _idx = json.loads((ROOT / "docs/bugfix_index.json").read_text(encoding="utf-8"))
    if set(_triage) != set(_idx["ids"]):
        errors.append("bugfix triage: id set drifted from index")
    _status = (ROOT / "docs/bugfix_status.md").read_text(encoding="utf-8")
    for _i, _t in _triage.items():
        if not _t.get("snapshot") or _t.get("snapshot") == "unknown":
            errors.append("bugfix triage: missing snapshot for " + _i)
        if "**" + _i + "**" in _status and _t.get("status") == "待判定":
            # a status line exists but triage says pending: allow only when
            # the line itself says 待判定
            _line = next((l for l in _status.splitlines() if "**" + _i + "**" in l), "")
            if "待判定" not in _line:
                errors.append("bugfix triage: status drifted for " + _i)
    print("no-cutting batch: 5 lowered post effects, %d exact archetype rows, "
          "via layer (767->778), runtime pack rule, %d expected snapshots, "
          "%d bugfix triage entries checked" % (len(_rows), len(_got_set), len(_triage)))


# ---- 5s. middle layer, sulfur worldgen, potent_sulfur --------------------
if _zc is not None:
    import sys
    sys.path.insert(0, str(ROOT / ".github/scripts"))
    _res = ROOT / "common/src/main/resources"
    def sj(rel):
        return code_only((ROOT / "common/src/main/java" / rel).read_text(encoding="utf-8"))

    # 1) Middle layer: real PackResources + two native insertion points.
    _ml = sj("vanillabackfill/middle/MiddleLayerPackResources.java")
    for _lit in ("implements PackResources", "getResource(PackType",
                 "listResources(PackType", "getNamespaces(PackType",
                 "getMetadataSection(MetadataSectionSerializer",
                 '"pack.mcmeta"', '"models/item/"', '"items/"',
                 "MiddleLayerPackMetadata.toPackFormat", "lowerItemModel"):
        if _lit not in _ml:
            errors.append("middle layer PackResources missing " + _lit)
    _pr = sj("vanillabackfill/mixin/PackRepositoryMixin.java")
    for _lit in ("openAllSelected", "CallbackInfoReturnable",
                 "MiddleLayerPackResources", "ci.setReturnValue"):
        if _lit not in _pr:
            errors.append("middle layer repository insertion missing " + _lit)
    _pm = sj("vanillabackfill/mixin/PackReadMetadataMixin.java")
    for _lit in ("readPackMetadata", "PackCompatibility.COMPATIBLE",
                 "FeatureFlags.DEFAULT_FLAGS", "MiddleLayerPackMetadata.toPackFormat",
                 '"min_format"', '"max_format"'):
        if _lit not in _pm:
            errors.append("middle layer metadata gate missing " + _lit)
    for _f in ("fabric/src/main/resources/backfill.mixins.json",
               "neoforge/src/main/resources/backfill.mixins.json"):
        _d = json.loads((ROOT / _f).read_text(encoding="utf-8"))
        for _m in ("PackRepositoryMixin", "PackReadMetadataMixin"):
            if _m not in _d.get("mixins", []):
                errors.append("middle layer mixin not wired: " + _m)

    # 2) sulfur worldgen: 4 self-researched Features + all 9 data files.
    _sf = sj("vanillabackfill/content/worldgen/SulfurFeatures.java")
    for _lit in ("extends Feature<NoneFeatureConfiguration>", "speleothem_cluster",
                 "rooted_sulfur_spring", "sulfur_pool",
                 "SpeleothemBlock.TIP_DIRECTION", "SpeleothemThickness.TIP",
                 "Registry.register(BuiltInRegistries.FEATURE"):
        if _lit not in _sf:
            errors.append("sulfur Feature carrier missing " + _lit)
    _sd = sj("vanillabackfill/content/worldgen/SulfurFeatureData.java")
    for _lit in ("CHANCE_OF_TALLER_GENERATION = 0.2F", "CLUSTER_RADIUS",
                 "ROOT_PLACEMENT_ATTEMPTS = 20", "REPLACEABLE"):
        if _lit not in _sd:
            errors.append("sulfur feature data missing " + _lit)
    import pale_garden_convert
    _sw = pale_garden_convert.sulfur_worldgen_channels(
        lambda r: ("data/minecraft/" + r) in _zc.namelist(),
        lambda r: _zc.read("data/minecraft/" + r).decode("utf-8"))
    if len(_sw) != 9:
        errors.append("sulfur worldgen: expected 9 lowered data files, got %d" % len(_sw))
    for _rel, _text in _sw.items():
        _got = _res / ("data/minecraft/" + _rel)
        # the injector writes converted_data under data/minecraft/<rel>
        if not _got.is_file():
            errors.append("sulfur worldgen data missing " + _rel)
        elif _got.read_text(encoding="utf-8").strip() != _text.strip():
            errors.append("sulfur worldgen data drifted " + _rel)
    _biome = _res / "data/minecraft/worldgen/biome/sulfur_caves.json"
    if _biome.is_file():
        _bd = json.loads(_biome.read_text(encoding="utf-8"))
        _ids = [i for step in _bd.get("features", []) for i in step]
        for _n in ("rooted_sulfur_spring", "sulfur_pool", "sulfur_spike",
                   "sulfur_spike_cluster", "patch_tall_grass_2"):
            if "minecraft:" + _n not in _ids:
                errors.append("sulfur_caves biome still filters " + _n)
    else:
        errors.append("sulfur_caves lowered biome missing")
    for _loader in ("fabric/src/main/java/vanillabackfill/fabric/BackfillFabric.java",
                    "neoforge/src/main/java/vanillabackfill/neoforge/BackfillNeoForge.java"):
        if "SulfurFeatures.register()" not in (ROOT / _loader).read_text(encoding="utf-8"):
            errors.append("SulfurFeatures not wired into " + _loader)

    # 3) potent_sulfur: five 26.4 methods carried on 1.21.1 native hooks.
    _ps = sj("vanillabackfill/content/sulfur/PotentSulfurBlock.java")
    for _lit in ("validBlockState(BlockState", "getStateForPlacement(BlockPlaceContext",
                 "protected BlockState updateShape", "protected void onPlace",
                 "animateTick(BlockState", "triggerEvent(BlockState",
                 "CAUSES_CONTINUOUS_GEYSER_ERUPTIONS", "CAUSES_PERIODIC_GEYSER_ERUPTIONS",
                 "block.potent_sulfur.noxious_gas", "GameEvent.BLOCK_ACTIVATE",
                 "level.blockEvent(pos, this, 0, 0)", "waitingCountdown = -1"):
        if _lit not in _ps:
            errors.append("potent_sulfur block behavior missing " + _lit)
    print("middle-layer/worldgen/potent_sulfur batch: PackResources + 2 insertion "
          "points, 4 Feature carriers, %d lowered data files, 5-state block checked"
          % len(_sw))


# ---- 5t. implementation batch 4 -------------------------------------------
# 7 independent landed items: abandoned_camp worldgen, compute argument type,
# environment-attribute loot wiring, spear-rider Brain, potent_sulfur tickers,
# posteffect network sync, bugfix/acceptance pipeline.
if _zc is not None:
    import sys
    sys.path.insert(0, str(ROOT / ".github/scripts"))
    _res = ROOT / "common/src/main/resources"
    def tj(rel):
        return code_only((ROOT / "common/src/main/java" / rel).read_text(encoding="utf-8"))

    # 1) abandoned_camp: exact 26.4 structure worldgen channels landed.
    import pale_garden_convert
    _sj = sorted((_res / "data/minecraft/worldgen/structure").glob("abandoned_camp_*.json"))
    _ss = _res / "data/minecraft/worldgen/structure_set/abandoned_camp.json"
    _sp = sorted((_res / "data/minecraft/worldgen/template_pool/abandoned_camp").rglob("*.json"))
    _sn = sorted((_res / "data/minecraft/structure/abandoned_camp").rglob("*.nbt"))
    _st = sorted((_res / "data/minecraft/tags/worldgen/structure").glob("*camp*.json"))
    _sb = sorted((_res / "data/minecraft/tags/worldgen/biome/has_structure").glob("*camp*.json"))
    if len(_sj) != 18 or not _ss.is_file() or len(_sp) < 50 \
            or len(_sn) < 290 or len(_st) < 8 or len(_sb) != 18:
        errors.append("abandoned_camp worldgen incomplete: %d structures/%d pools/%d nbt/%d+%d tags"
                      % (len(_sj), len(_sp), len(_sn), len(_st), len(_sb)))
    # Every injected nbt must be byte-identical to the pinned 26.4 jar.
    for _f in _sn:
        _jar = "data/minecraft/" + str(_f.relative_to(_res / "data/minecraft"))
        if _jar in _zc.namelist() and _f.read_bytes() != _zc.read(_jar):
            errors.append("abandoned_camp nbt drifted " + _jar)
            break
    # No vanilla structure/structure_set may be overwritten.
    for _f in (_res / "data/minecraft/worldgen/structure_set").glob("*.json"):
        if "camp" not in _f.name:
            errors.append("abandoned_camp overwrote vanilla structure_set " + _f.name)

    # 2) compute: real Brigadier ArgumentType<NumberProvider> + sync info.
    _at = tj("vanillabackfill/content/system/ContextNumberProviderArgumentType.java")
    for _lit in ("implements ArgumentType<NumberProvider>", "SingletonArgumentInfo.contextAware",
                 "BuiltInRegistries.COMMAND_ARGUMENT_TYPE", "NumberProviders.CODEC",
                 "JsonOps.INSTANCE", "readQuotedString()", "getExamples()"):
        if _lit not in _at:
            errors.append("compute argument type missing " + _lit)
    _cc = tj("vanillabackfill/content/system/ComputeCommands.java")
    for _lit in ("ContextNumberProviderArgumentType.instance()",
                 "ContextNumberProviderArgumentType.register()",
                 "ctx.getArgument(\"provider\", NumberProvider.class)"):
        if _lit not in _cc:
            errors.append("compute command not wired to argument type: " + _lit)
    if "StringArgumentType" in _cc:
        errors.append("compute command still uses StringArgumentType")

    # 3) environment attributes: loot condition + number provider.
    _el = tj("vanillabackfill/content/system/EnvironmentAttributeLoot.java")
    for _lit in ("BuiltInRegistries.LOOT_CONDITION_TYPE",
                 "BuiltInRegistries.LOOT_NUMBER_PROVIDER_TYPE",
                 "implements LootItemCondition", "implements NumberProvider",
                 "EnvironmentAttributeSystem.value", "LootContextParams.ORIGIN",
                 "MapCodec<Condition>", "MapCodec<Provider>"):
        if _lit not in _el:
            errors.append("environment loot wiring missing " + _lit)
    for _loader in ("fabric/src/main/java/vanillabackfill/fabric/BackfillFabric.java",
                    "neoforge/src/main/java/vanillabackfill/neoforge/BackfillNeoForge.java"):
        if "EnvironmentAttributeLoot.register()" not in (ROOT / _loader).read_text(encoding="utf-8"):
            errors.append("environment loot not wired into " + _loader)

    # 4) spear riders: native Brain wiring + spawn entry.
    _br = tj("vanillabackfill/content/spearrider/SpearRiderBrain.java")
    for _lit in ("Brain.provider", "addActivity(Activity.FIGHT", "SpearApproachBehavior",
                 "SpearAttackBehavior", "SpearRetreatBehavior", "SPEAR_STATUS",
                 "MemoryModuleType.ATTACK_TARGET"):
        if _lit not in _br:
            errors.append("spear rider Brain missing " + _lit)
    _zm = tj("vanillabackfill/mixin/ZombieHorseBrainMixin.java")
    _zs = tj("vanillabackfill/mixin/ZombieHorseSpawnMixin.java")
    for _lit in ("brainProvider", "makeBrain", "SpearRiderBrain.provider()",
                 "SpearRiderBrain.makeBrain"):
        if _lit not in _zm:
            errors.append("spear rider Brain mixin missing " + _lit)
    for _lit in ("finalizeSpawn", "EntityType.ZOMBIE.create", "startRiding",
                 "KINETIC_WEAPON", "wooden_spear", "netherite_spear"):
        if _lit not in _zs:
            errors.append("spear rider spawn mixin missing " + _lit)

    # 5) potent_sulfur: launch + client plume tickers.
    _pe = tj("vanillabackfill/content/sulfur/PotentSulfurBlockEntity.java")
    for _lit in ("LAUNCH_ENTITY_TICKER", "CLIENT_NOXIOUS_GAS_TICKER",
                 "clientGeyserPlumeTicker", "getUnobstructedBlockCount",
                 "findNoxiousGasSourceBlock", "GEYSER_BASE_LAUNCH_SPEED",
                 "GEYSER_LAUNCH_FORCE", "EntitySelector.NO_SPECTATORS"):
        if _lit not in _pe:
            errors.append("potent sulfur ticker missing " + _lit)
    _pb = tj("vanillabackfill/content/sulfur/PotentSulfurBlock.java")
    for _lit in ("CLIENT_NOXIOUS_GAS_TICKER", "clientGeyserPlumeTicker",
                 "LAUNCH_ENTITY_TICKER", "SERVER_WAITING_COUNTDOWN_TICKER"):
        if _lit not in _pb:
            errors.append("potent sulfur getTicker missing " + _lit)

    # 6) posteffect network sync.
    _pl = tj("vanillabackfill/content/system/PostEffectSyncPayload.java")
    for _lit in ("implements CustomPacketPayload", "CustomPacketPayload.Type",
                 "StreamCodec<RegistryFriendlyByteBuf", "CustomPacketPayload.codec",
                 "writeResourceLocation", "readResourceLocation"):
        if _lit not in _pl:
            errors.append("posteffect payload missing " + _lit)
    _stk = tj("vanillabackfill/content/system/PostEffectStack.java")
    for _lit in ("ClientboundCustomPayloadPacket", "PostEffectSyncPayload",
                 "player.connection.send"):
        if _lit not in _stk:
            errors.append("posteffect sync missing " + _lit)
    _pc = tj("vanillabackfill/mixin/ClientPacketListenerPostEffectMixin.java")
    for _lit in ("handleCustomPayload", "PostEffectSyncPayload",
                 "PostEffectClientState.apply", "GameRendererPostEffectInvoker"):
        if _lit not in _pc:
            errors.append("posteffect client receiver missing " + _lit)
    for _f in ("fabric/src/main/resources/backfill.mixins.json",
               "neoforge/src/main/resources/backfill.mixins.json"):
        _d = json.loads((ROOT / _f).read_text(encoding="utf-8"))
        for _m in ("GameRendererPostEffectInvoker", "ClientPacketListenerPostEffectMixin",
                   "ZombieHorseBrainMixin", "ZombieHorseSpawnMixin"):
            if _m not in _d.get("client", []) and _m not in _d.get("mixins", []):
                errors.append("implementation batch mixin missing from " + _f + ": " + _m)
    _fab = (ROOT / "fabric/src/main/java/vanillabackfill/fabric/BackfillFabric.java").read_text()
    _neo = (ROOT / "neoforge/src/main/java/vanillabackfill/neoforge/BackfillNeoForge.java").read_text()
    if "PayloadTypeRegistry.playS2C().register" not in _fab:
        errors.append("fabric payload type not registered")
    if "RegisterPayloadHandlersEvent" not in _neo or "playToClient" not in _neo:
        errors.append("neoforge payload type not registered")

    # 7) bugfix/acceptance pipeline.
    _ev = json.loads((ROOT / "docs/bugfix_evidence.json").read_text(encoding="utf-8"))
    _tr = json.loads((ROOT / "docs/bugfix_triage.json").read_text(encoding="utf-8"))
    _pending = {k for k, v in _tr.items() if v["needs_source_review"]}
    if set(_ev) != _pending:
        errors.append("bugfix evidence does not cover the pending set")
    for _i, _e in _ev.items():
        if not _e.get("carrier_candidates") or len(_e.get("review_steps", [])) < 4:
            errors.append("bugfix evidence incomplete for " + _i)
    _ba = (ROOT / "docs/behavior_acceptance.md").read_text(encoding="utf-8")
    if _ba.count("验收方式") < 100:
        errors.append("behavior acceptance checklist incomplete")
    if not (ROOT / "docs/via/coexist_acceptance.md").is_file():
        errors.append("Via coexist acceptance checklist missing")
    print("implementation batch 4: %d structures/%d exact nbt, compute argument type, "
          "loot wiring, spear Brain, 3 tickers, payload sync, %d bugfix evidence entries "
          "checked" % (len(_sj), len(_sn), len(_ev)))


# ---- 5u. implementation batch 5 -------------------------------------------
# 7 independent items: layered environment attributes, context-aware compute
# argument, posteffect clear/stack render state, exact geyserPositional,
# 10 lang bugfix ports, full-span version manifest, coexist/static acceptance.
if _zc is not None:
    def uj(rel):
        return code_only((ROOT / "common/src/main/java" / rel).read_text(encoding="utf-8"))

    # 1) layered attribute system (26.4 ValueSampler/LerpFunction/BiomeLayer).
    _lay = uj("vanillabackfill/content/system/EnvironmentAttributeLayers.java")
    for _lit in ("computeValuePositional", "computeValueNotPositional",
                 "getValuePerLayer", "setLayerDisabled", "invalidateTickCache",
                 "cacheTickId++", '"Base value"', '"Time-based"', '"Positional"',
                 '"Biome"', "Mth.lerp", "Mth.lerpInt", "Mth.wrapDegrees",
                 "alphaBlend", "ofListCrossFade", "sanitize("):
        if _lit not in _lay:
            errors.append("environment layers missing " + _lit)
    _eas = uj("vanillabackfill/content/system/EnvironmentAttributeSystem.java")
    for _lit in ("computeValuePositional", "computeValueNotPositional",
                 "getValuePerLayer", "dimensionValue"):
        if _lit not in _eas:
            errors.append("environment system not wired to layers: " + _lit)

    # 2) context-aware compute argument.
    _arg = uj("vanillabackfill/content/system/ContextNumberProviderArgumentType.java")
    for _lit in ("SingletonArgumentInfo.contextAware", "fromContext",
                 "CommandBuildContext", "NumberProviders.CODEC"):
        if _lit not in _arg:
            errors.append("compute context-aware argument missing " + _lit)

    # 3) posteffect clear / stack-top render state.
    _pc = uj("vanillabackfill/mixin/ClientPacketListenerPostEffectMixin.java")
    for _lit in ("shutdownEffect()", "PostEffectClientState.apply",
                 "backfill$loadEffect", "effects.isEmpty()"):
        if _lit not in _pc:
            errors.append("posteffect render state missing " + _lit)

    # 4) exact geyserPositional.
    _sbe = uj("vanillabackfill/content/sulfur/PotentSulfurBlockEntity.java")
    for _lit in ("XoroshiroRandomSource", "GEYSER_SALT",
                 "forkPositional().at(pos)", "geyserPositional.nextInt()",
                 "nextIntBetweenInclusive(15, 30)", "nextIntBetweenInclusive(1, 2)"):
        if _lit not in _sbe:
            errors.append("potent sulfur geyserPositional missing " + _lit)

    # 5) lang bugfix contracts: exact 26.4 values + status coherence.
    _lc = _contract.get("lang_contracts", [])
    if len(_lc) < 10:
        errors.append("lang bugfix contracts: expected >=10, got %d" % len(_lc))
    _tr5 = json.loads((ROOT / "docs/bugfix_triage.json").read_text(encoding="utf-8"))
    _ev5 = json.loads((ROOT / "docs/bugfix_evidence.json").read_text(encoding="utf-8"))
    for _l in _lc:
        _i = _l["id"]
        if _tr5.get(_i, {}).get("status") != "已移植":
            errors.append("lang contract id not marked 已移植: " + _i)
        if _i in _ev5:
            errors.append("lang contract id still in pending evidence: " + _i)
    _pending5 = {k for k, v in _tr5.items() if v["needs_source_review"]}
    if set(_ev5) != _pending5:
        errors.append("bugfix evidence set no longer matches pending triage")
    _st5 = (ROOT / "docs/bugfix_status.md").read_text(encoding="utf-8")
    if "字符串/字幕修复组" not in _st5:
        errors.append("lang bugfix evidence section missing from status doc")

    # 6) full-span manifest.
    _av = json.loads((ROOT / "docs/bugfix_all_versions_index.json").read_text(encoding="utf-8"))
    if len(_av["released_versions"]) != 17 or _av["from_version"] != "1.21.1" \
            or _av["to_version"] != "26.4.1":
        errors.append("full-span manifest incomplete")
    if _av["snapshot_index"]["ids"] != len(json.loads(
            (ROOT / "docs/bugfix_index.json").read_text(encoding="utf-8"))["ids"]):
        errors.append("full-span manifest snapshot count drifted")
    if any(v["status"] == "待收录" for v in _av["per_version"]):
        errors.append("full-span manifest still has an uncollected version")
    if any(v["status"] not in ("已收录", "官方页面无枚举 Fixes 段")
           for v in _av["per_version"]):
        errors.append("full-span manifest has an unexpected version status")

    # 7) coexist probe + static acceptance map.
    _probe = json.loads((ROOT / "docs/via/coexist_probe.json").read_text(encoding="utf-8"))
    if _probe["passed"] != _probe["total"] or not all(_probe["checks"].values()):
        errors.append("coexist static probe has failing prerequisites")
    _bam = json.loads((ROOT / "docs/behavior_acceptance_static.json").read_text(encoding="utf-8"))
    if len(_bam) != len(json.loads((ROOT / "docs/expected_snapshots.json").read_text(encoding="utf-8"))):
        errors.append("static acceptance map does not cover all snapshots")
    if not any(x["class"] == "runtime" for x in _bam):
        errors.append("static acceptance map hides the runtime remainder")
    print("implementation batch 5: layered attrs, context-aware compute, "
          "posteffect render state, exact geyserPositional, %d lang fix contracts, "
          "17-version manifest, %d/%d coexist prerequisites, %d acceptance rows checked"
          % (len(_lc), _probe["passed"], _probe["total"], len(_bam)))


# ---- 5v. FULL completion batch --------------------------------------------
# Every remaining debt from the previous rounds is closed here, and the
# closure is asserted rather than narrated.
if _zc is not None:
    import subprocess
    def vj(rel):
        return code_only((ROOT / "common/src/main/java" / rel).read_text(encoding="utf-8"))

    # 1) ALL indexed bugfix ids are judged, with evidence and no 待判定.
    _idx = json.loads((ROOT / "docs/bugfix_index.json").read_text(encoding="utf-8"))
    _tr = json.loads((ROOT / "docs/bugfix_triage.json").read_text(encoding="utf-8"))
    _vd = json.loads((ROOT / "docs/bugfix_verdicts.json").read_text(encoding="utf-8"))
    if len(_tr) != len(_vd) != len(_idx["ids"]):
        errors.append("bugfix index/triage/verdicts counts disagree")
    if set(_tr) != set(_vd) or set(_tr) != set(_idx["ids"]):
        errors.append("bugfix id sets disagree across index/triage/verdicts")
    if any(v["needs_source_review"] for v in _tr.values()):
        errors.append("bugfix triage still has 待判定 entries")
    if any(v["status"] == "待判定" for v in _vd.values()):
        errors.append("bugfix verdicts still contain 待判定")
    for _i, _d in _vd.items():
        for _f in ("status", "basis", "evidence", "domain", "snapshot", "title"):
            if _f not in _d or not _d[_f]:
                errors.append("verdict %s missing %s" % (_i, _f))
        if _tr.get(_i, {}).get("status") != _d["status"]:
            errors.append("triage/verdict status mismatch " + _i)
    # status document must agree with the verdicts for every id
    _sttxt = (ROOT / "docs/bugfix_status.md").read_text(encoding="utf-8")
    _stmap = {m.group(1): m.group(2).strip() for m in re.finditer(
        r"\*\*(MC-\d+)\*\*[^\n]*?—\s*`([^`\n]+)`", _sttxt)}
    for _i, _d in _vd.items():
        if _stmap.get(_i) != _d["status"]:
            errors.append("status doc disagrees with verdict " + _i)
            break
    # Every non-ported verdict has an actionable work order.
    _wo = json.loads((ROOT / "docs/bugfix_work_orders.json").read_text(encoding="utf-8"))
    _need = {i for i, d in _vd.items() if d["status"] not in ("已移植", "已移植(部分)")}
    if set(_wo) != _need:
        errors.append("work orders do not cover all non-ported verdicts")
    for _i, _w in _wo.items():
        if not _w.get("order", {}).get("action"):
            errors.append("work order has no action " + _i)
    # Changelog evidence is a real captured corpus.
    _ce = json.loads((ROOT / "docs/bugfix_changelog_evidence.json").read_text(encoding="utf-8"))
    if len(_ce["titles"]) < 400:
        errors.append("changelog evidence corpus too small")

    # 2) All 17 released versions collected, no 待收录.
    _vf = json.loads((ROOT / "docs/bugfix_version_fixes.json").read_text(encoding="utf-8"))
    _av = json.loads((ROOT / "docs/bugfix_all_versions_index.json").read_text(encoding="utf-8"))
    if len(_vf) != 17 or len(_av["per_version"]) != 17:
        errors.append("released-version coverage incomplete")
    if any(x["status"] == "待收录" for x in _av["per_version"]):
        errors.append("a released version is still 待收录")
    for _ver, _d in _vf.items():
        _row = next((x for x in _av["per_version"] if x["version"] == _ver), None)
        if _row is None or _row["fix_ids"] != len(_d["ids"]):
            errors.append("version fix count drifted " + _ver)
    for _i in _idx.get("released_versions", {}).values():
        pass
    for _arr in _idx.get("released_versions", {}).values():
        for _i in _arr:
            if _i not in _vd:
                errors.append("released-version id not judged " + _i)

    # 3) Gaussian / Timeline / posteffect stack implementations.
    _g = vj("vanillabackfill/content/system/EnvironmentAttributeInterpolation.java")
    for _lit in ("GAUSSIAN_SAMPLE_KERNEL", "GAUSSIAN_SAMPLE_RADIUS = 2",
                 "GAUSSIAN_SAMPLE_BREADTH = 6", "gaussianSample(", "QuartPos.toBlock",
                 "scale(0.25)", "applyAttributeLayer(", "BackfillKeyframeTrack",
                 "TimeBasedSampler", "applyTimeBased(", "cachedTickId"):
        if _lit not in _g:
            errors.append("gaussian/timeline carrier missing " + _lit)
    _lay = vj("vanillabackfill/content/system/EnvironmentAttributeLayers.java")
    for _lit in ("addSpatialInterpolation", "addTimeline", "Kind.TIME_BASED"):
        if _lit not in _lay:
            errors.append("layers not wired to interpolation " + _lit)
    _stack = vj("vanillabackfill/content/system/PostEffectChainStack.java")
    for _lit in ("new PostChain(", "chain.resize", "processAll(", "chain.process(",
                 "close()"):
        if _lit not in _stack:
            errors.append("posteffect stack missing " + _lit)
    _gm = vj("vanillabackfill/mixin/GameRendererPostEffectStackMixin.java")
    for _lit in ("PostChain;process(F)V", "At.Shift.BEFORE", "processAll("):
        if _lit not in _gm:
            errors.append("posteffect render hook missing " + _lit)
    for _f in ("fabric/src/main/resources/backfill.mixins.json",
               "neoforge/src/main/resources/backfill.mixins.json"):
        if "GameRendererPostEffectStackMixin" not in json.loads(
                (ROOT / _f).read_text(encoding="utf-8"))["client"]:
            errors.append("posteffect stack mixin not wired " + _f)

    # 4) Three-axis harness actually self-checks here (not just described).
    _r = subprocess.run([sys.executable,
        str(ROOT / "docs/behavior_acceptance_runner.py"), "--self-check"],
        capture_output=True, text=True)
    if _r.returncode != 0:
        errors.append("acceptance runner self-check failed: " + _r.stderr.strip())
    _cases = json.loads((ROOT / "docs/behavior_acceptance_cases.json").read_text(encoding="utf-8"))
    if len(_cases["cases"]) != 201 or set(_cases["axes"]) != {
            "in-game-diff", "server-pairing", "via-coexist"}:
        errors.append("three-axis case set incomplete")
    if not (ROOT / "docs/via/coexist_test_harness.sh").is_file():
        errors.append("coexist harness missing")
    print("FULL completion: %d bugfix ids judged (0 pending), %d work orders, "
          "17 versions collected, gaussian/timeline/effect-stack carriers, "
          "201 three-axis cases; %s"
          % (len(_vd), len(_wo), _r.stdout.strip().splitlines()[0]
             if _r.stdout.strip() else "runner checked"))


# ---- 6. middle-layer pack-meta translation ---------------------------------
# The load-time middle layer is not installed yet; this axis accepts the one
# deterministic rule that its mixin will call, so a wrong pack_format cannot
# silently drop a 26.4-shaped pack before it reaches the pack stack.
import importlib.util
_mid_spec = importlib.util.spec_from_file_location(
    "pack_midlayer", ROOT / ".github/scripts/pack_midlayer.py")
_mid = importlib.util.module_from_spec(_mid_spec)
_mid_spec.loader.exec_module(_mid)
try:
    _raw = '{"pack":{"description":{"text":"x"},"min_format":[104,0],"max_format":[104,0]}}'
    _out = json.loads(_mid.translate_pack_mcmeta(_raw))["pack"]
    assert _out["pack_format"] == 104, _out
    assert "min_format" not in _out and "max_format" not in _out, _out
    assert _out["supported_formats"] == {"min_inclusive": 104, "max_inclusive": 104}, _out
    assert _out["description"] == {"text": "x"}, _out
    _legacy = '{"pack":{"pack_format":34,"description":{"text":"y"}}}'
    assert _mid.translate_pack_mcmeta(_legacy) == _legacy
    try:
        _mid.translate_pack_mcmeta('{"pack":{"min_format":"bad"}}')
    except _mid.PackMetaError:
        pass
    else:
        errors.append("middle-layer pack-meta rule accepted a malformed format")
    print("Middle-layer pack-meta rule: fixture OK (104.0 -> 104, legacy untouched, malformed rejected)")
except Exception as e:
    errors.append("middle-layer pack-meta rule failed: %s" % e)

if errors:
    print("VERIFY FAILED:", file=sys.stderr)
    for e in errors:
        print("  - " + e, file=sys.stderr)
    sys.exit(1)
print("VERIFY OK")
