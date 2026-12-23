# Bulk content migration workflow

Phase 12 separates discovery, human review and code/data generation. A legacy
syntax match is never equivalent to a modern design decision.

## T120 discovery boundary

The `migration-tools` module scans the read-only GT6 reference at
`3703e40308c8c030763fd6297dea8b210d2a77b1`. The current comment-aware
declaration snapshot contains:

| Category | Candidates |
|---|---:|
| Materials | 1,497 |
| Prefixes/forms | 452 |
| Recipes and recipe maps | 3,169 |
| Machine classes | 255 |
| Fluid aliases | 453 |
| Cover classes/registrations | 78 |
| Worldgen classes/registrations | 346 |
| Standalone item registrations/classes | 1,123 |
| Block registrations/classes | 167 |
| MultiTile registrations | 1,354 |
| Entities | 4 |
| Energy/transport types | 82 |
| Asset files | 20,139 |
| Total | 29,119 |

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

## T121–T126 reviewed generation boundary

`migration/reviewed/batch-001-metals.json` is the first executable review
input. It is deliberately separate from the 29,119-row discovery inventory.
The generator reads every sorted JSON batch in that directory, preserves each
20–50-material review boundary, then performs global ID/key collision checks
before emitting one accumulated runtime catalog. A later batch therefore adds
to rather than overwrites earlier content. The generator rejects an unapproved
batch, a mismatched legacy commit, an
unknown T120 source key, duplicate/colliding IDs or translation keys,
unsupported forms/tags, invalid elemental data and a batch outside the 20–50
material review window.

From the repository root:

```bash
./gradlew :migration-tools:generateReviewedContent
./gradlew :migration-tools:verifyReviewedContent
```

Generation writes pure-core material and recipe Java, NeoForge presentation
data, reviewed form/content catalogs, translation diffs, community-key
reconciliation, localization QA and a payload manifest. `check` regenerates all
ten outputs in memory and rejects byte drift.

Batch 001 contains 20 elemental metals and exactly 100 supported item variants
(dust, small dust, tiny dust, ingot and nugget). It does not grant ore forms,
machine recipes or broader processing semantics. The four generated Crusher
recipes are the previously reviewed starter definitions, moved behind the same
source/provenance gate without changing their behavior.

## T127A–T127H batch procedure

For every later batch:

1. select T120 entries and inspect the pinned source;
2. record a small reviewed mapping with intentional differences;
3. generate and review the exact diff;
4. run datagen twice and compare aggregate digests;
5. run unit, resource, dedicated-server and applicable graphical checks;
6. update decisions, mapping, parity and provenance before committing.

Raw T120 candidates never become runtime registrations. Other covers,
transport families and RU/HU/EU are introduced when a real machine batch first
requires them, but every base-GT6 dependency must be present before the T129
Phase 12 exit gate.

T127D closes that shared dependency layer before the machine expansion:
four native energy families, 1,096 loader-expanded transport definitions and
83 attachment definitions are now cataloged and tested. All 78 cover discovery
entries are terminal. Energy/transport discovery has zero unreviewed entries:
19 are migrated, nine optional Flux endpoints are Phase 13 compatibility and
54 machine-bearing classes remain partial until their actual T127E machines
exist. This is dependency closure, not Phase 12 completion.

The 20-material batch 001 is a proven pipeline trial. It does not complete
Phase 12 or authorize Phase 13.

## T128 semantic closure ledger

The discovery inventory is alias-heavy syntax, not 29,119 independent runtime
objects. A second deterministic ledger must nevertheless resolve every source
entry to `MIGRATED`, `CANONICAL_ALIAS`, `MODERN_REPLACEMENT`,
`PHASE_13_COMPAT` or `INTENTIONAL_DROP`. The latter four states require a
canonical target or cited decision as applicable. No `UNREVIEWED` or
`DROP_PENDING` entry is allowed at the final gate.

During migration, `PARTIALLY_MIGRATED` records a tested slice whose complete
source semantics are not yet covered. It requires a modern target and test
evidence, remains pending and fails T129.

T127A resolves all 1,497 material declarations: 1,373 GT6-owned/technical
identities are cataloged as `MIGRATED`, and 124 `MT.UNUSED` compatibility
identities are explicitly `PHASE_13_COMPAT`. The catalog separately preserves
160 alias resolutions and 382 factory profiles. This completes material
identity/property discovery. T127B then resolves all 452 form definitions and
evaluates 78,655 capability-derived material/form variants; T127G-W-F1 and
T127G-W-I3b add two reviewed worldgen call-site variants for 78,657 total. It
registers 326 stateful form containers rather than a registry Cartesian
product, plus 1,397 standalone item and 101 standalone block identities. Item
and block source candidates remain `PARTIALLY_MIGRATED` where their fluid,
transport, recipe or world behavior belongs to T127C-G.

`generateSemanticCoverage` writes the tracked ledger and per-category summary.
`verifySemanticCoverage` is part of normal `check`; it proves deterministic
current accounting. `verifyPhase12Coverage` additionally requires zero partial
and zero unreviewed entries and is expected to fail until full migration ends.

After T127D the ledger contains 2,520 terminal, 1,344 partial and 25,255
unreviewed entries (aggregate digest
`aebf1e782e38eb7c648872e8a0e577eabb3c2b60f2a3ba13f051980893c8cae0`).

## T129 completion rule

Phase 12 completes only after all GT6-owned materials, valid forms, items,
blocks, fluids, machines, multiblocks, recipes, base progression, energy and
transport families, covers and world content have implementation evidence and
tests. The exact coverage digest, clean build, dedicated server, persistence,
multiplayer and graphical-client results are recorded together. Optional
foreign-mod adapters remain Phase 13, but may not hide missing base content.
