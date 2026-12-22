# PR Record — P12-G08 S3 addendum (GAP-6 + GAP-8): dungeon loot tables and loot bags

Same rolling branch `agent/captain/p12-g08-s2-bee-close`; this section records the
S3 slice on top of the S2 bee close-out (see the S2 section below).

## Scope

- **GAP-6**: the eight GT6-owned loot tables (`gt.flawless`, `gt.gems`, `gt.misc`,
  `gt.saplings`, `gt.seeds`, `gt.books`, `gt.matdicts`, `gt.bottles`) ported from the
  legacy `ChestGenHooks` registrations (pinned `3703e403`) into a typed core catalog.
- **GAP-8**: the four loot bags (legacy `MultiItemRandomTools` L583-L586 +
  `Behavior_Drop_Loot`): Bagged Sapling → gt.saplings, Seed Pouch → gt.seeds,
  Gem Pouch → gt.flawless+gt.gems+gt.gems, Loot Pouch → gt.misc.

## Ruling applied (D-6, DECISIONS D164)

PHASE_13 external-mod entries stay **in the data** (`ExternalModRef`, 105 seeds +
external saplings) and not-yet-ported entries stay as `UnavailableRef` (17 manual
books, Dynamite, Porcelain Cup hard, Med Heal, 12 potions, Bottle Empty, material
mcg, material diamond_pink). `Gt6LootTables.resolvable()` guards them identically at
roll time, in the datagen emission, and in the test harness — load/roll-time skip,
never removed from the catalog.

## Core (pure data + roller)

- `core/.../loot/Gt6LootTables.java` — sealed `LootRef` (Vanilla/Modern/FormMaterial/
  ExternalMod/Unavailable), 8 tables, per-entry weight/count-band/legacy-line,
  `resolvable()` consulting `CompleteContentCatalog.supports()`.
- `core/.../loot/LootRoller.java` — pure weighted pick (legacy `getOneItem`
  semantics) + count band; `rollBag` = one roll per mapped table in legacy order.
- 12 core tests: table shapes, entry counts, guarded-set sizes, 200k fixed-seed
  determinism with ±5% band statistics, gem-bag 3-roll order.

## NeoForge (platform)

- `LootBagItem` — use-on drops one roll per mapped table at the clicked face,
  consumes the bag, WOOL_BREAK sound, creative-safe (`hasInfiniteMaterials`).
- `LootRefResolver` — ref → ItemStack (vanilla/gt6modern/form items with
  `gt6modern:material_id` component); null for guarded refs.
- `Gt6Items` — the four `standalone_multi_item_random_tools_1300x` map to
  `LootBagItem` with the legacy table lists.
- `Gt6DungeonLootProvider` — datagen emits the 8 tables as `minecraft:chest` JSON
  (uniform 8-24 rolls) gated on the **same** `resolvable()` guard as the roller.

## Verification (FNOS temurin:21-jdk container, rounds 3-11)

- `:core:test` green (1429 tests).
- `:neoforge:test`: 972 tests, 1 failure — `VisualFamiliesManifestTest`, the
  pre-existing main-line red baseline (same single red as S2).
- `:neoforge:runData` green; the 8 generated
  `data/gt6modern/loot_table/gt/*.json` are committed, and the regenerated lang
  adds `item.gt6modern.loot_bag.tooltip` (en+zh), coverage 15124 → **15125**.

## Deviations (explicit, legacy fidelity)

1. **glowtus seeds**: 16 legacy colors collapse to the single modern glowtus item,
   weights aggregated to 144 (identical to the legacy total).
2. **gt.matdicts**: legacy registered one material-dictionary book per material;
   the modern port has 2 static dictionary books (32002/32003). Entries preserved
   as `UnavailableRef` pending per-material book content.
3. **Guarded-out of JSON (still in core data)**: topaz gem/flawed/chipped and
   diamond_pink flawless lack those form variants in the modern catalog
   (`supports()` = false); the 105 PHASE_13 external seeds and 17 manual books
   likewise stay data-only.
4. **Resolution sanity floor** set to ≥150 (actual resolvable set = 185; every one
   resolves non-null against the live registry).

## S3 commits

- `f607aa49c` feat(loot): data-catalog the eight GT6 loot tables and the pure weighted roller (GAP-6 core, D-6 guards)
- `37a8a013e` feat(loot): wire the four loot bags onto the roller and datagen the eight dungeon loot tables (GAP-6/8 platform)
- `bab12edd4` feat(loot): translate the loot bag use-behavior tooltip (GAP-8)
- `25ab3a6d2` fix(loot): read RANDOM_SMALL_GEM_ORE from the factory-argument expressions and complete the glowtus color set
- `40c8f8aee` fix(loot): restore the MaterialCatalog import for the small-gem-ore scan
- `8969cf1e6` + `d7a10baae` fix(loot): bridge RandomSource to RandomGenerator / package fix
- `689ceb430` data(loot): commit the generated eight dungeon loot tables and the loot-bag tooltip (15125 keys)
- `6a4be82ba` fix(loot): gate emitted chest entries on the same resolvable guard as the roller and right-size the resolution sanity floor
- `6cbdb00a2` data(loot): regenerate flawless and gems with the diamond_pink and topaz form variants correctly guarded
