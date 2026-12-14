#!/usr/bin/env bash
# Brings the shared parts of the template (https://github.com/braiso-22/minecraft-mod-template)
# into this mod: build scripts, workflows, scripts, DomainRuleTest, the client tests' ClientCompat,
# docs/requisitos/plantilla.md and
# the common block of CLAUDE.md (between `<!-- plantilla:inicio -->` and `<!-- plantilla:fin -->`).
# Everything else (stonecutter.properties.toml, src/, the rest of CLAUDE.md and docs/) is the mod's.
#
# Leaves the changes committed on a new branch `plantilla/<date>` for review; nothing is pushed.
#
#   scripts/sync-template.sh                 # from GitHub
#   scripts/sync-template.sh ../plantilla    # from a local checkout of the template
# Read whole before running (the braces and the final exit): the script copies itself over.
{
set -euo pipefail
cd "$(dirname "$0")/.."

source=${1:-https://github.com/braiso-22/minecraft-mod-template.git}
begin='<!-- plantilla:inicio -->'
end='<!-- plantilla:fin -->'

# Shared files, as paths in the template. DomainRuleTest and the client tests' ClientCompat are
# copied to this mod's package.
shared=(
    settings.gradle.kts
    stonecutter.gradle.kts
    build.fabric.gradle.kts
    build.neoforge.gradle.kts
    gradle.properties
    gradlew
    gradlew.bat
    gradle/wrapper/gradle-wrapper.jar
    gradle/wrapper/gradle-wrapper.properties
    .gitattributes
    .gitignore
    .github/workflows/build.yml
    .github/workflows/modrinth-description.yml
    .github/workflows/modrinth-gallery.yml
    scripts/github-repo.sh
    scripts/modrinth-description.sh
    scripts/modrinth-gallery.sh
    scripts/sync-template.sh
    docs/requisitos/plantilla.md
)
template_package=examplemod

[ -z "$(git status --porcelain)" ] || { echo "Commit or stash your changes first" >&2; exit 1; }
property() { sed -n "s/^$1 *= *\"\(.*\)\"/\1/p" stonecutter.properties.toml; }
package=$(property 'mod\.package')
[ -n "$package" ] || { echo "stonecutter.properties.toml has no mod.package" >&2; exit 1; }
grep -qF "$begin" CLAUDE.md && grep -qF "$end" CLAUDE.md ||
    { echo "CLAUDE.md has no $begin ... $end block" >&2; exit 1; }

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
if [ -d "$source" ]; then
    git -C "$source" archive HEAD | tar -x -C "$tmp"
    revision=$(git -C "$source" rev-parse --short HEAD)
else
    git clone --quiet --depth 1 "$source" "$tmp"
    revision=$(git -C "$tmp" rev-parse --short HEAD)
fi

# Stonecutter rewrites this line when switching versions: keep this mod's
active=$(grep '^stonecutter active ' stonecutter.gradle.kts || true)

for file in "${shared[@]}"; do
    mkdir -p "$(dirname "$file")"
    cp -p "$tmp/$file" "$file" # -p: keeps the template's mode (gradlew must stay executable)
done
[ -z "$active" ] || sed -i.bak "s/^stonecutter active .*/$active/" stonecutter.gradle.kts && rm -f stonecutter.gradle.kts.bak

rule_dir="src/test/kotlin/${package//.//}/domain"
mkdir -p "$rule_dir"
sed "s/^package $template_package\.domain$/package $package.domain/" \
    "$tmp/src/test/kotlin/$template_package/domain/DomainRuleTest.kt" > "$rule_dir/DomainRuleTest.kt"
gametest_dir="src/gametest/kotlin/${package//.//}/gametest"
mkdir -p "$gametest_dir"
sed "s/^package $template_package\.gametest$/package $package.gametest/" \
    "$tmp/src/gametest/kotlin/$template_package/gametest/ClientCompat.kt" > "$gametest_dir/ClientCompat.kt"

# The common block of CLAUDE.md, from the template, in place of this mod's
awk -v begin="$begin" -v end="$end" -v block="$tmp/CLAUDE.md" '
    $0 == begin {
        while ((getline line < block) > 0) {
            if (line == begin) copying = 1
            if (copying) print line
            if (line == end) break
        }
        skipping = 1
        next
    }
    skipping && $0 == end { skipping = 0; next }
    !skipping { print }
' CLAUDE.md > "$tmp/CLAUDE.md.new"
mv "$tmp/CLAUDE.md.new" CLAUDE.md

if [ -z "$(git status --porcelain)" ]; then
    echo "Already up to date with the template ($revision)"
    exit 0
fi
branch="plantilla/$(date +%Y-%m-%d)-$revision"
git switch --quiet -c "$branch" ||
    { echo "Branch $branch already exists: the changes are left uncommitted here" >&2; exit 1; }
git add -A
git commit --quiet -m "Sync with the template ($revision)"
git --no-pager show --stat --format='%s' HEAD
echo
echo "On branch $branch. Review it, run ./gradlew build, then merge or open a pull request."
exit
}
