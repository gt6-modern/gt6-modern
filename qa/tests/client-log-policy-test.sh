#!/usr/bin/env bash

set -Eeuo pipefail

script_directory="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
source "$script_directory/../client-log-policy.sh"

fixture_directory="$(mktemp -d)"
trap 'rm -rf -- "$fixture_directory"' EXIT

assert_clean() {
    local name="$1"
    local line="$2"
    local fixture="$fixture_directory/$name.log"
    printf '%s\n' "$line" > "$fixture"
    if gt6_client_log_has_failure "$fixture" >/dev/null; then
        printf 'Expected clean fixture to pass: %s\n' "$name" >&2
        exit 1
    fi
}

assert_failure() {
    local name="$1"
    local line="$2"
    local fixture="$fixture_directory/$name.log"
    printf '%s\n' "$line" > "$fixture"
    if ! gt6_client_log_has_failure "$fixture" >/dev/null; then
        printf 'Expected malicious fixture to fail: %s\n' "$name" >&2
        exit 1
    fi
}

assert_clean benign \
    "[Render thread/WARN] [minecraft/BlockStateModelLoader]: Exception loading blockstate definition: gt6modern:oil"
assert_failure illegal-state \
    "[Render thread/ERROR] [example/]: java.lang.IllegalStateException while loading gt6modern"
assert_failure reverse-order \
    "[Render thread/ERROR] [example/]: gt6modern resource raised RuntimeException"
assert_failure nonfatal-gt6-exception \
    "[Render thread/WARN] [example/]: Exception resolving gt6modern:oil"
assert_failure fatal \
    "[Render thread/FATAL] [example/]: unrecoverable client failure"
assert_failure mod-loading \
    "[Render thread/ERROR] [example/]: ModLoadingException for unrelated namespace"
assert_failure failed-mod \
    "[Render thread/ERROR] [example/]: Failed to load mod gt6modern"
assert_failure wrong-category-lookalike \
    "[Render thread/WARN] [minecraft/OtherModelLoader]: Exception loading blockstate definition: gt6modern:oil"
assert_failure wrong-level-lookalike \
    "[Render thread/ERROR] [minecraft/BlockStateModelLoader]: Exception loading blockstate definition: gt6modern:oil"

printf 'client log policy fixtures passed\n'
