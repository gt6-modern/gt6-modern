# B03 — HOT heat-fluid generator runtime stage

Status: runtime implemented; validation receipts below. The bounded cover
prevalidation decision is recorded under the parent-coordinated docs-only
supplement. Ordinary Codex rereview of the documentation update is required.
This stage does not complete B03.

## Scope and source

Approved scope: #559, merged as `b692efab4a35479a0c04de19252a2623c21aa1a2`,
30 exact product paths in `docs/COORDINATION/CLAIMS.md`. The stage routes only the
eight existing HOT identities away from the generic free-energy shell. No
MachineBlockAssetsProvider, Gt6DataGenerators, B04 pipe, Lead tint, catalog or
reviewed fuel ledger changes are authorized here.

Legacy pin: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

| Legacy reference | Contract used |
| --- | --- |
| `gregtech/loaders/b/Loader_MultiTileEntities.java:709–717` | Exact eight identities, materials, HU rates and efficiencies |
| `gregtech/tileentity/energy/generators/MultiTileEntityGeneratorHotFluid.java:68–242` | Emission before conversion, output threshold, tanks, source tools, orientation, activity, top HU and hazards |
| `gregapi/fluid/FluidTankGT.java:49` | Default output capacity is Long.MAX_VALUE |
| `gregapi/tileentity/behavior/TE_Behavior_Active_Trinary.java` | Sixty-four-bit activity history |
| `gregtech/loaders/b/Loader_Fuels.java:191` | Blaze declaration has no output |
| `gregapi/data/FM.java:43`; `gregapi/recipes/Recipe.java:323` | HOT requires an output, so the Blaze declaration is rejected |
| `gregapi/util/WD.java`, `fire` | Conditional ignition near flammable neighbors |

| ID | Material | HU/t | Efficiency |
| --- | --- | ---: | ---: |
| 9103 | Invar | 16 | 10000 |
| 9107 | Tungsten (`ANY.W`) | 128 | 10000 |
| 9108 | TungstenSteel | 128 | 9000 |
| 9109 | Tantalum Hafnium Carbide | 256 | 10000 |
| 9153 | Invar | 64 | 10000 |
| 9157 | Tungsten (`ANY.W`) | 512 | 10000 |
| 9158 | TungstenSteel | 512 | 9000 |
| 9159 | Tantalum Hafnium Carbide | 1024 | 10000 |

The existing eleven reviewed HOT rows are consumed without adding recipes:
hot CO2, hot heavy water, hot helium, hot molten lithium chloride, hot molten
sodium, hot molten tin, hot semiheavy water, hot tritiated water, IC2 hot coolant,
vanilla lava and geothermal water. F06-S2's rejected Blaze and optional external
fluid aliases remain absent. Vanilla lava is the only new adapter identity.

## Behavior and boundaries

`HotFluidGeneratorState` is the sole owner of paid fuel, byproduct, buffered HU and
activity. Each tick debits up to the rate from already-buffered HU before burning;
the offer uses packet size 1 and world UP, even if the consumer rejects it.
Conversion fills toward twice the rate, with per-recipe efficiency rounding.
Input capacity is ten times the rate. Twenty times the rate is an outer burn-start
threshold, not output capacity; the accepted inner conversion loop may cross it.
The output remains long-valued in persistence, while each platform fluid view is
bounded by its int API. Output identity must match. Invalid fuel is cleared;
insufficient residual fuel is cleared only after inactive history empties.

Byproduct transfers toward facing. Ordinary drain exposes output only; tap falls
back to input, funnel fills input, and partial transaction rollback owns one exact
tank delta. There is no motor stopped field, rear exhaust or gas vent. Existing
covered-host permission, attachment and side plumbing is reused. HOT owns its
source-specific persistence schema and does not duplicate a second motor state.
Old generic shell data is retained separately; its previously unbacked energy is
not credited as paid HOT heat. Unreadable state is retained rather than silently
replaced. Fresh-owner reload tests and true disk lifecycle tests have separate
labels below.

The existing asset provider emits six facing values. The registered block schema
accepts those six representations, but gameplay allows only DOWN and the four
horizontal directions. Placement and wrench selection exclude UP; a forced or
loaded UP state cannot operate. Existing item keys and modern stack size 64 are
preserved for save compatibility, despite source item stack size 16. This was an
explicit scope boundary, not a claim of identical item stack policy.

Native fixtures supply the exchanger item, source fluids, boiler/tank and tools.
Placement and tool uses must pay; fuel and water must enter through real platform
ports and the existing bronze boiler1202 must produce steam. Manufacturing,
complete upstream refining, tint/presentation polish and B05/B07/B11 are deferred,
not demonstrated by supplied fixtures.

## Validation ledger

Java 21 developer-cloud validation uses the existing Gradle cache and official
dependencies. Baseline is main `c82457f0634676ec55daf80a7950ab3c1ac53deb`, including
#559 and #560's disjoint B04 scope. Exactly the 30 registered paths changed.

| Check | Result / evidence |
| --- | --- |
| Red core/platform | Missing new classes failed before implementation; `red-core.log`, `red-platform.log` |
| Unknown saved-fluid regression | One failure before identity validation; `red-unknown-fluid.log` and raw XML |
| Focused core/platform/migration | 18 tests passed in first combined run; final platform run after persistence fix passed, including known-nonfuel clearing |
| Full Java 21 `./gradlew build test --no-daemon --stacktrace` | PASS in 4m11s; 5388 tests / 1091 XML, zero failures/errors/skips |
| First `:neoforge:runData` | Exactly eight registered blockstates changed; original horizontal variants compared equal |
| Second `:neoforge:runData` | Zero writes; all 51,722 generated payload hashes identical |
| Native | Eight methods passed individually, exact UTC timestamps below |
| Graphical client | Actual Xorg/Mesa client observed horizontal idle, down idle and down active with installed north cover; screenshots and server state retained |

Final full test task execution: NeoForge 2617 tests ran; core 2382, migration 386
and localization 3 were Gradle UP-TO-DATE. Their full-suite XML is preserved and
source-bound, not described as freshly rerun. The earlier full run executed core
and migration successfully; its sole failure was the corrected NeoForge fixture.

Raw evidence root: `/workspace/scratch/b03-hot-fluid-generator`. The final PR
receipt and `result.json` carry the final head/tree and archive checksum; they are
external to this report to avoid self-referential commit/archive hashes.
`validated-non-doc-tree.txt` binds the tested index's complete non-document tree.
The final commit must compare equal to that manifest. No code changes follow
final validation.

The two datagen runs preceded the saved-fluid identity guard and native-fixture
corrections. Registry dispatch, definition, blockstate properties, provider and
all generated payload bytes are unchanged since those runs. This is explicit
reuse of generation evidence, not a claim of another datagen execution.

### Native receipts

Commands: `:neoforge:runAcceptanceServer`, `-Pgt6AcceptanceRoot` pointing at this
stage's scratch world, and the existing native Java init script enabling GameTest.
RCON commands use `test run <lowercase method>` without a class prefix. The initial
class-prefixed lookup returned “No such test”; it did not execute a scenario.

| Method | PASS at UTC (2026-10-30) |
| --- | --- |
| `alleightpaidgeneratorsuseallelevenrealfuelrowsandfrontbyproducts` | 04:13:19 |
| `naturallytickedpaidgeneratorfeedsexistingbronzeboilerandturbine` | 04:13:26 |
| `fluidtransactionspartialrollbackandstalecapabilitiesconservepaidfuel` | 04:13:27 |
| `fivepaidwrenchfacingskeeptopheatandrejectforcedup` | 04:13:29 |
| `activecontactandsourcefirechanceuseactualburnedheat` | 04:13:30 |
| `physicalchunkunloadrestorespaidhotfuelheatoutputandcover` | 04:13:32 |
| `preparehotfluidgeneratorprocessrestart` | 04:00:29 |
| `verifyhotfluidgeneratordistinctprocessrestart` | 04:09:31 |

Server A prepared paid state (99 mB input, 1 mB output, 80 HU) and flushed/stopped
normally. Server B loaded it under a different JVM marker, compared the full
saved state and paid cover, then emitted 16 HU without burning the same fuel
again. Markers: A `5a8156d8-c6dc-4a85-b1a5-02a9232674c7`,
B `126c1d63-3a56-44fc-8532-0160c6668b9f`. These are actual separate processes,
not NBT object reconstruction. Server C reran all five gameplay methods and
physical unload after the G2 fixture correction. The lifecycle class and all
production bytes were unchanged between A, B and C.

Retained failed attempts are part of the evidence. The first full run failed
only because a new legacy-save fixture used invalid `(0 stored, +1 sign)`; it was
corrected to `(0, 0)`. G2 initially supplied insufficient fuel to exceed the
boiler's output threshold after ordinary-water calcification. Its second attempt
proved 315,213 steam inside the actual boiler, but the Bronze Drum32102 correctly
rejected steam: `CeramicJugFluidPolicy` classifies it as power-conducting and
`BronzeDrumDefinition` rejects that category. The final fixture supplies 2000 mB
lava and 3000 mB ordinary water and feeds existing turbine1512 facing UP. It passes
through natural machine ticks and asserts actual consumed steam; no energy,
steam or terminal product is injected. No drum/boiler policy was weakened.

### Observed rendering and limits

`visual/hot-covered-idle.png`, `hot-down-cover.png` and
`hot-down-active-cover.png` show actual runtime rendering. The north cover was
installed through client right-click; server readback verifies its stored cover
record. The visual fixture's valid DOWN blockstate was selected by a command,
with fuel originating from the real native hazard fixture; its active readback
contained 62 mB lava, 38 mB byproduct and 80 HU. Paid wrench selection has separate
native coverage (G4). These screenshots are not manufacturing, tint parity or
all-eight-material visual certification. Existing dark material presentation is
unchanged. The visual client was intentionally terminated after capture; its
launcher exit143 is not reported as a passing build.

No NBT-object roundtrip in JUnit is described as physical unload or process
restart. No #519 long run, GitHub Actions execution or security audit is claimed.

## Concrete test identifiers

All mappings below use these exact class/method pairs; mapping does not imply that
the test has run successfully.

| Key | Exact test method |
| --- | --- |
| D1 | `HotFluidGeneratorDefinitionTest.exactEightCatalogIdentitiesRatesAndEfficiencies` |
| S1 | `HotFluidGeneratorStateTest.allEightByElevenFuelRowsConserveInputOutputAndScaledHeat` |
| S2 | `HotFluidGeneratorStateTest.outputGateIsNotCapacityAndEmissionPrecedesBurning` |
| S3 | `HotFluidGeneratorStateTest.inputRulesOutputMismatchDrainSnapshotsAndInactiveRemainders` |
| S4 | `HotFluidGeneratorStateTest.activityWindowPartialEmissionAndZeroEfficiencyStillConsumeFiniteFuel` |
| H1 | `HotFluidGeneratorBlockEntityTest.allTiersKeepPaidHeatAndByproductWithoutMachineSwitchSemantics` |
| H2 | `HotFluidGeneratorBlockEntityTest.genericFreeHeatIsRetainedAsLegacyDataWithoutBecomingPaidHeat` |
| H3 | `HotFluidGeneratorBlockEntityTest.unreadableStatesAndPaidCoversRemainOpaque` |
| H5 | `HotFluidGeneratorBlockEntityTest.unrepresentableFluidIsQuarantinedButKnownNonfuelStillClearsBySourceRule` |
| H4 | `HotFluidGeneratorBlockEntityTest.outputAbovePlatformIntRangeAndLegacyCoverListsKeepTheirMeaning` |
| F1 | `HotFluidGeneratorFluidAccessTest.detachedViewsDenyMutationAndKeepAsymmetricLongTankCapacity` |
| R1 | `HotFluidGeneratorRegistrationTest.exactlyEightHotIdentitiesOwnDedicatedTypeWithSchemaValidVerticalStates` |
| C1 | `HotFluidGeneratorCoverRendererRegistrationTest.actualClientBootstrapRegistersHotFluidGeneratorCoverRenderer` |
| A1 | `FluidStackAdapterTest.vanillaLavaRoundTripsWithoutChangingWaterOrCatalogRoutes` |
| A2 | `FluidStackAdapterTest.everyApprovedFluidRoundTripsByStableIdentityAndAmount` |
| A3 | `FluidStackAdapterTest.unapprovedPlatformAndCoreFluidsFailClosed` |
| G1 | `B03HotFluidGeneratorGameTests.allEightPaidGeneratorsUseAllElevenRealFuelRowsAndFrontByproducts` |
| G2 | `B03HotFluidGeneratorGameTests.naturallyTickedPaidGeneratorFeedsExistingBronzeBoilerAndTurbine` |
| G3 | `B03HotFluidGeneratorGameTests.fluidTransactionsPartialRollbackAndStaleCapabilitiesConservePaidFuel` |
| G4 | `B03HotFluidGeneratorGameTests.fivePaidWrenchFacingsKeepTopHeatAndRejectForcedUp` |
| G5 | `B03HotFluidGeneratorGameTests.activeContactAndSourceFireChanceUseActualBurnedHeat` |
| L1 | `B03HotFluidGeneratorLifecycleGameTests.physicalChunkUnloadRestoresPaidHotFuelHeatOutputAndCover` |
| L2 | `B03HotFluidGeneratorLifecycleGameTests.prepareHotFluidGeneratorProcessRestart` |
| L3 | `B03HotFluidGeneratorLifecycleGameTests.verifyHotFluidGeneratorDistinctProcessRestart` |

Pinned-source tests: `B03HotFluidGeneratorSourceParityTest.eightLoaderRowsSpecifyHeatAndExactRateEfficiencyAndMaterial`,
`hotSourceRetainsPartialHeatSoftOutputGateAndFrontByproductWithoutSwitch`, and
`blazeNoOutputDeclarationRemainsReviewedAbsenceRatherThanNewFuel`.

## Public-method reachability

### HotFluidGeneratorDefinition

| Method | Covering method(s) |
| --- | --- |
| canonical constructor | D1 (static definitions), S4 (invalid values and zero efficiency) |
| `id()` | D1 |
| `inputCapacity()` | D1, S1 |
| `outputStartThreshold()` | D1, S2 |
| `all()` | D1, S1 |
| `byLegacyId(int)` | D1, S2–S4 |
| `forEntry(MachineCatalogEntry)` | D1, R1 |
| generated `legacyId()`, `materialId()`, `rate()`, `efficiency()` | Record accessor/DTO exemption; identity/rate/efficiency consumed by D1, S1, G1 |

### HotFluidGeneratorState

| Method | Covering method(s) |
| --- | --- |
| constructor `(definition)` | S1–S4 |
| constructor `(definition, fuels)` | S2, S3 |
| `definition()` | G1 through the real host's capacity/rate handling; F1 |
| `snapshot()` | S1–S4 |
| `activity()` | S4; G5 through host/block activity |
| `restore(Snapshot)` | S2–S4; H1–H5 through persistence |
| `fill(FluidVolume, boolean)` | S1, S3, S4 |
| `drain(int, long, boolean)` | S2, S3; G3 |
| `replaceTank(int, FluidVolume)` | S3 through real fill/drain; G3 through exact partial rollback |
| `tick()` | S1–S4 |
| `Snapshot` / `Tick` constructors and accessors | Immutable record/DTO exemption; result fields asserted in S1–S4 |

### HotFluidGeneratorBlockEntity

| Public method | Covering method(s) |
| --- | --- |
| constructor `(BlockPos, BlockState)` | R1, H1–H3 |
| `state()` | H1–H3, G1–G5, L1–L3 |
| `hasUnreadableState()` | H1–H3 |
| `supportsAttachment(AttachmentHostRequirement)` | G4 explicit FLUID support and paid cover installation; L1 |
| `canInstallAttachment(AttachmentSide)` | G4 explicit healthy/malformed-owner checks; L1/L2 paid cover installation |
| `supportsMachineControl()` | R1, H1, G3 |
| `setMachineOn(boolean)` | H1, G3 |
| `emitsEnergyTo(EnergyTypeId, Direction)` | G4 |
| `nativeEnergyHandler(Direction)` | G4 (outbound-only receive); G2 (real emission path) |
| returned energy handler `energyType()` | G4 explicit HEAT identity |
| returned energy handler `receive(EnergyPacket, boolean)` | G4 |
| `fluidHandler(Direction)` | F1 (detached), G1/G3 (registered live capability) |
| `openFluidFunnelTarget(Direction)` | F1, G3 |
| `openFluidTapSource(Direction)` | F1, G3 |
| `serverTick(Level, BlockPos, BlockState, host)` | G1–G5, L1/L3 |

Protected persistence methods `saveAdditional` / `loadAdditional` are reached by
H1–H5 and L1–L3. Package tool dispatch is reached by G4; fire behavior by G5.
This lists the full public surface because the host exceeds 200 lines.

### HotFluidGeneratorFluidAccess

| Method | Covering method(s) |
| --- | --- |
| package constructor | F1; G1/G3 through host views |
| package `stack(FluidVolume)` | F1 long-volume clipping; G1 actual byproduct transfers |
| `getTanks()` | F1 |
| `getTankCapacity(int)` | F1, G3 |
| `getFluidInTank(int)` | F1 detached/index checks; G1 actual live read |
| `isFluidValid(int, FluidStack)` | F1 detached denial; G1 live input/output acceptance checks |
| `fill(FluidStack, FluidAction)` | F1, G1/G3 |
| `fill(FluidStack, boolean)` | G3 funnel |
| `drain(int, FluidAction)` | F1, G3 |
| `drain(FluidStack, FluidAction)` | F1, G3 typed mismatch |
| `removeExactly(FluidStack)` | G3 partial funnel rollback |
| `restoreExactly(FluidStack)` | G3 partial/full tap rollback |
| `close()` | F1, G3 try-with-resources and subsequent live access |

### HotFluidGeneratorBlock and changed shared entries

| Class / changed method | Covering method(s) |
| --- | --- |
| `HotFluidGeneratorBlock` constructor, `entry()`, `newBlockEntity()` | R1; G1 paid placement |
| `getStateForPlacement(BlockPlaceContext)` | G1 actual BlockItem placement; G4 paid underside-placement fallback |
| `getTicker(Level, BlockState, type)` | G2 naturally ticked conversion |
| `onDestroyedByPlayer(...)` | G4 malformed-owner destruction rejection |
| protected `createBlockStateDefinition` | R1 all six schema values |
| protected `coverHost`, `allowsInteraction`, `useHostTool` | G4, L1/L2 paid cover/tool routes |
| protected `getCollisionShape`, `entityInside` | G5 |
| protected `codec`, `getRenderShape` | Actual client observed render shape; codec declaration has no separate behavioral serialization assertion |
| `CoveredEnergyBlockEntity.coverMachineId` HOT branch | H1–H3, L1–L3 persistent envelope identity |
| `Gt6Blocks` HOT entry dispatch | R1 |
| `Gt6BlockEntities` dedicated type and family factory dispatch | R1, H2 old-family load |
| `Gt6MachineCapabilities` HOT fluid/HU registrations | G1/G3 query actual level capabilities; G4 checks HU endpoint |
| `Gt6Client` HOT cover renderer registration | C1 actual client bootstrap event |
| `FluidStackAdapter.toCore`, `toPlatform` | A1–A3; G1 native all HOT fluids |

Only the added shared hunks are mapped; the untouched public surfaces of the
large shared registries/adapters are not claimed as new coverage. Native test
classes are executable acceptance fixtures; individual execution receipts appear above.

## Duplication and remaining acceptance

HOT has its own source-specific semantic state; it does not duplicate the motor's
stopped/exhaust state machine. Fuel maps, fluid registry, covered block/base,
attachment renderer, energy packets and transaction interfaces remain shared.
No new production class exceeds 800 lines.

There is bounded duplication in `validateCoverPayloads` / `validatedCovers` and
the motor's private `validateCovers` / `checkedCoverComponent`. The shared loader
logs and skips malformed input; prevalidation preserves unreadable paid-cover
data before that path. Attachment parsing still uses `SideAttachmentComponent`.
The [HOT/motor decision](../../reference/DECISIONS.md#b03-hotmotor-bounded-cover-prevalidation-2026-10-30)
records this bounded coexistence and its convergence trigger: before a third
copy or synchronized correction, register a joint exact window and regress both
hosts. It does not authorize a current framework or shared-loader refactor.

The parent coordinated the [docs-only supplement](../../coordination/windows/B03.md#b03-hotmotor-cover-prevalidation-decision-supplement--2026-10-30)
after B04 froze #562 at `9a2515fbfb7a8e67e9dcad24f445b893e8bad193` and released
DECISIONS writes. Only CLAIMS, the independent appended decision, and this report
change. All non-document bytes remain those validated on
`e99fccb4e21d1d16e391ad59aac5170c8111891d`; the full/native/datagen receipts above
are reused with complete non-document tree equality, not claimed as rerun.

Manufacturing, presentation/tint parity and complete upstream fluid sourcing
remain deferred. Existing stack64 and nonoperating UP representation are the
explicit compatibility differences documented above. Next B03 work is selected
by the owner after ordinary review and merge; it is not implemented here.


## Integration with B04 overtemperature main — 2026-10-30

Merge main `701f9b61b654fe1d449956c9fc673c1bbbdbc7dc` (#562) into this branch.
The only manual conflict resolution retains both independent DECISIONS entries:
B04 overtemperature adaptation and B03 HOT/motor bounded cover prevalidation.
All B04 paths remain byte-identical to that main; all HOT production, test and
generated paths remain byte-identical to reviewed `15564883f6226dfcfe9fbd4bcaafd4e64f3b8fcc`.
No product logic is changed while resolving the merge.

The earlier full-suite totals and non-document equality statement describe their
original product/docs-only snapshots, not this combined B03+B04 tree. The new
combined Java 21 full build/test head, tree, XML counts and execution/cache split
are recorded in the #563 integration receipt and
`/workspace/scratch/b03-hot-fluid-generator/main-integration/result.json`.
Original HOT native, restart, graphical and double-datagen evidence is reused
because its relevant product/test/generated bytes are unchanged. B04 native
validation remains attributed to #562's evidence; it is not rerun or claimed as
new HOT-worker evidence. Ordinary review of the combined head is still required.
