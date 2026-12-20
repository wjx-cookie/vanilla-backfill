# vanilla-backfill

Backports the cumulative content of Minecraft Java **26.4** to **1.21.1**.

The skeleton follows the standard NeoForge + Fabric common-sourceset template:
`common` compiles against unmodified Minecraft 1.21.1 via ModDevGradle
vanilla-mode (NeoForm), sees `net.minecraft.*` but no loader API, and is
compiled into both loader jars together with its shared resources. No content
unit is fully implemented yet; the previous generated code was discarded
because it was parameterised scaffolding rather than real 26.4 behaviour.

## Architecture

Gradle multi-project, single source tree, single default branch:

| subproject | role |
|---|---|
| `common` | pure-Java contracts (`BackfillSpec`, `PlatformBridge`, `RegistrationPlan`). No Minecraft classes. |
| `fabric` | Fabric Loom 1.10.5 project; only the entrypoint and its build script. |
| `neoforge` | ModDevGradle 2.0.151 project; only the entrypoint and its build script. |

The platform boundary is a **plain Java interface** (`PlatformBridge`), resolved
through `META-INF/services` so the common sourceset never names a loader class.
`common` sources and shared resources are compiled into each loader jar via
extra Gradle source directories, so a common change is made once and needs no
source copying. The shared `backfill.mixins.json` is declared by both loader
metadata files; its lists are empty until a guarded mixin actually lands.

Not used, deliberately: no Stonecutter or version-preprocessor plugin, no
Architectury / multiloader template library, no `//?` conditional comments, no
API mod that players must install, and no runtime platform abstraction shipped
inside the jars. Each loader produces a standalone jar.

## Building

1. Place your own legally obtained **Minecraft 26.4 client jar** at the
   repository root as `26.4.jar` (or point `BACKFILL_26_4_JAR` at it).
2. Run `python3 .github/scripts/inject_assets.py`. It is fully offline: no
   token, no private repository, no cloning. It verifies the jar's sha1
   against `BackfillSpec.SOURCE_JAR_SHA1`, selects exactly the assets and
   data the implemented content ids need, and lowers the formats that changed
   between 26.4 and 1.21.1.
3. `./gradlew build` (first run needs network for the 1.21.1 Minecraft,
   official Mojang mappings and loader/API dependencies).

**Asset boundary:** no original Minecraft game files are committed, and the
supplied jar is gitignored. Before gradle runs, the injector copies the
selected assets and data — including `sounds.json` and `sounds/*.ogg` — into
`common/src/main/resources`, so the built jar carries the complete asset
layer; the tree is never removed after the build. CI compiles without the
asset layer when the jar is absent and never publishes an asset-bearing jar.

Only exact 26.4 sound event ids from the same jar are accepted: a missing
audio channel is an explicit blocking asset gap, and no 1.21.1 lookalike,
substitute or silent fallback is ever introduced. Shapes the injector does
not understand fail the build instead of being silently dropped. Language
keys are written under `assets/backfill/lang/`, which 1.21.1 merges
additively; the vanilla `assets/minecraft/lang/en_us.json` is never replaced.

## Reference source

The **only** source of 26.4 behaviour is its decompiled sources; they are not
redistributed here. `spec_version` and the `jar_sha1` pin in
`gradle.properties` / `BackfillSpec` fix the snapshot identity; see `SPEC.md`
for how each 26.4 method is to be extracted and implemented.

## Licensing

See `NOTICE` and `LICENSE` (Apache-2.0). Apache-2.0 covers **only the
original code in this repository**. It does not apply to, and does not open-
source, any Mojang / Microsoft game files, assets, textures, sounds, data
files, mappings or decompiled sources; those remain under the Minecraft EULA.
The builder supplies their own 26.4 client jar at the root and the injected
asset layer stays in their own workspace.
