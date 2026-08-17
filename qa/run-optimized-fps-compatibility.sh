#!/usr/bin/env bash

set -Eeuo pipefail

script_directory="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
repository_root="$(cd -- "$script_directory/.." && pwd)"
manifest="$script_directory/compatibility/optimized-fps-1.21.1-3.1.23.json"
cache_directory="$repository_root/neoforge/build/compatibility-cache"

fail() {
    printf '[GT6 compatibility QA] ERROR: %s\n' "$*" >&2
    exit 1
}

mapfile -t pack_values < <(
    python3 - "$manifest" <<'PY'
import json
import sys

with open(sys.argv[1], encoding="utf-8") as stream:
    manifest = json.load(stream)
for key in ("version", "minecraft", "neoforge", "download_url", "sha256"):
    print(manifest[key])
PY
)
[[ ${#pack_values[@]} -eq 5 ]] || fail "Invalid compatibility manifest: $manifest"

pack_version="${pack_values[0]}"
minecraft_version="${pack_values[1]}"
neoforge_version="${pack_values[2]}"
download_url="${pack_values[3]}"
expected_sha256="${pack_values[4]}"
mrpack="$cache_directory/optimized-fps-$pack_version.mrpack"
mkdir -p "$cache_directory"

if [[ -f $mrpack ]]; then
    actual_sha256="$(sha256sum "$mrpack" | cut -d' ' -f1)"
else
    temporary="$(mktemp "$cache_directory/.optimized-fps.XXXXXX.mrpack")"
    trap 'rm -f -- "$temporary"' EXIT
    curl -fL --retry 3 --user-agent 'GT6ModernCompatibilityQA/1.0' \
        "$download_url" -o "$temporary"
    actual_sha256="$(sha256sum "$temporary" | cut -d' ' -f1)"
    [[ $actual_sha256 == "$expected_sha256" ]] \
        || fail "mrpack SHA-256 mismatch: $actual_sha256"
    mv -- "$temporary" "$mrpack"
    trap - EXIT
fi
[[ $actual_sha256 == "$expected_sha256" ]] \
    || fail "Cached mrpack SHA-256 mismatch: $actual_sha256"

GT6_VISUAL_MRPACK="$mrpack" \
GT6_VISUAL_MINECRAFT_VERSION="$minecraft_version" \
GT6_VISUAL_PACK_NEOFORGE_VERSION="$neoforge_version" \
    exec bash "$script_directory/run-visual-qa.sh"
