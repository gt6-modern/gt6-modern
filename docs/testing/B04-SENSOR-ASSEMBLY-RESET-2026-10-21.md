# B04 — nineteen sensor source assemblies and canonical reset

## Task

Implement the merged [PR493](https://github.com/gt6-modern/gt6-modern/pull/493)
45-file window as one functional stage. Base is
`b7a82ae9b8f7f4a20a7f62cfb792e6443f4bdcfb`. This stage does not close B04.

## Changed

`SensorCraftingRecipeProvider` emits nineteen non-mirrored, count-one assemblies
and nineteen fixed-output same-identity resets through the existing
`SourceCraftingRecipe` / `SourceShapelessRecipe` serializers. The only shared
registration change is one provider call in `Gt6DataGenerators`.

All existing sensor owners, menus, capabilities, translations, renderers, and
persistence remain unchanged. There is no new core domain logic: all recipe
semantics are represented by existing core material/provider descriptors and
NeoForge recipe ingredients. Native acceptance uses the existing server-owned
D177 revision-bearing TAKE path, then the obtained output's real placement.

| Identity | Name | Source line | Pattern | Distinguishing consumed inputs |
|---|---|---|---|---|
|31000|thermometer|1979|WRW/RXR/WPW|three redstone, handheld10000|
|31002|luminometer|1980|WGW/YXY/WPW|ANY.Si plate, two ANY.Cu fine wires|
|31003|chronometer|1981|WGW/GXG/WPW|three glass blocks, clock|
|31001|gibblometer|1982|WPW/BXB/WPW|two double plates, two bolts, ANY.SiO2 gem|
|31023|kilogibblometer|1983|WPW/BXB/WPW|two double plates, two bolts, ANY.Diamond gem|
|31004|itemometer|1984|WYW/BXB/WPW|chest, gold pressure plate, two bolts|
|31005|stackometer|1985|WYW/BXB/WPW|chest, iron pressure plate, two bolts|
|31006|fluidometer|1986|WYW/BXB/WPW|bucket, stone pressure plate, two bolts|
|31007|bucketometer|1987|WYW/BXB/WPW|bucket, gold pressure plate, two bolts|
|31022|kilobucketometer|1988|WYW/BXB/WPW|bucket, iron pressure plate, two bolts|
|31010|lightweightometer|1989|WPW/BXB/WPW|two double plates, two bolts, wooden pressure plate|
|31011|mediumweightometer|1990|WPW/BXB/WPW|two double plates, two bolts, stone pressure plate|
|31012|heavyweightometer|1991|WPW/BXB/WPW|two double plates, two bolts, gold pressure plate|
|31013|superheavyweightometer|1992|WPW/BXB/WPW|two double plates, two bolts, iron pressure plate|
|31016|tpsmeter|1993|WGW/XXX/WPW|three clocks|
|31017|playercounter|1994|WGW/CXC/WPW|two comparators, stone pressure plate|
|31018|progressmeter|1995|WGW/CXC/WPW|two comparators, small Brass gear|
|31015|electrometer|1997|WGW/YXY/WPW|handheld10003, two native ANY.Cu wireGt01|
|31021|laserometer|1999|WGW/YXY/WPW|compact LV sensor12141, two ANY.Cu fine wires|

Every assembly consumes four RedAlloy fine wires. P is TinAlloy double plate,
B is TinAlloy bolt, G is colorless glass block. Only symbols actually used by a
shape are ingredients; unused source key declarations are not charged.

## Legacy references

Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java:1979–1995,1997,1999`,
  `sensors`, `aRegistry.add`, and adjacent `CR.shapeless` declarations.
- Source material alternatives are `ANY.Si`, `ANY.SiO2`, `ANY.Diamond`, `ANY.Cu`.
  Existing `CatalogRecipeFormResolver.resolve` performs material unification,
  vanilla bindings, native electric-wire preference, and actual form availability.
- Upstream manufacturers remain separate: `MultiItemRandomTools.java:534,536`
  and `MultiItemTechnological.java:448`.

## Behavior preserved

Each shape occupies all nine cells and pays its real ingredients once. Handhelds
and compact sensors are consumed components, not tool-durability roles. Reset
uses one same-identity item and produces the item's canonical default stack,
not a copy of custom names, panel configuration, measurement history or custom
state. Output JSON contains only the fixed item ID and count.

ANY resolution includes native `minecraft:diamond`, supported Diamantine and
real SiO2 gem forms; it does not treat generic material identity as proof of an
available form. Electrometer copper wire uses the registered electric-wire
provider, not an identically named generic material form. Chest alternatives
are the existing bounded chest/trapped-chest set. Wooden pressure plates use
the vanilla wooden-pressure-plate tag; source stone plates are not silently
expanded to polished blackstone. Glass is `c:glass_blocks/colorless`, not panes,
stained or tinted glass. The Progress Sensor uses a small Brass gear, never the
full gear used by the already-merged Tachometer.

## Intentional differences

None added by this stage. Existing modern D177 server-owned recipe selection and
existing sensor/runtime decisions are reused, not redefined. Source legacy
platform representations are translated into existing modern provider bindings.

## Validation

Validation on the rebuilt candidate, 2026-10-24:

- `:neoforge:compileJava :neoforge:compileTestJava`: PASS, exit 0.
- Two official `:neoforge:runData` runs: PASS, 51,825 files. Relative to the
  51,787-file baseline, exactly the registered 38 sensor JSONs were added;
  no existing generated file changed or disappeared. Full SHA256 manifests
  after both runs are identical. No generated JSON was hand-written.
- Focused `:neoforge:test` selectors `*SensorCraftingRecipeProviderTest`,
  `*TachometerCraftingRecipeProviderTest`, `*SourceCraftingRecipeTest`,
  `*SourceShapelessRecipeTest`, `*B04*Test`, `*SensorPlatformIntegrationTest`:
  PASS, 391 tests in 48 classes, zero failures/errors/skips. This includes the
  eight new provider cases and actual expanded forming-rule assertions.
- Native r1: paid thermometer and gibblometer PASS; luminometer verdict TIMEOUT.
  Its dark-room wall overwrote the GameTest controller at relative `(0,1,3)`;
  strict metadata-qualified verdict collection therefore could not establish
  the outcome. The original log/receipt remains retained. The room now occupies
  x/z 1..5, leaving the controller intact without weakening light assertions.
  Recompilation passed. Native r2 established 27/28 PASS, including luminometer.
  Itemometer failed only its fixture's hard-coded `27 * 64` capacity: the actual
  chest capability reported 27 slots of limit 99, yielding the correct 128/2673.
  The expectation now sums actual `getSlotLimit` values, as the existing runtime
  contract requires; no production behavior was changed. All other new native
  cases and all four unchanged Tachometer acquisition regressions passed r2.
  The original r2 failure is retained. Final fresh-world r3: **28/28 PASS**
  (all 24 new cases plus four unchanged `B04TachometerAcquisitionGameTests`
  regressions), 130 seconds, normal save/stop exit 0, no resource-guard stop.
  Minimum available RAM was 5.34 GiB. Each verdict required the exact test's
  structure metadata and fresh marker glass, not a stale log substring.
- Full unit/build official CI and latest-head code/security review remain pending.
  Draft [PR498](https://github.com/gt6-modern/gt6-modern/pull/498) preserves the
  candidate; intermediate-head code review is not final-head dual review.
- B03 released the unique local JVM lane before these runs. All processes are
  serial and continuously guarded by the unchanged 2 GiB RAM/disk floor.
  The earlier low-memory NOT_RUN period remains historical evidence, not a pass.

### Implemented acceptance mapping

`SensorCraftingRecipeProviderTest` (8 cases):

- `nineteenPinnedRowsPreserveExactCostsIdentityAndProvenance`
- `costlyMaterialIngredientsRejectCheaperFormsAndWrongMaterialComponents`
- `everyResolvedAnyAlternativeUsesItsRealVanillaNativeOrComponentStack`
- `glassPressurePlateAndChestBindingsRetainTheirSourceDistinctions`
- `allNineteenDecodedAssembliesRequireEveryCellAndConsumeHandheldComponents`
- `allNineteenResetsReturnFreshCanonicalIdentityWithoutCopiedNameOrState`
- `actualExpandedFormingRecipesSupplySelectedPartsWithoutFreeOrGenericSubstitutes`
- `writesExactlyThirtyEightGeneratedRecipesAndStableSecondRun`

`B04SensorAcquisitionGameTests` (24 cases):

- `paidThermometerReadsRealMoldAndEnvironment`
- `paidGibblometerReadsRealPipeAndConservesFluid`
- `paidLuminometerReadsWorldLightAndControlsLamp`
- `paidChronometerReadsActualDayTimeAndRestoresWorld`
- `paidItemometerCountsActualChestItemsWithoutConsumption`
- `paidStackometerCountsActualOccupiedChestSlots`
- `paidFluidometerReadsActualDrumMillibuckets`
- `paidBucketometerReadsActualDrumBuckets`
- `paidLightweightometerReadsActualMaterialGrams`
- `paidMediumweightometerReadsActualMaterialKilograms`
- `paidHeavyweightometerReadsActualMaterialTonnes`
- `paidSuperheavyweightometerReadsActualMaterialKilotonnes`
- `paidElectrometerReadsPaidNativeEuTransport`
- `paidTpsmeterReadsNaturalServerTickBoundary`
- `paidPlayercounterTracksActualConnectedPlayerDelta`
- `paidProgressmeterReadsActualCannerRecipeAndCompletion`
- `paidLaserometerReadsPaidNativeLuTransport`
- `paidKilobucketometerReadsActualDrumKilobuckets`
- `paidKilogibblometerReadsRealPipeAndConservesFluid`
- `allNineteenPaidSensorsResetToCanonicalIdentityAndPlacement`
- `allNineteenRejectEveryMissingAndWrongAssemblyCell`
- `resolvedAnyNativeWireGlassChestAndGearAlternativesPayExactlyOnce`
- `allNineteenRawShiftStaleAndRepeatedTakesPreservePayment`
- `allNineteenPaidIdentitiesAndPanelsSurviveNativeSaveReconstruction`

The nineteen named consumer cases use paid outputs and natural server samples.
The five matrices cover all identities, literal inputs, alternatives, payment
conservation, and native placed-block reconstruction. No test result is inferred
from the method name or mere compilation.

## Documentation updated

EOF entries in `LEGACY_MAPPING.md` and `PARITY_MATRIX.md`; no source/runtime
migration records are rewritten and no whole-package closure is asserted.

## Test reachability

`SensorCraftingRecipeProvider` constructor and `run` are exercised by
`SensorCraftingRecipeProviderTest.writesExactlyThirtyEightGeneratedRecipesAndStableSecondRun`;
its row resolution is additionally covered by all seven semantic methods above.
`getName` and the existing `Gt6DataGenerators.bootstrap` event wiring are pure
provider/datagen infrastructure, covered by the two official whole-provider
runs and exact generated-output comparison (the pure-datagen exemption).
`B04SensorAcquisitionGameTests` contains test fixtures rather than a new runtime
implementation; every public GameTest entry is enumerated above and selected
by exact lower-case native test ID. No unlisted production behavior is added.

## Duplication

No structural clone of production behavior was introduced. Existing source
recipe serializers, ingredient resolvers, D177 payment, and natural sensor
consumers are reused. The explicit source row table and bounded native test
fixtures are acceptance data/setup, not a second persistence or runtime owner.
No added production-source file exceeds 800 lines.

## Risks / TODO

1. PR474's actual-supplier tool payment repair is now integrated from merged
   main `7bfa94cf26840819c0a725454b7d969d7046349c`; the 51-case native result
   below covers the real combined implementation, not a copied transaction.
2. Handheld10000, handheld10003 and compact LV sensor12141 have no delivered
   upstream manufacturer in this stage. They remain B02 dependencies. No cheap
   substitutes or alternative production recipes are introduced.
3. Selected processed material inputs require actual expanded rule assertions;
   catalog presence alone is not a manufacturing/survival pass. All assembly
   tests supply those parts at this stage boundary.
4. Tachometer31019 and Geiger31020 are outside this stage. Existing Tachometer
   files must remain byte-stable. MP01 real multiplayer remains separate and
   manual client visuals remain NOT_OBSERVED under the existing Owner waiver.

## Next task

Complete this stage's required validation and latest-head review. Do not start
another B04 stage or close the package from this supplied-input assembly work.

## Candidate recovery — 2026-10-24

The execution workspace reset before the original local-only candidate
`ea11c4bc203e72fdc50831788df73e5a108db208` was published. Its seven additions
were recovered from retained full source writes and deterministic edits;
1510 recovered lines match the original commit summary. No original blob/tree
hash was retained, so this is a rebuilt candidate, not a claim of old-object
identity. The recovered code is now based on verified main
`38557b8e910360b741c45fd36c8f7dcdf15ba402`, tree
`decdafd3baf2e246c8d4e216388c165ff7d062d6`, preserving D188 and the registered
B03/B04 scopes. The resource measurements above are historical, not current
host measurements. B03 retained the exclusive JVM lane during restoration, then released it for
the executed validation above.

No generated sensor JSON existed before reset. The 38 outputs were subsequently
created by official datagen, with the zero-diff repeat and executed compilation/
unit results recorded above. Native, full CI and final-head review statuses are
reported individually; publishing a Draft does not satisfy unexecuted gates.

## Actual-supplier integration — 2026-10-24

After PR474 merged, candidate `fba6810b9640065a00132b62dc4117c4745d9fdb`
was merged with main `7bfa94cf26840819c0a725454b7d969d7046349c`. The tested
local merge is `c28406ff6c7620e0239e42811e0e9a3ea5c68e6e` (tree
`1673299a13dc620a6c07641b766f8b41b0b7bbec`). Only the two append-only
ledger conflicts required resolution; both histories remain intact. The delta
from main remains the registered 45 paths. `ToolCraftingTransaction` comes
unmodified from merged main; all Tachometer source/generated files are unchanged.

- Integrated compilation: PASS, normal exit 0, 333 seconds.
- Two official datagen runs: PASS. All 51,831 generated content files match
  both the integrated baseline and each other byte-for-byte. The 64 newly
  created ignored `.cache` bookkeeping files are not generated game content.
- Fresh-world integrated native acceptance: **51/51 PASS**, 191 seconds,
  normal save/stop exit 0, no resource-guard stop, minimum available RAM
  5.40 GiB. This is all 24 new sensor cases, all four unchanged Tachometer
  acquisition cases, and 23 B02 supplier/transaction/result-selection cases:
  nine `B02ToolSupplyWearGameTests`, four `ToolCraftingSourceLifecycleGameTests`,
  one `ToolCraftingSupplyGameTests`, two `ToolCraftingExternalAtomicityGameTests`,
  two `B02CraftingResultSelectionGameTests`, and five
  `B02CraftingResultSelectionLifecycleGameTests`. Exact method names, fresh
  metadata-qualified marker verdicts, commands, and raw server output are retained.
- Integrated full `test build`: PASS, 876 seconds, normal exit 0; all four
  module test tasks executed. Raw JUnit XML reports **1,035 suites / 5,027 tests**,
  zero failures/errors/skips (core 2,183; localization 3; migration 356;
  NeoForge 2,485). Minimum available RAM was 3.23 GiB. Final-head review and
  hosted CI remain pending; historical tests/reviews retain their original head.
- The subsequent main `7f682d98d7c3add6b2f225a8cbc0874e7c307be8` change
  touches only the separate D188 claim in `CLAIMS.md` and is preserved in the
  final candidate. Neither it nor this evidence-only documentation update changes
  the product tree tested above.

This closes the PR474 integration dependency only. Upstream component
manufacturers 10000/10003/12141 and the supplied-input stage boundary above
remain explicit; neither this stage nor B04 is declared complete on main.
