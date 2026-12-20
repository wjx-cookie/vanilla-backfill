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

1. `python3 .github/scripts/fetch_assets.py` — let the build machine obtain
   the **complete 26.4 client jar** (root `26.4.jar`, gitignored) and the
   **complete asset index**, then download every `minecraft/sounds.json` and
   `minecraft/sounds/*.ogg` object with sha1 verification and prune the sound
   channel to the exact ids the landed cards reference. You may also place
   your own legally obtained jar at the root (or `BACKFILL_26_4_JAR`); with
   `REF_TOKEN` the jar and index can come from the private reference repo.
   No game file is ever committed to this public repository, and no
   reference repo is cloned.
2. `python3 .github/scripts/inject_assets.py` — offline. Verifies the jar's
   `version.json` (26.4.x, resource major 104), selects exactly the assets
   and data the implemented ids need, and checks that the sound channel
   contains **exactly** the required event keys and their ogg files — no
   whole-library audio, no extra keys — then lowers the formats that
   changed between 26.4 and 1.21.1.
3. `./gradlew build` (first run needs network for the 1.21.1 Minecraft,
   official Mojang mappings and loader/API dependencies).

**Asset boundary:** no original Minecraft game files are committed, and the
supplied jar is gitignored. Before gradle runs, the injector copies the
selected assets and data — including the pruned `sounds.json` and only the
`sounds/*.ogg` the new events reference — into `common/src/main/resources`,
so the built jar carries exactly the needed asset layer; the tree is never
removed after the build. CI keeps the two playable mod jars as a downloadable
workflow artifact (30 days, sources/dev jars excluded); no game file is ever
committed to this repository.

Like 1.21.1, 26.4 keeps `sounds.json` and `sounds/*.ogg` outside the client
jar, in its asset index. Only exact 26.4 sound event ids and their exact ogg
files from the downloaded index are accepted, and the channel is trimmed to
them before packaging: 1.21.1's `SoundManager` registers `sounds.json` keys
one by one via `getResourceStack`, so the trimmed table adds the new events
to the vanilla table instead of replacing it. A missing audio channel is an
explicit blocking asset gap (`BACKFILL_ALLOW_AUDIO_GAP=1` tolerates it with a
loud warning), and no 1.21.1 lookalike, substitute or silent fallback is
ever introduced. Shapes the injector does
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
