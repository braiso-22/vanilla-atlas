#!/usr/bin/env bash
# Prints the GitHub repository of this mod as owner/name: from GitHub Actions, or else from the
# `origin` remote. Used by the Modrinth scripts so that they work in every mod of the template.
set -euo pipefail
if [ -n "${GITHUB_REPOSITORY:-}" ]; then
    echo "$GITHUB_REPOSITORY"
else
    git -C "$(dirname "$0")/.." remote get-url origin | sed -E 's#^.*github\.com[:/]##; s#\.git$##'
fi
