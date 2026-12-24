#!/usr/bin/env python3
"""Repair absolute staging paths in ASSET_PROVENANCE.md (#484).

Rows in this file were recorded as ``- `E:/src/gt6-modern/.wt/f02/<rel>` SHA-256 `<hex>` ``,
where ``.wt/f02`` is a local staging directory that is not part of the repository, so nobody
else can resolve the source. Some rows also glue several such absolute paths into one
backtick token, because the files were byte-identical and got collapsed.

The rewrite is mechanical and self-checking:

* the family comes from the nearest ``- **<family>**`` bullet;
* each glued token is split on the absolute prefix;
* for every split file the legacy and modern repository paths are derived;
* a candidate is accepted only when it is **the file the row recorded** — its SHA-256 must
  equal the hash on the line (``.mcmeta`` compares with line endings normalised, see #446);
* only fully verified rows are rewritten, one line per file.

Anything that does not verify is left untouched and reported, never guessed.

Usage:
    python tools/provenance/repair_staging_paths.py [--check]
"""
from __future__ import annotations

import hashlib
import re
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
DOC = REPO / "docs/assets/ASSET_PROVENANCE.md"

STAGING = "E:/src/gt6-modern/.wt/f02/"
FAMILY = re.compile(r"^- \*\*(?P<family>[^*]+)\*\*.*$")
ROW = re.compile(
    r"^(?P<indent>\s*)- `(?P<paths>[^`]*E:/src/gt6-modern/\.wt/f02/[^`]*)`"
    r" SHA-256 `(?P<hash>[0-9A-Fa-f]{64})`\s*$"
)

LEGACY_ROOT = "legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines"
LEGACY_BLOCKS = "legacy-reference/src/main/resources/assets/gregtech/textures/blocks"
MODERN_ROOT = "neoforge/src/main/resources/assets/gt6modern/textures/block/machine"

ICONSETS: dict[str, str] | None = None


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1 << 16), b""):
            digest.update(chunk)
    return digest.hexdigest().upper()


def normalized_digest(path: Path) -> str:
    return hashlib.sha256(path.read_bytes().replace(b"\r\n", b"\n")).hexdigest().upper()


def split_rels(token: str) -> list[str]:
    parts = token.split(STAGING)
    # A glued token can end with the separator, which would leave an empty or
    # slash-terminated tail.
    return [part.strip("/") for part in parts if part.strip("/")]


def matches(path: Path, rel: str, recorded: str) -> bool:
    """Whether ``path`` is the file the row recorded.

    Raw bytes must hash to the recorded value. The one exception is ``.mcmeta``: the pinned
    legacy tree keeps CRLF while this repository normalises resource files to LF (#446), so
    those compare with line endings normalised instead.
    """
    if not path.is_file():
        return False
    if sha256(path) == recorded:
        return True
    return rel.endswith(".mcmeta") and normalized_digest(path) == recorded


def iconset_index() -> dict[str, str]:
    """Iconsets keyed by a separator- and case-insensitive name, built once."""
    root = REPO / "legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets"
    index: dict[str, str] = {}
    if not root.is_dir():
        return index
    for path in root.glob("*.png"):
        key = path.stem.replace("_", "").upper()
        index.setdefault(key, str(path.relative_to(REPO)).replace("\\", "/"))
    return index


HASH_INDEX: dict[str, list[str]] | None = None


def legacy_hash_index() -> dict[str, list[str]]:
    """SHA-256 -> legacy texture paths, built once from the pinned tree.

    Only used as the final fallback, and only when it yields exactly one hit: a hash that
    matches two files does not identify a source, so it must not be recorded as one.
    """
    global HASH_INDEX
    if HASH_INDEX is not None:
        return HASH_INDEX
    root = REPO / "legacy-reference/src/main/resources/assets/gregtech/textures"
    index: dict[str, list[str]] = {}
    if root.is_dir():
        for path in root.rglob("*.png"):
            try:
                index.setdefault(sha256(path), []).append(
                    str(path.relative_to(REPO)).replace("\\", "/"))
            except OSError:
                continue
    HASH_INDEX = index
    return index


def resolve_legacy(family: str, rel: str, recorded: str) -> str | None:
    """The legacy relative path for a family/rel pair, or None when no candidate verifies.

    Machine art lives under ``textures/blocks/machines/<family>``; a few families (the
    certificate set, for one) sit directly under ``textures/blocks``, and a handful of rows
    name an *asset set* whose single source is an ``iconsets`` sprite (``CRATE.png``,
    ``GEARBOX.png``, ``ANEUTRONIC_FUSION_TOP.png``).

    Every candidate is accepted only when it is the file the row recorded (see ``matches``),
    so a wrong candidate cannot produce a wrong ledger entry: the fallbacks extend reach
    without turning the rewrite into a guess.
    """
    for root in (LEGACY_ROOT, LEGACY_BLOCKS):
        candidate = f"{root}/{family}/{rel}"
        if matches(REPO / candidate, rel, recorded):
            return candidate

    global ICONSETS
    if ICONSETS is None:
        ICONSETS = iconset_index()

    stem = rel.rsplit("/", 1)[-1].removesuffix(".png")
    flat_rel = rel.removesuffix(".png").replace("/", "_")
    for name in (stem, f"{family}_{stem}", f"{family}{stem}", flat_rel, f"{family}_{flat_rel}"):
        candidate = ICONSETS.get(name.replace("/", "").replace("_", "").upper())
        if candidate is not None and matches(REPO / candidate, rel, recorded):
            return candidate

    # Last resort: the content itself. If exactly one file in the pinned legacy texture tree
    # hashes to the recorded value, that file *is* the source, whatever its name - which is how
    # rows whose modern directory was renamed (plate_gem <- plateGem) or whose sprite uses a
    # different singular (coin/sides <- COIN_SIDE) get resolved without anyone guessing a name.
    # Two or more hits stay unresolved: then the hash does not identify a single source.
    hits = legacy_hash_index().get(recorded, ())
    if len(hits) == 1:
        return hits[0]
    return None


def main(argv: list[str]) -> int:
    check_only = "--check" in argv

    with DOC.open(encoding="utf-8", newline="") as handle:
        text = handle.read()
    lines = text.split("\n")

    out: list[str] = []
    family = None
    rewritten_rows = 0
    split_files = 0
    exceptions: list[str] = []

    for number, line in enumerate(lines, start=1):
        bare = line.rstrip("\r")
        family_match = FAMILY.match(bare)
        if family_match:
            family = family_match.group("family").replace("\\", "/").strip()
            out.append(line)
            continue

        row = ROW.match(bare)
        if not row:
            out.append(line)
            continue

        if family is None:
            exceptions.append(f"line {number}: staging path with no family heading above it")
            out.append(line)
            continue

        recorded = row.group("hash").upper()
        rels = split_rels(row.group("paths"))
        if not rels:
            exceptions.append(f"line {number}: staging token had no path after the prefix")
            out.append(line)
            continue

        verified: list[tuple[str, str]] = []
        for rel in rels:
            modern = f"{MODERN_ROOT}/{family}/{rel}"
            modern_path = REPO / modern
            legacy = resolve_legacy(family, rel, recorded)
            if legacy is None:
                exceptions.append(f"line {number}: no verified legacy source for {family}/{rel}")
                break
            if not modern_path.is_file():
                exceptions.append(f"line {number}: modern file missing: {modern}")
                break
            if sha256(modern_path) != recorded:
                exceptions.append(f"line {number}: modern hash mismatch: {modern}")
                break
            verified.append((legacy, modern))
        else:
            indent = row.group("indent")
            for legacy, modern in verified:
                out.append(f"{indent}- `{legacy}` -> `{modern}` SHA-256 `{recorded}`")
            rewritten_rows += 1
            split_files += len(verified)
            continue

        out.append(line)

    rewritten = "\n".join(out)
    remaining = rewritten.count(STAGING)

    print(f"rows rewritten: {rewritten_rows}")
    print(f"files emitted:  {split_files}")
    print(f"exceptions:     {len(exceptions)}")
    for exception in exceptions:
        print(f"  ! {exception}")
    print(f"staging paths remaining: {remaining}")

    if check_only:
        # `--check` answers one question: is the document on disk already final? It must fail
        # whenever the write path would change the file - including rows that resolve perfectly,
        # because check mode does not write them back - as well as whenever a row cannot be
        # resolved at all. (A gate that only looked at `remaining` would report success while
        # the untouched file still held every staging path.)
        if rewritten != text or remaining or exceptions:
            print(
                f"check failed: {rewritten_rows} row(s) would be rewritten, "
                f"{remaining} staging path(s) unresolvable, "
                f"{len(exceptions)} unresolved row(s)"
            )
            return 1
        print("check only: the document is already final")
        return 0

    if rewritten == text:
        print("nothing to write")
        return 0

    with DOC.open("w", encoding="utf-8", newline="") as handle:
        handle.write(rewritten)
    print(f"wrote {DOC.relative_to(REPO)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
