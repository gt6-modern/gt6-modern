#!/usr/bin/env python3
"""Point the provenance ledger's *modern* paths at the snake_case directories (#403).

The ledger records each imported file as ``<legacy path> -> <modern path> SHA-256 <hash>``.
Only the modern half changes here: the legacy half keeps its pinned spelling, and the two are
distinguishable by prefix (legacy ``textures/blocks/machines/…``, modern
``textures/block/machine/…``), so a plain substring replace cannot cross them.

Usage:
    python tools/provenance/rename_multiblockmains.py [--check]
"""
from __future__ import annotations

import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
DOC = REPO / "docs/assets/ASSET_PROVENANCE.md"

MODERN = "textures/block/machine/multiblockmains/"
RENAMES = {
    "tankwood": "tank_wood",
    "tankmetal": "tank_metal",
    "logisticscore": "logistics_core",
    "lightningrod": "lightning_rod",
    "bedrockdrill": "bedrock_drill",
    "largeheatexchanger": "large_heat_exchanger",
    "largeboiler": "large_boiler",
    "largeturbine": "large_turbine",
    "largedynamo": "large_dynamo",
    "gasturbine": "gas_turbine",
}

# The sentences that asserted the old convention (plural and singular forms).
OLD_CLAIMS = [
    ("Directory names keep the loader's own spelling, without underscores.",
     "Directory names are snake_case (#403), not the loader's spelling; the legacy name stays"
     " traceable through the legacy path on every row below."),
    ("Directory name keeps the loader's own spelling, without underscores.",
     "Directory name is snake_case (#403), not the loader's spelling; the legacy name stays"
     " traceable through the legacy path on every row below."),
]


def main(argv: list[str]) -> int:
    check_only = "--check" in argv
    text = DOC.read_text(encoding="utf-8")

    counts: dict[str, int] = {}
    updated = text
    for old, new in RENAMES.items():
        needle = f"{MODERN}{old}/"
        counts[old] = updated.count(needle)
        updated = updated.replace(needle, f"{MODERN}{new}/")

    claims = 0
    for old, new in OLD_CLAIMS:
        claims += updated.count(old)
        updated = updated.replace(old, new)

    total = sum(counts.values())
    print(f"modern path references rewritten: {total}")
    for old in RENAMES:
        print(f"  {old:22s} -> {RENAMES[old]:22s} {counts[old]}")
    print(f"stale convention sentences rewritten: {claims}")

    leftover = [f"{MODERN}{old}/" for old in RENAMES if f"{MODERN}{old}/" in updated]
    print(f"leftover old-style modern paths: {len(leftover)}")
    for item in leftover:
        print(f"  ! {item}")

    if check_only:
        print("check only: no file written")
        return 0

    DOC.write_text(updated, encoding="utf-8", newline="")
    print("wrote docs/assets/ASSET_PROVENANCE.md")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
