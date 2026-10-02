# PR Record — P12-G08 S4 addendum (GAP-7): vanilla chest injection + dungeon chest replacement

Same rolling branch `agent/captain/p12-g08-s2-bee-close`; this section records the
S4 slice on top of the S2 bee close-out and the S3 dungeon-loot tables/loot bags
(see those sections below).

## Scope

- **GAP-7** (D-4 = keep the chest-replacement semantics): legacy
  `ChestGenHooksChestReplacer` + `Loader_Loot.java` L410-L552 — GT6 injected 130
  loot entries into 9 vanilla chest categories and replaced 8 of the vanilla
  structure chest blocks with the GT6 dungeon-loot MTE chest (`NBT_TRAPPED = T`,
  `gt.dungeonloot` category, 5 XP orbs on first open via
  `MultiTileEntityChest.generateDungeonLoot()`); `GT6_Main.java` L411-L423
  (`IncreaseDungeonLoot`) adds per-category roll-count boosts.

## Data decode (pinned legacy `3703e403`)

- **130 injection entries** across 10 vanilla categories: bonusChest 5,
  dungeonChest 26, mineshaftCorridor 20, pyramidDesertyChest 6,
  pyramidJungleChest 10, pyramidJungleDispenser 3, strongholdCorridor 7,
  strongholdCrossing 17, strongholdLibrary 11, villageBlacksmith 25.
- **110 resolvable** (63 FORM + 39 MODERN standalone + 8 VANILLA) + **20
  UNAVAILABLE** (11 `coin_*` MTE coin piles wired in S8 + 9 ThaumCraft
  `Paper_Magic_Research` books), all guarded, none removed (D-6 ruling).
- **10 roll boosts** (`GT6_Main` L413-L422 min/max deltas), folded into the
  modern roll counts.
- Extraction tools: `tools/inject_extract.py` (TSV), `tools/inject_map.py`
  (MAT_ALIAS ke→trinium / nq→naquadah, BAG mapping, MatchBox→5003),
  `tools/il_mapping.json`, `tools/standalone_dump.tsv` (1306 registry paths).

## Core (pure data)

- `core/.../loot/Gt6VanillaChestLoot.java` — `Injection` / `RollBoost` records,
  `VANILLA_TABLES` (10 category → vanilla loot table id), `REPLACED` (8 chest
  categories; bonus chest + jungle dispenser are inject-only), `injections()`,
  `boosts()`, and `resolvable(Injection)` consulting the **same**
  `CompleteContentCatalog.supports()` guard as S3.
- 7 core tests: per-category counts, 130/110/11/9 guard statistics,
  weight/count-band positivity, table mapping lock, replacement-set lock,
  boost deltas, dungeon pool shape.

## NeoForge (platform)

- **Injection half**: `Gt6ChestInjectionModifier` — a GlobalLootModifier
  (registered codec `chest_injection`, JSON `neoforge:loot_table_id`
  condition per category). 10 per-category modifier JSONs + the 11-entry
  `global_loot_modifiers.json` aggregate. Rolls 1-2 picks from the category
  pool (weight-threshold pick, count band, `resolvable()` filter at roll time).
- **Replacement half**: `DungeonChestBlock` (`extends ChestBlock`),
  `DungeonChestBlockEntity` (`extends ChestBlockEntity`, carries a pending loot
  table, `unpackLootTable` adds the 5 XP orbs `5 + 2·d5` on first open),
  `Gt6ChestReplacement` — a `RightClickBlock` listener that swaps an
  **unopened** vanilla `Blocks.CHEST` whose loot table maps to one of the 8
  replaced categories for the GT6 dungeon chest, preserving FACING and
  carrying over the loot table + seed (vanilla then cancels that click; the
  next open rolls vanilla content + GLM injection merged).
- Registration: `Gt6Blocks.DUNGEON_CHEST`, `Gt6BlockEntities.DUNGEON_CHEST`,
  `Gt6Items.DUNGEON_CHEST_ITEM`, `Gt6Loot` codec, `Gt6ChestReplacement.bootstrap()`.
- Static assets: loot table `blocks/dungeon_chest.json` (drops itself),
  24-variant blockstate over `minecraft:block/chest`, item model over
  `minecraft:item/chest`.
- `Gt6ItemStateAudit`: the stateless dungeon-chest BlockItem declared
  (STATELESS_BLOCK).

## Verification (FNOS temurin:21-jdk container, rounds 1-12)

- `:core:test` green (1436 tests).
- `:neoforge:test`: 977 tests, 1 failure — `VisualFamiliesManifestTest`, the
  pre-existing main-line red baseline (same single red as S2/S3).
- `:neoforge:runData` green; the generated lang adds
  `block.gt6modern.dungeon_chest` (en+zh), coverage 15125 → **15126**.
- The item-state audit tripwire fired once during test-executor bring-up and
  was resolved by declaring the new BlockItem (audit count 176 → 177).

## Deviations (explicit, legacy fidelity)

1. **Trapped-chest redstone signal dropped**: `ChestBlock.getOpenCount` is
   package-private in 1.21.1, so the dungeon chest cannot mirror the legacy
   `NBT_TRAPPED = T` redstone output without an accessor hack; revisit in S8.
2. **Replacement moment**: legacy replaces at world-gen; the modern port
   replaces at first open (RightClickBlock) because the loot table of an
   unopened vanilla chest is only discoverable then. Opened chests are left
   alone, as in legacy.
3. **Roll boost folding**: legacy `IncreaseDungeonLoot` re-rolls the whole
   category pool; the modern GLM rolls 1-2 picks from the GT6 injection pool
   with the legacy min/max deltas folded into the roll counts.
4. **Guarded-out of JSON (still in core data)**: the 11 coin piles (S8 wires
   the coin lane, incl. TE 32700) and the 9 ThaumCraft research papers.

## S4 commits

- `ea7bb5e8b` feat(loot): data-catalog the vanilla-chest injection pools, the chest-injection global loot modifier and the dungeon chest replacement (GAP-7, D-4)
- `dd1e80972` chore: remove the stray probe file accidentally committed with S4
- `8ec0db118` fix(loot): regenerate the injection catalog with list trailing commas fixed, camelCase category keys and standalone item paths
- `97c1278c5` fix(loot): call the regenerated injection body methods by their camelCase names
- `5fcd63cff` fix(loot): import the LootRef record types used by the injection data
- `bcf3ccf63` fix(loot): align with 1.21.1 loot-table ResourceKey APIs, LootItemCondition import and static pick signature
- `eeb3d120a` fix(loot): align guard-test name matching with generated legacy names, resolve ChestType import and ResourceKey location lookup
- `9d472cbd0` fix(block): use the 1.21.1 two-arg ChestBlock constructor (chest type now lives in the blockstate)
- `6b73f8a86` fix(audit): declare the stateless dungeon-chest BlockItem in the item-state audit (GAP-7)
- `7c177eedc` test(audit): account for the dungeon-chest BlockItem in the STATELESS_BLOCK declaration count
- `c8449468b` feat(loot): translate the dungeon loot chest block name (GAP-7, 15126 keys)
