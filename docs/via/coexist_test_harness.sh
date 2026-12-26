#!/usr/bin/env bash
# One-shot three-axis behaviour acceptance harness.
# Requires (NOT available on the CI runner): a legally obtained 26.4 server
# jar, a 1.21.1 client installation, ViaFabric + ViaBackwards, and the built
# mod jars. Nothing here is downloaded or guessed by the project.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
echo "[1/3] static gate"; python3 "$ROOT/docs/behavior_acceptance_runner.py" --self-check
echo "[2/3] config check"; python3 "$ROOT/docs/via/coexist_probe.py"
echo "[3/3] runtime axes (in-game diff / server pairing / Via coexist)"
: "${BACKFILL_26_4_SERVER_JAR:?set BACKFILL_26_4_SERVER_JAR}"
: "${BACKFILL_1211_CLIENT_DIR:?set BACKFILL_1211_CLIENT_DIR}"
: "${BACKFILL_VIA_DIR:?set BACKFILL_VIA_DIR}"
echo "Follow docs/via/coexist_acceptance.md with:"
echo "  server=$BACKFILL_26_4_SERVER_JAR client=$BACKFILL_1211_CLIENT_DIR via=$BACKFILL_VIA_DIR"
echo "Runtime results must be recorded in docs/behavior_acceptance_cases.json"
echo "before any case is marked 已实测."
