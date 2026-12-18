#!/usr/bin/env python3
"""Roll the single source pin to the newest official drop and drive both repos.

Operator-side tool: reads tokens from the environment, never from the repo.
This is the daily-management entry point, so no cross-repo secret is required.

  MAIN_TOKEN=... SRC_TOKEN=... python tools/roll_source.py --apply
"""
from __future__ import annotations

import argparse
import base64
import json
import os
import re
import subprocess
import sys
import time
import urllib.request
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parents[2]
DEV = ROOT / "devtools"
MANIFESTS = (
    "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json",
    "https://launchermeta.mojang.com/mc/game/version_manifest_v2.json",
)
MAIN_REPO = "wjx-cookie/vanilla-backfill"
SRC_REPO = "wjx-cookie/vanilla-backfill-ref"


def api(token: str, path: str, method: str = "GET", data: dict | None = None,
        base: str = "https://api.github.com") -> dict:
    headers = {
        "Authorization": f"Bearer {token}",
        "Accept": "application/vnd.github+json",
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "vanilla-backfill/0.1",
    }
    body = json.dumps(data).encode() if data is not None else None
    if body:
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(base + path, data=body, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.load(r)


def manifest() -> dict:
    for url in MANIFESTS:
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "vanilla-backfill/0.1"})
            with urllib.request.urlopen(req, timeout=30) as r:
                return json.load(r)
        except Exception as exc:  # noqa: BLE001
            print(f"::warning::manifest unreachable ({url}): {exc}")
    print("::error::official version manifest unreachable")
    sys.exit(1)


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--apply", action="store_true")
    ap.add_argument("--force-version", default=None)
    args = ap.parse_args()

    m = manifest()
    releases = [v for v in m["versions"] if v["type"] == "release"]
    newest = args.force_version or releases[0]["id"]
    pins_path = DEV / "sources" / "pins.yaml"
    pins = yaml.safe_load(pins_path.read_text())
    current = pins["source"]["id"]
    print(f"current={current} newest_release={newest} latest={m['latest']}")
    if newest == current and not args.force_version:
        print("no new drop; nothing to roll")
        return
    if not args.apply:
        print("dry-run; pass --apply to drive the chain")
        return

    main_tok = os.environ.get("MAIN_TOKEN")
    src_tok = os.environ.get("SRC_TOKEN")
    if not (main_tok and src_tok):
        print("::error::MAIN_TOKEN and SRC_TOKEN required for --apply")
        sys.exit(1)

    entry = next(v for v in m["versions"] if v["id"] == newest)
    req = urllib.request.Request(entry["url"], headers={"User-Agent": "vanilla-backfill/0.1"})
    with urllib.request.urlopen(req, timeout=60) as r:
        vjson = json.load(r)
    downloads = vjson["downloads"]
    client = downloads["client"]
    print(f"rolling to {newest}: sha1={client['sha1']} size={client['size']} "
          f"mappings={'client_mappings' in downloads}")

    api(src_tok, f"/repos/{SRC_REPO}/actions/workflows/decompile.yml/dispatches",
        "POST", {"ref": "main", "inputs": {"version": newest}})
    print("dispatched decompile.yml")

    for i in range(60):
        time.sleep(15)
        runs = api(src_tok, f"/repos/{SRC_REPO}/actions/runs?per_page=5")
        r = next((x for x in runs["workflow_runs"] if x["name"] == "decompile"), None)
        if not r:
            continue
        state = f"{r['status']}/{r.get('conclusion') or 'running'}"
        if i % 4 == 0:
            print(f"poll {i}: {state}")
        if r["status"] == "completed":
            if r.get("conclusion") != "success":
                print("::error::decompile failed; pin not advanced")
                sys.exit(1)
            break
    else:
        print("::error::decompile timed out; pin not advanced")
        sys.exit(1)

    status = api(src_tok, f"/repos/{SRC_REPO}/contents/status/{newest}.json?ref=mc/{newest}")
    st = json.loads(base64.b64decode("".join(status["content"].splitlines())))
    branch = api(src_tok, f"/repos/{SRC_REPO}/branches/mc/{newest}")

    text = pins_path.read_text()
    text = re.sub(r'id: "[0-9][^"]*"', f'id: "{newest}"', text, count=1)
    text = re.sub(r"jar_sha1: \S+", f"jar_sha1: {st['jar_sha1']}", text, count=1)
    text = re.sub(r"jar_size: \S+", f"jar_size: {st['jar_size']}", text, count=1)
    text = re.sub(r"decompiler_sha1: \S+", f"decompiler_sha1: {st['decompiler_sha1']}", text, count=1)
    text = re.sub(r"status: \w+", "status: done", text, count=1)
    text = re.sub(r"ref_branch: \S+", f"ref_branch: mc/{newest}", text, count=1)
    text = re.sub(r"ref_commit: \S+", f"ref_commit: {branch['commit']['sha']}", text, count=1)
    pins_path.write_text(text)
    subprocess.run(["git", "add", "sources/pins.yaml"], cwd=ROOT, check=True)
    subprocess.run(["git", "commit", "-m", f"chore(pins): roll source to {newest}"],
                   cwd=ROOT, check=True)
    print(f"rolled to {newest}; units.yaml and CI matrices derive from this pin")
    api(main_tok, f"/repos/{MAIN_REPO}/actions/workflows/build.yml/dispatches",
        "POST", {"ref": "main"})
    print("dispatched build.yml")


if __name__ == "__main__":
    main()
