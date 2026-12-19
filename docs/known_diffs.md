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


## Item model definitions (26.4 -> 1.21.1)

26.4 stores item models as `assets/minecraft/items/<id>.json` definitions,
which 1.21.1 cannot read. At build time a 1.21.1-compatible
`assets/minecraft/models/item/<id>.json` is generated with
`parent: minecraft:block/<id>` for every such definition. The crafted item is
therefore visible with the block's model, but 1.21.1 cannot express the
26.4 item-model-definition system (per-variant selection, hand/ground
transforms). This is an approximation, recorded here rather than silently
degraded.





## Native implementation (batch 1)

The 26.4 decompiled sources and jars are SPEC only. Data documents are
constructed with 1.21.1-native schemas by `emit_native.py`; registration
properties are emitted as 1.21.1-native `BlockBehaviour.Properties` by
`emit_native_props.py`. There is no converter that rewrites a foreign 26.4
JSON, no `optional/` tree, and no reject list: every spec entry is emitted and
must be made loadable by real native ids, tags and codecs.

Attributes present in 26.4 but with no 1.21.1 equivalent
(`instrument`, `ignitedByLava`, several sound sets) are enumerated per
registration in `native_props_spec.json` under `dropped` and are counted as
known diffs; they are not silently degraded.
