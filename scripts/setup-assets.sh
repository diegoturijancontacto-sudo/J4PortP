#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd -- "$(dirname -- "$0")/.." && pwd)"
ASSETS="$ROOT/android/assets"
LOCAL_SPRITES="$ROOT/sprites"
LOCAL_AUDIO="$ROOT/audios_juego"
LOCAL_HOTSPOTS="$ROOT/hotspots.json"
EXPECTED_SPRITES=3044
EXPECTED_AUDIO=80

required_audio=(
    "menuloop_0002.ogg"
    "ambience_mixdown_0001.ogg"
    "breath loop_0061.ogg"
    "elevator loop_0071.ogg"
    "Start 48000 1_01_0013.ogg"
    "tv on_mixdown_0004.ogg"
    "tv off_0005.ogg"
    "flashlight on_0011.ogg"
    "flashlight off_0012.ogg"
    "hide_0014.ogg"
    "unhide_0015.ogg"
    "gameover_0042.ogg"
    "gasp for air_0064.ogg"
    "6am_0010.ogg"
    "malfunction1_0053.ogg"
    "elevator stop_0070.ogg"
    "elevatording_near _2__0044.ogg"
    "elevator door_0073.ogg"
    "elevatorbutton_0040.ogg"
    "elevator load floors_0075.wav"
    "override fx_0077.wav"
    "tal shatter_0030.ogg"
    "anton attack cam_0079.ogg"
    "stereotest_0038.ogg"
)

validate_assets() {
    python3 - "$1" "$EXPECTED_SPRITES" "$EXPECTED_AUDIO" "${required_audio[@]}" <<'PY'
import json
import pathlib
import re
import sys

root = pathlib.Path(sys.argv[1])
expected_sprites = int(sys.argv[2])
expected_audio = int(sys.argv[3])
required_audio = sys.argv[4:]
sprite_dir = root / "art" / "sprites"
audio_dir = root / "audio"
hotspots_file = root / "data" / "hotspots.json"
sprites = list(sprite_dir.glob("sprite_*.png"))
audio = [path for path in audio_dir.iterdir()
         if path.is_file() and re.search(r"_\d{4}\.(ogg|wav)$", path.name)] if audio_dir.exists() else []

if len(sprites) != expected_sprites:
    raise SystemExit(f"Se esperaban {expected_sprites} sprites; se encontraron {len(sprites)}.")
if len(audio) != expected_audio:
    raise SystemExit(f"Se esperaban {expected_audio} audios; se encontraron {len(audio)}.")
if not hotspots_file.is_file():
    raise SystemExit("Falta data/hotspots.json.")

with hotspots_file.open(encoding="utf-8") as stream:
    hotspots = json.load(stream)
if len(hotspots) != expected_sprites:
    raise SystemExit(f"hotspots.json debe incluir {expected_sprites} entradas; tiene {len(hotspots)}.")
sprite_ids = {int(path.stem.removeprefix("sprite_")) for path in sprites}
hotspot_ids = {int(sprite_id) for sprite_id in hotspots}
if sprite_ids != hotspot_ids:
    raise SystemExit("Los IDs de sprites y hotspots no coinciden.")

missing = [name for name in required_audio if not (audio_dir / name).is_file()]
if missing:
    raise SystemExit("Faltan audios necesarios: " + ", ".join(missing))
PY
}

local_sources_ready() {
    [[ -f "$LOCAL_HOTSPOTS" ]] || return 1
    [[ "$(find "$LOCAL_SPRITES" -maxdepth 1 -type f -name 'sprite_*.png' | wc -l | tr -d ' ')" == "$EXPECTED_SPRITES" ]] || return 1
    [[ "$(find "$LOCAL_AUDIO" -maxdepth 1 -type f ! -name '.DS_Store' | wc -l | tr -d ' ')" == "$EXPECTED_AUDIO" ]] || return 1
}

prepare_local_assets() {
    mkdir -p "$ASSETS/art/sprites" "$ASSETS/audio" "$ASSETS/data"
    rm -f "$ASSETS/audio/menu.ogg" "$ASSETS/audio/ambience.ogg" \
        "$ASSETS/audio/breath.ogg" "$ASSETS/audio/monitor_up.ogg" \
        "$ASSETS/audio/monitor_down.ogg" "$ASSETS/audio/flashlight_on.ogg" \
        "$ASSETS/audio/flashlight_off.ogg" "$ASSETS/audio/hide.ogg" \
        "$ASSETS/audio/unhide.ogg" "$ASSETS/audio/gameover.ogg" \
        "$ASSETS/audio/gasp.ogg" "$ASSETS/audio/six_am.ogg"
    cp "$LOCAL_SPRITES"/sprite_*.png "$ASSETS/art/sprites/"
    cp "$LOCAL_AUDIO"/* "$ASSETS/audio/"
    cp "$LOCAL_HOTSPOTS" "$ASSETS/data/hotspots.json"
    validate_assets "$ASSETS"
}

if local_sources_ready; then
    prepare_local_assets
    echo "Preparados los $EXPECTED_SPRITES sprites, los $EXPECTED_AUDIO audios y hotspots.json."
    exit 0
fi

if [[ "${1:-}" != "--refresh" ]] && validate_assets "$ASSETS" 2>/dev/null; then
    echo "Los recursos completos ya estan preparados en android/assets."
    exit 0
fi

ASSET_REPO="${ASSET_REPO:-${GITHUB_REPOSITORY:-}}"
if [[ -z "$ASSET_REPO" ]]; then
    echo "Faltan recursos locales. Define ASSET_REPO=propietario/repositorio para descargar game-assets.zip desde Releases." >&2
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
    echo "El release $ASSET_REPO ($ASSET_TAG) no contiene game-assets.zip." >&2
    exit 1
fi

curl --fail --silent --show-error --location \
    "${AUTH_HEADER[@]}" \
    "$DOWNLOAD_URL" -o "$TEMP_DIR/game-assets.zip"
mkdir -p "$ASSETS"
unzip -oq "$TEMP_DIR/game-assets.zip" -d "$ASSETS"
validate_assets "$ASSETS"
echo "Recursos completos descargados desde $ASSET_REPO ($ASSET_TAG)."
