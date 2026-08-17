# GT6 bulk migration tools

This Java 21 module turns the pinned legacy source into review queues. It does
not compile legacy code and does not approve or register any generated entry.

## T120 inventory

From the repository root:

```bash
./gradlew :migration-tools:generateLegacyInventory
./gradlew :migration-tools:verifyLegacyInventory
```

The generator scans the exact commit declared by `legacy_reference_commit` and
writes three deterministic files under `migration/generated/`:

- `legacy-inventory.json`: candidates grouped into materials, prefixes/forms,
  recipes, machines, fluids, covers and worldgen;
- `legacy-provenance.json`: stable entry keys mapped to source evidence;
- `legacy-inventory-summary.json`: counts and the review boundary.

Each candidate records a source-relative path, one-based line number, SHA-256
of the complete source file, normalized evidence, extraction confidence and
`UNREVIEWED` state. Syntax-exact means only that the parser recognized the
source construct; it does not mean the behavior is safe to migrate unchanged.

The checked-in T120 snapshot contains 5,886 candidates. All 5,886 require
review. Known Copper, dust, Crusher, Steam Engine, steam, Shutter and large
Copper-vein sentinels make parser drift fail closed. `check` also regenerates
the report in memory and rejects any stale tracked output.

## T121–T126 reviewed content

The reviewed generator never reads an `UNREVIEWED` row as executable content.
It reads the sorted approved JSON batches under `migration/reviewed`, enforces
the 20–50 material limit per file, cross-checks every cited `entryKey` against
the pinned T120 snapshot, and merges batches only after global collision
validation:

```bash
./gradlew :migration-tools:generateReviewedContent
./gradlew :migration-tools:verifyReviewedContent
```

The first batch emits 20 pure-core materials, 100 valid material/form items,
four already-reviewed Crusher definitions, presentation mappings and the
translation/content QA reports documented in `docs/BULK_MIGRATION.md`.
Generation is deterministic and exact verification is part of root `check`.
