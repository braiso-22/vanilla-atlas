#!/usr/bin/env bash
# Prints the Modrinth project description: the README up to «Development», without its title,
# with images and links pointing at GitHub. Used by `publishMods` on every release
# (build.fabric.gradle.kts) and by .github/workflows/modrinth-description.yml when the README changes.
set -euo pipefail
cd "$(dirname "$0")/.."
github="https://github.com/braiso-22/vanilla-atlas"
raw="https://raw.githubusercontent.com/braiso-22/vanilla-atlas/main"
tail -n +2 README.md |
    awk '/^## Development/ { exit } { print }' |
    sed -e "s#](docs/media/#](${raw}/docs/media/#g" -e "s#](docs/#](${github}/blob/main/docs/#g" |
    sed -e '/./,$!d' | sed -e ':a' -e '/^\n*$/{$d;N;ba' -e '}'
