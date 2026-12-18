#!/usr/bin/env python3
"""Publish a machine-readable check-run carrying the failing gate log.

Mirrors the UnderGrass build.yml pattern: errors become ::error:: annotations
and a check-run whose output holds the log tail, so the feedback loop can read
them via the API instead of scraping HTML.
"""
from __future__ import annotations

import argparse
import json
import os
import urllib.request
from pathlib import Path


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--log", required=True)
    ap.add_argument("--check-name", default="gate-error-detail")
    args = ap.parse_args()

    token = os.environ.get("GITHUB_TOKEN", "")
    repo = os.environ.get("GITHUB_REPOSITORY", "")
    sha = os.environ.get("GITHUB_SHA", "")
    if not (token and repo and sha):
        print("::warning::check-run context missing; annotations still emitted")
        return

    text = Path(args.log).read_text(errors="replace")[-60000:]
    payload = {
        "name": args.check_name,
        "head_sha": sha,
        "status": "completed",
        "conclusion": "failure",
        "output": {
            "title": "Gate error detail",
            "summary": "Full failing gate log is attached below.",
            "text": "```\n" + text + "\n```",
        },
    }
    req = urllib.request.Request(
        f"https://api.github.com/repos/{repo}/check-runs",
        data=json.dumps(payload).encode(),
        headers={
            "Authorization": f"Bearer {token}",
            "Accept": "application/vnd.github+json",
            "X-GitHub-Api-Version": "2022-11-28",
            "Content-Type": "application/json",
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            print(f"check-run created: HTTP {r.status}")
    except Exception as exc:  # noqa: BLE001
        print(f"::warning::check-run publish failed: {exc}")


if __name__ == "__main__":
    main()
