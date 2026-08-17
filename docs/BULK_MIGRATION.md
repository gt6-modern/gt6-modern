# Bulk content migration workflow

Phase 12 separates discovery, human review and code/data generation. A legacy
syntax match is never equivalent to a modern design decision.

## T120 discovery boundary

The `migration-tools` module scans the read-only GT6 reference at
`3703e40308c8c030763fd6297dea8b210d2a77b1`. Its first snapshot contains:

| Category | Candidates |
|---|---:|
| Materials | 1,115 |
| Prefixes/forms | 452 |
| Recipes and recipe maps | 3,187 |
| Machine classes | 255 |
| Fluid aliases | 453 |
| Cover classes/registrations | 78 |
| Worldgen classes/registrations | 346 |
| Total | 5,886 |

These counts describe syntax candidates, not unique gameplay objects and not
completed content. Recipe registration calls and some cover registrations are
intentionally classified as heuristic review work. Alias-heavy legacy tables
can produce more than one candidate for one eventual modern identity.

Every reviewed mapping must cite its T120 `entryKey`, decide a stable modern
ID, document intentional differences and remain small enough to inspect. T121+
generators may consume only reviewed mapping files; they must reject raw
inventory entries and unknown source hashes.

## Reproducibility

`generateLegacyInventory` writes the tracked snapshot.
`verifyLegacyInventory` regenerates it and compares exact UTF-8 bytes. The root
`check` task depends on that verifier. The inventory excludes timestamps and
absolute paths, so another checkout of the same source commit produces the same
files and aggregate digest.
