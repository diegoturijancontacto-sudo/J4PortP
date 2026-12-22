#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd -- "$(dirname -- "$0")/.." && pwd)"
bash "$ROOT/scripts/setup-assets.sh"
rm -f "$ROOT/game-assets.zip"
(
    cd "$ROOT/android/assets"
    zip -qr "$ROOT/game-assets.zip" \
        art/front.png art/sideRight.png art/back.png art/sideLeft.png \
        art/camExample.png art/creature.png art/jumpscare-sprites audio
)
echo "Paquete listo: $ROOT/game-assets.zip"
