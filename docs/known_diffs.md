# Known Differences (1.21.1 target)

Generated ledger entries that cannot be expressed 1:1 on the 1.21.1 engine.
Each row states the 26.4 behaviour, the 1.21.1 limit and the chosen approach.
Nothing is silently downgraded: every approximation appears here.

| id | 26.4 behaviour | 1.21.1 limit | approach |
|---|---|---|---|
| `data_format_26_4` | Placed features may only place within a 3×3 chunk domain | no such validation | permissive direction; optional runtime validator deferred, recorded here |
| `pale_garden` / `sulphur_caves` / `dappled_forest` / `ice_caves` | `/fillbiome` and biome storage at per-block precision | biomes stored in 4×4×4 cells | cell-granularity approximation; boundaries will be blocky |
| `speleothem` / `sulphur_caves` / `ice_caves` | 26.x cave generation layer and material rules | older generation layer | approximate with existing noise biomes + material rules; terrain shape differs |
| `posteffect` | client-side resource-pack post-processing shaders | different shader/resource-pack format | approximate command state; shader bodies recorded as known diff |
| `improved_fog` | independent Improved Fog video setting | render pipeline | deferred (engine layer) |
| `vulkan_backend` | Vulkan default graphics backend | OpenGL only | deferred (engine layer) |
| `vibrant_visuals` | Java-side official visual refresh | not in 26.4 Java yet | later dimension line; no oracle available |

## Conversion layer (mechanical, no approximation)

`tools/convert_datapack.py` handles the five 26.4 data-format breaking changes:
`default_block` removal (inject air for 1.21.1), `cuboid` size semantics (−1),
`fixed_placement.positions` non-empty, `large_speleothem`→`large_dripstone`
and `upscale`→`interpolated` renames. Rule 4 (3×3 domain) is the one listed
above as a known difference rather than a fake converter.

## Item model definitions (26.4 -> 1.21.1)

26.4 stores item models as `assets/minecraft/items/<id>.json` definitions,
which 1.21.1 cannot read. At build time a 1.21.1-compatible
`assets/minecraft/models/item/<id>.json` is generated with
`parent: minecraft:block/<id>` for every such definition. The crafted item is
therefore visible with the block's model, but 1.21.1 cannot express the
26.4 item-model-definition system (per-variant selection, hand/ground
transforms). This is an approximation, recorded here rather than silently
degraded.

## Dynamic registry entry formats (found by a real 1.21.1 server boot)

`RegistryDataLoader` in 1.21.1 uses strict codecs for dynamic registry
entries. Two 26.4 format changes made the game refuse to load datapacks at all
("Failed to load registries due to above errors"), so they are mechanically
converted back at build time:

- `trim_pattern`: 26.4 dropped `template_item`; it is reconstructed as
  `minecraft:<asset_id>_armor_trim_smithing_template`.
- `wolf_variant`: 26.4 uses `assets` / `baby_assets` / `spawn_conditions`;
  1.21.1 needs `wild_texture` / `tame_texture` / `angry_texture` / `biomes`.
  `baby_assets` has no 1.21.1 equivalent and is dropped; variants without an
  explicit spawn condition fall back to `#minecraft:is_forest`.

These are approximations on the registry-codec layer, recorded here rather
than silently degraded.

## Held registry / tag directories

A real 1.21.1 server boot showed that replacing or adding 26.4 dynamic
registry entries (`trim_pattern`, `wolf_variant`, `trim_material`,
`jukebox_song`, `enchantment`, `banner_pattern`, `damage_type`, ...) with
26.4-shaped JSON makes `RegistryDataLoader` abort the whole datapack load.
Tags referencing ids not registered in 1.21.1 likewise cause unbound registry
values. These directories are therefore NOT injected: they are written to
`optional/` with a full path list in `held_registry.json`, and will be enabled
one directory at a time once the matching 1.21.1 codecs and real vanilla ids
exist. Entries that already exist in the 1.21.1 jar are never overwritten.

## Advancement criterion keys

26.4 uses `conditions.recipes` and `conditions.items[].items`, while 1.21.1
needs `conditions.recipe` and `item`/`items` arrays. Rewritten at build time;
unknown item ids inside criteria are reported by the game but do not abort the
server (they are skipped). Verified against a real 1.21.1 dedicated server.

## Game-rejected entries (closed-loop feedback)

A real 1.21.1 server rejects datapack entries that reference ids, tags or
codecs it does not have. The playtest workflow extracts every such entry from
the game log and writes `devtools/content-defs/rejects.json`; the build-time
differ reads that file and holds those paths in `optional/` instead of
injecting them. Entries are never deleted from the 118-unit ledger. This is
the "machine-readable error channel -> automatic replay" loop: the game itself
decides what cannot load on 1.21.1, and the pipeline converges to zero ERROR
lines over successive runs. Held entries become implementable once their
registry ids, tags or codecs are backported.
