# B03 thirteen Custom Gearboxes — implementation candidate, 2026-10-22

## Status and supply boundary

**Current integration boundary (2026-10-24):** frozen tree `57a0dd110092f54bc97763b43758e807e07ad722` is now published as `b07819b6d00574cfc485ab847a2617a3e082e75e`. Its complete local test/build result is5072 tests, zero failures/errors/skips (core2205, NeoForge2510, migration354, localization3; localization was an exact Gradle cache hit), with raw XML retained separately. This candidate additionally incorporates main `7f682d98d7c3add6b2f225a8cbc0874e7c307be8`: merged B02 hand-forming/actual-supplier wear work and the D188 exact-forty registration scope. Those upstream bytes and ledger entries are preserved, not reimplemented here. The prior59 native checks and two datagen passes remain attributed to b078/frozen inputs; combined supplier/native checks and latest integrated-head formal CI/reviews are pending. No new compatibility product is included.

**Latest recovered-candidate evidence (2026-10-24):** core22/0, platform compile, two official datagen runs with complete-tree zero diff, and59 scoped native checks PASS (20 gearbox +39 required old-host regressions). Final published-head full-unit/build CI and renewed Codex code/security reviews remain pending; this is not merge-ready. The dated historical ledger below is retained, with current execution receipts in the recovery section. Manual client visuals remain NOT_OBSERVED under the existing exemption.

**Candidate, not delivered.** Scope PR491 is merged at `3e12d38fccd9a75b1f08f811471e9b6593a9a52e`; its passing review/CI covered authorization only. Product branch is `agent/dot/b03-custom-gearboxes`. Issue350 and whole B03 remain open. This stage does not close B00/B02/B04, survival manufacturing, MP01, or the remaining power/storage families.

The thirteen real gearbox IDs are 24779,24789,24799,24809,24819,24829,24839,24849,24859,24869,24879,24889,24899. Source assembly includes thirteen medium **machine-identity intermediates**, IDs 24771 through24891 by10. Those are not newly functional transport axles. All52 duplicate machine/transport identities stay separate; real native chains explicitly use supplied `transport/rotational_axle` inputs. No canonical identity is selected or migrated.

Source creative behavior has two independent proofs: GearBox `onToolClick2:119–126` installs a gear without inventory payment for `hasInfiniteItems`; `MultiItemTool.doDamage:434` independently skips tool damage for that player. Monkey-wrench axis configuration has no axle-item ingredient in the source in either game mode; Survival still pays the tool work. The native creative test verifies free gear installation and unchanged wrench/monkey-wrench durability.

Tools, material forms, casing/long sticks, gears, functional transport axles and upstream lubricant/seed oil acquisition are supplied-input boundaries. Native bucket filling and tool-table TAKE test actual1000mB canonical containers/payment; they do not establish fresh-world access to those supplies. Normal metal boxes accept lubricant buckets; early boxes additionally accept seed-oil buckets. Source250mB/OP.bottle equivalents are not all represented. No complete recipe-equivalence or survival-loop claim.

## Pinned source and classification

Pin: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

| Source contract | Modern owner / classification |
|---|---|
| `MultiTileEntityGearBox.java:65–83`, world/item configuration and jam | `CustomGearboxBlockEntity`, `CustomGearboxBlock`: TRANSLATE_MODEL; world schema1 with identity/covers, item Version1 assembly only. Running RU/rotation never persisted. |
| Same file `onToolClick2:104–178` | `CustomGearboxInteractions`: KEEP_LOGIC / REWRITE_PLATFORM, with magnifier-only INTENTIONAL_CHANGE in D189; real server permission and tool/material payment, gear return, axle toggle, jam, magnifier, canonical hand tachometer10004. |
| Same file `onTick2:182–224`, rotations/checkGears, `doInject:347–410` | `CustomGearboxState`: KEEP_LOGIC; all256 assemblies, signed rotations, invalid-interlock loss, conflicting-input jam, lowest-speed loss, rotating whole-packet output with at most3 geometrical outputs, remainder refusal, free-axis passthrough and ten-tick overspeed grace. |
| Same file side/energy/visual contracts | Dedicated block/BE/native capability; loaded-current-owner checks, side covers and existing controls; reload-owned six-face baked model with item components and clockwise/counterclockwise animation. REWRITE_PLATFORM. |
| `Loader_MultiTileEntities.kinetic` thirteen box and medium registrations; `MT` and `ANY.Steel` | `CustomGearboxDefinition`, `B03CustomGearboxRecipeProvider`: TRANSLATE_MODEL.26 exact source assemblies, including both Steel long-stick alternatives and Steel casing alternatives. |
| `MultiItemRandomTools.java`10004 / `Behavior_Tool` constructor | Canonical hand tachometer has zero tool damage. Gearbox return1 is successful handling, not a durability charge. Existing tool adapter handles the four paid tool actions; no new general tool framework. |
| `MultiTileEntityTachometer.java` gearbox branch | `SensorTransportMeasurements` exact TACHOMETER leaf; actual previous-tick gear output and source rating `maximumSpeed *16`, including treated-wood256. Existing52-axle provider/Post/forwarding untouched. |

Overspeed consumes the offered packets after grace, clears gear/axis assembly, and drops same-material `9..35` scrap and `gearCount-1` gears; it never destroys/drops the box. Gear removal and physical box drop cannot both return the same installed gear. Malformed/future item components reject placement before consumption; malformed/future world data is preserved opaque and refuses capabilities, tools, covers and player break. Actual old generic shell saves contain **HEAT** fallback buffers, not RU: migration validates their real HEAT save, preserves the packet payload opaque, and never invents running gearbox energy.

## Architecture, assets and exact boundary

D186 convergence extracts only cover interaction, weak/strong redstone, neighbor refresh and cover removal into `CoveredEnergyBlock`. Existing converter/turbine CODECs, default states, typed owner/ticker and turbine-specific tool/unreadable veto remain. Neither old block entity is edited. New dedicated registration, old-family restore branch and axle endpoint predicate apply only to the13 real boxes; no52-axle routing/budget/telemetry algorithm changes.

The existing `MachineBlockAssetsProvider` is the sole writer: a13-ID early dispatch produces39 model-related JSONs (=13 blockstates +13 block models +13 item models), leaving the156 historical axle-shell JSONs read-only. The model wrapper is installed through the existing central client hook, colors its own quads, and uses the existing side-attachment renderer. Four PNG and two mcmeta files byte-match the pinned non-logo CC0 source; see [provenance](../../assets/ASSET_PROVENANCE.md#b03-custom-gearbox-six-face-overlays-2026-10-22). No screenshots/manual client acceptance are claimed.

## Explicit safety differences

[D189](../../reference/DECISIONS.md#d189--custom-gearbox-packet-accounting-local-self-return-and-diagnostic-safety) records these deliberate safety differences. The magnifier-only diagnostic safety difference deliberately retains accepted RU rather than copying the source `checkGears` reset; paid soft-hammer/configuration resets are unchanged. The long aggregation boundary accepts only the whole packets representable together at the selected minimum speed. It does not throw/wrap from two independently valid large inputs and does not impose an arbitrary throughput or callback-count cap. Normal source-size inputs retain the source algorithm; signed/minimum-speed/partial-acceptance tests describe the mathematical boundary rather than claiming Java-overflow equivalence.

The remainder refusal is boolean: unlike the source byte, it does not wrap on the256th blocked wakeup and overwrite unpaid old energy. The255/256/257 boundary preserves and later releases exactly the original buffer.

An emission-local owner guard refuses synchronous callback injection into the same emitting gearbox, and releases in `finally`. A concrete existing portal return path otherwise re-adds every output packet before its debit and makes the progress loop infinite; a free-axis return path also recurses. This is a local self-return safeguard, not a universal network-cycle solver, and changes no portal/axle algorithm.

## Reachability of larger/new public owners

`CustomGearboxState` (>200 lines / >10 public members): constructor from dedicated BE/definition tests; configuration/gearMask/axleAxis/gearsWork through paid assembly, routing and geometry tests; jammed/setJammed through cover and soft hammer; rotationData/transferredLast/lastInputSides through model and tachometer; currentPower/currentSpeed through state assertions. `configure` is called only after paid edits or diagnostics; `restore` by validated world/item loading. `connected` gates native receivers. `inject` is reached by registered native RU capability; `tick` by dedicated server ticker. Private `rotations`, `outputSpeed`, `hasGear`, `onAxis`, masks, accepted-count validation and range checks are reached by those two runtime operations and exhaustive geometry/signed-output tests; `clearTransient` by configuration/load/overspeed. The private output guard owns every external receiver callback.

`CustomGearboxBlockEntity` (>200 lines / >10 public members): constructor from dedicated type and old-family factory; definition/state/configuration/rotationData/unreadable getters from tools/models/registration/save tests. `live`, `connected`, native handler and `emit` are the loaded-owner RU boundary exercised by paid chain, cover/stale-handle and physical reload cases. `rotationReading` reaches the existing Tachometer leaf. `configure`, `toggleJam`, `recheckGears`, `materialStack`, `changedConfiguration` and visual sync are reached by actual tools/overspeed. `serverTick` is installed by the dedicated block ticker. `writeItem`/`readItem` are connected to normal loot decoration/placement. Save/load and cover validators run through vanilla persistence and old outer-ID restore; update tag/packet handlers are the model-data synchronization path. Unknown-save rejection and component validation are covered by dedicated state and native lifecycle tests. No unused production framework is added.

## Historical validation ledger — 2026-10-22 (current receipts below)

Evidence workspace: `/workspace/scratch/9ad553bb37a6/b03-gearbox-implementation/`.

- Initial `core-tests`: actual raw XML12 tests (Definition3 +State9), zero failures/errors/skips. This predates subsequent numeric/reentrant regressions and is not their PASS.
- Initial `neoforge-compile`: Java compilation passed; `processResources` failed because only2 filesystem inodes remained. Failure logs retained. Root removed only known completed worktrees' ignored generated build resources.
- `neoforge-compile-after-inode`: compileJava +compileTestJava PASS (1m7s; no resource-floor stop), before final native additions.
- Initial `prepare-data`: compile failed on a native test calling protected `hasCovers`; fixture changed to public attachment inspection. Retained as an actual failure.
- `prepare-data-final`: compileJava +compileTestJava and official launch preparation PASS; datagen execution intentionally skipped in Gradle for a separately guarded launch after the daemon exits. Later fixes require another preparation/compile; this is not datagen PASS.
- `core-final`: actual19 tests (Definition3 +State16), one assertion failure in the large minimum-speed fixture: both configured gear faces were inputs, leaving no eligible output. The fixture adds an independent third gear output; its exact `Long.MAX_VALUE-1` expected consumption is retained, no production arithmetic relaxation. Failed raw XML retained in `core-final-xml`.
- `core-compile-prepare-r3`: raw XML **19 PASS** (Definition3 +State16), zero failures/errors/skips, including all numeric/reentrant/remainder regressions. Its later NeoForge compile failed because the newly added native lamp fixture referenced an unimported class; changed to the already imported `BlockStateProperties.LIT`, preserving assertions. Failed combined-run log retained; passing XML copied to `core-passing-19-xml`.
- `compile-prepare-r4`: final Java +test compilation **PASS**,24s, including creative/source fixes and15 normal +2 manual native declarations. Compilation does not execute those native cases.
- `datagen-r1`, `datagen-r2`: official prepared `:neoforge:runData` launcher executed separately after Gradle exited,1536m heap and2GiB resource floor. Both exit0, no guard stop. Round1 changes42 product files (13 models,26 recipes,3 locale/coverage) plus64 ignored cache files. The other26 of39 managed blockstate/model/item outputs already byte-match baseline. Round2 has **zero changed files across the full generated tree**, `written:0`. Logs, input-classpath/source manifests and before/after hashes retained. Minimum observed available RAM in R1 was2159263744bytes, above the unchanged2147483648-byte floor; no claim of large native-run capacity follows.
- All156 prior axle-shell JSONs compared byte-for-byte to base HEAD and remain identical (`156-old-shell-preservation.json`). No old host BE, generic tool transaction or52-axis algorithm changed.
- Official `:migration-tools:generateReviewedContent :migration-tools:verifyReviewedContent` **PASS**,384m generator heap; derived digest `0491d7a22fec72a25168136be30011a80fb87f86d4c19c387668d42dc1e20f90`. Official `node qa/derive-visual-families.js` and `--check` **PASS**,9868 blocks/10 families/0 skipped. No generator/script/count hand edits.
- NeoForge units, full test/build, native runtime/lifecycle and independent process A/B: **NOT_RUN / pending**, not inferred from compilation, datagen or scope CI.
- Latest-head independent Codex code/security review, resolved findings, CI and merge: **pending**. Hosted standard test/build does not automatically execute native acceptance or datagen.
- Manual client visuals: **NOT_OBSERVED**, retaining the recorded Owner exemption; automated asset/model assertions remain required. MP01 real multiplayer is separate.

The tool-table native case uses an actual in-grid supplier and does not cover a differently worn backup-tool supplier. That composition still depends on B02 PR474's actual-supplier wear fix and its own native acceptance; this stage neither rewrites `ToolCraftingTransaction` nor claims that unresolved path tested.

## Declared native reachability — initially NOT_RUN; executed 2026-10-24 below

Both GameTest holder classes use registered annotations and the existing source-owned template. Ordinary cases are the following18 methods; the two manual methods require separate JVMs and saved-world carryover. Helper methods `box`, `part`, `install`, `cover`, `tick` are used only by those fixtures and operate actual blocks, components, tool interaction and native receivers. Lifecycle `prepare`, `restored`, `load`, `writeMarker`, `readMarker` are reached by physical eviction/drop/restart cases; no production API is widened for them.

- `sourceCreativeAssemblyDoesNotConsumeGearOrToolDurability`
- `allThirteenPayRealGearAndAxisToolsAndExposeOnlyConfiguredSides`
- `paidCrankAxleTurnGearboxPumpAndNaturalTachometerPostLightLamp`
- `overspeedProbeIsPureAndAfterGraceBreaksGearsNotTheBox`
- `realAxlePlacementRejectsEmptyGenericAndQuarantinedGearboxHosts`
- `deniedAndMissingGearToolsDoNotChargeAndRemovalReturnsExactlyOneGear`
- `paidSixFaceShuttersRevokeCachedReceiversAndPreventRealAxleConnections`
- `invalidOpposedGearsLoseInputUntilPaidAxisAndFullInventoryRemovalDropsOnce`
- `paidEmitterUsesRealFaceUiWeakStrongQueriesAndNeighborLampUpdates`
- `realPortalReturnLoopCannotRefillItsEmittingOwnerOrRecurseThroughFreeAxis`
- `filledCanonicalBucketsPayActualAssemblyAndReturnOneEmptyBucket`
- `physicalEvictionPreservesConfigurationAndCoversButNoRuAndRevokesOldHandle`
- `physicalDropKeepsGearAxisOnlyOnOneBoxAndCoverDropsOnce`
- `unknownSchemaIsRetainedAndRejectsToolsCapabilitiesAndPlayerBreak`
- `futureWrongTypeAndOutOfRangeItemAssembliesRefusePlacementWithoutLosingPaidGears`
- `prepareGearboxRestart` — manual independent-process phase
- `verifyGearboxRestartNoTransientReplay` — manual independent-process phase

## PR492 review follow-up — 2026-10-22

Initial published head `f60e5e1f67d0eb671ca0d308405eaee8abbf1a7f` received three Codex findings. This follow-up fixes each within the registered stage and retains the Draft/native gate. Independent static narrow review found no additional P1/P2, but is **not execution or latest-head Codex approval**.

| Finding / changed entry | Actual regression reachability |
| --- | --- |
| 4352132036: `CoveredEnergyBlock.useItemOn/useWithoutItem` gate server authority before any generic cover install, adjustment or removal | `B03CustomGearboxGameTests#coverAuthorityProtectsGearboxAndBothExistingHostsWithoutBlockingAuthorizedUse`: actual gearbox/converter/turbine, spectator/mayBuild/mayUse denial, unchanged paid item/owner/inventory, then authorized paid install, real emitter UI adjustment and exactly-one refund. Calls `level.mayInteract` too; the fixture does not simulate server spawn-protection denial. |
| 4352132053: `CustomGearboxBlockEntity.recheckGears` / magnifier action reads geometry instead of reconfiguring | `CustomGearboxBlockEntityTest#diagnosticRecheckPreservesRetainedPacketsAndTelemetryInsteadOfReconfiguring`; native `#paidMagnifierKeepsRefusedRuUntilARealPumpConsumesIt`: paid tool wear, unchanged owner/rotation, real pump receives retained48 RU, and valid/jammed/invalid diagnostic keys. D189 Decision4 records the intentional difference from source `checkGears:271–275`, not source equivalence. |
| 4352132067: `CustomGearboxBlock.onExplosionHit/onBlockExploded` stops unreadable owners before vanilla loot/removal | `B03CustomGearboxLifecycleGameTests#realExplosionEntriesPreserveOpaqueOwnersWithoutDropsButDestroyRecoveredBoxes`: future/wrong-type payload exact preservation through both actual destruction entry points, DESTROY and DESTROY_WITH_DECAY, no cover/item duplication; supported restored owner still destroys and drops one shell plus one paid cover. |

These three methods add to the earlier15 ordinary native declarations: **18 ordinary +2 manual restart cases**, all **NOT_RUN**. New NeoForge unit/native source is also **not locally compiled or executed**: available RAM fell to2,068,000kB, below the unchanged2GiB floor, so the guard prevented startup with zero tasks. Historical `compile-final-r5` PASS belongs only to the initial product head. Formal CI169/run39831978903 is likewise attributed only to `f60e5e1`; it was still running at18:47UTC and cannot validate this follow-up. Latest-head formal CI and both reviews are required after publication. No new datagen/provider/model/resource code changed in this follow-up; earlier official generation results remain separately recorded, not relabeled as runtime tests.

## Identifier-bound test reachability (final candidate)

These are actual executable call paths, not import/name matches. Only the 19 core cases have run; every NeoForge JUnit/native entry below is **NOT_RUN** for this candidate. Compilation is not execution. Native test classes are themselves executable GameTests, not gameplay production abstractions. Test-owned anonymous permission players/listeners have no separate production exemption or claimed coverage.

| Added/changed production class | Concrete test class and method / explicit exemption |
|---|---|
| `CustomGearboxDefinition` | `CustomGearboxDefinitionTest#thirteenPinnedIdentitiesHaveExactMaterialsAxlesAndRatings`; `#catalogDispatchSelectsOnlyTrueBoxesAndNeverAxlesOrTransformers`; `#malformedDefinitionsCannotCreateInvalidLimits` |
| `CustomGearboxState` | Per-method table below; all cases in `CustomGearboxStateTest` |
| `CustomGearboxBlock` | `CustomGearboxRegistrationTest#exactlyThirteenTrueBoxesUseDedicatedBlocksOwnersAndTypeValidity`; `B03CustomGearboxLifecycleGameTests#futureWrongTypeAndOutOfRangeItemAssembliesRefusePlacementWithoutLosingPaidGears`; `#physicalDropKeepsGearAxisOnlyOnOneBoxAndCoverDropsOnce`; `#unknownSchemaIsRetainedAndRejectsToolsCapabilitiesAndPlayerBreak` exercise constructor/owner, placement, item persistence, drop and break veto. `appendHoverText` has no direct invocation/assertion yet (translation placeholder test validates its resources, not the actual tooltip call). |
| `CustomGearboxBlockEntity` | Per-method table below |
| `CustomGearboxInteractions` | `CustomGearboxInteractionsTest#onlyRealCanonicalToolsAndTheSourceHandTachometerSelectActions`; `#everyConfigurationAndFaceTogglesOnlyItsSourceAxisBits`; `#thirteenGearMaterialsRequireLargeGearAndTheirActualMaterialNotForgingOrAnySteelEquivalence`; `#detachedOwnerRejectsDiagnosticAndPaidEditsWithoutMutatingHeldItemOrConfiguration`; `B03CustomGearboxGameTests#allThirteenPayRealGearAndAxisToolsAndExposeOnlyConfiguredSides`; `#sourceCreativeAssemblyDoesNotConsumeGearOrToolDurability` |
| `CoveredEnergyBlock` | `CoveredEnergyBlockTest#commonCoverBridgeRetainsEveryConcreteOwnerAndDefaultState`; inherited bridge invoked by `B03CustomGearboxGameTests#paidSixFaceShuttersRevokeCachedReceiversAndPreventRealAxleConnections` and `#paidEmitterUsesRealFaceUiWeakStrongQueriesAndNeighborLampUpdates`; drop bridge by `B03CustomGearboxLifecycleGameTests#physicalDropKeepsGearAxisOnlyOnOneBoxAndCoverDropsOnce` |
| `EnergyConverterBlock` | `CoveredEnergyBlockTest#commonCoverBridgeRetainsEveryConcreteOwnerAndDefaultState`; existing native regression `EnergyEndpointCoverControllerGameTests#controllerWithoutShutterDoesNotInhibitNormalOperation` / `#manualStoppedFlagsSurviveControllerSignalsAndRemoval` (also NOT_RUN, not inherited historical PASS) |
| `SteamTurbineBlock` | `CoveredEnergyBlockTest#commonCoverBridgeRetainsEveryConcreteOwnerAndDefaultState`; existing native regression `B03SteamTurbineGameTests#protectedAndPaidCoveredTurbinesDenyAxleConnectionsWithoutChargingTools` / `#paidCoverSurvivesOldOuterFactoryReloadAndDropsExactlyOnce` (NOT_RUN) |
| `CoveredEnergyBlockEntity` | Shared-class per-method inventory below; `CustomGearboxBlockEntityTest#everyIdentityRoundTripsOnlyAssemblyJamAndPaidCovers` reaches new machine-ID leaf through actual cover serialization |
| `Gt6Blocks`, `Gt6BlockEntities` | `CustomGearboxRegistrationTest#exactlyThirteenTrueBoxesUseDedicatedBlocksOwnersAndTypeValidity`; `#oldGenericOuterFactoryRestoresAllThirteenTrueBoxesWithoutInventingAssembly`; `#allFiftyTwoAxlesRetainBothDistinctIdentitiesOwnersAndAllHistoricalShellAssets`; shared-class inventory below |
| `Gt6MachineCapabilities` | `B03CustomGearboxGameTests#paidSixFaceShuttersRevokeCachedReceiversAndPreventRealAxleConnections` obtains real level capability, caches and revokes it; shared-class inventory below |
| `CatalogAxleRuntime` | `B03CustomGearboxGameTests#paidCrankAxleTurnGearboxPumpAndNaturalTachometerPostLightLamp`; `#realAxlePlacementRejectsEmptyGenericAndQuarantinedGearboxHosts`; shared-class inventory below |
| `SensorTransportMeasurements` | `B04TachometerMeasurementsTest#thirteenCustomGearboxesExposeSourceSpeedTimesSixteenAndActualOutput`; `#everyRealAxleProfileReadsIdleRatedUnitsWithoutMutation` |
| `B03CustomGearboxRecipeProvider` | `B03CustomGearboxRecipeProviderTest#allTwentySixRecipesDecodeRoundTripAndMatchTheirActualRegisteredInputs`; `#canonicalFilledOilBucketsReturnExactlyOneEmptyBucketAndPaidToolWithoutMutatingInputs`; `#providerWritesOnlyTwentySixDeclaredPathsAndRepeatsByteIdentically`; native `B03CustomGearboxGameTests#filledCanonicalBucketsPayActualAssemblyAndReturnOneEmptyBucket`. Pure provider additionally covered by actual official double-run zero-diff datagen. |
| `Gt6DataGenerators.bootstrap` | Pure datagen wiring exemption: actual official `runData` prepared launcher ran all providers twice, second complete generated tree zero diff. No claim that merely registering an event bus is a unit test. |
| `MachineBlockAssetsProvider` constructor / `run` / `getName` | Pure datagen exemption: official double-run zero diff; `MachineBlockAssetsProviderTest#exactlyThirteenCustomGearboxesHaveDedicatedThreeResourceDispatch` directly tests the new early-dispatch helper, not the full provider run. |
| `CustomGearboxAssets` | `CustomGearboxAssetsTest#predicateSelectsExactlyThirteenTrueBoxesAndRejectsEveryAxleAndNeighbor`; `#eachBoxHasOneVariantOneItemAndAllDynamicSpritesWithoutGlobalTint`; `#sixImportedResourcesHaveSourceFrameSizesAndOneTickAnimation` |
| `CustomGearboxModels` | Per-method table below |
| `Gt6Client` | `CustomGearboxClientRegistrationTest#actualBootstrapInstallsThirteenBoxModelsButLeavesAllAxleShellModelsUntouched`; `#actualBootstrapRegistersOnlyExistingCoverRendererForDedicatedGearboxType`; shared-class inventory below |
| `StarterTranslations` | `CustomGearboxTranslationsTest#bothLocalesContainEveryDiagnosticDirectionAndTooltipWithMatchingPlaceholders`; shared-class inventory below |
| `B03CustomGearboxGameTests`, `B03CustomGearboxLifecycleGameTests` | Test fixtures: each annotated method is listed in the native inventory above, all NOT_RUN; helper/listener overrides are fixture plumbing, not covered gameplay production APIs. |

### `CustomGearboxState` public-method inventory

All references in this table mean `CustomGearboxStateTest#<method>`; constructor goes through that class's `state` helper. `Injection` is an immutable result record, with no independent mutable behavior.

| Public member | Actual covering test method |
|---|---|
| constructor | `all256ConfigurationsMatchPinnedInterlockTable` |
| `configuration` | `all256ConfigurationsMatchPinnedInterlockTable` |
| `gearMask` | `all256ConfigurationsMatchPinnedInterlockTable` |
| `axleAxis` | `all256ConfigurationsMatchPinnedInterlockTable` |
| `jammed` | `sameRotationUsesLowestSpeedAndConflictJamsThenDiscardsAtTick` |
| `gearsWork` | `all256ConfigurationsMatchPinnedInterlockTable` |
| `rotationData` | `simulationIsPureForFreeAxleOverspeedAndRetainedPower` |
| `transferredLast` | `wholePacketsSplitAcrossThreeOutputsWithoutFractionsOrReacceptingLeftovers` |
| `lastInputSides` | `sameRotationUsesLowestSpeedAndConflictJamsThenDiscardsAtTick` |
| `currentPower` | `legalOffersAtLongLimitPartiallyMergeAndRejectWithoutChangingInputOrRotation` |
| `currentSpeed` | `lowerSpeedLossCreatesExactMergeRoomAtLongBoundary` |
| `configure` | `restoreAndAssemblyChangesClearTransientStateButWorldJamPersists` |
| `restore` | `restoreAndAssemblyChangesClearTransientStateButWorldJamPersists` |
| `setJammed` | `sameRotationUsesLowestSpeedAndConflictJamsThenDiscardsAtTick` |
| `connected` | `everyConfigurationFaceAndSignHasSourceDirectionAndAtMostThreeGearOutputs` |
| `validGeometry` | `all256ConfigurationsMatchPinnedInterlockTable` |
| `inject` | `longBoundarySimulationQuotesExactRoomWithoutMutation`; `retainedPowerSurvivesByteCounterBoundariesAndResumesWithoutReplacement`; `synchronousFreeAxleReturnIsRefusedWithoutRecursiveOutputOrCharging` |
| `tick` | `wholePacketsSplitAcrossThreeOutputsWithoutFractionsOrReacceptingLeftovers`; `receiverExceptionReleasesEmissionGuardForGearedAndFreeAxleOwners`; `synchronousGearedPortalReturnIsRefusedAndRetainedPacketsResumeNextTick` |
| `Injection` accessors | record/DTO exemption; additionally `overspeedGraceEndsAtTickTenAndOnlyDestroysInstalledComponentsOnce` asserts all three record values |

### `CustomGearboxBlockEntity` public-method inventory

`BE` below means `CustomGearboxBlockEntityTest`; `Native` means `B03CustomGearboxGameTests`. These are executable but **NOT_RUN**.

| Public member | Actual covering test class#method |
|---|---|
| constructor | `BE#everyIdentityRoundTripsOnlyAssemblyJamAndPaidCovers` |
| `definition` | No direct JUnit getter assertion; immutable definition accessor consumed by the real native installation/overspeed paths below, not a separately claimed unit test. |
| `configuration` | `BE#everyIdentityRoundTripsOnlyAssemblyJamAndPaidCovers` |
| `rotationData` | `BE#everyIdentityRoundTripsOnlyAssemblyJamAndPaidCovers` |
| `hasUnreadableState` | `BE#malformedFutureAndForeignSavesRemainOpaqueAndRejectAttachmentOrPacketMutation` |
| `canInstallAttachment` | `BE#malformedFutureAndForeignSavesRemainOpaqueAndRejectAttachmentOrPacketMutation` through actual attachment-install API |
| `setMachineOn` | `BE#malformedFutureAndForeignSavesRemainOpaqueAndRejectAttachmentOrPacketMutation` |
| `rotationReading` | `B04TachometerMeasurementsTest#thirteenCustomGearboxesExposeSourceSpeedTimesSixteenAndActualOutput` |
| `nativeEnergyHandler` | `BE#everyIdentityRoundTripsOnlyAssemblyJamAndPaidCovers`; `Native#allThirteenPayRealGearAndAxisToolsAndExposeOnlyConfiguredSides` |
| returned handler `energyType` | Native real transport request path in `Native#paidCrankAxleTurnGearboxPumpAndNaturalTachometerPostLightLamp` |
| returned handler `receive` | `Native#paidSixFaceShuttersRevokeCachedReceiversAndPreventRealAxleConnections`; `Native#realPortalReturnLoopCannotRefillItsEmittingOwnerOrRecurseThroughFreeAxis` |
| `serverTick` | `Native#paidCrankAxleTurnGearboxPumpAndNaturalTachometerPostLightLamp` (natural ticker); `Native#overspeedProbeIsPureAndAfterGraceBreaksGearsNotTheBox` |
| `writeItem` | `BE#itemCarriesAssemblyNotJamOrRuntimeAndInvalidConfigurationCannotInstall` |
| `readItem` | `BE#itemCarriesAssemblyNotJamOrRuntimeAndInvalidConfigurationCannotInstall` |
| `getUpdateTag` | `BE#updatesCarryOnlyValidatedVisualAssemblyAndCovers` |
| `handleUpdateTag` | `BE#updatesCarryOnlyValidatedVisualAssemblyAndCovers` |

### `CustomGearboxModels` public-method inventory, including private wrapper overrides

`Model` means `CustomGearboxModelsTest`; all **NOT_RUN**. A wrapper override is not treated as covered merely because the wrapper was constructed.

| Public member | Actual covering test class#method or uncovered reason |
|---|---|
| `data` | `Model#reloadOwnedWrappersUseWorldModelDataAndItemConfigurationWithoutEnergy` |
| `install` | `Model#reloadOwnedWrappersUseWorldModelDataAndItemConfigurationWithoutEnergy`; `CustomGearboxClientRegistrationTest#actualBootstrapInstallsThirteenBoxModelsButLeavesAllAxleShellModelsUntouched` |
| item override `resolve` | `Model#reloadOwnedWrappersUseWorldModelDataAndItemConfigurationWithoutEnergy` |
| wrapper `getModelData` | `Model#worldAdapterReadsRealHostAndMatchesPersistedItemMesh` |
| wrapper `getQuads` (3 arguments) | `Model#reloadOwnedWrappersUseWorldModelDataAndItemConfigurationWithoutEnergy` |
| wrapper `getQuads` (5 arguments) | `Model#reloadOwnedWrappersUseWorldModelDataAndItemConfigurationWithoutEnergy` |
| wrapper `getOverrides` | `Model#reloadOwnedWrappersUseWorldModelDataAndItemConfigurationWithoutEnergy` |
| wrapper `getRenderPasses` | `Model#reloadOwnedWrappersUseWorldModelDataAndItemConfigurationWithoutEnergy` |
| wrapper `getRenderTypes` (item) | `Model#reloadOwnedWrappersUseWorldModelDataAndItemConfigurationWithoutEnergy` |
| wrapper `getRenderTypes` (world) | Uncovered: fixed cutout-layer adapter; no test directly calls this overload and no real client capture has run. |
| wrapper `applyTransform` | Uncovered: delegates original model transform and returns wrapper; no direct pose assertion or real client capture yet. |
| wrapper `getParticleIcon` (no argument) | `Model#reloadOwnedWrappersUseWorldModelDataAndItemConfigurationWithoutEnergy` |
| wrapper `getParticleIcon` (model data) | `Model#reloadOwnedWrappersUseWorldModelDataAndItemConfigurationWithoutEnergy` |

### Independent static review receipt

A fresh non-implementing reviewer examined the complete candidate without JVM execution: no unresolved P1/P2 product finding; 95 changed paths / 122 allowed, zero outside scope; exact source bytes for all six imported resources plus reused base sprite; actual 19-test XML independently read. One native fixture incorrectly used the permanently Creative mock ServerPlayer; corrected to a normal connected `ServerPlayer`, explicit Survival/non-spectator assertion, and unconditional `finally` cleanup, then independently rechecked. This does not substitute for final-head Codex/CI/native gates. Production/generator code did not change after the two successful datagen runs; only this native fixture and documentation changed.

Final post-review compile: `compile-final-r5`, `:neoforge:compileJava :neoforge:compileTestJava`, daemon 512m / one worker, BUILD SUCCESSFUL in 48s; guard exit 0 after 50s, no floor stop. This includes the authentic Survival fixture correction. No unit worker or native server ran. Native entries above are supplemental lifecycle coverage definitions, not counted as the JUnit source-set proof in CONVENTIONS §9.1; where only native is listed, no separate JUnit proof is claimed.

Official reviewed-content generation was then repeated with only the two generator/verification tasks forced out of the up-to-date cache: `reviewed-generate-r2`, exit 0 / 70s guard, no floor stop, same digest. Before/after tracked binary diff and every untracked candidate file SHA-256 were identical (`reviewed-r2-zero-diff.json`: both true). This is a second actual generator invocation, not just an up-to-date task or a verification-only claim.

## Existing shared-owner method reachability (read-only audit)
Evidence is repository source linkage, not test execution. Native and NeoForge tests remain NOT_RUN for this candidate. A direct call is identifier-boundary matched inside a named annotated test body; imports/parameter mentions do not count. No undocumented helper reachability is inferred. Untraced older methods below were not modified by this stage; this records a gap, not an exemption grant.

### Gt6Blocks
Path: `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Blocks.java`
| Public method | Existing annotated test evidence |
|---|---|
| `glowtusBlock` (L277) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |
| `toolCoinBlock` (L286) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |
| `oreBlocks` (L370) | `OverworldOreMiningGameTests#everyCatalogCarrierCanBeMinedWithoutLossOrDuplication` (direct `Gt6Blocks.oreBlocks`, neoforge/src/main/java/org/gt6modern/neoforge/gametest/OverworldOreMiningGameTests.java:68); `OreBlockResolverTest#exactGravelAndSandHostsResolveEveryCurrentSmallOreProducerPrimary` (direct `Gt6Blocks.oreBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/worldgen/OreBlockResolverTest.java:67) |
| `bedrockOreFloorBlocks` (L375) | `BedrockOreFloorBlockEntityTest#generatedFloorPairIsUnminableExplosionProofAndItemless` (direct `Gt6Blocks.bedrockOreFloorBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/worldgen/BedrockOreFloorBlockEntityTest.java:28); `AssetCoverageLockTest#everyRegisteredBlockHasABlockstateAndATranslation` (direct `Gt6Blocks.bedrockOreFloorBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java:52) |
| `isBedrockOreFloor` (L379) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |
| `bedrockOreFloorBlock` (L384) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |
| `stoneLayerBlocks` (L388) | `AssetCoverageLockTest#everyRegisteredBlockHasABlockstateAndATranslation` (direct `Gt6Blocks.stoneLayerBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java:54); `AssetCoverageLockTest#everyRegisteredItemHasAModelAndATranslation` (direct `Gt6Blocks.stoneLayerBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java:100) |
| `stoneLayerOreBlocks` (L392) | `AssetCoverageLockTest#everyRegisteredBlockHasABlockstateAndATranslation` (direct `Gt6Blocks.stoneLayerOreBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java:55); `AssetCoverageLockTest#everyRegisteredItemHasAModelAndATranslation` (direct `Gt6Blocks.stoneLayerOreBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java:101) |
| `fluidBodyBlock` (L401) | `FluidSpringBlockEntityTest#everyCurrentDefinitionResolvesItsRegisteredSourceBlock` (direct `Gt6Blocks.fluidBodyBlock`, neoforge/src/test/java/org/gt6modern/neoforge/worldgen/FluidSpringBlockEntityTest.java:30) |
| `fluidBodyBlockCount` (L409) | `Gt6BlocksTest#kineticCrusherHasAStableWorldIdentity` (direct `Gt6Blocks.fluidBodyBlockCount`, neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6BlocksTest.java:294) |
| `fluidBodyBlocks` (L419) | `B04ContainerSensorSourcesGameTests#exactElevenFluidBlockIdentitiesAndStates` (direct `Gt6Blocks.fluidBodyBlocks`, neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourcesGameTests.java:341); `B04ContainerSensorSourcesTest#knownSourceBlocksClassifyAcrossLevelsAndKinds` (direct `Gt6Blocks.fluidBodyBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourcesTest.java:345) |
| `decorBlocks` (L424) | `GlowtusResourcesTest#allSixteenStatesEmitFullLightAndRetainSourceThinLilyCollision` (direct `Gt6Blocks.decorBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/worldgen/GlowtusResourcesTest.java:68); `AssetCoverageLockTest#everyRegisteredBlockHasABlockstateAndATranslation` (direct `Gt6Blocks.decorBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java:56) |
| `surfaceWaterBlocks` (L429) | `AssetCoverageLockTest#everyRegisteredBlockHasABlockstateAndATranslation` (direct `Gt6Blocks.surfaceWaterBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java:58); `AssetCoverageLockTest#everyRegisteredItemHasAModelAndATranslation` (direct `Gt6Blocks.surfaceWaterBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java:104) |
| `coloredClayPitBlocks` (L434) | `ClayPitFeatureConfigurationTest#coloredTargetAndSaltRoundTripThroughTheCodec` (direct `Gt6Blocks.coloredClayPitBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/worldgen/ClayPitFeatureConfigurationTest.java:41); `ColoredClayPitResourcesTest#registrationsMapEachSolidBlockToAnOrdinaryBlockItemAndExistingDrop` (direct `Gt6Blocks.coloredClayPitBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/worldgen/ColoredClayPitResourcesTest.java:62) |
| `netherCrystalBlocks` (L439) | `NetherCrystalGameTests#plannerPlacesSeedAndGrowthIntoRealServerLevel` (direct `Gt6Blocks.netherCrystalBlocks`, neoforge/src/main/java/org/gt6modern/neoforge/gametest/NetherCrystalGameTests.java:38); `NetherCrystalGameTests#woodenPickaxeTagAndActualServerLevelBreakAreValid` (direct `Gt6Blocks.netherCrystalBlocks`, neoforge/src/main/java/org/gt6modern/neoforge/gametest/NetherCrystalGameTests.java:49) |
| `coloredClayPitDrops` (L444) | `ColoredClayPitResourcesTest#registrationsMapEachSolidBlockToAnOrdinaryBlockItemAndExistingDrop` (direct `Gt6Blocks.coloredClayPitDrops`, neoforge/src/test/java/org/gt6modern/neoforge/worldgen/ColoredClayPitResourcesTest.java:64) |
| `decorBlock` (L462) | `TreeSaplingGameTests#everyOwnedSpeciesStillGrowsItsOwnLogsLeavesAndOnlyRubberInjectsAHole` (direct `Gt6Blocks.decorBlock`, neoforge/src/main/java/org/gt6modern/neoforge/gametest/TreeSaplingGameTests.java:40); `TreeSaplingGameTests#acceptedTriggersStageThenConsumeSaplingIntoRegisteredHazelOutputs` (direct `Gt6Blocks.decorBlock`, neoforge/src/main/java/org/gt6modern/neoforge/gametest/TreeSaplingGameTests.java:84) |
| `bushBlock` (L470) | `BushWorldgenGameTests#productionFeatureBushPlacementStartsMature` (direct `Gt6Blocks.bushBlock`, neoforge/src/main/java/org/gt6modern/neoforge/worldgen/BushWorldgenGameTests.java:25); `BushBerryGameTests#plantedBlueberryIdentityControlsHarvestAndPersistsAcrossMaturity` (direct `Gt6Blocks.bushBlock`, neoforge/src/main/java/org/gt6modern/neoforge/gametest/BushBerryGameTests.java:33) |
| `surfaceWaterBlock` (L477) | `B04ContainerSensorSourcesGameTests#exactElevenFluidBlockIdentitiesAndStates` (direct `Gt6Blocks.surfaceWaterBlock`, neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourcesGameTests.java:337); `SurfaceWaterFamilyGameTests#waterloggedChestKeepsExactStateAndEntityWhileColumnContinues` (direct `Gt6Blocks.surfaceWaterBlock`, neoforge/src/main/java/org/gt6modern/neoforge/worldgen/SurfaceWaterFamilyGameTests.java:77) |
| `catalogFormBlocks` (L484) | `AssetCoverageLockTest#everyRegisteredBlockHasABlockstateAndATranslation` (direct `Gt6Blocks.catalogFormBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java:61); `AssetCoverageLockTest#everyRegisteredItemHasAModelAndATranslation` (direct `Gt6Blocks.catalogFormBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java:107) |
| `catalogStandaloneBlocks` (L488) | `AssetCoverageLockTest#everyRegisteredBlockHasABlockstateAndATranslation` (direct `Gt6Blocks.catalogStandaloneBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java:62); `AssetCoverageLockTest#everyRegisteredItemHasAModelAndATranslation` (direct `Gt6Blocks.catalogStandaloneBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java:108) |
| `catalogTransportBlocks` (L492) | `B04BottleCrateGameTests#bottleCrateReceivesRealHopperThroughCatalogPipeThenBottomHopperExtracts` (direct `Gt6Blocks.catalogTransportBlocks`, neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04BottleCrateGameTests.java:282); `B03CustomGearboxGameTests#paidCrankAxleTurnGearboxPumpAndNaturalTachometerPostLightLamp` (direct `Gt6Blocks.catalogTransportBlocks`, neoforge/src/main/java/org/gt6modern/neoforge/gametest/B03CustomGearboxGameTests.java:129) |
| `selfDroppingBlockIds` (L496) | `FluidPipelineAcquisitionContractTest#fourSegmentsSelfDropAndAreRegisteredItems` (direct `Gt6Blocks.selfDroppingBlockIds`, neoforge/src/test/java/org/gt6modern/neoforge/data/FluidPipelineAcquisitionContractTest.java:62); `BumblelyzerBlockEntityTest#machineIdentityOwnsFiveTierBodiesAndOneBlockEntityType` (direct `Gt6Blocks.selfDroppingBlockIds`, neoforge/src/test/java/org/gt6modern/neoforge/block/BumblelyzerBlockEntityTest.java:91) |
| `machineBlocks` (L518) | `B04CatalogDrawerMenuGameTests#frontQuadrantsAndSharedMenu` (direct `Gt6Blocks.machineBlocks`, neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogDrawerMenuGameTests.java:49); `PortalCoverGameTests#portalCoverInstallAndRelayWhitelist` (direct `Gt6Blocks.machineBlocks`, neoforge/src/main/java/org/gt6modern/neoforge/machine/PortalCoverGameTests.java:76) |
| `machineBlockIdsByFamily` (L522) | `MeasuringPotRegistrationTest#exactlyFourFluidTankCatalogEntriesAreDedicatedPots` (direct `Gt6Blocks.machineBlockIdsByFamily`, neoforge/src/test/java/org/gt6modern/neoforge/registration/MeasuringPotRegistrationTest.java:23); `ItemPipelineRegistrationTest#genericFamilyNoLongerOwnsNew10060Entities` (direct `Gt6Blocks.machineBlockIdsByFamily`, neoforge/src/test/java/org/gt6modern/neoforge/registration/ItemPipelineRegistrationTest.java:42) |
| `isCatalogFluidStorage` (L803) | `BarometerGasCylinderRegistrationTest#exactlyFourFluidTankRowsUseTheDedicatedBlockAndEntityType` (direct `Gt6Blocks.isCatalogFluidStorage`, neoforge/src/test/java/org/gt6modern/neoforge/registration/BarometerGasCylinderRegistrationTest.java:38); `MeasuringPotRegistrationTest#exactlyFourFluidTankCatalogEntriesAreDedicatedPots` (direct `Gt6Blocks.isCatalogFluidStorage`, neoforge/src/test/java/org/gt6modern/neoforge/registration/MeasuringPotRegistrationTest.java:33) |
| `catalogFluidStorageBlocks` (L809) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |
| `isMeasuringPot` (L818) | `BarometerGasCylinderRegistrationTest#exactlyFourFluidTankRowsUseTheDedicatedBlockAndEntityType` (direct `Gt6Blocks.isMeasuringPot`, neoforge/src/test/java/org/gt6modern/neoforge/registration/BarometerGasCylinderRegistrationTest.java:36); `MeasuringPotRegistrationTest#exactlyFourFluidTankCatalogEntriesAreDedicatedPots` (direct `Gt6Blocks.isMeasuringPot`, neoforge/src/test/java/org/gt6modern/neoforge/registration/MeasuringPotRegistrationTest.java:27) |
| `isTreeHole` (L823) | `DedicatedEnergyBlockAssetsTest#batteryBoxesAndConvertersUseSixRotatedFacingVariants` (direct `Gt6Blocks.isTreeHole`, neoforge/src/test/java/org/gt6modern/neoforge/data/DedicatedEnergyBlockAssetsTest.java:110); `DedicatedEnergyBlockAssetsTest#passiveBatteriesUseUnrotatedDefaultVariant` (direct `Gt6Blocks.isTreeHole`, neoforge/src/test/java/org/gt6modern/neoforge/data/DedicatedEnergyBlockAssetsTest.java:134) |
| `isSapBag` (L828) | `DedicatedEnergyBlockAssetsTest#batteryBoxesAndConvertersUseSixRotatedFacingVariants` (direct `Gt6Blocks.isSapBag`, neoforge/src/test/java/org/gt6modern/neoforge/data/DedicatedEnergyBlockAssetsTest.java:110); `DedicatedEnergyBlockAssetsTest#passiveBatteriesUseUnrotatedDefaultVariant` (direct `Gt6Blocks.isSapBag`, neoforge/src/test/java/org/gt6modern/neoforge/data/DedicatedEnergyBlockAssetsTest.java:134) |
| `treeHoleBlocks` (L832) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |
| `isBarometerGasCylinder` (L841) | `BarometerGasCylinderRegistrationTest#exactlyFourFluidTankRowsUseTheDedicatedBlockAndEntityType` (direct `Gt6Blocks.isBarometerGasCylinder`, neoforge/src/test/java/org/gt6modern/neoforge/registration/BarometerGasCylinderRegistrationTest.java:31); `MeasuringPotRegistrationTest#exactlyFourFluidTankCatalogEntriesAreDedicatedPots` (direct `Gt6Blocks.isBarometerGasCylinder`, neoforge/src/test/java/org/gt6modern/neoforge/registration/MeasuringPotRegistrationTest.java:28) |
| `isPorcelainCup` (L846) | `BarometerGasCylinderRegistrationTest#exactlyFourFluidTankRowsUseTheDedicatedBlockAndEntityType` (direct `Gt6Blocks.isPorcelainCup`, neoforge/src/test/java/org/gt6modern/neoforge/registration/BarometerGasCylinderRegistrationTest.java:36); `PorcelainCupRegistrationTest#exact32739UsesDedicatedBlockEntityAndPortableItem` (direct `Gt6Blocks.isPorcelainCup`, neoforge/src/test/java/org/gt6modern/neoforge/registration/PorcelainCupRegistrationTest.java:19) |
| `isCeramicJug` (L851) | `CeramicJugRegistrationTest#exact32740UsesDedicatedBlockEntityAndPortableItem` (direct `Gt6Blocks.isCeramicJug`, neoforge/src/test/java/org/gt6modern/neoforge/registration/CeramicJugRegistrationTest.java:19); `BarometerGasCylinderRegistrationTest#exactlyFourFluidTankRowsUseTheDedicatedBlockAndEntityType` (direct `Gt6Blocks.isCeramicJug`, neoforge/src/test/java/org/gt6modern/neoforge/registration/BarometerGasCylinderRegistrationTest.java:37) |
| `isThermos` (L855) | `ThermosRegistrationTest#thermosIsDedicatedAluminiumCatalogBlockWithItsOwnBlockEntity` (direct `Gt6Blocks.isThermos`, neoforge/src/test/java/org/gt6modern/neoforge/registration/ThermosRegistrationTest.java:24); `BarometerGasCylinderRegistrationTest#exactlyFourFluidTankRowsUseTheDedicatedBlockAndEntityType` (direct `Gt6Blocks.isThermos`, neoforge/src/test/java/org/gt6modern/neoforge/registration/BarometerGasCylinderRegistrationTest.java:37) |
| `isBronzeDrum` (L856) | `BarometerGasCylinderRegistrationTest#exactlyFourFluidTankRowsUseTheDedicatedBlockAndEntityType` (direct `Gt6Blocks.isBronzeDrum`, neoforge/src/test/java/org/gt6modern/neoforge/registration/BarometerGasCylinderRegistrationTest.java:38); `BronzeDrumRegistrationTest#threeExactLegacyMetalDrumsShareOnlyTheDedicatedRuntime` (direct `Gt6Blocks.isBronzeDrum`, neoforge/src/test/java/org/gt6modern/neoforge/registration/BronzeDrumRegistrationTest.java:18) |
| `isRotationalPump` (L861) | `RotationalPumpRegistrationTest#dedicatedPumpsRetainCatalogBlockItems` (direct `Gt6Blocks.isRotationalPump`, neoforge/src/test/java/org/gt6modern/neoforge/registration/RotationalPumpRegistrationTest.java:45) |
| `isHandCrank` (L866) | `HandCrankRegistrationTest#exactCatalogRow32111UsesTheDedicatedHandCrankBlockEntity` (direct `Gt6Blocks.isHandCrank`, neoforge/src/test/java/org/gt6modern/neoforge/registration/HandCrankRegistrationTest.java:22) |
| `isFluidTap` (L871) | `FluidTapRegistrationTest#tapsRetainTheirCatalogBlockItems` (direct `Gt6Blocks.isFluidTap`, neoforge/src/test/java/org/gt6modern/neoforge/registration/FluidTapRegistrationTest.java:46) |
| `isFluidFunnel` (L875) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |
| `isFluidCapNozzle` (L880) | `FluidCapNozzleRegistrationTest#noOtherCatalogRowIsClassifiedAsACapNozzle` (direct `Gt6Blocks.isFluidCapNozzle`, neoforge/src/test/java/org/gt6modern/neoforge/registration/FluidCapNozzleRegistrationTest.java:43) |
| `isFluidNozzle` (L885) | `FluidNozzleRegistrationTest#noOtherCatalogRowIsClassifiedAsANozzle` (direct `Gt6Blocks.isFluidNozzle`, neoforge/src/test/java/org/gt6modern/neoforge/registration/FluidNozzleRegistrationTest.java:48) |
| `rotationalPumpBlocks` (L890) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |
| `handCrankBlocks` (L902) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |
| `measuringPotBlocks` (L914) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |
| `barometerGasCylinderBlocks` (L927) | `BarometerGasCylinderRegistrationTest#exactlyFourFluidTankRowsUseTheDedicatedBlockAndEntityType` (direct `Gt6Blocks.barometerGasCylinderBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/registration/BarometerGasCylinderRegistrationTest.java:45) |
| `porcelainCupBlocks` (L939) | `PorcelainCupRegistrationTest#exact32739UsesDedicatedBlockEntityAndPortableItem` (direct `Gt6Blocks.porcelainCupBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/registration/PorcelainCupRegistrationTest.java:27) |
| `ceramicJugBlocks` (L951) | `CeramicJugRegistrationTest#exact32740UsesDedicatedBlockEntityAndPortableItem` (direct `Gt6Blocks.ceramicJugBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/registration/CeramicJugRegistrationTest.java:27) |
| `thermosBlocks` (L962) | `ThermosRegistrationTest#thermosIsDedicatedAluminiumCatalogBlockWithItsOwnBlockEntity` (direct `Gt6Blocks.thermosBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/registration/ThermosRegistrationTest.java:30) |
| `bronzeDrumBlocks` (L972) | `BronzeDrumRegistrationTest#threeExactLegacyMetalDrumsShareOnlyTheDedicatedRuntime` (direct `Gt6Blocks.bronzeDrumBlocks`, neoforge/src/test/java/org/gt6modern/neoforge/registration/BronzeDrumRegistrationTest.java:23) |

### Gt6Client
Path: `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java`
| Public method | Existing annotated test evidence |
|---|---|
| `bootstrap` (L46) | `B04HopperAssetsTest#actualClientBakingEventLightsOnlyFourSourceMaterialsColoredQuadsInWorldAndInventory` (direct `Gt6Client.bootstrap`, neoforge/src/test/java/org/gt6modern/neoforge/data/B04HopperAssetsTest.java:221); `B04HopperAssetsTest#resourceReloadInstallsFreshWrappersWithoutMutatingOriginalLayers` (direct `Gt6Client.bootstrap`, neoforge/src/test/java/org/gt6modern/neoforge/data/B04HopperAssetsTest.java:258) |
| `itemPipelineTint` (L226) | `ItemPipelineEndpointColorTest#actualClientColorRegistrationsTintOnlyEndpointMaterialLayer` (direct `Gt6Client.itemPipelineTint`, neoforge/src/test/java/org/gt6modern/neoforge/client/ItemPipelineEndpointColorTest.java:27) |

### Gt6MachineCapabilities
Path: `neoforge/src/main/java/org/gt6modern/neoforge/machine/Gt6MachineCapabilities.java`
| Public method | Existing annotated test evidence |
|---|---|
| `bootstrap` (L18) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |
| `exposesBedrockDrillCapabilities` (L30) | `Gt6MachineCapabilitiesTest#onlyTheBedrockDrillExposesTheFamilyHandlers` (direct `Gt6MachineCapabilities.exposesBedrockDrillCapabilities`, neoforge/src/test/java/org/gt6modern/neoforge/machine/Gt6MachineCapabilitiesTest.java:23) |

### Gt6BlockEntities
Path: `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6BlockEntities.java`
| Public method | Existing annotated test evidence |
|---|---|
| `familyType` (L328) | `B04MechanicalSafeGameTests#safeTicksNeverProduceHeatOrDirtyIdleChunksButStillRefreshCovers` (direct `Gt6BlockEntities.familyType`, neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MechanicalSafeGameTests.java:388); `B04StorageCoverPreservationGameTests#registeredStorageTicksNeverGenerateHeatOverflowOrDirtyIdleChunks` (direct `Gt6BlockEntities.familyType`, neoforge/src/main/java/org/gt6modern/neoforge/machine/B04StorageCoverPreservationGameTests.java:50) |

### CatalogAxleRuntime
Path: `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogAxleRuntime.java`
| Public method | Existing annotated test evidence |
|---|---|
| `reading` (L52) | `B03AxleTransferGameTests#directCapabilityPreservesSpinUpSimulationAndSixPhysicalDirections`: `owner.axleRotationReading()` -> `CatalogTransportBlockEntity.axleRotationReading` L226 -> `axle.reading()`. |
| `rotation` (L53) | `B03AxleTransferGameTests#directCapabilityPreservesSpinUpSimulationAndSixPhysicalDirections`: direct `owner.axleRuntime().rotation()` L230. |
| `connections` (L54) | `B03AxleLifecycleGameTests#physicalUnloadRestoresConnectionsButRevokesOldHandler`: direct `fresh.axleRuntime().connections()` L73. |
| `connected` (L55) | `B03CustomGearboxGameTests#paidCrankAxleTurnGearboxPumpAndNaturalTachometerPostLightLamp`: direct configured gearbox-adjacent `axle.axleRuntime().connected(EAST)` L133. Also `realAxlePlacementRejectsEmptyGenericAndQuarantinedGearboxHosts` L201. |
| `allows` (L56) | `B03AxleTransferGameTests#directCapabilityPreservesSpinUpSimulationAndSixPhysicalDirections`: live owner handler `receive` -> `allows(side)`; tests perpendicular rejection. |
| `handler` (L62) | `B03AxleTransferGameTests#directCapabilityPreservesSpinUpSimulationAndSixPhysicalDirections`: `owner.nativeEnergyHandler(face)` -> `CatalogTransportBlockEntity` L240 -> `axle.handler(side)`. |
| `energyType` (L65) | `B03AxleTransferGameTests#directCapabilityPreservesSpinUpSimulationAndSixPhysicalDirections`: anonymous native handler `receive` calls its `energyType()` before side/live acceptance. |
| `receive` (L66) | `B03AxleTransferGameTests#directCapabilityPreservesSpinUpSimulationAndSixPhysicalDirections`: direct returned handler `receive` actual and simulation. This method belongs to anonymous native handler, not the outer runtime public API. |
| `tick` (L117) | `B03AxleTransferGameTests#directCapabilityPreservesSpinUpSimulationAndSixPhysicalDirections`: timed native sequence explicitly asserts subsequent ticker publication; dedicated transport serverTick calls `entity.axle.tick()` at L310. |
| `projectConnections` (L132) | `B03AxleTransferGameTests#actualPlacementCommitsOnlyPermittedConnections`: BlockItem placement -> CatalogTransportBlock.setPlacedBy -> axle.placed -> projectConnections. |
| `placed` (L146) | `B03AxleTransferGameTests#actualPlacementCommitsOnlyPermittedConnections`: actual BlockItem placement -> CatalogTransportBlock.setPlacedBy L105 -> axle.placed. |
| `setConnection` (L209) | `B03AxleTransferGameTests#placementAndWrenchAuthorizeEveryReciprocalAxle`: actual paid wrench -> useWrench -> setConnection; reciprocal axle scope asserted. |
| `useWrench` (L247) | `B03AxleTransferGameTests#placementAndWrenchAuthorizeEveryReciprocalAxle`: actual wrench interaction -> CatalogTransportBlock L148 -> axle.useWrench. |
| `save` (L268) | `B03AxleLifecycleGameTests#physicalUnloadRestoresConnectionsButRevokesOldHandler`: old.saveWithoutMetadata -> transport saveAdditional L518 -> axle.save; exact persisted connections asserted. |
| `loadLegacy` (L274) | `B03AxleRuntimeTest#missingAxleEnvelopeAcceptsOnlyACompleteValidLegacyOwner`: removes axle envelope and loadWithComponents -> transport legacy path L652 -> axle.loadLegacy. |
| `load` (L276) | `B03AxleRuntimeTest#futureForeignMalformedSnapshotsAreRetainedAndRecoverAtomically`: valid and malformed axle envelope -> loadWithComponents -> transport L625 -> axle.load. |

### CoveredEnergyBlockEntity
Path: `neoforge/src/main/java/org/gt6modern/neoforge/machine/CoveredEnergyBlockEntity.java`
| Public method | Existing annotated test evidence |
|---|---|
| `attachments` (L58) | `CustomGearboxBlockEntityTest#everyIdentityRoundTripsOnlyAssemblyJamAndPaidCovers`: direct inherited host.attachments().install/savePersistent. |
| `supportsAttachment` (L72) | `B03CustomGearboxGameTests#paidEmitterUsesRealFaceUiWeakStrongQueriesAndNeighborLampUpdates`: real cover use -> SideAttachmentInteractions.compatibleHost L1238 -> host.supportsAttachment. |
| `supportsMachineControl` (L104) | `B04MachineSwitchGameTests#energyConverterSixFaces`: runSixFaces installs real Redstone Machine Switch; SideAttachmentInteractions.compatibleHost L1240 -> host.supportsMachineControl. |
| `setMachineOn` (L113) | Abstract declaration (no base implementation). `B04MachineSwitchGameTests#energyConverterSixFaces`: installed switch drives CoveredEnergyBlockEntity.refreshMachineControl callback into concrete EnergyConverterBlockEntity.setMachineOn. Gearbox concrete override separately mapped by main report. |
| `refreshMachineControl` (L122) | `B04MachineSwitchGameTests#energyConverterSixFaces`: installed switch + six incoming signal directions invoke shared refresh via cover mutation/neighbor tick; this is the real dynamic path, not mere type mention. |
| `getUpdateTag` (L314) | `CustomGearboxBlockEntityTest#updatesCarryOnlyValidatedVisualAssemblyAndCovers`: host.getUpdateTag delegates to super.getUpdateTag. |
| `handleUpdateTag` (L321) | `CustomGearboxBlockEntityTest#updatesCarryOnlyValidatedVisualAssemblyAndCovers`: host.handleUpdateTag delegates to super.handleUpdateTag. |
| `onDataPacket` (L332) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |
| `getUpdatePacket` (L338) | `B03CustomGearboxLifecycleGameTests#physicalDropKeepsGearAxisOnlyOnOneBoxAndCoverDropsOnce` via the shared real-Level `prepare` fixture: direct packet creation, exact update tag/configuration and no private owner DATA. The level-less unit fixture only tests getUpdateTag/handleUpdateTag. |
| `onLoad` (L348) | `B03CustomGearboxLifecycleGameTests#physicalEvictionPreservesConfigurationAndCoversButNoRuAndRevokesOldHandle`: actual chunk eviction/reload -> NeoForge BE onLoad -> inherited CoveredEnergyBlockEntity.onLoad. Native NOT_RUN; no direct unit-call assertion claimed. |

### StarterTranslations
Path: `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
| Public method | Existing annotated test evidence |
|---|---|
| `catalog` (L33) | `FoodCannedNameTranslationsTest#everyFixedCannedNameHasItsExactEnglishValueAndUniqueStableKey` (direct `StarterTranslations.catalog`, neoforge/src/test/java/org/gt6modern/neoforge/data/FoodCannedNameTranslationsTest.java:151); `FoodCannedNameTranslationsTest#everyFixedCannedNameHasACompleteChineseNameAtTheSameKey` (direct `StarterTranslations.catalog`, neoforge/src/test/java/org/gt6modern/neoforge/data/FoodCannedNameTranslationsTest.java:166) |
| `machineVariantTranslationKey` (L1366) | `StarterMachineVariantTranslationTest#everyReplayableVariantHasKeyInBothLocales` (direct `StarterTranslations.machineVariantTranslationKey`, neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java:39); `StarterMachineVariantTranslationTest#sixtyKeyLockedNamesUseConcreteMaterialsAndBothLocales` (direct `StarterTranslations.machineVariantTranslationKey`, neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java:184) |
| `hasMachineVariantKey` (L1378) | `StarterMachineVariantTranslationTest#everyReplayableVariantHasKeyInBothLocales` (direct `StarterTranslations.hasMachineVariantKey`, neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java:40); `StarterMachineVariantTranslationTest#allMaterialStorageNamesReplayTheSourceWithoutJavaExpressions` (direct `StarterTranslations.hasMachineVariantKey`, neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java:196) |
| `translationKey` (L4182) | **UNTRACED** by direct static-call audit; instance/indirect paths are separately listed below where verified. Existing method unchanged unless noted below. |

## Changed-hunk linkage and remaining limits

- **Gt6Blocks:** changed private catalog supplier dispatch, not all its public lookup helpers. `CustomGearboxRegistrationTest#exactlyThirteenTrueBoxesUseDedicatedBlocksOwnersAndTypeValidity` calls machineBlocks, materializes every supplier, checks exactly 13 dedicated boxes. Do not infer all public predicates covered merely from registration.
- **Gt6Client:** `CustomGearboxClientRegistrationTest#actualBootstrapInstallsThirteenBoxModelsButLeavesAllAxleShellModelsUntouched` calls bootstrap and posts real ModifyBakingResult event. `#actualBootstrapRegistersOnlyExistingCoverRendererForDedicatedGearboxType` calls bootstrap and posts RegisterRenderers. These cover both changed private/event hooks, beyond the older direct bootstrap callers listed above.
- **Gt6MachineCapabilities:** public bootstrap registers the private capability event callback through Gt6Registries.bootstrap during actual mod startup. `B03CustomGearboxGameTests#paidCrankAxleTurnGearboxPumpAndNaturalTachometerPostLightLamp` then exercises actual world capability propagation into the dedicated gearbox, and `#realPortalReturnLoopCannotRefillItsEmittingOwnerOrRecurseThroughFreeAxis` explicitly queries registered native capabilities. Therefore this is native startup/event/consumer reachability, not a directly isolated bootstrap unit test. The added CUSTOM_GEARBOX event registration is the only change; exposesBedrockDrillCapabilities unchanged.
- **Gt6BlockEntities:** changed CUSTOM_GEARBOX supplier registration is materialized by `CustomGearboxRegistrationTest#exactlyThirteenTrueBoxesUseDedicatedBlocksOwnersAndTypeValidity`. Changed private old-family factory is reached by `CustomGearboxRegistrationTest#oldGenericOuterFactoryRestoresAllThirteenTrueBoxesWithoutInventingAssembly` via BlockEntity.loadStatic; `CustomGearboxBlockEntityTest#oldGenericOuterIdentityPreservesCoverAndOpaqueEnergyWithoutReplayingPackets` exercises actual historical HEAT payload.
- **CatalogAxleRuntime:** only private endpoint finite consumer leaf changed; the core public methods above remain unchanged. `B03CustomGearboxGameTests#realAxlePlacementRejectsEmptyGenericAndQuarantinedGearboxHosts` and `#paidSixFaceShuttersRevokeCachedReceiversAndPreventRealAxleConnections` target the whitelist/side guards. No routing/budget rewrite.
- **CoveredEnergyBlockEntity:** only private coverMachineId branch changed. `CustomGearboxBlockEntityTest#everyIdentityRoundTripsOnlyAssemblyJamAndPaidCovers` exercises it on save and reload for all 13 hosts. Existing public `onDataPacket` remains individually UNTRACED by this audit; packet-object creation/getUpdateTag/handleUpdateTag coverage is not claimed to execute the network delivery callback. No old public method edited.
- **StarterTranslations:** modified public catalog method is directly reached by `CustomGearboxTranslationsTest#bothLocalesContainEveryDiagnosticDirectionAndTooltipWithMatchingPlaceholders`. Public translationKey remains individually UNTRACED by direct-call audit; older unmodified method, no exemption invented. Provider generated output/double-run evidence does not automatically prove arbitrary public helper invocation.

UNTRACED means no sufficiently verified call chain was established in this limited read-only audit, not a definitive assertion that no repository test can exercise it. The parent may preserve these gaps or trace them further; no additional product/test scope is implied.


## Second review / CI failure repair candidate — 2026-10-22

- CI169, run39831978903 at initial headf60e5e1, was cancelled after the newer headc0d768a superseded it. **Cancellation does not erase three actual failures already present in the retained job log:** `AssetCoverageLockTest#untranslatedChineseBacklogIsExactlyTheLegacyMaterialProperNouns` (new rotation text duplicated English), `CustomGearboxAssetsTest#sixImportedResourcesHaveSourceFrameSizesAndOneTickAnimation` (relative image path under ModDev JUnit working directory), and `CustomGearboxBlockEntityTest#updatesCarryOnlyValidatedVisualAssemblyAndCovers` (packet creation needs a real Level). The partial artifact12449503847 contains only core2202 + migration-tools354 + localization3 =2559 tests, all0 failures/errors/skips; it has no completed NeoForge XML. It is not a full-unit PASS. ZIP SHA256: `8f133792a24d47a08ada0a37fc99a5d45e5852ac6e0bfc331ee65e33991e3884`.
- Repairs keep the exact14-key Chinese font whitelist: `StarterTranslations.catalog` now supplies meaningful Chinese for the rotation message; generated language regeneration remains pending adequate RAM. The asset test reads the same six shipped resources from the actual test classpath and keeps frame-size/animation assertions. No asset bytes changed. Packet assertions moved into the existing native real-Level `prepare` fixture; the unit retains validated visual tags and rejects invalid assembly.
- Codex4352314081: `CustomGearboxBlock.canEntityDestroy` now preserves unreadable owners through the actual NeoForge Wither/EnderDragon destruction bridge, complementing player/explosion guards. `B03CustomGearboxLifecycleGameTests#realExplosionEntriesPreserveOpaqueOwnersWithoutDropsButDestroyRecoveredBoxes` constructs actual Wither and Dragon entities, calls `state.canEntityDestroy`, checks future/wrong-type payload/state preservation, and verifies a supported restored box remains normally destructible. This extends the existing case; native inventory remains18 normal +2 manual, all NOT_RUN.
- Codex4352314099: `CustomGearboxState.tick` uses only a tick-local deferred-face mask after short acceptance. Full acceptors retain whole-packet geometric redistribution, and no numeric call/round limit was added. D189 Decision5 records the intentional scheduling difference and unchanged fresh-input wake requirement. Per-method added coverage for `tick`/`inject`/`currentPower`/`transferredLast`: `CustomGearboxStateTest#onePacketPerCallDefersItsFaceAndRetainsLongLimitResidueUntilFreshInputWakesIt`, `#fullAcceptorsKeepGeometricWholePacketDrainIncludingTheLastTwoPackets`, and `#partialAndRefusingFacesDoNotThrottleAFullAcceptorOrLoseWholePackets`. They check both input signs, a legal Long.MAX_VALUE packet count, one-call partial backpressure, full-drain callback count, zero refusal, mixed outputs, exact retained/emitted sums and subsequent wake. The expected109 single-full-output calls are a test assertion derived from repeated `n -= max(1,n/3)`, not an implementation cap; these new tests have not yet executed.
- CI171/run39835199357 belongs to committed c0d768a, **not this new working-tree repair**. Latest code compile/unit/datagen remain NOT_RUN pending resources; no historical PASS is reassigned. At19:05UTC available RAM was approximately2.1GiB, insufficient headroom for a512MiB daemon or1536MiB official datagen while retaining the hard2GiB floor. Existing official ci.yml runs build/unit and uploads raw JUnit only; it does not run datagen/native or publish generated language files. No workflow was changed and no derived JSON was hand-written.
- Independent read-only review of the core/backpressure and three CI repairs found no new P1/P2; the reviewer did not author those changes. Independent integer recomputation confirmed109 full-drain calls and mixed delivery conservation. This is static evidence only. This repair is publishable as a Draft intermediate candidate, **not merge-ready**: checked-in zh_cn remains stale until official datagen, and no new CI run should be represented as covering it before then.


## Recovery and upstream integration — 2026-10-24

- Exact published candidate `b7ece6af0d7afd4b7af45a066a0aea52d740dfca` was recovered from its commit-specific official GitHub source archive after the executor reset. Reconstructed tracked Git tree was verified as `f4a8e50c27817c50a1db860dd2ed23908c108642`; pinned legacy source remains `3703e40308c8c030763fd6297dea8b210d2a77b1`. Lost local-only history is not claimed preserved.
- Integration uses immutable main `38557b8e910360b741c45fd36c8f7dcdf15ba402`, tree `decdafd3baf2e246c8d4e216388c165ff7d062d6`. It preserves PR493's B04 sensor scope and upstream compatibility decision D188 verbatim. The five gearbox decisions and all stage references move to root-reserved D189 without changing their behavior; the state-class change is comment-only.
- The published b7ec head had completed clean Codex code/security review receipts6349272602 and6349585009. These do not review the new integrated/generated candidate; latest-head review is still required.
- Historical CI171 (`39835199357`, headc0d768a) was FAILURE: raw XML5069 tests = core2202 + neoforge2510 + migration-tools354 + localization3, three failures, zero errors/skips. Those three failures are the exact Chinese fallback, classpath asset, and level-less update-packet cases described above. Artifact12452012076 SHA256 `b7d0e8c5f0e03b7a5131b4a8ac631e1a014fa86c85f2b1907d1dc523a99e384e`. It is not a b7ec/full-current PASS.
- Fresh recovered core XML: `CustomGearboxDefinitionTest`3 + `CustomGearboxStateTest`19 = **22 tests, zero failures/errors/skips**. The three new partial/full/backpressure boundary tests are now executed, superseding their earlier NOT_RUN entries above.
- Fresh `:neoforge:compileTestJava` passed after restoring a complete Java21 JDK. The initial cold NeoForm attempt failed because the system runtime lacked javac/ct.sym (`release version21 not supported`), before compiling the platform candidate. Official Temurin21.0.13+9 archive SHA256 `d7f5d5cf865a2902b70ff549b97586a7d3f234e016f041ab447ea740c7d66d1c` was verified; no project dependency version changed. Successful compile receipt: exit0, guard not triggered, minimum available6811193344 bytes. Validation retained the hard2GiB floor.
- Datagen/full-unit/build/native remain separate gates until the actual results below exist. No historical pass is reassigned to this candidate, and this recovery alone is not merge eligibility.

- Official recovered `:neoforge:runData` ran twice with the unchanged registered providers and1536MiB data JVM. First-run comparison against b7ec changed exactly `assets/gt6modern/lang/zh_cn.json`'s gearbox rotation message to `旋转功率：%1$s RU/t`; no other generated family changed. The second complete51,813-file SHA256 snapshot equalled the first, and the actual HashCache reported written0. Both data runs exited0 with no resource-guard trigger. The earlier asset-download-only PKIX failure was fixed by using the existing system Java trust store; TLS verification was never disabled.
- `:migration-tools:generateReviewedContent :migration-tools:verifyReviewedContent` succeeded with output digest `0491d7a22fec72a25168136be30011a80fb87f86d4c19c387668d42dc1e20f90`, introducing no additional tracked changes. Server launch export is preparation only, not a native PASS. The captured official ModDev run classpath and arguments are used unchanged apart from resource limits, GameTest enablement and a separate disposable local world.


### Actual native execution — 59 scoped checks, all PASS

The real NeoForge21.1.230 dedicated-server entrypoint used its prepared official ModDev VM/program arguments and classpath, with a3GiB server heap, unchanged2GiB resource floor, and one JVM at a time. A disposable loopback-only world was created under the previously accepted Minecraft EULA; no public service or user world was used. These are **scoped native results, not whole-repository GameTest/JUnit results**.

Each ordinary or manual case started through the actual server `test run <registered-name>` command at a new independent coordinate, first proving both the structure and reporter locations were air. The complete command log records the running count and the positive server predicate requiring both the exact test-name structure-block metadata and the vanilla reporter's success-only lime glass. The probe restores its area's forced chunks because GameTest completion removes them. No success is inferred from absence of failure logs, and no production reporter/test framework was changed. An earlier probe attempt was retained as INCONCLUSIVE, with its disposable world preserved, rather than counted as PASS; the final A world was fresh. Initial launch-export/classpath and environment failures are likewise retained separately from native assertion outcomes.

A/B/C/D are four separately launched JVMs against the same disposable world, each with actual `save-all flush`, normal `stop`, and exit0 before the next launch. The gearbox A/B pair and pre-existing turbine B/C/D triplet retain their source test assertions and process/run UUID checks. No native production/test source or assertion was changed to obtain these results.

| Process | Scoped checks | Exit | Resource guard | Minimum available bytes | Raw log SHA256 |
|---|---:|---:|---|---:|---|
| A | 19 | 0 | not triggered | 5556768768 | `069f88c90e8d31eacd911176f21e00e30652af796cac18e1b9fff64bb18003fd` |
| B | 38 | 0 | not triggered | 5558362112 | `dc09141b0f683c3391624551af5428b97d0d721fd8a4448edf84ea83595d51c0` |
| C | 1 | 0 | not triggered | 5889200128 | `1f16a91c8c00d62837332f44392c11acf53fe1b5b6084de1d0ba4e6bafd65d02` |
| D | 1 | 0 | not triggered | 5680033792 | `73d7653344d7e7c04f95ad495f66cec81beae6b34dc4ae978883e804e27c5beb` |

Exact assertion-success markers from the real server logs:

```text
[18:26:22] [Server thread/INFO] [or.gt.ne.ga.B03CustomGearboxLifecycleGameTests/]: B03_GEARBOX_RESTART_PREPARED process=4b38bd47-1b34-4475-b2c0-9353508ca442 run=0e3851ad-bbcc-411c-a5ae-d2b9ae8ad9c2 configuration=152
[18:28:08] [Server thread/INFO] [or.gt.ne.ga.B03CustomGearboxLifecycleGameTests/]: B03_GEARBOX_RESTART_VERIFIED process=aa6f294a-1ea2-4e69-b860-5b310ea25ff4 run=0e3851ad-bbcc-411c-a5ae-d2b9ae8ad9c2 pump_ru=32
[18:29:02] [Server thread/INFO] [or.gt.ne.ga.B03SteamTurbineLifecycleGameTests/]: B03_TURBINE_RESTART_PREPARED process=6b2ca2c1-c209-40e7-81fc-b99066957d42 run=8163369f-8bd7-4ccc-8ca4-1affc2a14538 pending=99 remainder=199
[18:30:35] [Server thread/INFO] [or.gt.ne.ga.B03SteamTurbineLifecycleGameTests/]: B03_TURBINE_RESTART_REMOVED process=5b18ac0c-7a48-44fe-b022-ac943ccca51b run=8163369f-8bd7-4ccc-8ca4-1affc2a14538
[18:31:54] [Server thread/INFO] [or.gt.ne.ga.B03SteamTurbineLifecycleGameTests/]: B03_TURBINE_RESTART_VERIFIED process=29d9607a-433a-49c8-9833-8f676289abdd run=8163369f-8bd7-4ccc-8ca4-1affc2a14538
```

| Test class and method | Process | Actual result |
|---|---|---|
| `B03CustomGearboxGameTests#coverAuthorityProtectsGearboxAndBothExistingHostsWithoutBlockingAuthorizedUse` | A | PASS |
| `B03CustomGearboxGameTests#paidMagnifierKeepsRefusedRuUntilARealPumpConsumesIt` | A | PASS |
| `B03CustomGearboxGameTests#sourceCreativeAssemblyDoesNotConsumeGearOrToolDurability` | A | PASS |
| `B03CustomGearboxGameTests#allThirteenPayRealGearAndAxisToolsAndExposeOnlyConfiguredSides` | A | PASS |
| `B03CustomGearboxGameTests#paidCrankAxleTurnGearboxPumpAndNaturalTachometerPostLightLamp` | A | PASS |
| `B03CustomGearboxGameTests#overspeedProbeIsPureAndAfterGraceBreaksGearsNotTheBox` | A | PASS |
| `B03CustomGearboxGameTests#realAxlePlacementRejectsEmptyGenericAndQuarantinedGearboxHosts` | A | PASS |
| `B03CustomGearboxGameTests#deniedAndMissingGearToolsDoNotChargeAndRemovalReturnsExactlyOneGear` | A | PASS |
| `B03CustomGearboxGameTests#paidSixFaceShuttersRevokeCachedReceiversAndPreventRealAxleConnections` | A | PASS |
| `B03CustomGearboxGameTests#invalidOpposedGearsLoseInputUntilPaidAxisAndFullInventoryRemovalDropsOnce` | A | PASS |
| `B03CustomGearboxGameTests#paidEmitterUsesRealFaceUiWeakStrongQueriesAndNeighborLampUpdates` | A | PASS |
| `B03CustomGearboxGameTests#realPortalReturnLoopCannotRefillItsEmittingOwnerOrRecurseThroughFreeAxis` | A | PASS |
| `B03CustomGearboxGameTests#filledCanonicalBucketsPayActualAssemblyAndReturnOneEmptyBucket` | A | PASS |
| `B03CustomGearboxLifecycleGameTests#physicalEvictionPreservesConfigurationAndCoversButNoRuAndRevokesOldHandle` | A | PASS |
| `B03CustomGearboxLifecycleGameTests#physicalDropKeepsGearAxisOnlyOnOneBoxAndCoverDropsOnce` | A | PASS |
| `B03CustomGearboxLifecycleGameTests#unknownSchemaIsRetainedAndRejectsToolsCapabilitiesAndPlayerBreak` | A | PASS |
| `B03CustomGearboxLifecycleGameTests#realExplosionEntriesPreserveOpaqueOwnersWithoutDropsButDestroyRecoveredBoxes` | A | PASS |
| `B03CustomGearboxLifecycleGameTests#futureWrongTypeAndOutOfRangeItemAssembliesRefusePlacementWithoutLosingPaidGears` | A | PASS |
| `B03CustomGearboxLifecycleGameTests#prepareGearboxRestart` | A | PASS |
| `B03CustomGearboxLifecycleGameTests#verifyGearboxRestartNoTransientReplay` | B | PASS |
| `EnergyConverterGameTests#transformerConvertsVoltageLosslesslyIntoNeighbour` | B | PASS |
| `EnergyConverterGameTests#heaterPassDrainsStorageThroughWasteEnergy` | B | PASS |
| `EnergyConverterGameTests#overvoltagePacketDumpsStorageWithoutBreakingTheMachine` | B | PASS |
| `EnergyConverterGameTests#frontFaceAndWrongFamilyRejectIncoming` | B | PASS |
| `EnergyConverterGameTests#laserConvertsElectricityIntoLightForAPassiveCell` | B | PASS |
| `EnergyConverterGameTests#laserAbsorberConvertsLightIntoElectricityForABatteryBox` | B | PASS |
| `EnergyConverterStoppedGameTests#stoppedTransformerRejectsIntakeButStillEmitsV1` | B | PASS |
| `EnergyConverterStoppedGameTests#stoppedTransformerRejectsIntakeButStillEmitsV0` | B | PASS |
| `EnergyConverterStoppedGameTests#stoppedWasteLaserRejectsIntakeButStillEmitsV1` | B | PASS |
| `EnergyConverterStoppedGameTests#stoppedWasteLaserRejectsIntakeButStillEmitsV0` | B | PASS |
| `EnergyConverterStoppedGameTests#stoppedWasteHeaterRejectsIntakeButStillDrainsV1` | B | PASS |
| `EnergyConverterStoppedGameTests#stoppedWasteHeaterRejectsIntakeButStillDrainsV0` | B | PASS |
| `EnergyEndpointCoverGameTests#hostRequirementsMatchEndpointFamilies` | B | PASS |
| `EnergyEndpointCoverGameTests#itemFilterLifecycleThroughBatteryBoxBlock` | B | PASS |
| `EnergyEndpointCoverGameTests#persistenceAndLegacyMigrationOnBothHosts` | B | PASS |
| `EnergyEndpointCoverGameTests#craftingOldRecordAndChargedBatterySurviveTwoFreshEnergyOwners` | B | PASS |
| `EnergyEndpointCoverWorldGameTests#shutterAndControllerGateBothEndpoints` | B | PASS |
| `EnergyEndpointCoverWorldGameTests#frontEmissionGatedForBothSourceClasses` | B | PASS |
| `EnergyEndpointCoverWorldGameTests#batteryBoxEmitterDrivesWire` | B | PASS |
| `EnergyEndpointCoverWorldGameTests#converterEmitterDrivesWire` | B | PASS |
| `EnergyEndpointCoverRemovalGameTests#batteryBoxConservesInstalledCoversAndContentsOnce` | B | PASS |
| `EnergyEndpointCoverRemovalGameTests#converterConservesInstalledCoversOnce` | B | PASS |
| `EnergyEndpointCoverRemovalGameTests#genericMachineConservesCoversAndRespectsManualRemoval` | B | PASS |
| `EnergyEndpointCoverControllerGameTests#controllerWithoutShutterDoesNotInhibitNormalOperation` | B | PASS |
| `EnergyEndpointCoverControllerGameTests#manualStoppedFlagsSurviveControllerSignalsAndRemoval` | B | PASS |
| `EnergyEndpointPersistenceGameTests#passiveCellRealLootAndPlacementPreserveCharge` | B | PASS |
| `EnergyEndpointPersistenceGameTests#smallAndLargeBoxesEjectAllSlotsExactlyOnce` | B | PASS |
| `B03SteamTurbineGameTests#allFifteenUseRealBackSteamAndRejectSyntheticPackets` | B | PASS |
| `B03SteamTurbineGameTests#paidTurbinePlacementNaturallyTicksFiniteSteamThroughAxleToPump` | B | PASS |
| `B03SteamTurbineGameTests#actualPlacementAndPaidWrenchConnectOnlyFrontAcrossAllSixDirections` | B | PASS |
| `B03SteamTurbineGameTests#protectedAndPaidCoveredTurbinesDenyAxleConnectionsWithoutChargingTools` | B | PASS |
| `B03SteamTurbineGameTests#sourceToolsPayAndPreservePendingEnergyWhileReversingOrPlunging` | B | PASS |
| `B03SteamTurbineGameTests#condensateFollowsSourceSideOrderAndDiscardsUnacceptedWater` | B | PASS |
| `B03SteamTurbineGameTests#paidCoverSurvivesOldOuterFactoryReloadAndDropsExactlyOnce` | B | PASS |
| `B03SteamTurbineGameTests#finiteCoalWaterBoilerTurbineAxlePhysicallyPumpsWater` | B | PASS |
| `B03SteamTurbineLifecycleGameTests#physicalChunkEvictionPreservesPaidPendingStateAndRevokesOldCapabilities` | B | PASS |
| `B03SteamTurbineLifecycleGameTests#prepareTurbineRestart` | B | PASS |
| `B03SteamTurbineLifecycleGameTests#verifyTurbineRestartAndRemove` | C | PASS |
| `B03SteamTurbineLifecycleGameTests#verifySecondTurbineRestartNoReplay` | D | PASS |


All20 newly declared gearbox checks (18 ordinary +2 manual restart phases) and all39 registered shared-host regressions (36 ordinary +3 existing turbine restart phases) are accounted above. `node qa/derive-visual-families.js --check` also passed:10 families,9868 blocks,0 skipped. Current diff against immutable main38557b8 is95 paths, all within the registered122-path window; no compatibility product, old host BE, tool transaction or axis identity migration was added.

The local JVM lane was released to B04 after processD exited. Latest published-head full-unit/build CI and renewed independent Codex reviews remain required. B02 actual-supplier backup-tool composition and MP01 remain separately tracked; these scoped checks do not turn supplied inputs into a survival acquisition closure.


### Published frozen-tree validation receipt and dependency integration

- Local full `test build` on exact57a0dd completed exit0 in630.29s, with2GiB floor unchanged and minimum available3272470528 bytes. Raw1045 XML files account5072 tests, zero failures/errors/skips. Evidence ZIP SHA256 `4d9b3cf00716be7d75afd2b7759c9c4d212b0c848c95a1d4927416e352fcbaa5`; separate native/datagen recovery ZIP SHA256 `f4006a0e90cdcfd53ad0066470f32ce8314fa34a50ce22f50bd5e2fe4a4665bc`. Both are retained persistently, including failed/inconclusive attempts.
- Main7f682 contains18 changed paths relative to38557. All15 non-overlapping upstream files use their exact merged Git blobs; the three shared ledgers retain the complete upstream blobs plus the unchanged B03 additions. The actual-supplier transaction fix is upstream blob `810d20a6eab136ab19d101ef8c3f8ba9ed9162ba`, not a B03 rewrite. The B03 gameplay/asset/source-test bytes are unchanged.
- This integration needs its own latest-head Codex code/security review, formal full test/build CI, and the actual paid-chain/tool-supplier composition check. The older head's passing results are not relabeled as proof of the changed dependency combination.
