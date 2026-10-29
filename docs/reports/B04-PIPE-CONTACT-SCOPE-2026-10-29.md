# B04 fluid-pipe contact thermal damage — scope and delivery evidence

Historical scope proposal (approved via #546); implementation evidence follows below. Original base main:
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


## Implementation candidate after scope merge

Implemented on scope-approved main `569443c4d5602f5597242865924b7ac93cdb67ab`,
branch `agent/dot/b04-pipe-contact-20261029`, within the registered 11 paths.
The three production edits add 34 lines: pure retained-state contact magnitude,
live/registered-owner server contact with existing equipment protection, and the
fluid-only block dispatch. No flow, NBT schema, registration, generated asset,
recipe, shared generator or B03/Lead file changes.

The pure method uses 260/320 K strict thresholds and 1–5 magnitude, including the
signed-long observation boundary noted in DECISIONS. Runtime checks the real
current chunk's BE identity without loading chunks, refuses removed/unavailable
hosts, and consumes existing thermal state. It never mutates fluid or thermal
state. Native tests use accepted registered steam and a real accepted catalog
cold fluid, actual movement through the block cell, and actual equipment.
The player case creates an ordinary ServerPlayer with a simulated connection;
it waits out the existing 60-tick spawn immunity. This is server-authority
implementation evidence, not a real network session or MP01.

### Validation history (retain failures)

- Red core test failed with `NoSuchMethodException` for the absent contact
  calculation. The final test uses a direct call; no reflection remains there.
- Initial focused Java checks passed. Native launch attempt 1 failed before
  startup because the toolchain trust store lacked the environment proxy CA.
  A workspace copy of the system Java trust store plus the provided environment
  CA restored official NeoForge DevLaunch download; TLS verification stayed on.
- Native attempt 1: 12/13 new cases passed. The player case failed because
  Minecraft's makeMockServerPlayerInLevel overrides isCreative to always true,
  and newly created players have spawn immunity. Fixture-only correction uses an
  ordinary ServerPlayer and waits 65 ticks; production code was unchanged.
- Native attempt 2: all 13 new cases passed, each after an acknowledged official
  `/test run <id>` and metadata binding at structure position 0,80,3 to that exact
  ID. The official lime marker at -1,79,2 proves completion. The previous fixture
  and marker were cleared before every dispatch. All required flags/assertions
  and timeouts are unchanged; no full-server green claim is made.
- The physical unload case requires the old chunk absent and old BE removed,
  checks contact cannot reload it, observes a new LevelChunk and BE, exact named
  fluid/amount retention, initial 293 K and next actual tick's 373 K. It is real
  same-process unload/reload, not a separate-process restart.

### Production reachability

Identifier-boundary searches and call-path inspection were used; imports alone
are not counted. Existing unrelated methods are listed honestly below rather
than inventing coverage for the entire large transport class.

| Production method | Test class.method / evidence |
| --- | --- |
| CatalogFluidPipeThermalState constructor, beginObservation, observeChannel, endObservation, temperatureKelvin | CatalogFluidPipeThermalStateTest.contactDamageUsesRetainedTemperatureThresholdsAndCapsWithoutMutation; existing hotColdOccupiedThenEmptySequence |
| CatalogFluidPipeThermalState.contactDamage | CatalogFluidPipeThermalStateTest.contactDamageUsesRetainedTemperatureThresholdsAndCapsWithoutMutation |
| CatalogFluidPipeRuntime.entityInside | B04FluidPipeContactGameTests.hotMovementContact, coldMovementContact, heatSuitContact, frostSuitContact, universalSuitContact, partialSuitContact, partialFrostSuitContact, mixedSuitContact, fireResistanceContact, nonContactIronwood, serverPlayerSurvivalAndCreativeContact; B04FluidPipeContactLifecycleGameTests.physicalUnloadRebuildResetsHeatAndDisablesOldContact |
| CatalogTransportBlock.entityInside (changed protected callback) | B04FluidPipeContactGameTests.hotMovementContact and coldMovementContact via real entity movement and engine callback; serverPlayerSurvivalAndCreativeContact |
| CatalogTransportBlock constructor, definition | B04FluidPipeThermalRuntimeTest.allRegisteredCatalogBlocksInstantiateHostWithExactKindProvider; contactOnDetachedHostIsReadOnlyForAllCatalogDefinitions |
| CatalogTransportBlock.newBlockEntity, getTicker | B04FluidPipeContactGameTests.hotMovementContact via actual world placement/ticks; B04FluidPipeContactLifecycleGameTests.physicalUnloadRebuildResetsHeatAndDisablesOldContact via new BE reconstruction |
| CatalogTransportBlock.onDestroyedByPlayer | Unchanged; not exercised by this stage's contact cases. No new destruction behavior claimed. |
| CatalogTransportBlock.canHarvestBlock | Unchanged; not exercised by this stage's contact cases. |
| CatalogTransportBlock.onBlockExploded | Unchanged; not exercised by this stage's contact cases. |
| CatalogTransportBlock.canEntityDestroy | Unchanged; not exercised by this stage's contact cases. |
| CatalogTransportBlock.getStateForPlacement | Unchanged; these fixtures place registered states, not player BlockItem placement. |
| CatalogTransportBlock.setPlacedBy | Unchanged axle-only callback; not exercised by this fluid stage. |
| CatalogTransportBlock.hasDynamicLightEmission | Unchanged redstone/energy presentation; not exercised by this stage. |
| CatalogTransportBlock.getLightEmission | Unchanged redstone/energy presentation; not exercised by this stage. |
| CatalogTransportBlock.stepOn | Unchanged drain-cover callback; not exercised by this contact stage. |

CatalogFluidPipeRuntime is package-private, with no public methods on the outer
class. For completeness, public methods of its existing anonymous/interface
implementations (unchanged) map as follows:

| Existing interface methods | Direct existing test reachability |
| --- | --- |
| PipeFluidHandler.getTanks, fill, getFluidInTank, drain | CatalogFluidPipeRuntimeTest.nineChannelFillAndOverflowAndCopiesImmutable; quadrupleFillAndDrainNamedChannel |
| PipeFluidHandler.getTankCapacity, isFluidValid | B04FluidPipeThermalGameTests.readAndSimulateArePure |
| pumpSource.getTanks | Not individually exercised by this contact stage; unchanged transactional adapter. |
| pumpSource.getFluidInTank | Not individually exercised by this contact stage; unchanged transactional adapter. |
| pumpSource.getTankCapacity | Not individually exercised by this contact stage; unchanged transactional adapter. |
| pumpSource.isFluidValid | Not individually exercised by this contact stage; unchanged transactional adapter. |
| pumpSource.fill | Not individually exercised by this contact stage; unchanged transactional adapter. |
| pumpSource.drain(int) | Not separately exercised by this contact stage; unchanged simulation-only untyped debit path. |
| pumpSource.drain(FluidStack), restoreExactly | CatalogFluidPipeRuntimeTest.pumpRollbackReturnsOnlyTheMatchingOriginalChannel |
| pumpSource.close | CatalogFluidPipeRuntimeTest.pumpSessionRejectsClosedOrReplacedOwnership |
| drainTarget.fill, commit, close | DrainCoverOwnedTargetTest.catalogRollbackStaysOnOriginalChannelAndRestoresExactReceivedMask; anyIsOneOwnedPathAndDoesNotInventAReceivedDirection |
| cauldron adapter current | Not individually attributed by this stage; unchanged existing cauldron adapter. |
| cauldron adapter set | Not individually attributed by this stage; unchanged existing cauldron adapter. |

This stage introduces no structural clone, no new production class, no class over
800 lines, and no registry or framework. The already-large fluid runtime remains
existing code with one 18-line contact entry. The two new native holders contain
only test fixtures and tests. Historical uncovered methods above are not silently
claimed covered or changed to satisfy a contact-only task.


### Candidate integration and evidence binding

- Source implementation commit `fda49766ef2d9d1eeeac7609a53d54b53729084a`, tree
  `c7b35067f3988725562a42f3d1557fb02d8dcf2b`, passed full Java 21
  `./gradlew test build --no-daemon --console=plain` with a 3 GiB Gradle heap,
  two workers and the environment-CA trust store. Result: 5,196 tests in 1,072 XML
  files, zero failures/errors/skips (core 2,222; NeoForge 2,593; migration 378;
  localization 3). 56 tasks: 31 executed, 25 UP-TO-DATE; 4m53s. Test tasks for
  core/NeoForge/migration executed; localization reused its unchanged results.
- After the 13 new native cases passed, six existing native regressions passed:
  bareTinWireContactDamages, insulatedCableNoContactDamage,
  nativeFourChannelsHotFirst, nativeNineChannelsHotLast,
  thermometerSixInputsProviderBeforeLava, and
  naturalThermometerPlayerInstalledCoverStopsAndResumesFlow. The server stopped
  normally with Gradle exit 0; all temporary forced chunks were removed.
- Main `0029fb449469318756b473cfabfc53d27c4228dc` (#547 coordination and #548 B03
  core) was merged without conflict, producing candidate
  `b65be647ffb68b34eb9f462778c42bd9aa49843d`. Every one of the seven B04
  production/test source files remains byte-identical to the native-tested
  source. The 19 native results remain bound to that unchanged B04 source;
  unrelated B03 native coverage is not claimed or rerun.
- The candidate differs from this main in exactly the 11 registered paths.
  CLAIMS is identical to main. Generated/resources remain unchanged: 51,766
  tracked entries across neoforge/src/generated, migration/generated and
  core/src/main/resources; SHA256 of their NUL-terminated git ls-tree listing:
  `fb08362b2e4d8e31de7eafab9186485e3589ef95754ed76bdbc449ac36b24d29`.
  No generator or generated content changed, so no datagen regeneration was
  needed; build verification tasks still run. This is a stability check, not a
  claim of two fresh datagen executions.

### Final combined gate

Combined Java 21 `test build` on the product tree of
`b65be647ffb68b34eb9f462778c42bd9aa49843d` passed in 4m46s:
**5,352 tests / 1,075 XML**, zero failures, errors or skips. Core 2,375,
NeoForge 2,593 and migration 381 executed; localization's unchanged 3 tests were
UP-TO-DATE. 56 Gradle tasks: 33 executed, 23 UP-TO-DATE. The increase from the
first 5,196-test gate comes from the integrated B03 tests, not invented B04 cases.

During this gate, docs-only main `980b3d6811320caaccffdc228d617712293f4e76`
(B02 report) was merged as `b89ee26893c50c66c892d9dac35aed06f21dbcf4`. All 73,177
non-doc Git entries are identical to the tested combination. Their NUL-terminated
`git ls-tree -r -z` listing, excluding docs/, has SHA256
`f0e4126eecff2537b21e451940a8f1ea86536435f8ec8832e136e11c959ef1e0`.
Final additions after that merge are this report only; no new test run is claimed
for documentation edits.

Built NeoForge JAR: 43,240,149 bytes, SHA256
`fcfffbb27b7e0ae5886c97da3f496cbd02faf99f508259109a331de69e57d1b4`.
The raw logs, per-target native metadata/markers, first/final Java counts, source
binding and final XML are retained in `/workspace/b04-contact-evidence` and the
handoff archive `/workspace/b04-contact-evidence.tar.gz` in this execution
environment. Commands use the repository wrapper and official GameTest command
path. TLS remains verified; only the workspace trust-store copy was adjusted.

Remaining gates: parent-owned PR, independent review and merge. No full unfiltered
native run, Actions result, real-network multiplayer session, separate-process
restart, foam/leakage/meltdown completion or all-B04 completion is claimed. The
waived #519 72000-tick gate was not run. No external contributor message, security
review activation, upstream PR merge, shared-owner product edit or optional
framework was performed.
