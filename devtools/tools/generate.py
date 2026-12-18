#!/usr/bin/env python3
"""Generate the shared, loader-independent layer from the full ledger.

The generated code contains NO //? conditionals. Version differences belong in
compat/, loader differences in platform/, and content definitions in data.

Usage:
  python tools/generate.py            # write generated artefacts
  python tools/generate.py --check    # CI gate: fail if artefacts drifted
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parents[2]
DEV = ROOT / "devtools"
PKG = ROOT / "src" / "main" / "java" / "vanillabackfill"


def artefacts() -> dict[str, str]:
    ledger = yaml.safe_load((DEV / "content-defs" / "units.yaml").read_text())
    sig = json.loads((DEV / "content-defs" / "signatures" / "26.4.json").read_text())
    dp_path = DEV / "content-defs" / "datapack" / "26.4.json"
    dp = json.loads(dp_path.read_text()) if dp_path.exists() else {"matched_units": {}}
    dmap = dp.get("matched_units", {})
    units = ledger["units"]
    out: dict[str, str] = {}

    # Feature Status: every ledger entry, no silent omissions.
    by_status: dict[str, list] = {}
    for u in units:
        by_status.setdefault(u["status"], []).append(u)
    names = ledger.get("drop_names", {})
    lines = [
        "# Feature Status",
        "",
        f"Target `1.21.1` · rolling source `26.4` · {len(units)} ledger units.",
        "",
        "This table is generated. No entry is removed; unimplemented units are",
        "listed explicitly rather than hidden.",
        "",
        "`deferred` rows are ledger entries outside the current release gate",
        "(render-engine layer or the later dimension line); they are never deleted.",
        "",
        "| id | drop | official name | kind | status | java classes | data entries |",
        "|---|---|---|---|---|---|---|",
    ]
    for u in units:
        n = len(sig["units"].get(u["id"], {}).get("classes", []))
        m = len(dmap.get(u["id"], []))
        lines.append(
            f"| `{u['id']}` | {u['drop']} | {names.get(u['drop'], '—')} "
            f"| {u['kind']} | {u['status']} | {n} | {m} |"
        )
    both = sum(1 for u in units if sig["units"].get(u["id"], {}).get("classes")
               and dmap.get(u["id"]))
    either = sum(1 for u in units if sig["units"].get(u["id"], {}).get("classes")
                 or dmap.get(u["id"]))
    lines += ["", "## Oracle coverage", "",
              f"- Java signature oracle: {sig['class_count']} classes",
              f"- Datapack oracle: {dp.get('entry_count', 0)} derived entries",
              f"- Units with both oracles: {both}",
              f"- Units with at least one oracle: {either} / {len(units)}",
              f"- Units with neither (pure behaviour / engine / UI): {len(units) - either}",
              "", "## By status", ""]
    for s, group in sorted(by_status.items()):
        lines.append(f"- **{s}**: {len(group)}")
    lines.append("")
    out["devtools/content-defs/feature_status.md"] = "\n".join(lines)

    # Option list is the single source of truth for toggleable features.
    opts = ",\n".join(
        f'    new Option("{u["toggle"]}", true, "{u["drop"]}")'
        for u in units
    )
    out["src/main/java/vanillabackfill/ConfigOptions.java"] = f"""package vanillabackfill;

import java.util.List;

/** Single source of truth for player-facing toggles. Generated from content-defs/units.yaml. */
public final class ConfigOptions {{
    private ConfigOptions() {{}}

    public record Option(String id, boolean defaultEnabled, String drop) {{}}

    public static final List<Option> OPTIONS = List.of(
{opts}
    );

    public static boolean isEnabled(String id) {{
        return OPTIONS.stream()
            .filter(o -> o.id().equals(id))
            .findFirst()
            .map(Option::defaultEnabled)
            .orElse(false);
    }}
}}
"""

    out["src/main/java/vanillabackfill/platform/PlatformHelper.java"] = """package vanillabackfill.platform;

import java.util.ServiceLoader;

/** Stable interface behind which all loader differences are hidden. */
public interface PlatformHelper {
    String loaderId();

    static PlatformHelper get() {
        return ServiceLoader.load(PlatformHelper.class)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("no platform helper registered"));
    }
}
"""

    out["src/main/java/vanillabackfill/compat/VanillaCompat.java"] = """package vanillabackfill.compat;

/** Version API differences are wrapped here, never scattered through content code. */
public final class VanillaCompat {
    private VanillaCompat() {}

    /** Wrap changed vanilla calls here; keep //? conditionals inside this package. */
    public static String resourceId(String namespace, String path) {
        return namespace + ":" + path;
    }
}
"""

    out["src/main/java/vanillabackfill/content/package-info.java"] = """/**
 * Pure content definitions: recipes, models, tags and registration data.
 * This package must never contain //? conditionals.
 */
package vanillabackfill.content;
"""
    return out


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true")
    args = ap.parse_args()
    files = artefacts()
    drift = []
    for rel, text in files.items():
        p = ROOT / rel
        if args.check:
            if not p.exists() or p.read_text() != text:
                drift.append(rel)
        else:
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_text(text)
    if args.check:
        if drift:
            print("::error::generated artefacts drifted: " + ", ".join(drift))
            print("::error::run `python tools/generate.py` and commit the result")
            sys.exit(1)
        print(f"generate: {len(files)} artefacts in sync")
    else:
        print("generate: wrote " + ", ".join(files.keys()))


if __name__ == "__main__":
    main()
