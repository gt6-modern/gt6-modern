# P12-F08 Dynamic recipe and listener completion

## Task

Complete the remaining dynamic recipe, rule, listener, reload and publication behavior on the joint E04/F04 publication parent. F08 is published as a finite remainder; shared Anvil input support and the vanilla-iron tag are intentionally owned by the earlier F04 parent because F04 must not publish a known-red Anvil layer.

Publication status: implementation, bounded F08 validation, the post-bridge full test/build, actual-15 and joint 206-GameTest acceptance are complete. No commit, push, merge or PR was performed by this task.

## Changed

- Added universal item/fluid/component recipe projection, JSON, index, planning and runtime publication support, including the lossless Fusion energy profile.
- Added normalized immutable tag-domain snapshots, prospective validation, managed-domain staging and generation-safe reload publication.
- Added the finite OreDict Furnace, Stone, Obsidian, Book, Slime, Lens, Early/Late Wood, Wood crafting, Generify, Tar and Crushing rule/projection slices.
- Made dynamic tag sources authoritative, including removal generations, while preserving recipe output components.
- Prevented duplicate same-manager tag events from changing the same wood handcraft result from `4 -> 2 -> 1`; a genuinely reloaded raw holder generation remains authoritative.
- Added the nine owned GT tree-log inputs only to the pre-ignore 189–191 processing family. They remain excluded from all post-ignore and native wood callbacks.
- Added the seven LateWood oil-bath routes for the owned treated-plank variant 10 without bypassing the legacy ignored boundary.
- Implemented strict `MaterialFormItem` identity recovery during F08 work, but publish it in the joint E04/F04 parent. It restores generic copper Anvil inputs while preserving starter/vanilla iron aliases and rejecting missing, malformed, unsupported or forged component identities.
- Restored the tested combined reviewed-content manifest as a derived F08 publication artifact; the joint parent generates its own smaller canonical manifest without F08.

The frozen F08 publication remainder is 65 source/resource/test/derived-manifest paths plus this permanent report, for 66 paths total (A54/M12/D0), relative to the joint E04/F04 publication parent. The parent owns the Anvil selector, strict generic-form adapter and vanilla-iron tag support, so those paths are not duplicated in the F08 remainder.

## Legacy references

- Pinned legacy commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`.
- `Loader_Recipes_OreDict.java` lines 44–263 and `LoaderItemData.java` registrations 1292 and 1304–1306.
- `CR.java` lines 558–563: crafting uses the first matching recipe rather than preferring a vanilla recipe ID.
- `WoodEntry.java`: managed logs enter `IGNORED_OREDICT_REGISTRATIONS` before post-ignore OreDict callbacks.
- `RecipeMapHandlerPrefix`, `Material`, `PrefixForging`, `PrefixShredding`, `Crushing`, `OreDictListenerEvent_Names`, `TwoNames`, `ThreeNames`, and `OreDictManager.addListener/addListenerInternal`.
- Modern owned-source evidence: `OverworldTrees.SPECIES`, `Gt6Blocks.registerDecorBlocks`, live item tags, `MaterialFormItem`, and component-backed material forms.

## Behavior preserved

- Item identity retains tags, components, component patches and material form. Catalysts and repeated inputs retain their allocation semantics.
- Unknown or unsupported material identities fail closed. The Anvil bridge accepts only an actual `MaterialFormItem` whose own component is valid, catalog-supported and present in both starter registries; ordinary items retain their existing tag/physical lookup order.
- Anvil outputs keep the existing catalog gate. Non-Anvil prefix rules retain exact-item input selectors.
- Native water and legacy energy families remain exact. Fusion `specialValue` remains the sole startup numeric value.
- A complete prospective map validates before publication. Native replacement and managed-domain replacement remain two documented transactions.
- Every `TagsUpdated` generation is processed; only `ServerStarted` is manager-identity de-duplicated. Empty live-source generations clear prior owned entries.
- Wood rewriting follows first-match source order. Six vanilla WoodDictionary logs, four Log1 identities and nine GT WoodDictionary logs retain their guards.
- Book publication replaces its owned snapshot from live `JUKEBOX_PLAYABLE` carriers.

## Intentional differences

- Undefined completed-map replay order is stabilized while defined listener order and ID determinism within a candidate class are retained. This report's earlier shorthand "recipe-ID priority" must not be read as a blanket global rank: pinned `Recipe.RecipeMap.findRecipeInternal` (nested method in `Recipe.java`, around lines 497–522) searches item candidates before fluid candidates, and the shared index applies that class precedence first, then `RecipeId` order inside the class. Evidence below belongs to the then-current F08 head. Source-attributed evidence and current validation of the B00 candidate-class follow-up are recorded in the [current parity entry](../../reference/PARITY_MATRIX.md#b00-normal-world-repair-follow-up-open-2026-10-05).
- Legacy metadata/NBT is represented by exact modern components; display or lore equivalence is not guessed.
- Modern GT species use distinct items. Legacy log metadata 0/4/8/12 represented orientation, so no fictitious species variants are generated.
- GT9 changes the shared log-loop event-ID prefix. Behavioral compatibility is tested; byte-identical legacy recipe IDs are not claimed.
- No Laser, Assembler, Crusher or Fusion machine consumer is invented merely because an index entry exists.

## Frozen source accounting

The formal `Loader_Recipes_OreDict.java` denominator is 74 RM calls: 67 dynamic-argument calls plus seven loop-context calls.

| Source range | Calls | Disposition |
|---|---:|---|
| 74–78 Lens | 4 | 4 indexed; live publication tested |
| 80–84 Obsidian | 3 | 2 indexed; optional giant-pick branch conditional |
| 87–96 Stone | 6 | 6 indexed; live publication tested |
| 98–99 Fur | 1 | Conditional because the fur input is absent; the flat slicer is owned |
| 101–108 Tar | 4 | Conditional because no authoritative live tar source exists |
| 110–165 Slime | 30 | 10 ordinary-slime calls indexed; 20 optional colored/animal/jellyfish calls conditional |
| 170–205 Early Wood | 8 | 6 owned outputs indexed; polished-log baths 185/186 conditional |
| 207–228 native wood | 0 | Non-RM side effects accounted separately |
| 231–263 Late Wood | 18 | 16 indexed: nine pre-ignore assembler and seven treated-plank oil baths; two polished-plank baths conditional |

Total: 44 clean-install/indexed calls and 30 conditional calls. Indexed publication is not claimed as proof that every corresponding machine consumer exists.

Separate accounting:

- Furnace 44–72: 18 fixed current-catalog native registrations, actual tested.
- Obsidian pulverizing 83: core contract only; no duplicate F08 lowering.
- Book 167–168: live record snapshot implemented and tested.
- Sapling sawing 171 and native wood 207–228: managed/native actual tested.
- Early extraction, pulverizing and smelting removal 174/175/180: core contracts only.
- Live plank/slab Generify and live dynamic-source publication: tested.
- Colored Slime Generify remains conditional on its colored source carrier.
- Crushing core: 24/24; F02 remains the sole runtime-lowering owner.
- Batch 014: 38 `AdvancedCraftingXToY` rows remain the runtime slice; 26 `AdvancedCrafting1ToY` rows remain audit-only. No batch-016 denominator is invented.
- The observed live GT-owned plank tag contained zero members. The finite treated-plank variant is tested, but broader live GT-palette coverage is not claimed.

## Validation

- F08 actual inventory on the post-bridge combined source: 15/15 required GameTests passed with zero skips (`BUILD SUCCESSFUL` in 5m13s; GameTests 3.119min).
- Final post-bridge full test/build: 2224/2224 passed with zero failures, errors or skips (`core` 1146, NeoForge 779, migration 296, localization 3; `BUILD SUCCESSFUL` in 8m40s).
- Generic-form adapter bridge: complete Docker `:neoforge:test` passed 779/779 with zero failures, errors or skips. Key suites: `ItemStackRecipeAdapterTest` 5/5, `GeneratedStarterResourcesTest` 28/28 and `UniversalRecipeSerializationTest` 4/4. Evidence: `f08-generic-form-adapter-green-r1-evidence.tar.gz`, SHA-256 `6C6D708917FD45992B9DC5B1E04823894472DFFDC31C5BEE501494712C3FF3E7`.
- Adapter behavior RED: the five-test adapter suite passed four and failed only the new generic/starter copper identity assertion before production was added. The existing combined 206 run independently exposed the same four generic Anvil input regressions.
- Anvil starter selector focused gate: four classes, 10/10 passed in Docker. Evidence: `f08-anvil-iron-final-docker-green-r1-evidence.tar.gz`, SHA-256 `244E21CD0BD23D7AF72D8E7AC57082462FF7EA547DF5D2F5D52EB5B48AAA4572`.
- GT9: valid RED failed at rubber-log source 189; final actual 2/2 passed. Evidence SHA-256 `A692AD22B5A007A68D364EE335A5FD22687A435E11EDACB42A1C1411A411D315`.
- LateWood: valid RED failed at the missing seed-oil bath; final actual 2/2 passed. Evidence SHA-256 `77B16AAAD54A04D16B875C35C4E8D5D134F91DBE8557214C3E6ACAD706D60DA0`.
- Reload lifecycle actual passed; managed-domain unit/actual gates passed; component preservation, dynamic source/wood, Slime, Generify, CRYO, Lens, Furnace, Obsidian, Early Wood, Fusion/Wood207 and Crushing/Wood focused gates passed in their frozen evidence runs.

Post-bridge joint acceptance passed all 206/206 required GameTests with zero skips (`BUILD SUCCESSFUL` in 1m52s; GameTests 8.302s). Raw evidence: `e04-f04-joint-final2-evidence/gametest-206.log`, SHA-256 `F627C2A80EB3DD1D7C6F7BB6627854978FF3F55D4715FB8A62DD76FF65A62B6B`. The bridge itself has passed the complete NeoForge unit suite. The central archive containing the final full test/build, 206 and actual-15 gates is `combined206-final-r3-postbridge-evidence-r1.tar.gz`, SHA-256 `C005B0340C1FDEFA29953174D18844671FE57C5E73EEAC06DFF0CA62A0797208`.

The original 64-path F08 source remainder was byte-for-byte extracted and independently checked against the F04 publication parent. The generic-form adapter parent addition does not overlap those paths. The successor adds only the tested F08-inclusive reviewed-content manifest and this report.

## Documentation updated

- This permanent completion report replaces temporary package manifests and historical whole-overlay instructions.
- Temporary evidence inventories remain audit artifacts only and are not publication inputs.
- No claim ledger was changed before final joint acceptance.

## Risks

- Shared files must be merged by method-level union. A whole-file overlay can regress F04 editor APIs, F05 tag providers, E04 machine behavior, Book bootstrap calls or the Steam-aware machine union.
- Fur, Tar, colored/animal Slime and optional external branches remain explicitly conditional.
- Final publication must be the finite 66-path A/M/D diff against the frozen joint parent, not the historical 83-path archive.

## TODO

- No implementation or validation work remains within the F08 scope. Publication coordination remains with the parent tasks.

## Next task

Apply the frozen 65-path functional/resource/test/derived-manifest remainder plus this report to the joint E04/F04 parent, submit the already-authorized publication for independent review, and keep the PR unmerged pending that review.
