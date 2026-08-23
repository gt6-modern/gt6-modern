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
  recipes, machines, fluids, covers, worldgen, standalone items, blocks,
  MultiTile registrations, entities, energy/transport types and asset files;
- `legacy-provenance.json`: stable entry keys mapped to source evidence;
- `legacy-inventory-summary.json`: counts and the review boundary.

Each candidate records a source-relative path, one-based line number, SHA-256
of the complete source file, normalized evidence, extraction confidence and
`UNREVIEWED` state. Syntax-exact means only that the parser recognized the
source construct; it does not mean the behavior is safe to migrate unchanged.

The original seven-category snapshot contained 5,886 candidates but did not
cover the complete player-visible content surface. Schema 2 additionally
inventories standalone item registrations/classes, block registrations/classes,
MultiTile registrations, entities, energy/transport types and every legacy
asset file, for 28,680 candidates across 13 categories. All candidates require
review. Cross-category sentinels make parser
drift fail closed. `check` also regenerates the report in memory and rejects any
stale tracked output.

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
translation/content QA reports documented in `docs/topics/BULK_MIGRATION.md`.
Generation is deterministic and exact verification is part of root `check`.

## T127F progression reachability

The offline progression checker computes whether each migrated recipe is
reachable from an explicit world-generation initial set and writes the
deterministic `migration/generated/progression-report.json` (per-recipe
blocking reasons, dead ends, dependency cycles):

```bash
./gradlew :migration-tools:generateProgressionReport
./gradlew :migration-tools:verifyProgressionReport
```

The initial-obtainable assumptions (starter ore-vein items, no fluids,
chance/template-input policies) are recorded inside the report itself and
locked by `ProgressionReachabilityCheckerTest`.

## T128 semantic coverage

Reviewed terminal resolutions live under `migration/resolutions`. Generate or
verify the fail-closed ledger with:

```bash
./gradlew :migration-tools:generateSemanticCoverage
./gradlew :migration-tools:verifySemanticCoverage
```

The normal verifier keeps the current pending count visible and is part of
`check`. The Phase 12 exit gate is deliberately separate and fails until every
schema-2 inventory row has a terminal reviewed resolution:

```bash
./gradlew :migration-tools:verifyPhase12Coverage
```
