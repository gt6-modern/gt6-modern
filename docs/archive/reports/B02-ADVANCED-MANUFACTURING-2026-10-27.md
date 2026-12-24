# B02 advanced manufacturing dependency for B01 — 2026-10-27

Status: **ACTIVE, implementation candidate; native acceptance pending**.
Scope #501 merged as `ea320f3593460d3f3e104ab142a6f61c40c02300`, preserving #510.
The precisely evidenced prerequisite window #512 merged as
`a1c655921f22e18ce92f5a6febca4112e1003716` before its eight additional files were
changed. Product draft: #511. This stage does not complete B01 or reactivate
unrelated B02–B04 work. B00 remains COMPLETE_ON_MAIN.

## Implemented

- Core immutable recipes preserve MultiItemTechnological source lines
  551/575/616/691/737/401/768 and outputs
  30000/30006/30106/30206/30306/11006/30502.
- Soldering alloy is72mB(U2); helium-neon is1000mB(U). Press uses kinetic push,
  Canner electricity, Bath zero energy, and source durations/counts are retained.
- Native green Ruby-processor and red platinum-wire lens options retain existing
  recipe IDs/tag routes; physical catalysts require one lens and consume zero.
  No blanket lens material/color inference.
- Five source-shaped crafting recipes retain paid tools, material identity,
  cable alternatives, circuit tiers and explicit non-mirroring. The source
  tungstensteel gem-plate alternative is serialized but its input is correctly
  unavailable; native manufacture uses the obtainable plate branch, not invented
  gem plates.
- Production registration is additive in the two registered entry points.

## Concrete prerequisites found and fixed

Initial core execution correctly failed on missing RedstoneAlloy plate_gem_tiny,
not a substituted metal tiny plate. Legacy OP.java L183 declares bouleGt with
condition FALSE; L616 forces it for Si/Ge/RedstoneAlloy/NikolineAlloy. L197 defines
plateGem through And(Or(gem,bouleGt),PLATES), L199 plateGemTiny through plateGem.
OreDictPrefix L365/L571 includes forced membership when a prefix is referenced.
The modern generator's recursive condition misses that membership. The existing
reviewed additions mechanism now adds only RedstoneAlloy plate_gem and
plate_gem_tiny, with source evidence; no broad generator rewrite was made.

Actual catalog machines also required laserengraver→laser_engraver and
rollingmill→rolling_mill canonical map aliases. Only those two mappings were
added to BasicProcessingConfig; native tests do not override runtime maps.

## Verification

- Baseline scope426a13ac full test/build5128PASS; separate merged-main scope
  d33d9f1 hostedCI5137PASS. These are baseline, not product acceptance.
- Initial core13tests:10PASS(3lens+7old),3advanced fail on real missing input;
  preserved in advanced-core-focused.log, superseded by fixed candidate below.
- Fixed candidate core29/29PASS: recipe4,lens3,oldOther7,content6,config9.
  Generator3/3PASS; source-parity4/4PASS; provider2/2PASS; zero failures/errors/skips.
- Official form catalog generation twicePASS; exact first delta only three
  registered generated files/two material-form pairs, second SHA256 delta zero.
- Official runData twicePASS(46s each), first delta exactly five registered recipes,
  second full51,692-file output manifest delta zero. Post-prerequisite official
  runData also PASS and all51,692 outputs remain identical. Current native tests
  compile; compilation is not native acceptance.
- Full final product test/build, actual manufacturing, natural-bedrock and
  independent restart acceptance: **pending**.

## Reachability and acceptance boundary

The following is a method-level reachability inventory, not a claim that every
listed acceptance run has passed. Unit/provider/source checks passed as recorded
above; native manufacturing passed at 15:00 UTC and natural mining at 15:30 UTC.
Both restart methods remain pending. Corrected full test/build passed on exact
head `3f850e60ee3d10e39e4ffc9039b860f4b9003fbd`; see the attributed receipt below.

| Modified production class / public method | Concrete coverage and boundary |
| --- | --- |
| `B02AdvancedManufacturingRecipes.all()` | `B02AdvancedManufacturingRecipesTest.exactFamiliesAmountsEnergyAndConsumption`, `.sourceUltimatePartRequiresTheThreeDifferentMaterialsAndFourPartsForBoard`, `.everySupportedSourcePlasticAndSilicaPairIsPublished`, `.fluidInputsRejectWrongFluidAndOneMillibucketShort`: direct rule construction/matching, quantities, energy and rejection. These are not registration or native-machine tests. Native consumer coverage: `B02AdvancedManufacturingGameTests.suppliedInputsManufactureAllAdvancedDependencies` uses actual published recipes through machines, PASS. |
| `OtherEarlyMachineRuleDefinitions.all()` | This is the **only public method** in the 416-line class (private constructor; public constants are data). Strengthened per-public-method coverage is therefore this row. `B02AdvancedManufacturingLensTest.nativeSourceLensesMatchWithoutTagsAndAreNeverConsumed`, `.colorAndMaterialAreNotInferredFromSharedLensCarrier`, `.originalTagRoutesAndIdsRemainUnchanged` directly match changed native lens routes and retained tag routes. Existing `OtherEarlyMachineConsumptionTest.everyCurrentDefinitionKeepsItsSourceMachineEnergyAndFlags`, `.laserCallbacksKeepTheRegisteredLensAsANonConsumedColorTag`, `.cryomixerUsesCanonicalTinyDustAndLiteralWaterFractions`, `.waterLoopExpandsFourSourceFluidsWithoutDuplicatingTheInvariantSkyStoneCall`, `.literalLVolumesRemainSourceExact`, `.asphaltRowsRetainTheirExactSourceColorDescriptorUntilARealCarrierExists`, `.dryingRowsRetainExactSourceOutputsUntilColorVariantsAreRepresentable` cover retained families. These are direct rule tests, not proof of every legacy row through every machine. Actual native Ruby/Platinum engraving and zero-consumption lenses are exercised by `B02AdvancedManufacturingGameTests.suppliedInputsManufactureAllAdvancedDependencies`, PASS. |
| `FormingRecipeBootstrap.onCommonSetup(FMLCommonSetupEvent)` | Sole public method. No isolated JUnit invocation of the NeoForge event callback is claimed. Integration coverage is `B02AdvancedManufacturingGameTests.suppliedInputsManufactureAllAdvancedDependencies`: normal server startup publishes the new domain, actual Press/Bath/Canner consumers produce its outputs without test registration or injected recipe maps. Thus this tests the new registration-to-consumer path, not every unchanged domain registration. `B01ManufacturedBedrockDrillGameTests.manufacturedTowerMinesNaturalBedrockWithoutDuplicateOutput` extends it (PASS at 15:30 UTC); lifecycle methods below remain pending. |
| `Gt6DataGenerators.bootstrap(IEventBus)` | Sole public method in this 261-line class, satisfying the strengthened public-method inventory. No isolated JUnit event-bus test is claimed. Its changed private `gatherData` provider registration is exercised through official `:neoforge:runData` twice: five expected advanced JSON files, no second-run hash delta. Explicit pure-datagen exemption under repository conventions: full official output generation/stability is the acceptance for this registration, not runtime recipe matching or all unchanged providers. |
| `B02AdvancedManufacturingRecipeProvider(PackOutput)` and `.run(CachedOutput)` | `B02AdvancedManufacturingRecipeProviderTest.writesExactlyFiveStableRecipes` constructs the provider and invokes `run` twice, verifying exactly five stable outputs. Package-private `recipes()` is directly checked by `.preservesSourcePatternsToolsAndMaterialIdentity` for source patterns, materials, paid tools, counts and mirror flags. Official generation provides registration coverage above. Runtime crafting coverage is the native manufacturing method, PASS for obtainable plate branch; the unavailable tungstensteel gem-plate branch is serialized/source-checked only, not claimed obtainable. |
| `B02AdvancedManufacturingRecipeProvider.getName()` | Explicit exemption: constant diagnostic label, no gameplay behavior; not directly asserted by a focused unit test. The provider's generation is checked independently as above. No other public methods exist. |
| `BasicProcessingConfig.fromCatalog(MachineCatalogEntry)` | `BasicProcessingConfigTest.allNativeAdvancedLaserAndRollingTiersUseThePublishedRecipeMaps` directly calls this method for every native catalog tier of the two changed aliases and checks published map identities. `B02AdvancedManufacturingGameTests.suppliedInputsManufactureAllAdvancedDependencies` covers actual selected laser/rolling machine consumers, PASS; this is not native coverage of every tier. Existing `.crusherCatalogRowNormalizesMapEnergyWindowAndParallelDuration`, `.zeroCatalogParallelUsesOneAndTimeUnitNeedsNoExternalPacket`, `.steamCrackingCatalogSpellingNormalizesToLoadedRecipeMap`, `.cryoMixerCatalogSpellingNormalizesToLoadedRecipeMap`, `.pressureWasherCatalogSpellingNormalizesToLoadedRecipeMap`, `.allRealRollBenderTiersAdmitAndMatchProductionPlatinumAndElectrumBendingRecipes`, `.realCokeOvenAdmitsAndMatchesRegisteredCanonicalCoalRecipe`, `.everyLoadedFluidOnlyRecipeHasACompatibleBasicMachineConsumer` retain old normalization/consumer checks. |
| `BasicProcessingConfig` canonical constructor and generated record accessors | Unchanged record contract. Valid construction/accessor paths are exercised via the named `BasicProcessingConfigTest` methods. This change adds no constructor branch or accessor; no new invalid-constructor or exhaustive accessor coverage is claimed. Generated record plumbing is exempt from new behavioral coverage; the changed alias behavior is covered in the preceding row. |

Source parity is distinct from runtime reachability:
`B02AdvancedManufacturingSourceParityTest.sevenPublishedFamiliesRetainPinnedSourceCountsAndDurations`,
`.halfMaterialUnitOfMoltenSolderIs72MbButWholeGasUnitIs1000Mb`,
`.craftingPatternsRetainCircuitCableMaterialAndToolSelectors`, and
`.drillTipUsesOreProcessingToolHeadBranchWithBothUnmirroredPatterns` check pinned
legacy declarations, not server registration or machine execution.

The reviewed-additions data/resource delta has no new production Java class.
`LegacyFormContentCatalogGeneratorTest.advancedManufacturingAddsOnlySourceBackedRedstoneAlloyGemPlates`,
`.completeCatalogIsDeterministicAndCapabilityDerived`, and
`.reviewedVariantFileRequiresApprovalCommitAndUniquePairs` check generation and
proof restrictions; `CompleteContentCatalogTest.sourceForcedRedstoneAlloyBouleAdmitsOnlyTheTwoReviewedGemPlateForms`
and `.loadsCompleteReviewedCatalogWithoutCartesianExpansion` check consumption.
`OreStatsFormSourceTest.restoredSourceAvailabilityKeepsAllFourteenReviewedWorldgenProvenanceRecords`
retains all fourteen worldgen proofs with the corrected total-additions pin;
its corrected rerun passed in the exact-head hosted run below, not retroactively in the failed earlier run.

Native acceptance methods, with separate evidence status:
- `B02AdvancedManufacturingGameTests.suppliedInputsManufactureAllAdvancedDependencies`:
  real published recipes, paid TAKE, intermediates and conservation; PASS as below.
- `B01ManufacturedBedrockDrillGameTests.manufacturedTowerMinesNaturalBedrockWithoutDuplicateOutput`:
  manufactured endpoint placement, natural deposit and blocked-output behavior;
  PASS at 15:30 UTC as recorded below.
- `B01ManufacturedBedrockDrillLifecycleGameTests.prepareManufacturedDrillRestartAfterActualChunkEviction`:
  real chunk eviction and saved half-run; pending.
- `B01ManufacturedBedrockDrillLifecycleGameTests.verifyManufacturedDrillIndependentRestartContinuesExactlyOnce`:
  distinct JVM/process identity and exactly-once continuation; pending.

Supplying refined inputs, production machines, tools and energy is an explicit
fixture, **not full survival closure**. Actual upstream gaps remain helium/neon
acquisition, titanium reduction, initial polymer production, wirecutter/screwdriver
and production-machine acquisition, plus acquired energy integration. They need
source-backed coordination; absent providers are not claimed implemented.

### Ordinary-server probes and fixture correction

Attempts1/2 never dispatched a test: initial38s server warmup exceeded the
external driver's30s RCON deadline, then the requested class-prefixed name was
invalid because NeoForge PrefixGameTestTemplate(false) registers method-only
names. Both servers exited normally; external driver corrections preserve logs.

Attempt3 on tree `3b2e19803421a82eba614793153ec3c8e6f2526f` actually dispatched
`suppliedinputsmanufacturealladvanceddependencies` at14:05:41UTC with exact
structure metadata and observed native running beacon. It ended abnormally
under the300s single-tick watchdog, stack at UniversalRecipeIndex.findMachineDriven
from BasicProcessingMachineRuntime.tryStartUniversal. This is **not native PASS**.
The existing full-catalog lookup scalability concern remains recorded; it is not
claimed fixed by the following test-fixture changes.

Source inspection found a separate fixture defect: HU is a size-irrelevant
family and normalizes physical packet size to1. The fixture now offers and counts
accepted physical heat units, rather than multiplying them by nominal recipe
rate. Each supplied fixture machine is retired only after actual output extraction
and item/fluid/energy/catalyst conservation checks, instead of retaining an idle
fleet until its slowest sibling finishes. Production runtime is unchanged.

The real longest manufacturing dependency path is32704ticks (advanced384,
block welding2880, rolling11520, dense casing welding17920), based on source
quality multipliers, not mass. Test timeouts are now40000/42000/43000 with
natural-world/unload allowance; no recipe durations, costs or production ticks
are shortened or manually advanced. The corrected fixture compiles; native rerun
and final full test/build are pending.

Further upstream correction: RedstoneAlloy boule→plate→tiny-plate Cutter routes
exist once these two forms are available. Boule crystallisation remains blocked
by its own missing catalog-to-runtime map alias outside this stage. An initial
energy-family concern was disproven: the actual basic-machine path uses
findMachineDriven/planMachineDriven and binds numeric work to the machine family.
No unnecessary electricity/heat recipe change is proposed.

## Native manufacturing PASS and consequential pin correction — 2026-10-27 15:00 UTC

The ordinary-server `suppliedinputsmanufacturealladvanceddependencies` run on
candidate `7755f95733e596f80573196815aa6863b0551e1c` completed all eight stages.
The external driver verified the requested test structure, observed the vanilla
ReportGameListener gray-to-lime result, and stopped the server normally (exit 0)
at 15:00:17 UTC. Duration was 29m35s, with original source work costs and ordinary
server ticks. This includes actual manufacturing, paid crafting, input/output,
fluid, catalyst and energy conservation; no endpoint was seeded as its output.
Evidence is retained under `advanced-native/cases/b02-attempt4/b02/` in the task
workspace: `result.json`, `console.log`, `rcon.jsonl`, and source hashes.
The prior attempt3 watchdog remains recorded above; fixture cleanup is not a
claim that global recipe lookup scalability has been fixed.

This PASS is explicitly supplied-refined-input/machine/tool/energy manufacturing,
not complete survival acquisition. Fresh natural-bedrock integration and genuine
independent-process restart are still pending. Their existing fixture sources
are unchanged by the following test-only correction.

Scope #513 merged as `7a2c3de75db90a3f55bbccefe8a1ad9c595ef536` and was synchronized
before changing `OreStatsFormSourceTest`: only its total reviewed-additions count
27 -> 29, reflecting the two registered forms. All 14 worldgen entries and every
source-provenance assertion are retained. The earlier full run remains 5153 tests
with one failure; a fresh full test/build on the corrected candidate is pending,
not retroactively PASS.


## Hosted full validation and natural integration PASS — 2026-10-27 15:30 UTC

Hosted [CI run 40527268466](https://github.com/gt6-modern/gt6-modern/actions/runs/40527268466)
passed all workflow gates on exact product head
`3f850e60ee3d10e39e4ffc9039b860f4b9003fbd` (tree
`8655b9ea78c0b0e8e6f419fe9be2a2dfc0150630`). Raw JUnit: **5153 tests,
zero failures/errors/skips**: core 2220, NeoForge 2569, tools 364. The build step
took 15m52s. This is the corrected pin's real rerun; the earlier one-failure run
is preserved as historical evidence. Subsequent reachability/evidence edits are
report-only, not a claim that this CI ran their future commit SHA.

Fresh ordinary-world `manufacturedTowerMinesNaturalBedrockWithoutDuplicateOutput`
completed at 15:30:12 UTC after 29m38s. The driver verified the exact test metadata,
observed the vanilla gray-to-lime beacon, and exited with normal shutdown and
launcher exit 0. The complete manufacturing chain fed actual paid endpoint
crafting and placement (one controller, nine heads, thirty-five walls), an actual
natural powellite-bearing bedrock sample, one paid RU/lubricant cycle, blocked
output retention, exact transfer and no duplicate output. Evidence is retained
under `advanced-native/cases/natural-attempt1/natural/`: `result.json`, `console.log`,
`rcon.jsonl`, and source hashes. Native fixture/production code is unchanged from
the prior manufacturing PASS; this run used the corrected-pin candidate sources.

Both independent restart phases remain pending. These PASS results still do not
supply missing upstream survival providers or close B01. The method-level
reachability correction above addresses review P1 with concrete test identifiers,
registration-versus-direct-rule boundaries and explicit exemptions; it adds no
new runtime coverage claim.
