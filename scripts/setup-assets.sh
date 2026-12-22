#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd -- "$(dirname -- "$0")/.." && pwd)"
ASSETS="$ROOT/android/assets"
LOCAL_REFERENCES="$ROOT/Referencias"
LOCAL_SPRITES="$ROOT/sprites"
LOCAL_AUDIO="$ROOT/audios_juego"

required_assets=(
    "$ASSETS/art/front.png"
    "$ASSETS/art/sideRight.png"
    "$ASSETS/art/back.png"
    "$ASSETS/art/sideLeft.png"
    "$ASSETS/art/camExample.png"
    "$ASSETS/art/creature.png"
    "$ASSETS/art/jumpscare-sprites"
)

assets_ready() {
    local path
    for path in "${required_assets[@]}"; do
        [[ -e "$path" ]] || return 1
    done
}

if [[ -f "$LOCAL_SPRITES/sprite_00036.png" \
    && -f "$LOCAL_SPRITES/sprite_00041.png" \
    && -f "$LOCAL_SPRITES/sprite_00048.png" \
    && -f "$LOCAL_SPRITES/sprite_00049.png" \
    && -f "$LOCAL_SPRITES/sprite_00438.png" \
    && -f "$LOCAL_SPRITES/sprite_00728.png" \
    && -f "$LOCAL_SPRITES/sprite_00750.png" \
    && -f "$LOCAL_REFERENCES/camExample.png" ]]; then
    mkdir -p "$ASSETS/art/jumpscare-sprites" "$ASSETS/audio"
    cp "$LOCAL_SPRITES/sprite_00036.png" "$ASSETS/art/front.png"
    cp "$LOCAL_SPRITES/sprite_00048.png" "$ASSETS/art/sideRight.png"
    cp "$LOCAL_SPRITES/sprite_00041.png" "$ASSETS/art/back.png"
    cp "$LOCAL_SPRITES/sprite_00049.png" "$ASSETS/art/sideLeft.png"
    cp "$LOCAL_REFERENCES/camExample.png" "$ASSETS/art/camExample.png"
    cp "$LOCAL_SPRITES/sprite_00438.png" "$ASSETS/art/creature.png"
    for ((frame = 728; frame <= 750; frame++)); do
        printf -v sprite_name 'sprite_%05d.png' "$frame"
        cp "$LOCAL_SPRITES/$sprite_name" "$ASSETS/art/jumpscare-sprites/"
    done

    [[ ! -f "$LOCAL_AUDIO/ambience_mixdown_0001.ogg" ]] \
        || cp "$LOCAL_AUDIO/ambience_mixdown_0001.ogg" "$ASSETS/audio/ambience.ogg"
    [[ ! -f "$LOCAL_AUDIO/tv on_mixdown_0004.ogg" ]] \
        || cp "$LOCAL_AUDIO/tv on_mixdown_0004.ogg" "$ASSETS/audio/monitor_up.ogg"
    [[ ! -f "$LOCAL_AUDIO/tv off_0005.ogg" ]] \
        || cp "$LOCAL_AUDIO/tv off_0005.ogg" "$ASSETS/audio/monitor_down.ogg"
    [[ ! -f "$LOCAL_AUDIO/flashlight on_0011.ogg" ]] \
        || cp "$LOCAL_AUDIO/flashlight on_0011.ogg" "$ASSETS/audio/flashlight.ogg"
    [[ ! -f "$LOCAL_AUDIO/gameover_0042.ogg" ]] \
        || cp "$LOCAL_AUDIO/gameover_0042.ogg" "$ASSETS/audio/gameover.ogg"

    echo "Recursos locales preparados en android/assets."
    exit 0
fi

if assets_ready && [[ "${1:-}" != "--refresh" ]]; then
    echo "Recursos ya preparados en android/assets."
    exit 0
fi

ASSET_REPO="${ASSET_REPO:-${GITHUB_REPOSITORY:-}}"
if [[ -z "$ASSET_REPO" ]]; then
    echo "No se encontraron fuentes locales. Define ASSET_REPO=propietario/repositorio para descargar game-assets.zip desde Releases." >&2
    exit 1
fi

ASSET_TAG="${ASSET_TAG:-latest}"
if [[ "$ASSET_TAG" == "latest" ]]; then
    RELEASE_API="https://api.github.com/repos/$ASSET_REPO/releases/latest"
else
    RELEASE_API="https://api.github.com/repos/$ASSET_REPO/releases/tags/$ASSET_TAG"
fi

TEMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TEMP_DIR"' EXIT
AUTH_HEADER=()
if [[ -n "${GITHUB_TOKEN:-}" ]]; then
    AUTH_HEADER=(-H "Authorization: Bearer $GITHUB_TOKEN")
fi

curl --fail --silent --show-error --location \
    "${AUTH_HEADER[@]}" \
    -H "Accept: application/vnd.github+json" \
    "$RELEASE_API" -o "$TEMP_DIR/release.json"
DOWNLOAD_URL="$(python3 - "$TEMP_DIR/release.json" <<'PY'
import json
import sys

with open(sys.argv[1], encoding="utf-8") as release_file:
    release = json.load(release_file)
for asset in release.get("assets", []):
    if asset.get("name") == "game-assets.zip":
        print(asset["browser_download_url"])
        break
PY
)"
if [[ -z "$DOWNLOAD_URL" ]]; then
    echo "El release $ASSET_REPO ($ASSET_TAG) no contiene el archivo game-assets.zip." >&2
    exit 1
fi

curl --fail --silent --show-error --location \
    "${AUTH_HEADER[@]}" \
    "$DOWNLOAD_URL" -o "$TEMP_DIR/game-assets.zip"
mkdir -p "$ASSETS"
unzip -oq "$TEMP_DIR/game-assets.zip" -d "$ASSETS"
if ! assets_ready; then
    echo "game-assets.zip no incluye los fondos art/ y la secuencia art/jumpscare-sprites/." >&2
    exit 1
fi
echo "Recursos descargados desde $ASSET_REPO ($ASSET_TAG)."
