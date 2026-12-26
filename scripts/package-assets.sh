#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd -- "$(dirname -- "$0")/.." && pwd)"
bash "$ROOT/scripts/setup-assets.sh"
rm -f "$ROOT/game-assets.zip"
(
    cd "$ROOT/android/assets"
    zip -qr "$ROOT/game-assets.zip" art/sprites data/hotspots.json audio -x '*/.DS_Store'
)
echo "Paquete listo: $ROOT/game-assets.zip"
