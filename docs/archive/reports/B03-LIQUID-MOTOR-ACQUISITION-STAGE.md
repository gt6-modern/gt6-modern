# B03 liquid motor acquisition stage

## Scope and source

Implementation/validation base: `cf64fbde15a56668c7977deefe60fd8bfa784fb9` (#555 scope, including #554).
Before commit, synchronized `a62f4b92385002d5fc2990cc6dc43018312f0542`: only
B04 scope/report documents changed; all tested product/native bytes are identical.
Legacy pin: `3703e40308c8c030763fd6297dea8b210d2a77b1`.
This stage adds paid acquisition for the eight existing liquid motors. It does not
complete B03, upstream material manufacturing, lubricant chemistry or presentation.

`Loader_MultiTileEntities.java:722–729` defines 9147 Bronze, 9146 ArsenicCopper,
9145 ArsenicBronze, 9148 ANY.Steel, 9149 Invar, 9197 Ti, 9198 TungstenSteel and
9199 Ir. The canonical modern TungstenSteel key is `tungstensteel`. Each uses `PLP / SMS / GPC`: three curved plates, two rods, one double
machine casing, one gear, one small gear, and one itemLubricant. Registry line 208
uses CR.DEF_REV_NCC; mirrored=false is preserved. Each Steel ingredient independently
accepts steel, knightmetal or meteoric steel. Modern motor stack64 remains unchanged
(source stack16); this is existing inventory compatibility, not new source parity.

`MultiItemBottles.java:390–391,419–425` supplies 32764 (250 units), glass bottle
remainder, stack64. `MultiItemRandomTools.java:305–319,670–687,697–701` supplies nine
1000-unit wooden buckets: 2010/2110/2210/2310/2410/2510/2610/2710/2810 return
2000/2100/2200/2300/2400/2500/2600/2700/2800 respectively, all stack1. Existing
`lubricant_bucket` remains a stack1 platform BucketItem returning minecraft:bucket.
`LoaderOreDictReRegistrations.java:935,950,962,978–990` distinguishes itemLubricant
from early oils. One full container satisfies L regardless of its 250/1000 volume.

The eleven concrete members are the bounded supported set. Generic material
form_bottle/form_bucket/form_cell are excluded: their empty-container contracts
remain unresolved, with no native empty fluid cell. No full tag parity is claimed.
Mercury bottle 32765, tool/mold behavior and existing containers are unchanged.

## Implementation

The existing B02 provider calls one private liquidMotorRecipes method and emits
eight b03 payloads using its existing source recipe JSON helpers. It still emits
31 B02 outputs; all 36 committed B02 recipes (including other providers) remain
byte-identical. No new provider, generator registration or crafting runtime exists.
Gt6Items adds only exact lubricant bottle and nine wooden bucket branches. Wooden
empties resolve when the crafting remainder is requested, after registry binding.
No core behavior changes: existing source crafting handles payment/remainders and
existing liquid motor core/world adapter handles fuel, rotation and persistence.

## Acceptance and test reachability

- B02ToolManufacturingRecipeProvider constructor/run:
  B03LiquidMotorManufacturingRecipeProviderTest.eightSourceRecipesHaveExactMaterialsContainersAndStableBytes;
  B02ToolManufacturingRecipeProviderTest.generatesExactSourceBackedChainAndStableSecondRun.
  These check exact pattern, non-mirror flag, identities/material alternatives,
  eleven lubricant members, real catalog form resolution, counts and repeat bytes. getName is diagnostic only;
  this pure datagen provider also has double-run zero-diff coverage.
- Gt6Items private standaloneItem changed branches and their anonymous Item
  hasCraftingRemainingItem/getCraftingRemainingItem:
  LiquidMotorManufacturingRegistrationTest.concreteLubricantContainersReturnExactEmptiesWithoutChangingStackLimits.
  All eleven real registry items, empty identities, limits and unchanged Mercury
  bottle are exercised. Existing unrelated public map accessors/registrations are
  unchanged and retain their baseline test reachability; this task does not claim
  fresh coverage for every historical Gt6Items method.
- Source: B03LiquidMotorManufacturingSourceParityTest.
  eightPinnedMotorDeclarationsRetainPatternMaterialAndNonMirroredFlag and
  concreteLubricantContainersHaveSourceVolumesRemaindersAndStackRules.
- Native B03LiquidMotorAcquisitionGameTests.allEightMotorsAndElevenContainersPayExactlyOnce:
  all 88 recipe/container combinations take through an actual vanilla CraftingMenu,
  check eight material debits, one exact empty, blocked cursor and replay behavior.
- Native B03LiquidMotorAcquisitionGameTests.acquiredMotorsBurnFuelThroughAxlesIntoActualPumps:
  place the actual eight crafted stacks, pay axle placement, fill real fuel, observe
  natural consumption and compatible empty pumps receiving RU. No motor result,
  stored energy or terminal output is injected.
- Native B03LiquidMotorAcquisitionGameTests.mixedSteelStackedBottlesAndRejectedInputsConservePayment:
  independent Steel members, stack64 bottle debit to63 with inventory remainder,
  partial-grid replay, every missing slot, wrong material/form, early oil, empty
  containers, forbidden mirror and unresolved generic container rejection.

Native fixtures supply parts, lubricant containers, workbench, axle/pump and fuel.
This is motor acquisition proof, not a fully self-supplied survival chain. #553
world adapter persistence/lifecycle bytes remain unchanged; its bounded real chunk
unload and distinct-process evidence is retained without rerunning #519 long native.
No renderer or player-visible text changes; no additional screenshot claim.

### Existing Gt6Items public-method reachability

The full suite retains the following method-specific checks (no accessor changed):

| Public method | Test method |
| --- | --- |
| netherCrystalBlockItems | AssetCoverageLockTest.everyRegisteredItemHasAModelAndATranslation |
| materialFormItems | Gt6ItemsTest.deferredItemsExactlyMatchTheApprovedStarterPlan |
| oreBlockItems | Gt6ItemsTest.deferredItemsExactlyMatchTheApprovedStarterPlan |
| stoneLayerBlockItems | Gt6ItemsTest.deferredItemsExactlyMatchTheApprovedStarterPlan |
| decorBlockItems | Gt6ItemsTest.deferredItemsExactlyMatchTheApprovedStarterPlan |
| coloredClayPitBlockItems | Gt6ItemsTest.deferredItemsExactlyMatchTheApprovedStarterPlan |
| catalogFormItems | Gt6ItemsTest.deferredItemsExactlyMatchTheApprovedStarterPlan |
| catalogStandaloneItems | Gt6ItemsTest.deferredItemsExactlyMatchTheApprovedStarterPlan |
| catalogBlockItems | Gt6ItemsTest.deferredItemsExactlyMatchTheApprovedStarterPlan |
| catalogTransportItems | Gt6ItemsTest.deferredItemsExactlyMatchTheApprovedStarterPlan |
| catalogMachineBlockItems | Gt6ItemsTest.deferredItemsExactlyMatchTheApprovedStarterPlan |
| fluidBuckets | Gt6ItemsTest.deferredItemsExactlyMatchTheApprovedStarterPlan |

## Validation results

Initial red tests failed for missing recipes and bottle remainder. Initial native
execution caught an invalid `tungsten_steel` material spelling at tier 9198; corrected
to canonical `tungstensteel` and added catalog-resolution assertions. Both failures
remain in the evidence bundle. Corrected native scenarios passed at UTC
2026-10-29 21:50:34.853158 (all 88), 21:50:37.362708 (eight consumers), and
21:50:38.684345 (negative/payment cases). Final `./gradlew :neoforge:runData build test --no-daemon --stacktrace` passed.
The final XML set contains 5368 tests across 1083 XML files, zero failures/errors/skips.
NeoForge 2605 tests executed on the corrected code; unchanged core/migration/localization
results were reused by Gradle from the preceding successful complete build.
The final second datagen wrote 0 files; all 36 existing B02 recipes are unchanged.
Raw evidence is retained under
`/workspace/scratch/b03-liquid-motor-acquisition`; the final result.json binds the
committed head/tree, commands, XML totals and native observation times.

## Duplication and remaining work

No structural production clone, state framework or new provider. No new production
class exceeds 800 lines. Test fixture helpers reuse existing world capability APIs;
small bench/material constructors are local deterministic test setup.
Generic lubricant containers and material tint remain separate follow-ups. B04,
#520 providers and deferred Lead presentation are untouched.
