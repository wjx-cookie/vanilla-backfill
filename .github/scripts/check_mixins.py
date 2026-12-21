#!/usr/bin/env python3
"""Verify the BUILD OUTPUT can actually apply mixins at runtime.

The 2026-12-20 crash report was a hard launch failure:

  Reference map 'backfill.refmap.json' for backfill.mixins.json could not be read
  InvalidAccessorException: No candidates were found matching
  spawnItemParticles(Lnet/minecraft/class_1799;I)V in net.minecraft.class_1309

Compile-green and static id checks never catch this: the Mixin annotation
processor output (refmap) or Loom's production remap of annotation strings
only exists inside the built jar. This script inspects those jars.

Fabric Loom 1.10 either (a) generates a refmap and injects the "refmap"
property into the mixin config during remapJar, or (b) remaps the mixin
target strings directly. Both are accepted; neither being present is fatal.
NeoForge runs on Mojang names and must NOT be given a refmap.
"""
import json
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
errors = []


def jars(sub):
    return sorted(p for p in (ROOT / sub / "build/libs").glob("*.jar")
                  if not p.name.endswith(("-sources.jar", "-dev.jar", "-javadoc.jar")))


def check_fabric(jar):
    with zipfile.ZipFile(jar) as zf:
        names = set(zf.namelist())
        cfg = json.loads(zf.read("backfill.mixins.json"))
        refmap = cfg.get("refmap")
        invoker = "vanillabackfill/mixin/LivingEntityInvoker.class"
        if invoker not in names:
            errors.append("%s: mixin class missing from jar" % jar.name)
            return
        data = zf.read(invoker)
        if refmap:
            if refmap not in names:
                errors.append("%s: config declares refmap %s but jar has no such file"
                              % (jar.name, refmap))
                return
            rm = json.loads(zf.read(refmap))
            blob = json.dumps(rm)
            if "spawnItemParticles" not in blob:
                errors.append("%s: refmap %s has no spawnItemParticles mapping"
                              % (jar.name, refmap))
                return
            # The bugfix batch adds two more mixin targets; their annotation
            # strings must survive remap as well or the fixes silently no-op.
            for key in ("spawnAtLocation", "canSurvive"):
                if key not in blob:
                    errors.append("%s: refmap %s has no %s mapping"
                                  % (jar.name, refmap, key))
            print("fabric: refmap %s present, key invoker mapped" % refmap)
        else:
            # Loom remapped the annotation strings directly.
            if b"spawnItemParticles" in data:
                errors.append("%s: no refmap and @Invoker still uses the Mojang "
                              "name spawnItemParticles (will fail on intermediary)"
                              % jar.name)
                return
            print("fabric: mixin targets remapped in production jar (no refmap)")


def check_neoforge(jar):
    with zipfile.ZipFile(jar) as zf:
        cfg = json.loads(zf.read("backfill.mixins.json"))
        if "refmap" in cfg:
            errors.append("%s: NeoForge config must not declare a refmap "
                          "(Mojang-name runtime)" % jar.name)
        else:
            print("neoforge: Mojang-name config, no refmap")


fabric, neoforge = jars("fabric"), jars("neoforge")
if not fabric or not neoforge:
    sys.exit("expected one playable jar per loader; got fabric=%s neoforge=%s"
             % ([p.name for p in fabric], [p.name for p in neoforge]))
for p in fabric:
    check_fabric(p)
for p in neoforge:
    check_neoforge(p)
if errors:
    print("MIXIN CHECK FAILED:", file=sys.stderr)
    for e in errors:
        print("  - " + e, file=sys.stderr)
    sys.exit(1)
print("MIXIN CHECK OK")
