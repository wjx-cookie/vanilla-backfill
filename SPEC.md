# Behaviour extraction convention

The private reference repository is the single source of truth: the
decompiled 26.4 sources on `mc/26.4`, pinned by `spec_version`.

Each 26.4 method is extracted **one at a time** into a pseudocode entry before
it is written as 1.21.1-native Java. An entry has exactly six fields:

    unit            content unit id (e.g. icicle)
    source          26.4 file path + method signature + source hash
    precondition    state / world conditions required
    reads/writes    BlockState properties, BlockEntity fields, registry values
    effect          observable side effect in the world
    mapping         26.4 API name -> 1.21.1 API name (or "unmapped")

Rules:

- Pseudocode is a **translation aid, not a runtime artefact**. Nothing here is
  compiled, registered, or shipped.
- One entry per method. A unit is `implemented` only when every one of its
  entries has a native 1.21.1 implementation and a matching observable check.
- No new tables, profiles or fact sheets: the entry list is the only ledger.
- Entries keep the source path and hash so any value can be traced back to the
  single reference source in three steps.
- Engine-layer items (render backend, fog, vibrant visuals) are out of scope.
