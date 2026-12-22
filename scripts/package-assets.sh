#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd -- "$(dirname -- "$0")/.." && pwd)"
bash "$ROOT/scripts/setup-assets.sh"
(
    cd "$ROOT/android/assets"
    zip -qr "$ROOT/game-assets.zip" art audio
)
echo "Paquete listo: $ROOT/game-assets.zip"
