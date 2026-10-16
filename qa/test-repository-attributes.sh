#!/usr/bin/env bash

set -euo pipefail

repository_root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
temporary_root="$(mktemp -d "${TMPDIR:-/tmp}/gt6-repository-attributes.XXXXXX")"
trap 'rm -rf -- "$temporary_root"' EXIT

# Test the repository contract, not attributes supplied by the contributor's
# global config or templates. Clear the repository-local environment variables
# listed by `git rev-parse --local-env-vars` for init as well as later commands.
git_clean() (
    unset GIT_ALTERNATE_OBJECT_DIRECTORIES GIT_CONFIG GIT_CONFIG_PARAMETERS \
        GIT_CONFIG_COUNT GIT_OBJECT_DIRECTORY GIT_DIR GIT_WORK_TREE \
        GIT_IMPLICIT_WORK_TREE GIT_GRAFT_FILE GIT_INDEX_FILE \
        GIT_NO_REPLACE_OBJECTS GIT_REPLACE_REF_BASE GIT_PREFIX \
        GIT_SHALLOW_FILE GIT_COMMON_DIR
    export GIT_CONFIG_NOSYSTEM=1 GIT_CONFIG_GLOBAL=/dev/null
    git -c core.attributesFile=/dev/null "$@"
)

git_fixture() {
    git_clean -C "$fixture" "$@"
}

assert_attribute() {
    local path="$1" attribute="$2" expected="$3" actual
    actual="$(git_fixture check-attr "$attribute" -- "$path")"
    if [[ "$actual" != "$path: $attribute: $expected" ]]; then
        printf 'FAIL: expected %s: %s: %s; got %s\n' \
            "$path" "$attribute" "$expected" "$actual" >&2
        exit 1
    fi
}

run_contract() (
for autocrlf in false true input; do
    fixture="$temporary_root/$autocrlf"
    git_clean init --quiet --template= "$fixture"
    git_fixture config core.autocrlf "$autocrlf"
    cp -- "$repository_root/.gitattributes" "$fixture/.gitattributes"
    mkdir -p "$fixture/assets/nested" "$temporary_root/expected-$autocrlf"
    expected_root="$temporary_root/expected-$autocrlf"

    # Preserve all prior LF rules, plus animation metadata (including .png.mcmeta).
    for path in .gitattributes .gitignore .gitmodules gradlew \
        sample.gradle sample.java sample.json sample.md sample.properties \
        sample.toml sample.tsv sample.yaml sample.sh sample.pl \
        assets/nested/animation.png.mcmeta; do
        assert_attribute "$path" text set
        assert_attribute "$path" eol lf
    done
    assert_attribute script.bat text set
    assert_attribute script.bat eol crlf
    assert_attribute unlisted.extension text auto

    printf '{\n  "animation": {"frametime": 2}\n}\n' > "$expected_root/animation.png.mcmeta"
    cp -- "$expected_root/animation.png.mcmeta" "$fixture/assets/nested/animation.png.mcmeta"
    for extension in png ogg wav dds jar; do
        path="assets/nested/sample.$extension"
        assert_attribute "$path" text unset
        assert_attribute "$path" diff unset
        assert_attribute "$path" merge unset
        # Deliberately text-looking bytes defeat reliance on Git's binary sniff.
        # Both LF and CRLF must survive add and checkout verbatim.
        printf 'asset header\r\nasset payload\nasset trailer\r\n' > "$expected_root/sample.$extension"
        cp -- "$expected_root/sample.$extension" "$fixture/$path"
    done
    git_fixture add -- .gitattributes assets
    for name in animation.png.mcmeta sample.png sample.ogg sample.wav sample.dds sample.jar; do
        path="assets/nested/$name"
        git_fixture cat-file blob ":$path" > "$temporary_root/blob"
        cmp -- "$expected_root/$name" "$temporary_root/blob"
        rm -- "$fixture/$path"
    done
    git_fixture checkout-index --all
    for name in animation.png.mcmeta sample.png sample.ogg sample.wav sample.dds sample.jar; do
        cmp -- "$expected_root/$name" "$fixture/assets/nested/$name"
    done
    printf 'PASS: attributes and byte-preserving add/checkout (core.autocrlf=%s)\n' "$autocrlf"
done
)

run_contract

# A caller may launch this from a worktree/hook with repository selectors set.
# Prove those selectors cannot redirect either init or index writes outside the
# fixtures. The sentinel is itself disposable, never the caller's repository.
sentinel="$temporary_root/protected"
git_clean init --quiet --template= "$sentinel/worktree"
printf 'Do not touch this external index.\n' > "$sentinel/index"
cp -a -- "$sentinel" "$temporary_root/protected-before"
(
    export GIT_DIR="$sentinel/worktree/.git"
    export GIT_COMMON_DIR="$sentinel/worktree/.git"
    export GIT_WORK_TREE="$sentinel/worktree"
    export GIT_INDEX_FILE="$sentinel/index"
    run_contract
)
diff -r -- "$temporary_root/protected-before" "$sentinel"
printf 'PASS: inherited Git directory/worktree/common-directory/index selectors leave sentinel unchanged\n'
