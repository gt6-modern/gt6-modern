# B00 catalog contract follow-up — 2026-10-16

## Task

B00 / T127E, issue #404. Source baseline: `3f46cb39ad457fc9ce03b9ad126f0a58aff34882`
(documentation-only successor of `328d05ebfe787e36c0eb7feb2b29c0a300f51937`).
This report records the independently reviewed, narrow catalog-parameter correction,
official generated artifacts, and validation evidence available on 2026-10-15 UTC.
Local source commits: `5d292d0b` (parser/tests), `dbc8ed88` (generated JSON/TSV),
and `afd99800` (complete frozen-catalog fixture repin). The seven-stage local
validation passed on that exact code and generated-artifact tree; this is not
whole-B00 completion.

## Changed

- `LegacyMachineCatalogGenerator` resolves the four observed `MT.DATA` material
  tier arrays using the pinned source and the existing canonical material lookup.
- Input, output and capacity capture whole values. A bounded, nonrecursive parser
  handles the literals, voltage arrays and multiplication/division actually used
  by the pinned machine registrations. Numeric outputs remain strings in schema 1.
- Four historical loop-representative identities and source material expressions
  remain unchanged; their parameter values use the actual first iteration, zero.
- Existing migration and core tests add material, source-to-JSON-to-TSV energy,
  tier, absent-field and malformed-token regressions.

## Legacy references

Pinned commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

- `src/main/java/gregapi/data/MT.java`: `DATA.Heat_T`, `Kinetic_T`, `Electric_T`,
  `Flux_T`, lines 3689–3692.
- `src/main/java/gregapi/data/CS.java`: `V`, `VMAX`, `VREC`, `STEAM_PER_EU=2`,
  `RF_PER_EU=4`.
- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java`: material and
  energy registration fields; battery/charger loops at 893/969; ZPM dechargers
  at 1000–1001; capacity expression at 1282.

Classification: TRANSLATE_MODEL. Pinned registration parameters become generated
catalog values; legacy classes and runtime storage defaults are not copied.

## Behavior preserved

- Catalog identities, families, ordering, source provenance and existing B04
  additions are outside the parameter correction.
- Battery/charger registrations without `NBT_CAPACITY` keep catalog capacity 0.
  Existing BatteryBox tier and buffer runtime calculations are unchanged.
- Missing input/capacity remain 0; missing output remains empty. Missing material
  semantics outside the four identified tier arrays are unchanged.
- Main's source audit expects 395 resolved tier-material rows, 159 repaired input
  fields, 114 numeric output conversions (86 truncated voltage values and 28
  steam-division expressions), and 38 repaired capacity fields.
- All 42 affected battery/charger registrations retain absent capacity. Legacy
  ID17998 has explicit capacity `18000*VREC[6]`, correctly 589824000.

## Intentional differences

None in gameplay. Catalog corrections replace truncated or unresolved source
values; no B03 runtime algorithms or B04 runtime implementation are changed.

## Validation

### Catalog and focused acceptance

Validation uses Gradle 9.2.1 and JDK 21 with `--rerun-tasks --offline
--no-daemon --no-configuration-cache --no-parallel --max-workers=1
--no-build-cache`, the pinned legacy root and the isolated acceptance init script.
The receipts retain the complete command, environment, source binding and fresh
XML provenance. The following runs bind to `afd99800`:

- `:core:compileTestJava`: passed (`b04-b00-java-s0-20261015T220926Z`).
- `:migration-tools:compileTestJava`: passed (`b04-b00-java-s1-20261015T220950Z`).
- `:migration-tools:generateMachineCatalog -x
  :migration-tools:generateEnergyTransportCoverCatalog`: passed, zero generated
  resource delta (`b04-b00-java-s2-20261015T221014Z`). The upstream exclusion
  confines this check to the official machine generator; it is not a full-chain
  generation claim. Summary, resolution and nonclaimed tracked bytes are protected.
- `:core:test --rerun --tests org.gt6modern.core.machine.MachineCatalogTest`:
  5 fresh tests passed, zero reused cases (`b04-b00-java-s3-20261015T221047Z`).
- `:migration-tools:test --rerun --tests
  org.gt6modern.tools.migration.LegacyMachineCatalogGeneratorTest`: 9 fresh tests
  passed, zero reused cases (`b04-b00-java-s4-20261015T221112Z`).

The independent source-parity check covers all 1,400 rows and all 40 TSV columns
against JSON in both snapshots. Exactly 395 materialId, 159 input, 114 output and
38 capacity fields changed. Other fields and row order are unchanged.

### First actual full-build failure and fixture correction

The first actual `:build` on generated candidate `dbc8ed88`, run
`b04-b00-java-s5-20261015T215603Z`, exited 1. Its migration suite ran 334 tests
with one failure:
`B00MachineIdentityTest.twoVanillaStorageExpansionsKeepEveryOtherShippedCatalogRowByteIdentical`.
The complete frozen snapshot still expected the pre-correction parameter bytes.
This failed build remains part of the evidence; it is not counted as acceptance.
The stale NeoForge XML found by the receipt auditor is excluded from this run's
fresh-test evidence and does not establish a NeoForge test result.

After independent source-parity review, `afd99800` changes only the expected
SHA-256 and its explanatory comment in that test. The assertion still hashes
all fields and row ordering of the same 1,388 rows, excluding exactly the same
12 storage-expansion IDs. No assertion, column or row was dropped.

- Previous frozen snapshot SHA-256:
  `a082b1f1fb47eaa3154a54c07b918793caf3e6fa4bf94ff7b2eac14e41ba7639`
- Reviewed corrected snapshot SHA-256:
  `acb4afc0bc87cb5116db7881215e512b17973e984aae14ca6e9aa77cb047066b`

### Full-build acceptance

`:build` run `b04-b00-java-s5-20261015T221139Z` on `afd99800`
passed with exit 0: `BUILD SUCCESSFUL in 10m 31s`, 36 actionable tasks executed.
All four test tasks executed freshly, with zero reused cases:

- Core: 2,041 tests.
- Migration: 334 tests, including the corrected complete frozen-snapshot assertion.
- Localization: 3 tests.
- NeoForge: 2,025 tests.
- Total: 4,403 tests; zero failures, errors or skips in the archived fresh XML.

The post-build official machine-generator run
`b04-b00-java-s6-20261015T222228Z` also passed with exit 0 and zero generated
resource delta. It used the same explicit upstream transport-cover exclusion as
the earlier narrow generator check; neither generation run is claimed as a
standalone full-chain generation or `verifyMachineCatalog` execution.

The full build and post-build generation receipts both establish unchanged
source scope, no invalid reasons, no surviving captured JVMs and no remaining
session members. Together with the preceding five passing stages, this completes
the seven-stage local acceptance for code commit `afd99800` / tree
`cd4d7d44b4b50780d4400e07faf1360ebd041816`. This report-only update follows that
validation. Published-head Codex review and required remote CI remain separate
merge gates.

## Documentation updated

This scoped report only. No intentional decision change; `LEGACY_MAPPING.md`,
`DECISIONS.md` and `PARITY_MATRIX.md` are unchanged within the registered window.

## Risks / TODO

- Final published-head Codex review and required remote CI remain pending.
- Publish the seven scoped paths onto latest main, preserving its newer
  `CLAIMS.md` fixture-claim addition; do not replace main with the older local tree.
- The isolated B04 candidate must retain its expanded counts and source branches;
  this main-based source patch does not authorize replacing that generator.
- This correction does not complete B00 or unlock B11, and makes no claim that
  the 395 material expressions were zero-voltage runtime machines.

## Next task

Publish the validated seven-file correction and obtain Codex review on the
published PR head. Keep issue #404 open for the remaining
B00 scope; do not start another delivery package as part of this change.
