# Legacy Mapping

This file is a living migration index.

Legacy baseline:

- Repository: `GregTech6/gregtech6`
- Commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`

## Source provenance policy

Every implementation that carries forward legacy code or behavior must name
the exact pinned legacy path and meaningful class, method, field or data
symbol inspected. A mapping entry must state whether the result is adapted
code, a clean reimplementation of observed behavior, generated data or an
intentional difference.

When legacy code is adapted, keep the new file under
`LGPL-3.0-or-later`, retain an SPDX identifier, and record the upstream path
and symbol in this file. Do not describe code as independently original when
its expression was derived from the legacy source.

Assets and translations are tracked separately in
`docs/ASSET_PROVENANCE.md`; the upstream code license must never be assumed to
cover them. Every imported asset requires its exact source path, pinned
revision, license and modification/attribution record before commit.

## Status vocabulary

- `KEEP_LOGIC`
- `TRANSLATE_MODEL`
- `REWRITE_PLATFORM`
- `DROP_PENDING`
- `INTENTIONAL_CHANGE`

## Initial seed mapping

| Legacy path/symbol | Modern subsystem | Classification | Status / notes |
|---|---|---:|---|
| `src/main/java/gregapi/data/MT.java` and `gregapi.oredict.OreDictMaterial.createMaterial`/`MATERIAL_MAP`/`MATERIAL_ARRAY` | material identity/registry | `TRANSLATE_MODEL` | T010: preserve stable material names; replace metadata-era short IDs, overwrite aliases and registration targets with namespaced `MaterialId` plus strict duplicate validation. |
| `src/main/java/gregapi/data/OP.java` and `gregapi.oredict.OreDictPrefix.createPrefix`/`sPrefixes` | material-form identity/registry | `TRANSLATE_MODEL` | T010: prefix names become namespaced `MaterialFormId`; deterministic registry order does not depend on static initialization. T013 adds form semantics. |
| `src/main/java/gregapi/data/TD.java` | tags/properties/domain metadata | `TRANSLATE_MODEL` | Inspect only when required. |
| `src/main/java/gregapi/code/TagData.java` (`createTagData`, `mTagID`, `mName`) | domain tags | `TRANSLATE_MODEL` | T010 inspected: retain canonical semantic tag names/containment, but never use creation-order integer IDs as identity. T011 adds the starter material tag subset. |
| `src/main/java/gregapi/data/MT.java` (`element`, `metal`, `transmetal`, `noblemetal`, `posttrans`) | material property construction | `TRANSLATE_MODEL` | T011: element/alloy classification, atomic counts, Kelvin phase boundaries, solid RGBA and required capability tags become immutable pure-core values; rendering/integration fields stay out. |
| `src/main/java/gregapi/data/TD.java` (`Properties`, `Compounds`, `Processing`, `ItemGenerator`) and `gregapi.code.ITagDataContainer` | material semantic tags | `TRANSLATE_MODEL` | T011: preserve only starter form/processing capabilities as stable `MaterialTag` values; do not copy the global mutable tag catalog or localized tag names into core. |
| `src/main/java/gregapi/oredict/OreDictMaterial.java` (`mMeltingPoint`, `mBoilingPoint`, `mRGBaSolid`, `mComponents`, `contains`/`put`) | immutable material properties | `TRANSLATE_MODEL` | T011: validated immutable fields and sets replace the all-purpose mutable legacy object. |
| `src/main/java/gregapi/data/MT.java` (`iron`/`Fe` 260, `copper`/`Cu` 290, `tin`/`Sn` 500) | starter elemental materials | `KEEP_LOGIC` / `TRANSLATE_MODEL` | T012: atomic counts, Kelvin phase points, solid RGBA and relevant form/processing tags encoded under namespaced IDs and covered by `StarterMaterialsTest`. |
| `src/main/java/gregapi/data/MT.java` (`Bronze` 8610, `clloymachine`, `.uumAloy(0, Cu, 3*U, Sn, 1*U)`, `.heat(Cu...)`) | starter Bronze material | `KEEP_LOGIC` / `TRANSLATE_MODEL` | T012: exact 3:1 Copper/Tin composition, Copper phase points, color and non-ore form capability preserved in immutable core data. |
| `src/main/java/gregapi/data/OP.java` (`ore`, `crushed`, `dust`, `dustSmall`, `dustTiny`, `ingot`, `nugget`) | starter material forms | `TRANSLATE_MODEL` | T013: stable snake-case `MaterialFormId` values and explicit capability requirements replace static OreDictionary prefixes; quantities follow in T014. |
| `src/main/java/gregapi/oredict/OreDictPrefix.java` (`mCondition`, `setCondition`, `isGeneratingItem`, `canGenerateItem`) | material/form validity | `KEEP_LOGIC` / `TRANSLATE_MODEL` | T013: preserve tag-driven form eligibility as immutable `MaterialForm.supports`; forced/blacklist and platform registration behavior remain outside the starter model. |
| `src/main/java/gregapi/data/CS.java` (`U = 648648000` and fractional constants) | exact material quantity scale | `KEEP_LOGIC` | T014: exact integer scale retained in `MaterialAmount`; checked immutable arithmetic replaces unchecked mutable operations. |
| `src/main/java/gregapi/oredict/OreDictPrefix.java` (`mAmount`, `setMaterialStats`) and starter `OP` amount declarations | material-per-form quantities | `KEEP_LOGIC` / `TRANSLATE_MODEL` | T014: dust `U`, small `U/4`, tiny/nugget `U/9`, ingot `U`, crushed `9*U/8`, and unspecified ore amount are modeled explicitly. |
| `src/main/java/gregapi/oredict/OreDictMaterialStack.java` (`mMaterial`, `mAmount`, `div`/`divup`/`mul`, `addToList`) | immutable material and form stacks | `TRANSLATE_MODEL` / `INTENTIONAL_CHANGE` | T014/D006: exact concrete values reject negatives, overflow and rounding; future recipe wildcards require a separate matcher type. |
| `src/main/java/gregapi/oredict/OreDictManager.java` (`registerOre_`, prefix+material name assembly, `sName2StackMap`) and `OreDictPrefix`/`OreDictMaterial.mRegisteredItems` | Minecraft registration identity adapter | `REWRITE_PLATFORM` | T020/D007: replace mutable Forge OreDictionary registration and camel-case concatenation with one deterministic NeoForge `DeferredRegister` boundary and stable `gt6modern:<material>_<form>` IDs. Actual starter Items begin in T021. |
| `src/main/java/gregapi/item/ItemBase.java`, `gregapi.data.OP` starter prefix declarations and `OreDictPrefix.canGenerateItem` | starter material-form Items | `KEEP_LOGIC` / `REWRITE_PLATFORM` | T021: register the 26 core-approved starter variants as modern plain Items; preserve prefix/material eligibility and English prefix naming, but replace metadata multiplexing and legacy runtime localization with one registry ID and standard translation key per Item. |
| `src/main/java/gregapi/block/prefixblock/PrefixBlock.java` (`getPickBlock`, `getDrops`, `harvestBlock`) and `gregtech.blocks.stone.BlockVanillaOresA`/`BlockRockOres` | starter ore Blocks | `REWRITE_PLATFORM` / `INTENTIONAL_CHANGE` | T022/D008: Iron, Copper and Tin ore variants become same-ID modern Blocks + BlockItems with explosion-safe self-drop; legacy host-rock metadata, raw-ore/fortune drops and worldgen wait for their missing domain models. |
| `src/main/java/gregapi/block/BlockBaseMeta.java` | block platform layer | `REWRITE_PLATFORM` | Do not mechanically port. |
| `src/main/java/gregapi/item/ItemBase.java` | item platform layer | `REWRITE_PLATFORM` | Preserve observable behavior through modern item implementation. |
| `src/main/java/gregapi/render/IIconContainer.java` | rendering | `REWRITE_PLATFORM` | Old rendering abstraction is obsolete for target architecture. |
| `src/main/java/gregapi/render/TextureSet.java` | material texture semantics | `TRANSLATE_MODEL` | Preserve useful texture-selection semantics if needed; not old renderer. |
| `gregapi.oredict.OreDictManager` (`registerOre_`, `getOres`, `sName2StackMap`) and `OreDictPrefix.mRegisteredItems` | modern material/form tags and recipe identity adapter | `KEEP_LOGIC` / `REWRITE_PLATFORM` | T023/D009: use generated `c:<form_family>/<material>` Item tags for interchangeability and resolve current membership to immutable core `MaterialFormVariant`; unrelated inputs return no identity and ambiguous inputs fail closed. |
| `gregapi.render.TextureSet`, `gregapi.render.IIconContainer` and prefix/material-generated resource identity | standard generated client/data resources | `REWRITE_PLATFORM` / `INTENTIONAL_CHANGE` | T024/D010: generate standard 1.21.1 models, blockstates, loot, tags and language catalogs from the starter registration plan; temporary models reference vanilla textures and copy no legacy art. |
| legacy TileEntity machinery | BlockEntity + core state machine | `REWRITE_PLATFORM` | Machine rules may move to `core`; lifecycle remains platform code. |
| legacy `GregTech.lang` localization mechanism | localization migration tooling | `TRANSLATE_MODEL` / `REWRITE_PLATFORM` | T025/D011: parse Forge `S:key=value` entries, normalize the optional `.name` alias, apply an explicit reviewed mapping and emit modern JSON plus an exhaustive deterministic report; runtime remains independent and uses standard resource packs. |
| `src/main/java/gregapi/lang/LanguageHandler.java` (`add`, `set`, `translate`) | localization catalog and client resolution | `TRANSLATE_MODEL` / `REWRITE_PLATFORM` | T005: preserve stable-key/fallback intent; replace runtime English injection and `.name` probing with static JSON and normal client fallback. |
| `src/main/java/gregapi/GT_API.java` (`GregTech.lang` setup around lines 705–716) | localization resource loading | `REWRITE_PLATFORM` | T005: optional client config file is not a runtime dependency; modern resource packs own loading/reload. |
| `src/main/java/gregapi/data/LH.java` key constants | future reviewed key mapping | `TRANSLATE_MODEL` | T005 inspected representative `gt.lang.*` keys; do not copy them wholesale before T025 mapping/import reports. |
| TeamNED `gregtech6-chinese-translation` `lang/oredict/zh_cn.lang` | optional external `zh_cn` resource-pack migration source | `TRANSLATE_MODEL` / `INTENTIONAL_CHANGE` | T025/D011: pin `v6.14.21` / `f2cd5fbe52edb14f8e0bc9abc0d8cf21c95a80f8` and exact SHA-256; its CC BY-NC-SA 4.0 output is not bundled in the LGPL base mod. The reviewed starter mapping imports 25 legacy names when the user supplies that file. |
| `src/main/java/gregapi/data/RM.java` (`Crusher`) and `gregapi.recipes.Recipe` / `RecipeMap` | first processing recipe value | `KEEP_LOGIC` / `TRANSLATE_MODEL` | T030/D012: immutable core `ProcessingRecipe` preserves stable map/recipe identity, item input/output, positive duration and 16 KU/t constraint while excluding Minecraft types and unneeded universal fields. |
| `src/main/java/gregapi/recipes/handlers/RecipeMapHandlerCrushing.java` and `gregtech/loaders/c/Loader_Recipes_Handlers.java` (`RM.Crusher.add(new RecipeMapHandlerCrushing())`) | Crusher starter semantics | `KEEP_LOGIC` / `TRANSLATE_MODEL` | T030–T034/D016: selected as first processor; three standard-ore recipes preserve 2x guaranteed output, 16 process power and the tool-quality duration formula. |
| `src/main/java/gregapi/recipes/Recipe.java` (`RecipeMap.findRecipeInternal`, `mRecipeItemMap`, `isRecipeInputEqual`) | processing recipe matching/index | `KEEP_LOGIC` / `INTENTIONAL_CHANGE` | T031/D013: retain map-scoped indexed lookup, amount and process-power checks; replace concrete-stack/hash iteration order with stable material/form keys and recipe-ID ordering. |
| `gregapi.oredict.OreDictManager` (`getStack_`, `getStackArray`) and `gregapi.util.ST` stack/count helpers | Minecraft recipe ingredient/output adapter | `KEEP_LOGIC` / `REWRITE_PLATFORM` | T032/D014: live common-tag membership converts `ItemStack` to counted core identity; canonical registered Items convert core outputs back with strict count/stack-limit validation. |
| `src/main/java/gregapi/recipes/Recipe.java` (`RecipeMap.mRecipeList`, `reInit`) and config-adjusted mutable recipe loading | data-driven processing recipe reload | `KEEP_LOGIC` / `REWRITE_PLATFORM` | T033/D015: standard server data resources plus Mojang Codec replace mutable startup registration/config; reload decodes and indexes the complete set transactionally. |
| `src/main/java/gregapi/recipes/handlers/RecipeMapHandlerCrushing.java` (`OP.crushed` → `OP.dust` → `OP.gem` fallback, duration formula, `mEUt=16`), `gregtech/GT6_Main.java` (Iron crushed disable), and starter `MT` tool qualities | first Crusher recipe data | `KEEP_LOGIC` / `TRANSLATE_MODEL` | T034/D016: Copper/Tin ore → 2 crushed at 128 ticks; Iron ore → 2 dust at 384 ticks; all 16 KU/t. Exact per-recipe provenance is in `STARTER_RECIPES.md`. |
| `gregapi/tileentity/machines/MultiTileEntityBasicMachine.java` (`checkRecipe`, `doActive`, `mProgress`, `mMaxProgress`, `mOutputItems`, `mOutputBlocked`) | pure processing lifecycle | `KEEP_LOGIC` / `TRANSLATE_MODEL` | T040/D017: consume-on-start ownership, persisted progress, buffered deterministic output, full-progress blockage and one-shot completion become a Minecraft-free state machine and validated semantic snapshot. |
| `gregtech/loaders/b/Loader_MultiTileEntities.java` (`Crusher`, ID 20021, tier-one kinetic material, hardness/resistance 7, `RM.Crusher`, `TD.Energy.KU`) and `MultiTileEntityBasicMachine.onTick2` | first machine world shell | `KEEP_LOGIC` / `REWRITE_PLATFORM` | T041/D018 established `gt6modern:kinetic_crusher`; T042/T043 added storage/processing and T053/D025 replaces its temporary harness with rear-sided KU. |
| `MultiTileEntityBasicMachine` (`getDefaultInventory`, `ACCESSIBLE_INPUTS`, `ACCESSIBLE_OUTPUTS`, `canOutput`, `checkRecipe`) and Crusher `NBT_INV_SIDE_IN`/`OUT` | first machine item storage | `KEEP_LOGIC` / `REWRITE_PLATFORM` | T042/D019: one input plus one output slot, top insert-only and bottom extract-only NeoForge capabilities, semantic input snapshots and preflighted non-interleaved storage transitions replace legacy `IInventory` mutation. |
| `gregtech/loaders/b/Loader_MultiTileEntities.java` (Crusher ID 20021: `RM.Crusher`, `TD.Energy.KU`, `NBT_PARALLEL=4`, rear energy) and `MultiTileEntityBasicMachine` (`doActive`, `checkRecipe`) | first end-to-end Crusher processor | `KEEP_LOGIC` / `INTENTIONAL_CHANGE` | T043/D020 established input-to-output with a fixed harness; T053/D025 removes that production harness, adds rear 16..64 KU packets and exact 16 KU recipe consumption. Single-process and incomplete alternation parity remain explicit. |
| `gregapi/tileentity/machines/MultiTileEntityBasicMachine.java` (`readFromNBT2`, `writeToNBT2`, `mProgress`, `mMaxProgress`, `mOutputItems`, `openGUI`) and `gregapi/gui/ContainerCommonBasicMachine` / `ContainerClientBasicMachine` | machine persistence, menu and progress presentation | `KEEP_LOGIC` / `REWRITE_PLATFORM` / `INTENTIONAL_CHANGE` | T044/D021: versioned semantic NBT preserves inventory, active progress and buffered outputs; one registered server menu exposes input/output and three read-only progress values to all viewers. Raw legacy keys, generic recipe-map slot layout, custom legacy texture and short progress-bar packet are replaced by NeoForge 1.21.1 lifecycle/container APIs and a vanilla built-in texture. |
| `gregapi/fluid/FluidTankGT.java` (`fill`, `drain`, `remove`, `readFromNBT`, `writeToNBT`), `gregapi/data/CS.java` (`STEAM_PER_WATER`) and `gregapi/data/FL.java` (`Water`, `Steam`) | first semantic fluid/tank boundary | `KEEP_LOGIC` / `TRANSLATE_MODEL` / `REWRITE_PLATFORM` | T050/D022: pure-core stable fluid IDs, exact long mB/L amounts, bounded single-fluid storage and schema-v1 snapshot map to vanilla water plus registered NeoForge steam through `IFluidHandler`; raw 1.7.10 NBT and registry identity are replaced. |
| `gregtech/tileentity/energy/converters/MultiTileEntityEngineSteam.java` (`STEAM_PER_WATER`, `onTick2`, rear `getFluidTankFillable2`, NBT) and `Loader_MultiTileEntities.java` (Bronze Steam Engine ID 1302) | first steam-powered machine behavior | `KEEP_LOGIC` / `TRANSLATE_MODEL` / `REWRITE_PLATFORM` / `INTENTIONAL_CHANGE` | T051/D023: a pure-core Bronze engine plus directional server BlockEntity converts each complete 200 L steam batch at 50% into 50 stored KU, accounts 50 loss and 1 L discarded condensate, accepts steam only at the rear and persists semantic state. KU emission waits for T053; full-buffer overpressure/vent behavior is replaced by a safe no-consumption pause. |
| `gregapi/data/TD.java` (`Energy`, `ALL_*`), `gregapi/tileentity/energy/ITileEntityEnergy.java`, `MultiTileEntityBasicMachine.doInject`/`doWork`/`doActive`, and selected converter/loader symbols | GT6 energy/physics vocabulary and invariants | `KEEP_LOGIC` / `TRANSLATE_MODEL` / `REWRITE_PLATFORM` | T052/D024: `ENERGY_MODEL.md` keeps Steam, KU, RU, HU and EU distinct; separates family, signed size, packet count and world side; pins Crusher's 16/32/64 KU window and explicit loss rules; rejects a universal FE simplification. |
| `TD.Energy.KU`, `ITileEntityEnergy.Util.emitEnergyToSide`, `MultiTileEntityBasicMachine.doInject`, Crusher ID 20021 and Bronze Steam Engine ID 1302 | first KU family and world transfer | `KEEP_LOGIC` / `TRANSLATE_MODEL` / `REWRITE_PLATFORM` / `INTENTIONAL_CHANGE` | T053/D025: signed whole-packet core model, bounded 16/32/64 Crusher buffer, custom sided capability, front engine output, rear Crusher input, explicit rejected-output loss and schema migrations replace the fixed harness. Overcharge damage, exact buffer clearing and completion-phase gating remain deferred differences. |
| `gregapi/data/FL.java` (`DistW`), `gregapi/data/MT.java` (`DistWater`, `Cu`, `Sn`, `Bronze`), `Loader_Fluids` and `Loader_Recipes_Alloys` molten names | Phase 6 fluid catalog | `KEEP_LOGIC` / `TRANSLATE_MODEL` / `REWRITE_PLATFORM` | T060/D026: four stable snake-case fluid IDs retain inspected legacy aliases, phase, temperatures, colors and semantic classifications; NeoForge registrations, buckets and generated tags replace legacy runtime fluid creation. |
| `MultiTileEntityEngineSteam.getFluidTankFillable2`, `getFluidTankDrainable2`, `onTick2` side emission and `FluidTankGT` persistence/transfer | multi-tank engine lifecycle and sided condensate transfer | `KEEP_LOGIC` / `TRANSLATE_MODEL` / `REWRITE_PLATFORM` / `INTENTIONAL_CHANGE` | T061/D028: rear fill-only steam and four-side distilled output preserve direction; schema-3 semantic tanks and rollback-capable bounded transfer replace raw NBT and temporary-stack emission. A 1,000 mB persisted output buffer replaces immediate trash except on overflow. |
| `Loader_Recipes_Alloys.run` / two-input `mix`, `RM.Mixer`, `Recipe.addRecipe1`, and Mixer ID 20181 RU registration | first fluid-only processing recipe and reload index | `KEEP_LOGIC` / `TRANSLATE_MODEL` / `REWRITE_PLATFORM` | T062/D029: exact selector 2, 3 Cu + 1 Sn → 4 Bronze, 4 ticks and 16 RU/t become an immutable core recipe plus strict JSON/datagen/transactional reload. Machine execution waits for a real RU subsystem. |
| `MultiTileEntityBasicMachine.readFromNBT2` / `writeToNBT2`, `MultiTileEntityEngineSteam.readFromNBT2` / `writeToNBT2`, and `TileEntityBase04MultiTileEntities` NBT lifecycle | modern schema migration hooks | `TRANSLATE_MODEL` / `REWRITE_PLATFORM` / `INTENTIONAL_CHANGE` | T070/D030: semantic recovery remains, but modern state advances through explicit adjacent hooks and rejects gaps/future schemas. Only GT6 Modern schemas migrate; raw 1.7.10 worlds are not accepted. |
| `TileEntityBase04MultiTileEntities.writeItemNBT2` and explicit overrides such as `MultiTileEntityMassStorage.writeItemNBT2` | ItemStack-owned persistent state | `TRANSLATE_MODEL` / `REWRITE_PLATFORM` / `DROP_PENDING` | T071/D031: modern Data Components are reserved for genuine ItemStack-owned state. All 33 current items are explicitly stateless/custom-component-free; machine world state remains BlockEntity-owned. |

## Required format for new entries

Add one row per meaningful legacy class/symbol or cohesive group:

| Legacy path/symbol | Modern subsystem | Classification | Status / notes |
|---|---|---:|---|

For important migrations, include:
- legacy invariant;
- target type/path;
- test that proves behavior;
- source revision and applicable license;
- decision ID if intentionally changed.
