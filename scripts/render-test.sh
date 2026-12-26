#!/usr/bin/env bash
# Headless HUD smoke test for a version directory.
#
# Usage (from the repository root, inside a Nix dev shell):
#   nix develop .#mc1201 -c scripts/render-test.sh [VERSION] [WORLD]
#   GRADLE_USER_HOME=/tmp/gradle-home nix develop .#mc1211 -c scripts/render-test.sh 1.21.1 RenderTest
#
# VERSION defaults to 1.20.1. WORLD defaults to RenderTest. The world must
# already exist in versions/<VERSION>/run/saves (see docs/RENDER_TEST.md).
#
# Requirements: xvfb-run, xdotool and ImageMagick's import on PATH.
set -euo pipefail

# The dev shell leaves the host GPU enabled for normal play. Headless captures
# need a deterministic renderer, so force Mesa's software implementation here.
export LIBGL_ALWAYS_SOFTWARE=1
export MESA_LOADER_DRIVER_OVERRIDE=llvmpipe
export GALLIUM_DRIVER=llvmpipe
export __GLX_VENDOR_LIBRARY_NAME=mesa
# SDL otherwise prefers the desktop Wayland session over Xvfb.
export SDL_VIDEO_DRIVER=x11

VERSION="${1:-1.20.1}"
WORLD="${2:-RenderTest}"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GAME_DIR="$ROOT/versions/$VERSION"
OUT_DIR="$ROOT/docs/render"
LOG="$GAME_DIR/build/render-test.log"
SHOT="${SHOT:-$OUT_DIR/hud-$VERSION.png}"
HUD_DELAY="${HUD_DELAY:-35}"

# Forge and NeoForge need different ways to pass quick-play arguments to the
# client. ModDevGradle ignores Gradle --args and needs a run property instead.
if [ -f "$GAME_DIR/src/main/resources/META-INF/neoforge.mods.toml" ]; then
    LOADER="neoforge"
else
    LOADER="forge"
fi

for tool in xvfb-run xdotool import; do
    if ! command -v "$tool" >/dev/null 2>&1; then
        echo "error: '$tool' is not on PATH. Run this inside a Nix dev shell (default / mc1201 / mc1211 / mc2612 / mc2641)." >&2
        exit 1
    fi
done

if [ ! -d "$GAME_DIR" ]; then
    echo "error: version directory not found: $GAME_DIR" >&2
    exit 1
fi
if [ ! -d "$GAME_DIR/run/saves/$WORLD" ]; then
    echo "error: test world not found: $GAME_DIR/run/saves/$WORLD" >&2
    echo "       create one with a vanilla server or copy an existing world." >&2
    exit 1
fi

mkdir -p "$GAME_DIR/build" "$OUT_DIR"
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-$ROOT/.gradle}"

echo "client log: $LOG"
echo "screenshot: $SHOT"

xvfb-run -a -s "-screen 0 1280x720x24 +extension GLX +render -noreset" \
    bash -c '
        set -u
        cd "$1"
        # --no-daemon is required: a pre-existing Gradle daemon inherits the
        # environment it was started in and may not see this Xvfb DISPLAY.
        if [ "$6" = "neoforge" ]; then
            ./gradlew --no-daemon runClient -PquickPlayWorld="$2" > "$3" 2>&1 &
        else
            ./gradlew --no-daemon runClient --args="--quickPlaySingleplayer $2" > "$3" 2>&1 &
        fi
        GPID=$!
        found=0
        for _ in $(seq 1 180); do
            sleep 2
            if xdotool search --onlyvisible --class minecraft >/dev/null 2>&1 ||
               xdotool search --name "Minecraft" >/dev/null 2>&1; then
                found=1
                break
            fi
            if ! kill -0 "$GPID" 2>/dev/null; then
                break
            fi
        done
        if [ "$found" != 1 ]; then
            echo "Minecraft window did not appear; see $3" >&2
            kill "$GPID" 2>/dev/null || true
            exit 1
        fi
        sleep "$4"
        # Only close the client on our private X display, not other dev sessions.
        status=0
        xdotool getwindowfocus getwindowname | grep -qi minecraft &&
            import -window root "$5" || status=1
        xdotool getwindowfocus windowclose 2>/dev/null || true
        kill "$GPID" 2>/dev/null || true
        exit "$status"
    ' _ "$GAME_DIR" "$WORLD" "$LOG" "$HUD_DELAY" "$SHOT" "$LOADER"

if [ -f "$SHOT" ]; then
    echo "ok: $SHOT"
else
    echo "no screenshot produced" >&2
    tail -n 60 "$LOG" >&2 || true
    exit 1
fi
