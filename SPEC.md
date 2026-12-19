# Reference snapshot and extraction convention

The private reference repository is the single source of truth: the
decompiled 26.4 sources on `mc/26.4`, pinned by `spec_version`. Its
`status/26.4.json` records the jar sha1 that produced those sources.

Each 26.4 method is read **one at a time** and written as a structured
pseudocode block before it is translated into 1.21.1-native Java. The block
shape is defined by `logic/EXTRACTION_FORMAT.md` in the reference repository:
numbered lines, two-space indentation, `{ }` on their own level, one action per
line, real constants with units, and a single `落地注意:` line when the 1.21.1
API differs. No method signatures, hashes, or annotation text are copied into
the blocks; the pseudocode is a translation aid, not a runtime artefact.

Trace-back of any value takes three steps:

1. `logic/src/<package>/<Class>.txt` gives the pseudocode block and its `落地注意:`.
2. `src/<package>/<Class>.java` on the same pinned tree gives the 26.4 source.
3. `status/26.4.json` (`jar_sha1`, `decompiler_sha1`, `generated_at`) fixes the
   exact snapshot the source was produced from.

Rules carried over from the reference format:

- One class is extracted in one pass; no "part 1 / continuation" splits.
- A unit is implemented only when its pseudocode blocks have native 1.21.1
  implementations with the same observable behaviour for the same input
  sequence. Compilation, entering a world, and zero ERROR lines are not
  completion signals.
- No new tables, profiles or fact sheets; no entry-count ledger.
- Engine-layer items (render backend, fog, vibrant visuals), datafix, and
  world-version upgrades above 1.21.1 are out of scope.
- The 1.21.1 A is never deleted or replaced by a 26.4 B. Where both touch the
  same surface, the existing 1.21.1 layer is borrowed first; exceptions are
  recorded in `docs/known_diffs.md`.
