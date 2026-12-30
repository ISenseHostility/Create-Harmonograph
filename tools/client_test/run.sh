#!/bin/bash
# Plays the real game on one version, without a screen: tools/client_test/run.sh fabric-26.3
#
# It needs Xvfb, xdotool, and the software renderer of Mesa. The helper in this folder builds a workshop, uses it, takes
# screenshots and prints "ok" or "FAILED" for every check. The pictures end up in versions/<folder>/run-client-test/screenshots.
set -euo pipefail

if [ $# -ne 1 ] || [ ! -d "$(dirname "$0")/../../versions/$1" ]; then
    echo "Usage: $0 <a folder in versions>" >&2
    exit 2
fi
version=$1
tools=$(cd "$(dirname "$0")" && pwd)
cd "$tools/../.."

run="versions/$version/run-client-test"
rm -rf "$run"
mkdir -p "$run/config"
# Without a window in front, the game would pause. The rest only keeps things out of the way.
cat > "$run/options.txt" <<OPTIONS
pauseOnLostFocus:false
onboardAccessibility:false
tutorialStep:none
skipMultiplayerWarning:true
joinedFirstServer:true
narrator:0
guiScale:2
renderDistance:5
simulationDistance:5
maxFps:60
soundCategory_master:0.0
OPTIONS

export LIBGL_ALWAYS_SOFTWARE=1
# 26.3 opens its window in another way, which finds no graphics card here without this.
export SDL_VIDEO_FORCE_EGL=1
log="$run/client-test.log"
status=0
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew ":$version:runClient" --max-workers=2 --console=plain \
    -I "$tools/client_test.init.gradle" "-DclientTest.folder=$tools" > "$log" 2>&1 || status=$?

grep -F '[client test]' "$log" | sed 's/.*\[client test\] //' || true
if ! grep -q '\[client test\] done: .* 0 failures' "$log"; then
    echo "FAILED $version (Gradle stopped with $status). See $log"
    exit 1
fi
echo "ok $version. The pictures are in $run/screenshots"
