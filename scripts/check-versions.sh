#!/usr/bin/env bash
# Run shared HUD checks with each version's wrapper and matching JDK.
set -euo pipefail
cd "$(dirname "$0")/.."
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-$PWD/.gradle}"
if (( $# == 0 )); then
    for project in versions/*/gradlew; do
        set -- "$@" "$(basename "$(dirname "$project")")"
    done
fi
failed=()
for version in "$@"; do
    if [[ ! $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ || ! -x versions/$version/gradlew ]]; then
        echo "Unknown version: $version" >&2
        exit 2
    fi
    echo "== Minecraft $version =="
    nix develop ".#mc${version//./}" -c "versions/$version/gradlew" -p "versions/$version" check || failed+=("$version")
done
if (( ${#failed[@]} )); then
    echo "Failed: ${failed[*]}" >&2
    exit 1
fi
