# vanilla-backfill

Backports the cumulative content of Minecraft Java **26.4** to **1.21.1**.

This repository currently contains **only a clean, empty skeleton**: no
content units are implemented yet. The previous generated code was discarded
because it was parameterised scaffolding rather than real 26.4 behaviour.

## Architecture

Gradle multi-project, single source tree, single default branch:

| subproject | role |
|---|---|
| `common` | pure-Java contracts (`BackfillSpec`, `PlatformBridge`, `RegistrationPlan`). No Minecraft classes. |
| `fabric` | Fabric Loom 1.10.5 project; only the entrypoint and its build script. |
| `neoforge` | ModDevGradle 2.0.151 project; only the entrypoint and its build script. |

The platform boundary is a **plain Java interface** (`PlatformBridge`). The
`common` sources are compiled into each loader jar via an extra Gradle source
directory, so a common change is made once and needs no source copying.

Not used, deliberately: no Stonecutter or version-preprocessor plugin, no
Architectury / multiloader template library, no `//?` conditional comments, no
API mod that players must install, and no runtime platform abstraction shipped
inside the jars. Each loader produces a standalone jar.

## Building

First build needs network access to resolve Minecraft 1.21.1, official Mojang
mappings, and the loader/API dependencies into the Gradle cache.

    ./gradlew :common:compileJava :fabric:compileJava :neoforge:compileJava
    ./gradlew build

Both jars are currently empty skeletons. No resource layer is injected, no
private repository is checked out, and no token is needed. `compile-check.yml`
runs the same compile on a fresh clone.

## Reference source

The **only** source of 26.4 behaviour is the private reference repository,
which holds nothing but the decompiled 26.4 sources on branch `mc/26.4`. It
contains no toolchain, emitters, ledgers or gates. `spec_version` and
`source_branch` in `gradle.properties` pin the snapshot; see `SPEC.md` for how
each 26.4 method is to be extracted and implemented.

## Licensing

See `NOTICE` and `LICENSE` (Apache-2.0). This project does not distribute any
original Minecraft game files.
