# B04 fluid-pipe contact thermal damage — proposed implementation window

Status: scope proposal only; no product changes or new test PASS. Base main:
`55dd9b9c5b180c2fb388ab649018060594182dc3`. Parent integrates CLAIMS serially;
implementation starts only after independent scope review, merge and handoff.

## Verified remaining behavior

The active plan's B04 row requires usable storage/transport/control chains and
server-authoritative behavior. Its B04/B12 boundary explicitly retains heat/frost
protection requirements; only the actual cold-GAS compatibility case belongs to
B12. MP01 real multiplayer remains independent.

Current `CatalogFluidPipeRuntime.tickServer` observes channel temperatures and
empty cooling; `temperatureReading` exposes them. However,
`CatalogTransportBlock.entityInside` dispatches only to the energy-wire runtime.
There is no fluid-pipe contact-damage dispatch. The generated transport catalog
already contains 280 FLUID_PIPE definitions: 168 have `CONTACT_DAMAGE`, 112 do not.
No catalog or generator modification is needed.

Pinned source contracts:

- `legacy-reference/src/main/java/gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:460`:
  contact damage requires `mContactDamage && !mFoamDried`, uses retained
  `mTemperature`, multiplier 1 and cap 5.
- Same class, lines 279–336: occupied-channel maximum and empty 1 K cooling;
  current modern implementation and D171 already supply this observation.
- `legacy-reference/src/main/java/gregapi/util/UT.java:2983–2986`: hot only above
  320 K, cold only below 260 K; heat `(K-300)/50`, frost `(270-K)/25`, clamped 1–5.
- `legacy-reference/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java:1846`
  onward: material-specific contact flags, including non-contact IronWood.
- Existing `ToolThermalProtection.protects` supplies equipment/entity eligibility;
  the pressure-valve runtime demonstrates the existing platform damage-source
  adaptation. Its multiplier-2/cap-10 calculation must not be used for contact.

Current catalog pipes expose no dried-foam state or foam interaction. This stage
only implements contact for the currently reachable unfoamed catalog pipes; it
does not invent a foam flag or claim foam parity. Leakage, acid/magic/plasma,
meltdown and the existing reject-before-fill policy remain separately open.
They are not necessary to make actual accepted hot/cold fluids cause contact
damage. No full B04 completion claim follows from this stage.

## Exact proposed product and verification files

Production (three existing files):

1. `core/src/main/java/org/gt6modern/core/transport/CatalogFluidPipeThermalState.java`
   — small pure contact-damage calculation from its existing retained value.
2. `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java`
   — contact entry point using `CONTACT_DAMAGE`, live-host/server eligibility,
   retained temperature and existing `ToolThermalProtection`; no flow/save edits.
3. `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlock.java`
   — fluid-only dispatch in `entityInside`, preserving wire behavior.

Tests (two existing, two new):

- `core/src/test/java/org/gt6modern/core/transport/CatalogFluidPipeThermalStateTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/B04FluidPipeThermalRuntimeTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04FluidPipeContactGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04FluidPipeContactLifecycleGameTests.java`

Documentation (four files; parent serializes ledger EOF additions):

- This report, converted to actual delivery evidence.
- `docs/LEGACY_MAPPING.md`
- `docs/PARITY_MATRIX.md`
- `docs/DECISIONS.md` — only the concrete platform/dried-foam boundary and any
  verified intentional difference; do not allocate a decision ID concurrently.

Total implementation window: 11 paths. CLAIMS is parent-owned coordination,
outside this branch's product window. No writes to MachineBlockAssetsProvider,
Gt6DataGenerators, MachineBlockEntity, liquid motors, energy contracts, generated
assets, recipes, native reporter, or other owners' files. No new framework.

## Acceptance

- Pure unit boundaries: 259/260 K, 320/321 K, minimum/cap, occupied max and empty
  cooling; keep existing thermal-state tests intact. Both 259 K and 321 K cause
  the minimum 1 point; temperatures at or below 145 K or at or above 550 K reach
  the 5-point cap. Normal medium input rejects negative Kelvin in
  `TransportMediumProperties`; do not invent a negative-temperature native fluid
  or silently equate negative values with no frost damage.
- Verify real catalog contact and non-contact identities and 1/4/9-channel
  observations. Damage never advances the observation, drains fluid or changes
  transfer counters. Invalid/stale hosts and nonliving entities do not act.
- Native server cases use registered accepted hot/cold fluids and actual
  player/entity collisions: exposed damage magnitude, complete heat/frost hazmat,
  partial suit, creative immunity, fire resistance, non-contact pipe, wire
  regression and Thermometer agreement. Include mixed heat/frost-specific and
  universal equipment where applicable, matching the existing protection helper.
  Exercise natural entity movement into the open part of a thin pipe's block
  cell so the engine invokes `entityInside`; a direct runtime call alone is not
  collision acceptance. Keep collision geometry unchanged. Cold LIQUID is valid for this contact
  contract, unlike the unchanged B12 valve cold-GAS prerequisite.
- Lifecycle: drain then residual-temperature cooldown; actual save/unload/new BE
  follows D171's ephemeral 293 K reset, then resamples persisted real contents;
  removed owners cannot damage. Preserve exact fluid components/amounts and
  unloaded-chunk behavior. Do not claim simulated clients as MP01 evidence.
- The existing `hotFloor`/`freeze` source adaptation is not a claim that all
  modern armor reduction/entity multipliers equal legacy custom Heat/Frost
  damage sources. Record this platform boundary explicitly with actual tests.
- On the implemented candidate run Java 21 `./gradlew test` and
  `./gradlew build`, focused tests and applicable official native tests. Retain
  exact candidate/JAR receipts and all failures. Developer-cloud verification
  replaces Actions; no security-review activation or waived #519 72000-tick rerun.
- Verify generated-tree stability; if datagen is run, use two independent
  `:neoforge:runData` invocations and a separate verification invocation, retain
  byte-identical outputs, and do not absorb unrelated generation changes.
- Report production-class/method test reachability, including existing public
  methods on large changed files, as required by AGENTS; independent review then
  parent-owned integration. This proposal has run no product test/build.

## Coordination and already-delivered work

Read-only GitHub verification on 2026-10-29 confirms #429, #489, #498, #523, #527
and #529 are MERGED. Their storage/control, sensor assembly/reset and handheld
input manufacturing must not be redone. Current open #520 and #544 both touch
MachineBlockAssetsProvider; #520 also touches Gt6DataGenerators. Neither overlaps
this proposed window. #537 Lead presentation remains skipped. #538 native
reporter work is untouched. B03 liquid-motor planning and B02 receipt audit run
independently. B04's old owner window is released/PARTIAL, so parent must register
the new bounded ACTIVE scope rather than reuse historical claims.

The next closure work after this stage is a current-main combined B04 consumer
acceptance inventory, reusing merged evidence and identifying only real remaining
requirements. It is not implemented or claimed here.

## Scope-only synchronization and validation receipt

Merged main `988112e176cd30e314fb5ff6f4f65f88f258b2a0` (#545) into this scope
branch. The CLAIMS conflict was resolved by retaining the complete main version,
replacing only its B04 row with this proposal and appending only the B04 window.
Every non-B04 board row, including B03, compares byte-for-byte equal to main;
B03's appended scope is retained. The B04 list contains exactly 11 unique paths.
The branch differs from this main only in CLAIMS and this report. Diff whitespace
and conflict-marker checks pass. No product code or generated output changed.

The existing [#545 Java 21 validation receipt](https://github.com/gt6-modern/gt6-modern/pull/545#issuecomment-6507230353)
reports `./gradlew build test --no-daemon --stacktrace` PASS at
2026-10-29T20:10:41Z on `36b7c3b6d694b1797788c23910bf5d28da5bfd4a`:
5,194 tests / 1,072 XML files, zero failure/error/skip, with test results reused
UP-TO-DATE from product `efd960dcf`; 56 tasks, 4 executed and 52 UP-TO-DATE.
That receipt is reused evidence, not a new build or fresh execution in this B04
scope task. Its reported evidence SHA256 is
`4a9572ecf8facdbb561f5f1ec4675937d74d950ab0099b739abfd8b46fcb3cbf`.

Independent local product-tree comparison on this branch confirms all 73,170
non-`docs/` Git entries (paths, modes, object identities) are identical between
`efd960dcf`, the validated #545 head, merged main `988112e17`, and this scope
candidate. SHA256 of the NUL-terminated `git ls-tree -r -z` entries excluding
`docs/` is, for all four:
`127d9fe279c4f68469c82e94a4e5f5d6f0ae7fd66332f568ddbc54dd13548536`.
Thus this documentation-only proposal introduces no product delta to that tested
tree. This binding does not claim new native acceptance, Actions success or B04
completion; changed product implementation still needs its own prescribed gates.
