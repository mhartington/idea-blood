#!/usr/bin/env bash
# Raises `version` in gradle.properties and prints the new one.
# Refuses when CHANGELOG.md has nothing to release.
set -euo pipefail
cd "$(dirname "$0")/../.."

part=${1:?usage: bump-version.sh patch|minor|major}
current=$(sed -n 's/^version *= *//p' gradle.properties)
[[ $current =~ ^([0-9]+)\.([0-9]+)\.([0-9]+)$ ]] || { echo "unexpected version '$current' in gradle.properties" >&2; exit 1; }
major=${BASH_REMATCH[1]} minor=${BASH_REMATCH[2]} patch=${BASH_REMATCH[3]}
case $part in
  major) next="$((major + 1)).0.0" ;;
  minor) next="$major.$((minor + 1)).0" ;;
  patch) next="$major.$minor.$((patch + 1))" ;;
  *) echo "unknown part '$part': use patch, minor or major" >&2; exit 1 ;;
esac

awk '/^## /{on = /\[Unreleased\]/; next} on && /^[-*] /{found = 1} END{exit !found}' CHANGELOG.md ||
  { echo "nothing under [Unreleased] in CHANGELOG.md" >&2; exit 1; }

sed "s/^version *=.*/version = $next/" gradle.properties > gradle.properties.tmp
mv gradle.properties.tmp gradle.properties
echo "$next"
