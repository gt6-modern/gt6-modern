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

Implementation is in progress. No product validation is claimed yet.

- Static source/provider review: nineteen pinned rows, literal costs/provenance and
  existing serializer/provider resolution inspected. Exact45-path scope check
  found7 changed paths and38 pending generated paths; no out-of-scope changes.
  Tachometer provider and both generated JSON SHA256s remain unchanged.
- Independent static native review: no additional code/security findings after
  fixing generic-wire negative fixtures, ANY group names and fluid-storage host
  placement. This does not replace compilation or native execution.
- Compile, provider tests, full unit/build: NOT_RUN for this candidate.
- Official datagen (exactly38 new JSON, no old-output changes), second zero-diff
  pass: NOT_RUN for this candidate.
- Native paid assembly, actual consumer control, resets and conservation: NOT_RUN.
- Local host MemAvailable was below the fixed2GiB safety floor at initial
  implementation; no JVM was started or floor weakened. A stopped/unstarted
  command is not a pass. Hosted CI and native are separate evidence.
- Latest-commit Codex review and full CI: pending. Draft publication is pending.
- Resource preflight: approximately2.10GiB available RAM, fixed2GiB floor,
  9775 available inodes. B03 retains the JVM lane and its own pending datagen;
  B04 may validate only after that lane is handed over with sufficient resources.

Concrete test mapping follows; these are implemented assertions, not execution
results. Existing failures and resource stops will be retained rather than
relabeled by a later successful stage.

### Implemented acceptance mapping — NOT_RUN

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

## Risks / TODO

1. Final integration must include PR474's actual-supplier tool payment repair;
   supplied-material fixtures do not prove that combination before integration.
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
host measurements. B03 retains the exclusive JVM lane during restoration.

No generated sensor JSON existed before reset. All38 outputs still require
an official datagen pass and zero-diff repeat; they have not been fabricated.
Compilation, executed unit/forming assertions, native acceptance, full CI and
latest-commit Codex code/security reviews remain pending. Publishing this Draft
preserves reviewable work; it does not satisfy any unexecuted acceptance gate.
