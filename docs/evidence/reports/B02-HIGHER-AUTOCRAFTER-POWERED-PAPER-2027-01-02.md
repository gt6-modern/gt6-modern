# B02 electric Autocrafter 20342–20345 ordinary input and powered genuine-paper fallback — 2027-01-02

Functional batch [#1288](https://github.com/gt6-modern/gt6-modern/pull/1288), following physical paper ownership [#1285](https://github.com/gt6-modern/gt6-modern/pull/1285). B02 remains ACTIVE. This is not a full-tier dynamic recipe or full legacy timing claim.

## Pinned source and observed defects

[Loader L1497–1501](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L1497-L1501) defines the five electric Autocrafters (20341–20345). The runtime source uses RecipeMapAutocrafting with genuine typed paper. Its standard paper fallback is 1,024 ticks ×16 EU; MultiTileEntityBasicMachine L768–773 raises its minimum rate fourfold and total work twofold for each overclock. Modern fixed-rate behavior and variable-power legacy behavior are not equated.

Original diagnostic 675dbd9: actual higher-tier ordinary GUI input was rejected on all four targets despite genuine source paper; exact item recovered and no energy paid, so powered execution was NOT_TESTED. LV actual positive independently consumed 16,384 EU once over 1,024 natural ticks. Raw five saved regions and focused 157/27 JUnit XML (zero F/E/S), SHA-256 `8a8c30841ab2a8012b2be1cb01f06d936c3f898d901ebf0eb9d01cc05d6e2bf0`.

GUI correction 274d5d87 / tree 21715f0f: standard menu admission of ordinary source inputs for the four higher hosts. Real ordinary matching oak admitted (not merely mayPlace), genuine paper retained. Independent powered rerun paid 32,768/65,536/131,072/262,144 EU respectively; all four remained idle after 2,100 natural ticks and retained input/paper/full energy without output or debit. LV positive passed. Actual four saved DYNAMIC_RECIPE_SOURCE_RED plus LV; focus 158 tests/27 XML, zero F/E/S. Raw archive SHA-256 `697642b09c2a64f35f54d699f0e0e1eeb6501fe5d080f46b4d6141e29fb26c43`.

## Bounded correction and actual native behavior

Final executable `4d0a21be172885005d82eb45bc285db7450ec18c` / tree `0f1e08de9227bdd8a997c80c8bd59bc3ec011907`. Move pure minimum-rate/work calculation to core `AutocrafterMinimumRateWork`; NeoForge remains platform/registry adapter. Require exact electric Autocrafter, real held used7011 typed paper, exactly one valid occupied slot, count one, other slots empty; standard native shaped/shapeless match, no container remainders. Existing LV multi-item and remainder paths are preserved, independent higher generic external filter unchanged. No synthetic recipes or hardcoded oak recipe.

| Actual target | Natural paid ticks | Rate EU/t | Exact EU consumed | Input count | Actual recovered output |
|---|---:|---:|---:|---:|---:|
| MV 20342 | 512 | 64 | 32,768 | 1 | 2 |
| HV 20343 | 256 | 256 | 65,536 | 1 | 2 |
| EV 20344 | 128 | 1,024 | 131,072 | 1 | 2 |
| IV 20345 | 64 | 4,096 | 262,144 | 1 | 2 |

All four paid one lawful oak input and produced two exact native planks once, real paper unchanged and zero duplicate output. Negative no/wrong-paper controls held input and received but did not consume paid buffer (4,096/16,384/65,536/262,144 EU); no output, exact recovery. Separate actual LV control passed. Nine distinct saved lime markers and explicit PASS evidence; server exit0, generic driver/queue10 due to unclassified lime markers (not product failure and not claimed as driver0). Focus 159 tests/28 original XML all zero F/E/S. 71 original raw files and nine decoded region SHA checks; archive `f45b37c9fe9fdd7cf0d4518bec36de9525ab62106f9b78ede3b2d2b4bc8a7dbb`. [Exact Codex review](https://github.com/gt6-modern/gt6-modern/pull/1288#issuecomment-8286612661) clean; [CI](https://github.com/gt6-modern/gt6-modern/actions/runs/53172427141) passed.

## Exact historical full regression and package

On 4d0a21be/0f1e08de, two official runData passes reproduce all 51,043 generated files unchanged, manifest SHA-256 `dea888091a963be6bb5102c5f78b5f5837abd723384e12ae687942b1139f221a`. Forced reviewed-content verification passes. Seven fresh groups light3518/704, machine1605/204, data621/160, client129/47, other620/140, recipe140/56 and worldgen211/51 = **6,844 tests / 1,362 original JUnit XML**, all zero failures/errors/skips. Build 46 tasks, 4,879 PXL artifacts verified; final process exit0 at 18:33:09 UTC. Both JAR CRC and archive byte identity verified. Main SHA-256 `1a82c4e6ac1216c9c93e49331bc08da8da78e8c997541ce3096d619a8cf92914`, sources SHA-256 `96975c2009ed3d2dc585edb310317e5ba9c16568380ae95bee65db87bb5f7937`. Independently checked raw 55-file archive SHA-256 `c306429ef78821be2c80ef0f73031d54c5da51ed598144519e9d9702a5fa56fc`; dual JAR archive SHA-256 `a11dd4d98b8f5047007c95338eb810ca2e98cc122941a429f1cf0fee26e9033b`.

## Current main integration

Actual accepted B03 #1289 main `81a47ea26fae6d04b0989e1f9ae401fcb0095662` synchronized into B02 `96df2c6ad815d5003ebed53747cf9a225d70e22f` / tree `fd219c68552a73eb0b8d35bf66340f580fedb6bd`. Exact ten B02 paths relative to current main; all B02 executable files byte-identical to tested product. B03 delta is separate five ordinary alkaline recipes, provider counts, tests and documentation. Actual exact integrated tree accepted forced reviewed-content verification, both official runData passes and identical 51,048 total generated files, manifest SHA-256 `a86c8f35d126c401a7c7ae40ff1f5225a3dd73fe5b9d6de515f9527f1547f8bf`. Fresh combined B02 core/platform and B03 recipe-provider focus **193 tests / 42 original JUnit XML**, all zero failures/errors/skips. Actual build 46 tasks (10 executed), 4,879 PXL artifacts verified, both JAR CRC and bytes checked; integration exit0 at 18:45:36 UTC. Main SHA-256 `fa893e9a17da0adc323a722189fcc1c3a2b1c1fdebd23f2ed91d2c3af557ac12`, sources `3408e52ea67a2a31ae6822c2940093e02eed420fc4abe163480b03ff9442b835`. Independently verified 25-file raw archive SHA-256 `67777849b152ee09e260fe236587b64ca4aa28035006458e9a7d87dc7ca658b4`; dual JAR archive SHA-256 `4680a7ef2ec9ee88cd45764d185230ecb0b38284abc26878dd696c4234acf12d`. [Integrated Codex](https://github.com/gt6-modern/gt6-modern/pull/1288#issuecomment-8288078247) clean, [CI](https://github.com/gt6-modern/gt6-modern/actions/runs/53181420971) passed. This is an incremental current-main verification, not a second 6,844-case full suite; the separately accepted B03 #1289 full receipt and earlier exact B02 full receipt remain linked.

## What remains separate

Higher multi-input/multi-count paper handling, recipes with remaining items, arbitrary mod recipe implementations, live external UP matching and insertion, USB/transport, variable packet overclock/rate timing and entire package acceptance remain distinct. The fixed minimum-rate model is not full variable-power parity.
