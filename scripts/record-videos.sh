#!/usr/bin/env bash
# Records short videos of each feature into videos/ (not committed): a Fabric client plays
# them (src/gametest/kotlin/vanillaatlas/gametest/AtlasVideos.kt) and ffmpeg joins the frames.
# Opens a game window for a couple of minutes.
set -euo pipefail
cd "$(dirname "$0")/.."
out="$PWD/videos"
rm -rf "$out/frames"
mkdir -p "$out/frames"
VANILLA_ATLAS_VIDEOS="$out/frames" ./gradlew :26.3-fabric:runClientGameTest
for dir in "$out"/frames/*/; do
    name=$(basename "$dir")
    ffmpeg -y -loglevel error -framerate 20 -i "$dir/%04d.png" \
        -vf "scale=1280:-2,format=yuv420p" -c:v libx264 -crf 20 -movflags +faststart "$out/$name.mp4"
    echo "videos/$name.mp4"
done
