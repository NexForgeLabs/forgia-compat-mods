#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"

for mod in forgia-compat forgia-cataclysm-compat forgia-create-parallel-compat forgia-lootr-compat forgia-redstonelink-compat forgia-simulated-compat forgia-tacz-compat forgia-villager-ai-opt; do
    echo "=== Building $mod ==="
    "./$mod/build.sh" "$@" || echo "Skipped/Failed: $mod (check target mod jar args)"
done

echo "=== Building forgia-entity-safety ==="
python3 ./forgia-entity-safety/build.py
