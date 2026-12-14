#!/usr/bin/env bash
# Prints the Modrinth project description: the README up to «Development», without its title,
# with images (docs/media/) and every other relative link pointing at GitHub. Used by `publishMods` on every release
# (build.fabric.gradle.kts) and by .github/workflows/modrinth-description.yml when the README changes.
set -euo pipefail
cd "$(dirname "$0")/.."
repo=$(scripts/github-repo.sh)
github="https://github.com/$repo"
raw="https://raw.githubusercontent.com/$repo/main"
tail -n +2 README.md |
    awk '/^## Development/ { exit } { print }' |
    sed -E -e "s#\]\((docs/media/[^)]*)\)#](${raw}/\1)#g" \
        -e "s#\]\(([^):\#][^):]*)\)#](${github}/blob/main/\1)#g" |
    sed -e '/./,$!d' | sed -e ':a' -e '/^\n*$/{$d;N;ba' -e '}'
