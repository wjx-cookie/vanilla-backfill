# vanilla-backfill

Backports the cumulative content of Minecraft Java 26.4 to 1.21.1 as a single
mod, with a per-feature toggle for every entry.

## Branch layout

| branch | role |
|---|---|
| `main` | release trunk: docs, license, status ledger, release workflow |
| `1.21.1-fabric` | standard Fabric Loom mod project (builds the Fabric jar) |
| `1.21.1-neoforge` | standard ModDevGradle mod project (builds the NeoForge jar) |

The generation pipeline, source pins and oracle metadata live in a separate
private repository; this repository contains only mod projects and workflows.

- [Feature Status](docs/feature_status.md) — every content unit, no silent omissions
- [Known Differences](docs/known_diffs.md) — approximations that 1.21.1 cannot express 1:1

See `NOTICE` for licensing and attribution, `LICENSE` for Apache-2.0.
