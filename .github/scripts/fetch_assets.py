#!/usr/bin/env python3
"""Let the build environment fetch the complete 26.4 asset layer.

This runs on a machine with normal network access (a player's PC or a CI
runner), not in a restricted sandbox. It obtains:

  * the complete 26.4 client jar (root `26.4.jar`, gitignored) when absent,
    either from the player, Mojang's version metadata, or the private
    reference repository via REF_TOKEN;
  * the complete asset index for that version, from which EVERY
    `minecraft/sounds.json` and `minecraft/sounds/*.ogg` object is downloaded
    and sha1-verified, then pruned to the exact ids the landed cards
    reference before gradle sees the resources.

Nothing here is committed to the public repository. The asset files exist
only in the builder's workspace and end up inside the built mod jar, which
is exactly the injection boundary: original game files are never published
as repository content.
"""
import base64
import hashlib
import json
import os
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path
from sound_gate import prune_sound_channel

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "common/src/main/resources/assets/minecraft"
JAR = ROOT / "26.4.jar"
MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
CDN = "https://resources.download.minecraft.net"
TOKEN = os.environ.get("REF_TOKEN", "")
VERSION_ID = os.environ.get("BACKFILL_VERSION_ID", "26.4.1")


def get(url, timeout=90, retries=3):
    last = None
    for i in range(retries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "vanilla-backfill-build/1.0"})
            return urllib.request.urlopen(req, timeout=timeout).read()
        except (urllib.error.URLError, urllib.error.HTTPError, OSError) as e:
            last = e
            time.sleep(1.5 * (i + 1))
    raise last


def sha1(data):
    return hashlib.sha1(data).hexdigest()


def api_json(path):
    req = urllib.request.Request("https://api.github.com/repos/wjx-cookie/vanilla-backfill-ref" + path,
                                 headers={"Authorization": "Bearer " + TOKEN,
                                          "Accept": "application/vnd.github+json"})
    return json.loads(urllib.request.urlopen(req, timeout=90).read())


def api_blob(path):
    """Read a possibly large file from the private repo through git blobs;
    the /contents API truncates files over 1 MB."""
    tree = api_json("/git/trees/main?recursive=1")
    if tree.get("truncated"):
        raise RuntimeError("private reference tree is truncated")
    entry = next((e for e in tree["tree"] if e["path"] == path), None)
    if entry is None:
        raise RuntimeError("private reference has no " + path)
    return base64.b64decode(api_json("/git/blobs/" + entry["sha"])["content"])


# ---- 1. complete client jar ------------------------------------------------
if not JAR.is_file():
    print("Fetching complete 26.4 client jar ...")
    got = False
    try:
        manifest = json.loads(get(MANIFEST))
        entry = next(v for v in manifest["versions"] if v["id"] == VERSION_ID)
        vjson = json.loads(get(entry["url"]))
        client = vjson["downloads"]["client"]
        raw = get(client["url"])
        if sha1(raw) != client["sha1"]:
            sys.exit("downloaded client jar sha1 mismatch; refusing to use it")
        JAR.write_bytes(raw)
        print("client jar:", client["sha1"], len(raw), "bytes")
        got = True
    except Exception as e:
        print("Mojang version metadata unavailable:", e, file=sys.stderr)
    if not got and TOKEN:
        try:
            raw = api_blob("assets/26.4-client.jar")
            JAR.write_bytes(raw)
            print("client jar supplied by the private reference repository")
            got = True
        except Exception as e:
            print("private reference jar unavailable:", e, file=sys.stderr)
    if not got:
        sys.exit("no 26.4 client jar: place it at the repository root as 26.4.jar "
                 "(or let CI fetch it), or supply REF_TOKEN")
else:
    print("Using root 26.4.jar")


# ---- 2. complete asset index -> every sound object --------------------------
print("Fetching complete asset index for", VERSION_ID, "...")
index = None
try:
    manifest = json.loads(get(MANIFEST))
    entry = next(v for v in manifest["versions"] if v["id"] == VERSION_ID)
    vjson = json.loads(get(entry["url"]))
    ai = vjson["assetIndex"]
    raw = get(ai["url"])
    if sha1(raw) != ai["sha1"]:
        sys.exit("asset index sha1 mismatch; refusing to use it")
    index = json.loads(raw)
    print("asset index:", ai["id"], len(index.get("objects", {})), "objects")
except Exception as e:
    print("Mojang asset index unavailable:", e, file=sys.stderr)

if index is None and TOKEN:
    try:
        index = json.loads(api_blob("assets/26.4-asset-index.json"))
        print("asset index supplied by the private reference repository")
    except Exception as e:
        print("private reference asset index unavailable:", e, file=sys.stderr)

if index is None:
    if os.environ.get("BACKFILL_ALLOW_AUDIO_GAP", "") == "1":
        print("AUDIO GAP EXPLICITLY ALLOWED: no asset index, no substitute audio", file=sys.stderr)
        sys.exit(0)
    sys.exit("cannot obtain the complete 26.4 asset index; no substitute is invented")

objects = index.get("objects", {})
sound_objects = {path: info for path, info in objects.items()
                 if path == "minecraft/sounds.json" or path.startswith("minecraft/sounds/")}
print("sound objects in index:", len(sound_objects))
if not sound_objects:
    if os.environ.get("BACKFILL_ALLOW_AUDIO_GAP", "") == "1":
        print("AUDIO GAP EXPLICITLY ALLOWED: index has no sound channel", file=sys.stderr)
        sys.exit(0)
    sys.exit("asset index has no sounds.json / sounds/*.ogg; refusing to fake audio")

failures = []
count = 0
for path, info in sorted(sound_objects.items()):
    dest = ROOT / "common/src/main/resources/assets" / path
    if dest.is_file() and sha1(dest.read_bytes()) == info["hash"]:
        count += 1
        continue
    h = info["hash"]
    try:
        raw = get("%s/%s/%s" % (CDN, h[:2], h))
    except Exception as e:
        failures.append("%s: %s" % (path, e))
        continue
    if sha1(raw) != h:
        failures.append("%s: sha1 mismatch" % path)
        continue
    if len(raw) != info.get("size", len(raw)):
        failures.append("%s: size mismatch" % path)
        continue
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_bytes(raw)
    count += 1

print("Complete sound layer: %d/%d objects sha1-verified" % (count, len(sound_objects)))
if failures:
    print("SOUND DOWNLOAD FAILURES (no substitute):", file=sys.stderr)
    for f in failures:
        print("  - " + f, file=sys.stderr)
    if os.environ.get("BACKFILL_ALLOW_AUDIO_GAP", "") != "1":
        sys.exit("incomplete exact 26.4 audio; refusing to build a jar with fake or silent audio")

# The complete channel above exists for exact sha1 verification only.
# Prune it to the event ids and ogg files the landed cards actually need
# BEFORE gradle packages the resources: 1.21.1's SoundManager registers
# sounds.json keys one by one via getResourceStack, so a trimmed
# assets/minecraft/sounds.json adds the new events to the vanilla table
# without replacing it, and vanilla keeps its own audio. Without this step
# every 26.4 sound (hundreds of unrelated Mojang files) landed in both mod
# jars, producing a ~717 MiB artifact.
result = prune_sound_channel()
if result is not None:
    events_kept, ogg_kept, ogg_pruned, keys_pruned = result
    print("Sound channel pruned to landed cards: %d events, %d ogg kept, "
          "%d ogg removed, %d sounds.json keys removed"
          % (events_kept, ogg_kept, ogg_pruned, keys_pruned))
