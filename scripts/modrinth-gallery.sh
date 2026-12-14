#!/usr/bin/env bash
# Makes the Modrinth gallery match docs/media/gallery.tsv (file, title, description; tab
# separated, in order, the first one featured): uploads every image listed, then removes the
# images that were there before. Run by .github/workflows/modrinth-gallery.yml with
# MODRINTH_TOKEN. DRY_RUN=1 only prints what it would do.
set -euo pipefail
cd "$(dirname "$0")/.."
# A mod without images yet keeps whatever the gallery has
[ -s docs/media/gallery.tsv ] || { echo "docs/media/gallery.tsv is empty: gallery left as it is"; exit 0; }
project=$(sed -n 's/^publish\.modrinth_id *= *"\(.*\)"/\1/p' stonecutter.properties.toml)
api="https://api.modrinth.com/v2/project/$project"
repo=$(scripts/github-repo.sh)
agent="User-Agent: $repo (github.com/$repo)"
dry=${DRY_RUN:-}
uri() { jq -rn --arg v "$1" '$v | @uri'; }

# Check every image first: nothing changes if one is missing or too big (Modrinth takes 5 MiB).
while IFS=$'\t' read -r file _ _; do
    path="docs/media/$file"
    [ -f "$path" ] || { echo "::error::$path is listed in gallery.tsv but missing"; exit 1; }
    size=$(wc -c < "$path")
    [ "$size" -le $((5 * 1024 * 1024)) ] || { echo "::error::$path is over 5 MiB"; exit 1; }
done < docs/media/gallery.tsv

if [ -n "$dry" ]; then
    old=""
else
    old=$(curl --fail-with-body -sS -H "Authorization: $MODRINTH_TOKEN" -H "$agent" "$api" | jq -r '.gallery[].url')
fi

ordering=0
while IFS=$'\t' read -r file title description; do
    ext="${file##*.}"
    featured=$([ "$ordering" -eq 0 ] && echo true || echo false)
    query="ext=$ext&featured=$featured&title=$(uri "$title")&description=$(uri "$description")&ordering=$ordering"
    if [ -n "$dry" ]; then
        echo "would upload docs/media/$file: POST $api/gallery?$query"
    else
        curl --fail-with-body -sS -X POST "$api/gallery?$query" \
            -H "Authorization: $MODRINTH_TOKEN" -H "$agent" -H "Content-Type: image/$ext" \
            --data-binary "@docs/media/$file"
        echo "uploaded $file"
    fi
    ordering=$((ordering + 1))
done < docs/media/gallery.tsv

for url in $old; do
    curl --fail-with-body -sS -X DELETE "$api/gallery?url=$(uri "$url")" -H "Authorization: $MODRINTH_TOKEN" -H "$agent"
    echo "removed $url"
done
echo "Gallery of $project: $ordering images"
