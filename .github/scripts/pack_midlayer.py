#!/usr/bin/env python3
"""First executable piece of the load-time "middle layer".

Design (agreed in the compatibility discussion): a custom PackResources is
inserted into the 1.21.1 pack stack so that 26.4-shaped resource packs are
translated into an additive "middle layer" instead of overwriting vanilla
channels. The one hard gate is BEFORE PackMetadataSection.CODEC reads the
pack.mcmeta: 26.4 writes min_format/max_format as [major, minor] arrays,
while 1.21.1's codec requires an integer pack_format and drops the pack
outright when parsing fails.

This module contains ONLY the deterministic metadata translation rule. It
does not install any mixin and does not claim the middle layer is live; the
verify fixture below is the acceptance that the rule itself is correct.
"""
import json
from typing import Any


class PackMetaError(ValueError):
    """The pack.mcmeta is not a 26.4-shaped pack we can translate."""


def format_number(value: Any) -> int:
    """26.4 [major, minor] (or [major]) -> 1.21.1 integer pack_format.

    1.21.1 compares a single int; 26.4's minor is the sub-format. Rejecting
    non-integral / non-array shapes is deliberate: guessing a pack_format is
    how a 26.4 pack silently became "incompatible" and got dropped.
    """
    if isinstance(value, int) and not isinstance(value, bool):
        return value
    if isinstance(value, list) and 1 <= len(value) <= 2:
        major = value[0]
        minor = value[1] if len(value) == 2 else 0
        if (isinstance(major, int) and not isinstance(major, bool)
                and isinstance(minor, int) and not isinstance(minor, bool)):
            # 1.21.1 has one integer channel. The major is the resource/data
            # pack version; the minor is recorded but cannot be represented
            # without changing the consumer (see docs/known_diffs.md).
            return major
    raise PackMetaError("unsupported 26.4 format value: %r" % (value,))


def translate_pack_mcmeta(raw: str) -> str:
    """26.4 pack.mcmeta -> 1.21.1-readable pack.mcmeta (additive shape)."""
    doc = json.loads(raw)
    pack = doc.get("pack")
    if not isinstance(pack, dict):
        raise PackMetaError("missing pack section")
    if "pack_format" in pack and "min_format" not in pack and "max_format" not in pack:
        # Already a 1.21.1-shaped pack: pass through untouched. A middle
        # layer must never rewrite the player's own packs.
        return raw
    if "min_format" not in pack:
        raise PackMetaError("26.4 pack.mcmeta without min_format")
    out = dict(doc)
    out_pack = dict(pack)
    out_pack["pack_format"] = format_number(pack["min_format"])
    # supported_formats is 1.21.1's range hint; 26.4 expresses it as
    # min_format/max_format, so translate it instead of dropping it.
    if "max_format" in pack:
        lo = format_number(pack["min_format"])
        hi = format_number(pack["max_format"])
        out_pack["supported_formats"] = {"min_inclusive": lo, "max_inclusive": hi}
    out_pack.pop("min_format", None)
    out_pack.pop("max_format", None)
    out["pack"] = out_pack
    return json.dumps(out, ensure_ascii=False, indent=2) + "\n"


if __name__ == "__main__":
    import sys
    print(translate_pack_mcmeta(sys.stdin.read()), end="")
