#!/usr/bin/env bash
# Makes the Modrinth gallery match docs/media/gallery.tsv (file, title, description; tab
# separated, in order, the first one featured): uploads the images it does not have yet, updates
# the title, description and place of those it has, and removes the ones no longer listed.
# Run by .github/workflows/modrinth-gallery.yml with MODRINTH_TOKEN. DRY_RUN=1 only prints what
# it would do.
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

# Modrinth names each image after its SHA-1 and refuses to take the same image twice: one already
# there is kept (its title, description and place updated), only new ones are uploaded.
if [ -n "${MODRINTH_TOKEN:-}" ]; then
    old=$(curl --fail-with-body -sS -H "Authorization: $MODRINTH_TOKEN" -H "$agent" "$api" | jq -r '.gallery[].url')
else
    old="" # dry run without a token: as if the gallery were empty
fi
# run -X METHOD URL [curl options]: a dry run prints only the method and the URL
run() { if [ -n "$dry" ]; then echo "would $2 $3"; else curl --fail-with-body -sS "$@"; fi; }

ordering=0
kept=" "
while IFS=$'\t' read -r file title description; do
    ext="${file##*.}"
    featured=$([ "$ordering" -eq 0 ] && echo true || echo false)
    fields="featured=$featured&title=$(uri "$title")&description=$(uri "$description")&ordering=$ordering"
    sha=$(shasum -a 1 < "docs/media/$file" | cut -c1-40)
    existing=$(printf '%s\n' $old | grep "/$sha\.$ext\$" || true)
    if [ -n "$existing" ]; then
        run -X PATCH "$api/gallery?url=$(uri "$existing")&$fields" -H "Authorization: ${MODRINTH_TOKEN:-}" -H "$agent"
        kept="$kept$existing "
        echo "kept $file"
    else
        run -X POST "$api/gallery?ext=$ext&$fields" -H "Authorization: ${MODRINTH_TOKEN:-}" -H "$agent" \
            -H "Content-Type: image/$ext" --data-binary "@docs/media/$file"
        echo "uploaded $file"
    fi
    ordering=$((ordering + 1))
done < docs/media/gallery.tsv

for url in $old; do
    case "$kept" in *" $url "*) continue ;; esac
    run -X DELETE "$api/gallery?url=$(uri "$url")" -H "Authorization: ${MODRINTH_TOKEN:-}" -H "$agent"
    echo "removed $url"
done
echo "Gallery of $project: $ordering images"
