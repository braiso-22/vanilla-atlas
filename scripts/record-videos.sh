#!/usr/bin/env bash
# Records short videos of each feature into videos/ (not committed): a Fabric client plays
# them (src/gametest/kotlin/vanillaatlas/gametest/AtlasVideos.kt) and ffmpeg joins the frames.
# Also writes the README's GIFs (640x360, 10 fps) and their first frames into docs/media/; a new
# clip also needs its line in docs/media/gallery.tsv to reach the Modrinth gallery.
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
    ffmpeg -y -loglevel error -framerate 20 -i "$dir/%04d.png" \
        -vf "fps=10,scale=640:-2:flags=lanczos,split[a][b];[a]palettegen=stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=5" \
        "docs/media/$name.gif"
    cp "$dir/0000.png" "docs/media/$name.png"
    echo "docs/media/$name.gif"
done
