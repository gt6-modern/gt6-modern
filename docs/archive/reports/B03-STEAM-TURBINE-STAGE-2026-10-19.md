# B03 — Single-block steam turbine stage

## Task

B03 — fifteen single-block steam turbines, mapped to the B03 energy/shaft package.
This is one functional stage, not completion of the B03 package.

## Changed

Branch `agent/dot/b03-steam-turbine` implements the merged PR470 runtime/recipe
window and PR475 two-direction translation window. Main snapshot
`c0463b53a5a42d1a718acab1554bbabdf90ca4cd` is merged into the original r13
history, preserving its B04/B06 coordination and asset-provenance changes. PR477
authorizes the single D186 coexistence decision. No production, test or generated
bytes changed during this integration; earlier validation retains its original base.

- New core turbine state machine, dedicated platform block/entity, recipe provider,
  focused tests and two native GameTest classes.
- Narrow registration/capability/cover-identity/client-renderer/old-factory changes
  plus the turbine-only axle producer probe. No routing algorithm or endpoint
  consumer allowlist changes.
- Fifteen recipes, fifteen blockstates, the exact clockwise/counterclockwise EN/ZH
  keys and six genuinely generated language/review derivatives.
- Four stage ledgers/specifications and this source-bound acceptance report.

## Legacy references

Pinned `GregTech6/gregtech6` commit
`3703e40308c8c030763fd6297dea8b210d2a77b1`, paths below relative to `legacy-reference/`:

- `src/main/java/gregtech/tileentity/energy/converters/MultiTileEntityTurbineSteam.java:48–138`:
  local `STEAM_PER_WATER`, `doConversion`, fluid fill/drain and source tool behavior.
- `src/main/java/gregapi/tileentity/energy/TileEntityBase10EnergyConverter.java:70–81,106–121`:
  converter setup, output and consumption limits.
- `src/main/java/gregapi/tileentity/energy/TileEntityBase11Motor.java`, `onToolClick2`;
  `src/main/java/gregapi/tileentity/base/TileEntityBase09FacingSingle.java`, `onToolClick2`:
  paid reversal/facing and direction feedback.
- `src/main/java/gregapi/tileentity/behavior/TE_Behavior_Energy_Converter.java`, `doConversion`:
  source mode cap, signed output and waste debit.
- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java:794–811` and
  `src/main/java/gregapi/data/MT.java:3690`, `DATA.Kinetic_T`: all 15 chassis/rotor,
  input/output and paid assembly rows.
- `src/main/java/gregapi/data/ANY.java:120`, `Steel`; `src/main/java/gregapi/data/CS.java`,
  `STEAM_PER_EU` and `FACING_SIDES`. The turbine's local 200 shadows global 160.

## Behavior preserved

- All fifteen source numeric/material configurations and paid `TwT/GSG/TMT`
  assemblies; chassis and rotor are distinct. Every steel chassis ingredient
  and the1522 rotor retain the complete supported ANY.Steel equivalence set.
- Real rear steam tank, capacity8I/thresholdI, whole-tank debit, floor(steam/2)
  now plus a separately saved second-half tick. No packet injection or
  automatic generic-shell production.
- Consumption-limited signed front RU with source mode cap and waste debit;
  already-paid conversion continues after stopping, new fill does not.
- Class-local200 condensate ratio, modulo remainder, source perpendicular
  output order and deliberate discard of rejected water. No fluid drainage.
- Paid facing/reversal/plunger/magnifier; current-owner and permission checks;
  installed cover policy and catalog-bound persistence; six-direction idle
  axle connection configuration.
- Old modern generic-family outer IDs load dedicated owners. Their original
  RU packet snapshot is retained in `legacy_packet` as inactive migration
  data. It is neither treated as steam nor converted using an invented ratio.
  Paid configured covers retain identity. Unknown/malformed data remains opaque.
- Existing D145 two-state art remains; six facings produce twelve blockstate
  variants per turbine. No model or PNG change is intended.

## Intentional differences

No source turbine arithmetic or payment difference is intended. Existing modern
host adaptations retain the D145 two-state artwork and real side capabilities.
Old modern generic-shell RU is kept as inactive raw migration data because the
source establishes no valid RU-to-steam conversion. Unknown owner/cover data is
retained opaque and quarantined; it never authorizes production or free recovery.

## Validation

### Focused tests and generated resources

- Initial `:core:compileTestJava :neoforge:compileTestJava`: PASS after a test-only
  MaterialId accessor correction. Production sources compiled on the first attempt.
- Original r4 focused tests: core11 + platform44 =55 PASS. One initial test-only
  resource-path failure was fixed by loading packaged assets from the classpath;
  the complete focused platform set then passed.
- r11 `:core:test --tests '*SteamTurbineTest' --tests '*RotationalAxleStateTest'`:
  11 PASS.
- r11 `:neoforge:test --tests '*SteamTurbine*Test' --tests '*DedicatedEnergyBlockAssetsTest'
  --tests '*B03AxleRuntimeTest' --tests '*EnergyEndpointPersistenceTest'
  --tests '*B00EnergyEndpointRestorationTest' --tests '*LocalizationResourcesTest'`:
  53 PASS, including both exact EN/ZH strings in source catalogs and packaged resources.
- r11 `:localization-tools:test`:3 PASS. Total67 tests, zero failures/errors/skips.
- r11 `:migration-tools:verifyReviewedContent`: PASS, digest
  `f656c79304107cdae6d1af097141041193bc0f001584414f1e4fb683671d414f`.
- Original double `:neoforge:runData`: PASS, exactly15 recipe additions and15
  blockstate changes; existing models and PNGs unchanged.
- r11 sequence `:neoforge:runData` twice, then
  `:migration-tools:generateReviewedContent`, repeated in full: all six Gradle
  invocations PASS. All51,845 tracked generated files are byte-identical between
  full sequences. Exactly six translation/review JSONs additionally change;
  each locale grows16024→16026 keys, with no existing translation modified.
- r12 official `:neoforge:runAcceptanceServer` preparation compiled the corrected
  native fixture and resolved the exact launch inputs successfully. Focused-test
  and production bytes are unchanged from the successful r11 run; only the new
  natural native fixture's initialization wait differs.

Java21 / Gradle9.2.1 ran serially with `--no-daemon --max-workers=1 --no-parallel`.
The successful r11 focused retry used a1536MiB worker heap and768MiB Gradle heap;
all runs retain the2GiB available-memory/disk floor. These focused results are
not a full aggregate test/build pass. Final exact-head official CI is pending.

### Native acceptance and source attribution

Frozen r12 passes all nine ordinary/physical native tests, including the new
real turbine BlockItem placement/natural ticker test. The paid tool case asserts
real survival hand damage and translatable non-actionbar direction feedback for
both reversal directions and both magnifier reads; denied use changes nothing.
Each case has matching native metadata and the actual vanilla lime result marker.
The server exited normally with code0. No test runtime or source was changed
while the server was running.

The new natural test pays for a turbine BlockItem and real axle placement/wrench
connections. It observes two empty-input initialization ticks (zero consumed,
emitted and pump RU), then supplies exactly192mB steam. Natural server ticks consume
that finite supply, deliver RU through the actual axle to a real pump, and cease
output after exhaustion. It never invokes a ticker manually or seeds axle state.
This r12 result newly covers turbine placement and registered server `getTicker`
dispatch; earlier r9 manually accelerated cases do not provide that coverage.

The finite coal chain remains a separate native case:16 actual vanilla coal,
four actual water-bucket interactions, existing burning box/boiler, turbine,
actual placed/wrenched axle and physical pump removal of1000mB world water.
It uses accelerated production ticker calls, matching the existing survival-steam
fixture convention; no HU, steam or RU injection occurs in this fuel chain.
Direct finite-steam fixtures test adapters/tickers, not fuel or part acquisition.

Frozen r12 manifest SHA256:
`3714b6a03ee780197c3d70ea7b0d5ef30996101fd4fb714b1c168af0a4964bba`.
Prepared launch SHA256:
`a60474a1ca23ad78f4aa9cc74cdc5a759b9bc25fa63a7ce980b0ebd1a4b282bb`.
Official task arguments,98 classpath entries and71,986 hashed input files were
verified before a single2560MiB server JVM launched in a new disposable world.
Minimum observed available RAM:2,337,742,848 bytes; free disk:15,227,633,664 bytes.
The later report-only candidate is separately frozen; these are executed r12 hashes.

Original r9 also passes all eight then-existing ordinary/physical cases and
three independent A/B/C restart phases. A/B/C were not rerun for localization:
the complete lifecycle test class and production runtime remain byte-identical.
Their exact independent-process/saved-world attribution is retained below.

#### Original r9 process/world binding

Frozen r9 manifest SHA256:
`02aef91c82740c76fb95cd30b2ad3b54cc5e4ef9030952bd29d8ed778ee66c34`.
Executed source patch SHA256 (tracked and new files):
`00a702a771a00d6e579ba417d6e985408ad1b8cfd63ac7748810597152a4a309`.
Later r11/r12 revisions add the two registered translations, feedback assertions
and a separate natural-placement test. The earlier r9 A/B/C result is retained
against r9 only; its lifecycle test and production runtime bytes remain unchanged.

Official `:neoforge:runAcceptanceServer` preparation ran in this worktree.
An external init script exported the task's resolved launch configuration and
skipped only server execution. After Gradle exited, the same prepared arguments,
98 classpath entries and71,981 hashed file inputs launched a single server JVM
with `-Xmx2560m -Dneoforge.enableGameTest=true`. Prepared launch SHA256:
`c38e955824cdd7bdb14c7cd6022cf5229085bc75ca775d3d402aca1d130be3fa`.
No other worktree's binaries or arguments were used. The enforced memory/disk
floor was2GiB; the lowest observed available floor across the four runs was
2,579,591,168 bytes. Final process inspection found no remaining Java process.

A/B/C share one real saved world and run marker
`5f3ab7a9-c52a-40b0-b152-0b12e70329a6`, with distinct process markers:
- A: `60d3ef82-695f-4bdc-a4f1-d9f2eaa0b48e`; saved pending99, remainder199,
  storage3 and a physically paid cover.
- B: `eefc15c8-77bc-41f6-ac9f-9bc446fd92a4`; cold-loaded the exact state,
  completed the second half once, physically removed the host and retained
  exactly one paid cover item in the persistent marker chest.
- C: `1a1b23bb-8c34-42ce-9d7b-6ee99b2a8be9`; verified the host stayed absent
  and the paid cover did not replay after another cold restart.

Failed attempts remain separate evidence:
- r6 native7/8: the finite-fuel test checked the original coal object after
  an interaction that replaces the player's hand stack. That assertion was
  insufficient, but correcting it alone did not resolve the failure.
- r7 native7/8: the corrected hand check exposed the actual payment problem
  in the fixture: `makeMockServerPlayerInLevel` hard-overrides `isCreative()`
  to true, even after `setGameMode(SURVIVAL)`. The existing burning box therefore
  correctly did not debit that player's hand. No production code was changed.
- r9 uses the existing survival-steam tests' `makeMockPlayer(SURVIVAL)` with
  explicit non-creative, non-spectator and build-permission assertions. An actual
  block interaction leaves hand0 and credits box fuel_count16 from input16;
  no test-side shrinking, fuel injection or invented energy is used. The full
  eight-case suite then passed before A/B/C ran.
- One initial external launch-export init attempt used an invalid Gradle project
  accessor and failed before a server was started. The corrected official
  preparation passed; that harness failure is not runtime acceptance evidence.

#### Additional r11 failures retained

- All six generation invocations succeeded, but the first external delta checker
  incorrectly counted three gitignored `.cache` provider indexes as product
  outputs. A separate ignore-aware check establishes exactly six genuine derived
  JSON changes and a byte-identical repeated full sequence; no cache file is added.
- The first r11 focused command reused the2560MiB datagen worker heap plus1GiB
  Gradle and crossed the2GiB available-RAM floor (2,032,455,680 bytes). The guard
  terminated its process group; partial XML is not credited as PASS. The smaller
  heap retry passed all67 tests and retained the same resource floor.
- r11 native8/9: the newly added natural placement case supplied192mB immediately
  after axle placement, before the axle's first initialization tick. Its saved
  world proves consumed192, emitted32 and pumpRU0: the first offer was rejected
  while uninitialized and the second paid axle spin-up. This was legal finite
  source behavior, not a production defect. r12 waits two natural empty ticks,
  proves zero empty-input production, then supplies the same192mB; all nine pass.
  No production change, larger fuel grant or manual axle initialization was used.

Original failed logs/worlds/source manifests and the corrected candidates remain
separate. The earlier cover-preservation P2 is fixed with turbine-local validation
before the shared reader can skip malformed/unknown data; exact dedicated and
legacy opaque cover round-trips are covered by the named BE tests below.

## Documentation updated

- `docs/LEGACY_MAPPING.md`: B03 turbine source-to-modern mapping append.
- `docs/PARITY_MATRIX.md`: bounded turbine stage acceptance and remaining gates.
- `docs/topics/ARCHITECTURE.md` and `docs/topics/ENERGY_MODEL.md`: dedicated turbine
  state/lifecycle and source energy semantics.
- This stage report: real execution attribution, failures and public-method map.
- `DECISIONS.md`: appended D186 under merged PR477, documenting actual host
  coexistence and the concrete shared-lifecycle/third-host convergence triggers.

## Test reachability

Inspection scope: the 12 production classes changed from main `1a32d05f7a7d61be0261c059f194e5235c41abc6` to the frozen r12 candidate. Source inspection establishes the call paths below; actual execution is attributed separately in Validation (67 focused tests on r11, native nine on r12, restart A/B/C on r9). Match candidates were found using identifier boundaries (`\bClassName\b`) in `core/src/test`, `neoforge/src/test`, `tools/migration/src/test`, and `tools/localization/src/test`; imports, parameter types and assertion-free references were not counted. Inherited behavior is credited only where the subclass call path and concrete assertion were inspected. Native GameTests are identified separately because their sources are under `neoforge/src/main/java`.

There are 12 added/modified production classes and two added native test classes. Strengthened per-public-method reporting applies to `SteamTurbine` (11 public methods), `Gt6Client` (302 lines), `Gt6DataGenerators` (253), `StarterTranslations` (5,129), `CoveredEnergyBlockEntity` (350), `Gt6MachineCapabilities` (374), `SteamTurbineBlockEntity` (310), `Gt6BlockEntities` (472), `Gt6Blocks` (1,810), and `CatalogAxleRuntime` (316). Constructors and nested DTO/accessor exceptions are explicit below. Line counts describe the inspected revision and should be refreshed only if those files change.

Abbreviations used below are exact test-class names:

- **Core** = `SteamTurbineTest`
- **BE** = `SteamTurbineBlockEntityTest`
- **Registration** = `SteamTurbineRegistrationTest`
- **Recipes** = `B03SteamTurbineRecipeProviderTest`
- **Native** = `B03SteamTurbineGameTests`
- **Lifecycle** = `B03SteamTurbineLifecycleGameTests`
- **Axle** = `B03AxleRuntimeTest`
- **Existing/out-of-stage** means the method body was not changed by this stage and no new turbine assertion is claimed for it. It does not assert that no historical test exists, and it does not claim that historical coverage was rerun.
- **Native** mappings identify executable behavior assertions, not an execution PASS. Their run results belong in Validation.

#### `SteamTurbine` (new, 85 lines)

| Public member | Test and concrete assertion, or explicit exemption |
| --- | --- |
| `SteamTurbine(long,long)` | Construction occurs in Core#allFifteenIndependentSourceParametersHaveThresholdEightTimesTankAndTwoTicks; all 15 legal input/output pairs produce independent expected tank/output values. Constructor-only exemption for separate constructor reachability; invalid constructor argument branches are not asserted by this stage. |
| `inputRecommended()` | Pure immutable-parameter accessor exemption. Used to stage a new core on BE load; no dedicated accessor assertion. |
| `outputRecommended()` | Pure immutable-parameter accessor exemption. Used to stage a new core on BE load; no dedicated accessor assertion. |
| `tankCapacity()` | Core#allFifteenIndependentSourceParametersHaveThresholdEightTimesTankAndTwoTicks asserts each independent `input × 8`; Core#capacityAndWasteEnergyKeepSourceStorageRatherThanAnArtificialCap asserts 384-unit admission limit. |
| `snapshot()` | Core#invalidRestoreIsAtomicAndNeverNormalizesUnknownState asserts exact before/after equality; Core#localTwoHundredCondensateRatioSurvivesRoundingAndFreshRestore asserts remainder/pending separation. |
| `fill(int,boolean)` | Core#allFifteenIndependentSourceParametersHaveThresholdEightTimesTankAndTwoTicks asserts simulation purity, threshold behavior and debit; Core#capacityAndWasteEnergyKeepSourceStorageRatherThanAnArtificialCap asserts clamp/full rejection. |
| `setStopped(boolean)` | Core#stopBlocksAdmissionButNotPaidPendingEnergyAndReverseClearsOnlyStorage asserts stopped real/simulated admission rejection and continued paid-energy conversion. |
| `setMode(int)` | Core#everyModeRetainsSourceCapAndCeilingWasteDrain asserts all modes 0–15 against independently calculated cap/drain; invalid direct setter arguments are not separately asserted. |
| `reverse()` | Core#stopBlocksAdmissionButNotPaidPendingEnergyAndReverseClearsOnlyStorage asserts only storage clears, pending/tank/remainder survive and output changes sign. |
| `plunge()` | Core#stopBlocksAdmissionButNotPaidPendingEnergyAndReverseClearsOnlyStorage asserts exact removed amount and empty tank. |
| `tick()` | Core#allFifteenIndependentSourceParametersHaveThresholdEightTimesTankAndTwoTicks, #localTwoHundredCondensateRatioSurvivesRoundingAndFreshRestore, #capacityAndWasteEnergyKeepSourceStorageRatherThanAnArtificialCap and #everyModeRetainsSourceCapAndCeilingWasteDrain assert threshold, both passes, local 200:1 condensate, retained/wasted energy and all mode caps. |
| `restore(Snapshot)` | Core#localTwoHundredCondensateRatioSurvivesRoundingAndFreshRestore asserts fresh-instance continuation; Core#invalidRestoreIsAtomicAndNeverNormalizesUnknownState asserts rejection leaves the full prior state unchanged. |

`SteamTurbine.Snapshot` and `SteamTurbine.Tick` are immutable records with no custom behavior: their generated constructors/component accessors/equality are explicitly DTO-exempt. Their values are nevertheless compared in the behavior tests above; DTO exemption is not a claim that the owning state machine is exempt.

#### `SteamTurbineBlock` (new, 168 lines; default reporting tier)

Class → Registration#dedicatedTypeHasExactlyFifteenSourceIdentitiesAndEveryFacingCreatesDedicatedOwner asserts the exact 15 block identities, dedicated type validity, rejection of all other blocks, and owner creation for all six facing states. `SteamTurbineAssetsTest#allFifteenHaveTwelveRotatedStatesAndResolveExistingTwoStateModels` asserts the exact facing/visual-state set and all 12 generated model selections for each turbine. Native#sourceToolsPayAndPreservePendingEnergyWhileReversingOrPlunging reaches actual block tool dispatch and asserts paid tool/state/feedback results; Native#paidCoverSurvivesOldOuterFactoryReloadAndDropsExactlyOnce reaches removal and asserts exactly one recovered paid cover.

For clarity, its entire public surface is recorded even though the strengthened threshold is not reached:

| Public member | Coverage / reason |
| --- | --- |
| `SteamTurbineBlock(Properties)` | Codec convenience constructor exemption; null-entry standalone/codec construction is not separately tested. |
| `SteamTurbineBlock(Properties,MachineCatalogEntry)` | Registration#dedicatedTypeHasExactlyFifteenSourceIdentitiesAndEveryFacingCreatesDedicatedOwner, through the actual registry; constructor-only exemption. |
| `entry()` | Pure catalog accessor exemption; Registration#dedicatedTypeHasExactlyFifteenSourceIdentitiesAndEveryFacingCreatesDedicatedOwner asserts returned legacy IDs. |
| `getSignal(...)` | No turbine-specific redstone-signal assertion found. Existing delegated cover-signal pattern; do not claim a redstone-output PASS. |
| `getStateForPlacement(...)` | Native#paidTurbinePlacementNaturallyTicksFiniteSteamThroughAxleToPump (r12) pays for an actual turbine BlockItem, clicks the west face, and asserts an east-facing dedicated owner plus an empty paid hand. This is one real orientation, not a six-face placement matrix. |
| `newBlockEntity(...)` | Registration#dedicatedTypeHasExactlyFifteenSourceIdentitiesAndEveryFacingCreatesDedicatedOwner asserts dedicated owner/type for all six facings. Null-entry branch is not covered. |
| `onDestroyedByPlayer(...)` | No assertion of the unreadable-owner player-break veto found. Native `level.destroyBlock` calls prove cover removal behavior, not this player callback. |
| `getTicker(...)` | Native#paidTurbinePlacementNaturallyTicksFiniteSteamThroughAxleToPump (r12) leaves the placed host to natural server ticking, asserts zero idle output, then admits exactly 192 mB and observes finite RU reach a real axle/pump and cease after exhaustion. This proves the registered server owner ticker is reachable. Client-side null and wrong-type branches remain unasserted; earlier explicit `serverTick` calls are not credited here. |

#### `SteamTurbineBlockEntity` (new, 310 lines)

| Public member | Test and concrete assertion, or explicit exemption |
| --- | --- |
| `SteamTurbineBlockEntity(BlockPos,BlockState)` | Registration#dedicatedTypeHasExactlyFifteenSourceIdentitiesAndEveryFacingCreatesDedicatedOwner and BE#everyOldOuterIdMigratesIdentityCoverAndOpaqueRuWithoutManufacturingSteam construct all 15 owners; constructor-only exemption. |
| `state()` | Pure snapshot accessor; BE#sourceProducedRemainder199AndPending99AreIndependentAcrossFreshLoad asserts the full restored state and exact independent fields. |
| `consumedSteam()` | Native#allFifteenUseRealBackSteamAndRejectSyntheticPackets asserts exactly one steam debit for both passes; Lifecycle#verifyTurbineRestartAndRemove asserts 199 remains after cold continuation. |
| `totalEmittedUnits()` | Native#finiteCoalWaterBoilerTurbineAxlePhysicallyPumpsWater asserts accepted work ≥8,192 and no continuing output after paid energy is exhausted. |
| `hasUnreadableState()` | BE#futureWrongTypedForeignAndMalformedPayloadsStayOpaqueAndCannotBecomeFreshByEmptyLoad asserts quarantine, opaque round-trip, empty-load non-recovery and valid replacement recovery. |
| `tankCapacity()` | Pure delegation accessor exemption; core capacity is asserted above. No direct platform accessor assertion found. |
| `supportsAttachment(AttachmentHostRequirement)` | No direct assertion of the new `FLUID` or `SWITCHABLE_MODE` branches found. Paid generic cover installation reaches the inherited host path but is not credited as proof of these new qualifications. |
| `canInstallAttachment(AttachmentSide)` | BE#unreadableDedicatedCoverEnvelopesPreserveRawPaidDataWithoutCommittingRuntime and #unreadableLegacyCoverCompoundsAndListsRemainOpaqueAcrossMigrationAndFreshLoad call `assertOpaqueCoverOwner`, which asserts quarantined owners reject installation. Native#paidCoverSurvivesOldOuterFactoryReloadAndDropsExactlyOnce asserts a readable owner accepts and pays for a real cover. |
| `setMachineOn(boolean)` | Native#allFifteenUseRealBackSteamAndRejectSyntheticPackets asserts stop blocks admission but paid two-pass conversion finishes; Native#finiteCoalWaterBoilerTurbineAxlePhysicallyPumpsWater asserts stop/resume in the real upstream chain. Both opaque-cover BE tests assert the setter cannot mutate quarantined state. |
| `attachmentMode()` | Pure snapshot-component accessor exemption; no independent adapter assertion found. |
| `setAttachmentMode(int)` | Both opaque-cover BE tests assert no mutation while quarantined through `assertOpaqueCoverOwner`. Valid readable-owner mode transitions and change notification are not asserted by this stage; core mode arithmetic is tested separately. |
| `emitsEnergyTo(EnergyTypeId,Direction)` | BE#detachedOwnersNeverOfferConnectionsOrMutableCapabilitiesAndSidesKeepSourceOrder asserts detached/wrong-type/null denial; Native#actualPlacementAndPaidWrenchConnectOnlyFrontAcrossAllSixDirections asserts live six-facing output; Native#protectedAndPaidCoveredTurbinesDenyAxleConnectionsWithoutChargingTools asserts blocked-cover denial. |
| `nativeEnergyHandler(Direction)` | BE#detachedOwnersNeverOfferConnectionsOrMutableCapabilitiesAndSidesKeepSourceOrder asserts no detached handles; Native#allFifteenUseRealBackSteamAndRejectSyntheticPackets obtains the registered live front capability and asserts RU and synthetic steam packets both receive zero. |
| `fluidHandler(Direction)` | BE#detachedOwnersNeverOfferConnectionsOrMutableCapabilitiesAndSidesKeepSourceOrder asserts detached/null denial; Native#allFifteenUseRealBackSteamAndRejectSyntheticPackets asserts front exclusion, rear-only steam fill, simulation purity, water/drain rejection and stopped admission. Native#sourceToolsPayAndPreservePendingEnergyWhileReversingOrPlunging and Lifecycle#physicalChunkEvictionPreservesPaidPendingStateAndRevokesOldCapabilities assert cached handles cannot survive reorientation/owner eviction. |
| `serverTick(...)` | Native#allFifteenUseRealBackSteamAndRejectSyntheticPackets asserts both paid passes; #condensateFollowsSourceSideOrderAndDiscardsUnacceptedWater asserts physical first-sink routing/discard/no replay; #finiteCoalWaterBoilerTurbineAxlePhysicallyPumpsWater asserts finite coal/water → boiler → turbine → axle → real water pumping and exhaustion. |

Anonymous public capability methods are listed explicitly, rather than hidden by the outer-class inventory:

| Anonymous public member | Coverage / reason |
| --- | --- |
| `nativeEnergyHandler(...).energyType()` | Fixed immutable RU accessor exemption; no separate explicit equality assertion found. |
| `nativeEnergyHandler(...).receive(EnergyPacket,boolean)` | Native#allFifteenUseRealBackSteamAndRejectSyntheticPackets asserts executed RU and synthetic-steam rejection. The `simulate=true` overload path is not separately asserted; implementation always rejects. |
| `fluidHandler(...).getTanks()` | Fixed `1` accessor exemption. |
| `fluidHandler(...).getTankCapacity(int)` | No direct assertion of platform capacity or invalid tank-index rejection found; it delegates the independently tested core capacity but adds an untested index guard. |
| `fluidHandler(...).getFluidInTank(int)` | No direct turbine tank-view assertion found, including stale handle visibility/index guard. Native reads from neighboring condensate tanks are not this method. |
| `fluidHandler(...).isFluidValid(int,FluidStack)` | No direct assertion found; `fill` reaches the shared `fillAllowed` predicate, but not this wrapper's index guard. |
| `fluidHandler(...).fill(FluidStack,FluidAction)` | Native#allFifteenUseRealBackSteamAndRejectSyntheticPackets and Lifecycle#physicalChunkEvictionPreservesPaidPendingStateAndRevokesOldCapabilities assert the real/simulated/rejected/stale paths described above. |
| `fluidHandler(...).drain(int,FluidAction)` | Native#allFifteenUseRealBackSteamAndRejectSyntheticPackets asserts executed drain is empty on every non-front side. |
| `fluidHandler(...).drain(FluidStack,FluidAction)` | No direct assertion found; unconditional empty return, no mutable state. Explicitly unclaimed rather than inferred from the int overload. |

The nonpublic save/load/migration implementation is reached by BE#everyOldOuterIdMigratesIdentityCoverAndOpaqueRuWithoutManufacturingSteam, #sourceProducedRemainder199AndPending99AreIndependentAcrossFreshLoad, #futureWrongTypedForeignAndMalformedPayloadsStayOpaqueAndCannotBecomeFreshByEmptyLoad, #unreadableDedicatedCoverEnvelopesPreserveRawPaidDataWithoutCommittingRuntime, and #unreadableLegacyCoverCompoundsAndListsRemainOpaqueAcrossMigrationAndFreshLoad. Assertions cover exact old/new outer identities, opaque old RU, paid cover equality, pending/remainder continuity, malformed/unknown data retention and recovery without partial commit. Lifecycle cases add actual world lifecycle coverage when executed.

#### `B03SteamTurbineRecipeProvider` (new, 122 lines; default reporting tier)

Class → Recipes#allFifteenSourceRowsRetainExactIngredientsShapeIdentityAndEnergyNumbers asserts all independent source rows, material forms/components, recipe shape, tool key, non-mirrored identity and source provenance. Recipes#everyRecipeRoundTripsThroughNativeJsonAndNetworkCodecs asserts codec output and actual matching. Recipes#simulationDoesNotSpendInputsAndEachCraftReturnsExactlyOnePaidWrench, #everyMaterialPositionRequiresItsExactFormAndMaterialComponent, #allSteelEquivalentsWorkIndependentlyInEverySteelChassisAndRotorPosition, #unpaidBrokenElectricWrongModeAndImpersonatedToolsCannotCraft, and #lastPaidCraftBreaksTheWrenchIntoItsOwnMaterialScrapWithoutReturningAFreeTool assert payment, material/tool rejection, equivalences and final-use scrap.

- Constructor: wiring-only constructor exemption; instantiated by Recipes#datagenWritesOnlyFifteenRecipesAndItsSecondRunIsByteStable.
- `run(CachedOutput)`: Recipes#datagenWritesOnlyFifteenRecipesAndItsSecondRunIsByteStable asserts the exact 15 paths/content, byte-for-byte second-run identity and no extra files.
- `getName()`: fixed descriptive accessor exemption.
- Private `Assembly` record: pure data-row DTO exemption; rows are independently checked by the recipe test, not treated as a logic clone.
- Pure datagen provider exemption is also backed by the official repeated `runData` and reviewed-content generation checks recorded in Validation; all tracked generated bytes are identical on the repeated full sequence.

#### Shared bootstrap/translation/registration classes

| Class and public method | Test / existing boundary |
| --- | --- |
| `Gt6Client.bootstrap(IEventBus)` | `SteamTurbineCoverRendererRegistrationTest#actualClientBootstrapRegistersSteamTurbineCoverRenderer` posts the real registration event and asserts the turbine's provider constructs `SideAttachmentRenderer`. |
| `Gt6Client.itemPipelineTint(int)` | Existing/out-of-stage; inspected existing `ItemPipelineEndpointColorTest#actualClientColorRegistrationsTintOnlyEndpointMaterialLayer` asserts expected platinum tint for index 0 and -1 for index 1. No new turbine coverage claimed. |
| `Gt6DataGenerators.bootstrap(IEventBus)` | Datagen-only listener/bootstrap; no identifier-boundary hit in the four unit-test source roots. Coverage of this wiring is attributed to the official complete `runData` invocation (which exercises the bootstrap/provider registration) and repeated-generation zero delta recorded in Validation. It is not itself a provider, so the provider-only exemption is not silently extended to this method. The provider unit test alone does not prove bootstrap registration. |
| `StarterTranslations.catalog(String)` | `SteamTurbineAssetsTest#bothDirectionKeysResolveInCanonicalAndChineseCatalogsAndPackagedResources` asserts exact clockwise/counterclockwise strings in both in-memory catalogs and packaged en/zh resources. |
| `StarterTranslations.machineVariantTranslationKey(MachineCatalogEntry)` | Existing/out-of-stage; existing `StarterMachineVariantTranslationTest#everyReplayableVariantHasKeyInBothLocales` asserts generated keys correspond to both locale catalogs. |
| `StarterTranslations.hasMachineVariantKey(MachineCatalogEntry)` | Existing/out-of-stage; the same existing test checks accepted keys and absence of excluded keys; no new turbine coverage claimed. |
| `StarterTranslations.translationKey(MaterialFormRegistration)` | Existing/out-of-stage; no B03 assertion of this material-form helper. |
| `Gt6MachineCapabilities.bootstrap(IEventBus)` | Native#allFifteenUseRealBackSteamAndRejectSyntheticPackets obtains the actual registered fluid/native-energy capabilities and asserts acceptance/rejection behavior. No dedicated unit-test bootstrap capture for this new registration was found. Existing reflective hook checks are not counted as behavior coverage. |
| `Gt6MachineCapabilities.exposesBedrockDrillCapabilities(MachineCatalogEntry)` | Existing/out-of-stage; existing `Gt6MachineCapabilitiesTest#onlyTheBedrockDrillExposesTheFamilyHandlers` asserts 17999 true, coke oven false, null false. |
| `Gt6BlockEntities.familyType(MachineFamily)` | Existing/out-of-stage; unchanged generic-family lookup accessor, no new direct turbine assertion of this method. |

These utility classes' private no-argument constructors are construction-prevention boilerplate and explicitly constructor-exempt. `Gt6BlockEntities`' new `STEAM_TURBINE` registration (a field initializer, not a public method) is covered by Registration#dedicatedTypeHasExactlyFifteenSourceIdentitiesAndEveryFacingCreatesDedicatedOwner. Its changed private `machineFactory` branch is covered by BE#everyOldOuterIdMigratesIdentityCoverAndOpaqueRuWithoutManufacturingSteam, which actually loads all 15 old generic outer IDs and asserts the new concrete owner/type and saved identity.

#### `CoveredEnergyBlockEntity` (350 lines; changed private identity branch)

No direct identifier-boundary class hit was found in the four unit-test roots. That does not erase the verified inherited path: BE#everyOldOuterIdMigratesIdentityCoverAndOpaqueRuWithoutManufacturingSteam calls the new subtype's real save/load delegation, asserts `gt6modern_energy_covers.machine_id` equals each of the 15 turbine identities, and asserts full cover equality after a fresh load. This reaches the changed private `coverMachineId()` branch. The protected constructor simply initializes the existing shared attachment component and is constructor-exempt.

| Public method | Coverage / existing boundary |
| --- | --- |
| `attachments()` | Pure accessor; BE#everyOldOuterIdMigratesIdentityCoverAndOpaqueRuWithoutManufacturingSteam asserts returned component persistence, successful first removal and empty second removal. |
| `supportsAttachment(AttachmentHostRequirement)` | Existing/out-of-stage inherited qualification behavior; no new direct assertion of this base method. |
| `supportsMachineControl()` | Existing/out-of-stage fixed true accessor; no new direct assertion. |
| `setMachineOn(boolean)` | Abstract declaration, no base implementation to test; turbine override coverage is listed above. |
| `refreshMachineControl()` | Existing/out-of-stage. Invoked by turbine load/tick, but no new installed-machine-switch command assertion; incidental execution is not credited as behavioral coverage. |
| `getUpdateTag(HolderLookup.Provider)` | Existing/out-of-stage cover visual serialization; no new turbine-specific update-tag assertion. |
| `handleUpdateTag(CompoundTag,HolderLookup.Provider)` | Existing/out-of-stage cover visual application; no new turbine-specific assertion. |
| `onDataPacket(Connection,ClientboundBlockEntityDataPacket,HolderLookup.Provider)` | Existing/out-of-stage packet dispatch; no new turbine-specific assertion. |
| `getUpdatePacket()` | Existing/out-of-stage packet factory; no new turbine-specific assertion. |
| `onLoad()` | Existing/out-of-stage post-load machine-control hook; lifecycle tests restore paid state but do not assert an installed switch's post-load command. |

#### `Gt6Blocks` (1,810 lines; changed private registration dispatch)

Class → Registration#dedicatedTypeHasExactlyFifteenSourceIdentitiesAndEveryFacingCreatesDedicatedOwner asserts all and only the 15 source turbines use the dedicated block/type. This reaches the changed private `registerMachineBlocks` branch via actual deferred registry results. All public methods are individually accounted for below; unrelated registry APIs are not represented as covered by turbine tests. Private constructor: construction-prevention exemption.

| Public method | Coverage / existing boundary |
| --- | --- |
| `glowtusBlock()` | Existing/out-of-stage; no B03 assertion. |
| `toolCoinBlock()` | Existing/out-of-stage; no B03 assertion. |
| `oreBlocks()` | Existing/out-of-stage pure map accessor; no B03 assertion. |
| `bedrockOreFloorBlocks()` | Existing/out-of-stage pure map accessor; no B03 assertion. |
| `isBedrockOreFloor(Block)` | Existing/out-of-stage; no B03 assertion. |
| `bedrockOreFloorBlock(boolean)` | Existing/out-of-stage; no B03 assertion. |
| `stoneLayerBlocks()` | Existing/out-of-stage pure map accessor; no B03 assertion. |
| `stoneLayerOreBlocks()` | Existing/out-of-stage pure map accessor; no B03 assertion. |
| `fluidBodyBlock(NamespacedId)` | Existing/out-of-stage; no B03 assertion. |
| `fluidBodyBlockCount()` | Existing/out-of-stage pure count accessor; no B03 assertion. |
| `fluidBodyBlocks()` | Existing/out-of-stage pure map accessor; no B03 assertion. |
| `decorBlocks()` | Existing/out-of-stage pure map accessor; no B03 assertion. |
| `surfaceWaterBlocks()` | Existing/out-of-stage pure map accessor; no B03 assertion. |
| `coloredClayPitBlocks()` | Existing/out-of-stage pure map accessor; no B03 assertion. |
| `netherCrystalBlocks()` | Existing/out-of-stage pure map accessor; no B03 assertion. |
| `coloredClayPitDrops()` | Existing/out-of-stage derived drop map; no B03 assertion. |
| `decorBlock(NamespacedId)` | Existing/out-of-stage; no B03 assertion. |
| `bushBlock()` | Existing/out-of-stage; no B03 assertion. |
| `surfaceWaterBlock(NamespacedId)` | Existing/out-of-stage; no B03 assertion. |
| `catalogFormBlocks()` | Existing/out-of-stage pure map accessor; no B03 assertion. |
| `catalogStandaloneBlocks()` | Existing/out-of-stage pure map accessor; no B03 assertion. |
| `catalogTransportBlocks()` | Existing/out-of-stage pure map accessor; Native#actualPlacementAndPaidWrenchConnectOnlyFrontAcrossAllSixDirections obtains a real axle through it, but this is not comprehensive registry coverage. |
| `selfDroppingBlockIds()` | Existing/out-of-stage; no B03 assertion of the complete drop list. |
| `machineBlocks()` | Registration#dedicatedTypeHasExactlyFifteenSourceIdentitiesAndEveryFacingCreatesDedicatedOwner asserts the exact turbine subset and exclusion of other blocks; pure map accessor itself is unchanged. |
| `machineBlockIdsByFamily()` | Existing/out-of-stage; no B03 assertion of the returned family map. |
| `isCatalogFluidStorage(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `catalogFluidStorageBlocks()` | Existing/out-of-stage; no B03 assertion. |
| `isMeasuringPot(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `isTreeHole(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `isSapBag(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `treeHoleBlocks()` | Existing/out-of-stage; no B03 assertion. |
| `isBarometerGasCylinder(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `isPorcelainCup(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `isCeramicJug(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `isThermos(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `isBronzeDrum(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `isRotationalPump(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion of the classifier. |
| `isHandCrank(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `isFluidTap(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `isFluidFunnel(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `isFluidCapNozzle(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `isFluidNozzle(MachineCatalogEntry)` | Existing/out-of-stage; no B03 assertion. |
| `rotationalPumpBlocks()` | Existing/out-of-stage; no B03 assertion of the complete set. |
| `handCrankBlocks()` | Existing/out-of-stage; no B03 assertion. |
| `measuringPotBlocks()` | Existing/out-of-stage; no B03 assertion. |
| `barometerGasCylinderBlocks()` | Existing/out-of-stage; no B03 assertion. |
| `porcelainCupBlocks()` | Existing/out-of-stage; no B03 assertion. |
| `ceramicJugBlocks()` | Existing/out-of-stage; no B03 assertion. |
| `thermosBlocks()` | Existing/out-of-stage; no B03 assertion. |
| `bronzeDrumBlocks()` | Existing/out-of-stage; no B03 assertion. |

#### `CatalogAxleRuntime` (316 lines; changed private producer probe)

Class → Native#actualPlacementAndPaidWrenchConnectOnlyFrontAcrossAllSixDirections reaches the new private turbine producer branch through actual paid axle placement and wrench interactions. It asserts only the turbine front connects on all six orientations, real RU reaches a pump, signed reversal changes actual rotation, and disconnect stops transfer. Native#protectedAndPaidCoveredTurbinesDenyAxleConnectionsWithoutChargingTools asserts both permission and cover denial without tool charges. The existing `Axle#explicitMasksPermitOnlyOneAxisIncludingSingleEndedConnections` is a real class-boundary unit assertion, but covers only existing `straight`, not the new turbine branch.

| Public method | Coverage / existing boundary |
| --- | --- |
| `reading()` | Existing/out-of-stage; Axle#detachedAndCachedHandlersCannotFabricateTransfersOrProbeActivity asserts 0/128 through the owner adapter. |
| `rotation()` | Existing/out-of-stage accessor; Native#actualPlacementAndPaidWrenchConnectOnlyFrontAcrossAllSixDirections asserts actual clockwise/reverse change. |
| `connections()` | Existing/out-of-stage accessor; Native#protectedAndPaidCoveredTurbinesDenyAxleConnectionsWithoutChargingTools asserts denied placement/wrench leaves zero. |
| `connected(Direction)` | Existing/out-of-stage query; Native#actualPlacementAndPaidWrenchConnectOnlyFrontAcrossAllSixDirections asserts connection iff the axle is on the turbine front. |
| `allows(Direction)` | Existing/out-of-stage gate; native transfer/disconnect assertions above reach it transitively, but no new direct truth-table assertion is claimed. |
| `handler(Direction)` | Existing/out-of-stage; Axle#detachedAndCachedHandlersCannotFabricateTransfersOrProbeActivity asserts null unsided and zero detached receive for simulation/execution. Native#actualPlacementAndPaidWrenchConnectOnlyFrontAcrossAllSixDirections proves live accepted routing into a real pump. |
| `tick()` | Existing/out-of-stage; Native#actualPlacementAndPaidWrenchConnectOnlyFrontAcrossAllSixDirections invokes the production owner ticker and asserts spin-up/transfer/reversal. |
| `projectConnections()` | Existing/out-of-stage projection; placement calls it, but native assertions inspect runtime masks rather than every projected blockstate bit. No new direct projection assertion. |
| `placed(Player,ItemStack)` | Unchanged body, changed turbine callee path: Native#actualPlacementAndPaidWrenchConnectOnlyFrontAcrossAllSixDirections asserts paid real placement front-only; #protectedAndPaidCoveredTurbinesDenyAxleConnectionsWithoutChargingTools asserts protected-producer placement stays disconnected. |
| `setConnection(Direction,boolean,boolean)` | Unchanged body, changed turbine callee path: Native#actualPlacementAndPaidWrenchConnectOnlyFrontAcrossAllSixDirections reaches it through paid wrench callbacks and proves connect/disconnect changes actual downstream transfer. |
| `useWrench(ItemStack,Player,BlockHitResult)` | Unchanged body, changed turbine callee path: same Native test asserts 100 tool damage per accepted connection operation; #protectedAndPaidCoveredTurbinesDenyAxleConnectionsWithoutChargingTools asserts denied operations return FAIL with identical tool/state. |
| `save()` | Existing/out-of-stage; Axle#futureForeignMalformedSnapshotsAreRetainedAndRecoverAtomically and #missingAxleEnvelopeAcceptsOnlyACompleteValidLegacyOwner assert exact retained tags and valid recovery via owner serialization. |
| `loadLegacy()` | Existing/out-of-stage; Axle#missingAxleEnvelopeAcceptsOnlyACompleteValidLegacyOwner asserts valid legacy migration and complete malformed-owner refusal. |
| `load(CompoundTag)` | Existing/out-of-stage; Axle#futureForeignMalformedSnapshotsAreRetainedAndRecoverAtomically asserts malformed states are retained and a valid replacement restores a valid zero reading. |

The package-private constructor is existing/out-of-stage construction wiring. The existing anonymous handler's `energyType()` is a fixed RU accessor (accessor exemption); its `receive(EnergyPacket,boolean)` is asserted by Axle#detachedAndCachedHandlersCannotFabricateTransfersOrProbeActivity and the real native pump-routing assertions above. Those existing methods were not themselves edited by this stage.

#### Native test classes, not product classes

`B03SteamTurbineGameTests` and `B03SteamTurbineLifecycleGameTests` live in the main source tree because NeoForge discovers native tests there. They contain executable verification/fixtures, not new gameplay implementations and not DTO exemptions. The test inventory is:

- `B03SteamTurbineGameTests#paidTurbinePlacementNaturallyTicksFiniteSteamThroughAxleToPump` (new r12 natural-placement/ticker evidence)
- `B03SteamTurbineGameTests#allFifteenUseRealBackSteamAndRejectSyntheticPackets`
- `B03SteamTurbineGameTests#actualPlacementAndPaidWrenchConnectOnlyFrontAcrossAllSixDirections`
- `B03SteamTurbineGameTests#protectedAndPaidCoveredTurbinesDenyAxleConnectionsWithoutChargingTools`
- `B03SteamTurbineGameTests#sourceToolsPayAndPreservePendingEnergyWhileReversingOrPlunging`
- `B03SteamTurbineGameTests#condensateFollowsSourceSideOrderAndDiscardsUnacceptedWater`
- `B03SteamTurbineGameTests#paidCoverSurvivesOldOuterFactoryReloadAndDropsExactlyOnce`
- `B03SteamTurbineGameTests#finiteCoalWaterBoilerTurbineAxlePhysicallyPumpsWater`
- `B03SteamTurbineLifecycleGameTests#physicalChunkEvictionPreservesPaidPendingStateAndRevokesOldCapabilities`
- `B03SteamTurbineLifecycleGameTests#prepareTurbineRestart` (manual phase A)
- `B03SteamTurbineLifecycleGameTests#verifyTurbineRestartAndRemove` (manual phase B; asserts distinct process from A)
- `B03SteamTurbineLifecycleGameTests#verifySecondTurbineRestartNoReplay` (manual phase C; asserts distinct process from A/B)

Validation must separately attach the actual native run results, including distinct-process evidence for A/B/C. Fixture/helper methods and anonymous fake-player/listener callbacks are test implementation, not product methods needing another test layer.

## Duplication

A new structural clone is present: `SteamTurbineBlock` (168 lines) and existing
`EnergyConverterBlock` (156 lines) repeat cover dispatch, signals, facing, neighbor
refresh, removal and dedicated owner/ticker lifecycle bridges. This exceeds the
100-line/state-lifecycle threshold; the differences do not erase that finding.
The turbine needs paid source tools, opaque-owner interaction/player-break veto,
D145 facing/visual state and its dedicated owner/ticker. Common behavior already
reuses `CoveredEnergyBlockEntity`, `SideAttachmentComponent`,
`SideAttachmentInteractions` and the paid tool adapter.

[D186](../../reference/DECISIONS.md#d186--b03-bounded-coexistence-of-turbine-and-packet-converter-block-hosts)
records the bounded necessity under merged PR477. A future change that must
synchronously modify shared public host lifecycle in both classes requires a
joint exact write window to evaluate a shared host skeleton with regressions for
both hosts; re-review is also required before a third equivalent host. No broad
converter-family refactor is added. Final independent review and aggregate CI
remain gates; this decision alone does not claim implementation completion.

The core reuses `EnergyConverterLogic`; steam tank, deferred half, condensate and
schema are source-specific state. Fifteen provenance-bearing Assembly rows are
data, not another logic implementation. No added production class exceeds800
lines: core85, provider122, block168, entity310. Native fixtures are360 and133
lines. Existing large modified classes `StarterTranslations` (5129, existing#393)
and `Gt6Blocks` (1810, existing#293) do not create an unrelated split task.

## Risks / TODO

- Final independent revision review, remote publication and exact-head official
  aggregate CI remain pending. The PR477/D186 documentation gate is now recorded.
- B02 has not accepted resource→rotor/gears/casing/long-stick/tool supply. Supplied
  finite recipe/test fixtures cannot establish that survival closure. No cheaper
  substitute recipe is added.
- Manual client visuals: NOT_OBSERVED under Owner waiver. MP01 real multiplayer
  is independent. Per-method unasserted adapter paths are explicitly listed above.

## Next task

B03 remaining energy/shaft stages from the active plan; this turbine stage must
first pass its remaining review/publication/CI gates. No subsequent stage is implemented.
