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

First build needs network access to resolve Minecraft 1.21.1, official Mojang
mappings, and the loader/API dependencies into the Gradle cache.

    ./gradlew :common:compileJava :fabric:compileJava :neoforge:compileJava
    ./gradlew build

The first build needs network access to resolve Minecraft 1.21.1, official
Mojang mappings and the loader/API dependencies into the Gradle cache. The
cloud build additionally injects the 26.4 vanilla asset layer at compile time:
`.github/scripts/inject_assets.py` reads the private reference repository with
`secrets.SRC_TOKEN`, selects exactly the assets the backfilled ids need,
translates the formats that changed between 26.4 and 1.21.1, and writes them
into the common resources before Gradle packages the jars. **No original
Minecraft game files are ever committed**; the injected paths are gitignored
and exist only in the CI workspace. Shapes the injector does not understand
fail the build instead of being silently dropped.

## Reference source

The **only** source of 26.4 behaviour is the private reference repository,
which holds nothing but the decompiled 26.4 sources on branch `mc/26.4`. It
contains no toolchain, emitters, ledgers or gates. `spec_version` and
`source_branch` in `gradle.properties` pin the snapshot; see `SPEC.md` for how
each 26.4 method is to be extracted and implemented.

## Licensing

See `NOTICE` and `LICENSE` (Apache-2.0). This repository does not contain any
original Minecraft game files; they are fetched at compile time and never
checked in.
