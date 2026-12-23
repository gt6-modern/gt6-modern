# P12-G08 S8 addendum (GAP-10 + GAP-12, GAP-9/11 closure): DungeonGT room pools, coin piles, loot integration

Same rolling branch `agent/captain/p12-g08-s2-bee-close`; this section records the
S8 slice on top of S2-S7 (see those sections below).

## Scope

D166: the remaining DungeonGT rooms (MiningBedrock/LibraryNormal/FarmMobs/
FarmFish + PortalNether/End), the coin-pile TE 32700 lane (GAP-12), the loot
integration for the dungeon room containers, and the three-way corridor
safes. The mod-dependent rooms (Mystcraft/Thaumcraft libraries,
Twilight/Aether/Myst portals) have no modern counterpart and stay out of the
pools.

## Delivered

- **core `DungeonRoomCatalog`** (GAP-10) — the legacy L85-103 normal-room and
  dead-end pools without the mod rooms, the legacy draw-with-removal
  selection, the once-per-dungeon tag guards (legacy TAG_* semantics:
  everything repeatable except Workshop/Storage) and the `ROOM_EMPTY`
  fallback when a pool exhausts.
- **core `DungeonLootTables`** — the nine legacy ChestGenHooks categories
  mapped to their vanilla loot tables (`strongholdLibrary` ->
  `minecraft:chests/stronghold_library` etc.); room loot chests carry the
  vanilla table and ride the S3 `gt6modern:chest_injection_*` global loot
  modifiers for the GT6 pool.
- **core `DungeonCoinPlan`** (GAP-12 data) — the legacy coin material pool
  (Cu x3, Ag x2, Au x2, Pt; L195) and the sixteen-cell pile roll with the
  guaranteed cell (`DungeonData.coins` L169-173).
- **neoforge placers** — farmFish (colour-walled water pool, glowtus plants,
  corner bonus-loot chests), libraryNormal (slab seats, shelf loot chests,
  coin piles), miningBedrock (barred pit, raw-ore mound; representative),
  farmMobs (central pillar, buffer chests; representative), portalNether
  (netherrack/glowstone floor, wart ceiling, soul-sand rows, lit nether
  portal, portal-kit chest), portalEnd (end-stone floor, purpur colonnade,
  the active 2x2 end portal with its eight frames).
- **corridor3 unused arms** (legacy Corridor3) — a three-way crossing's
  fourth arm rolls: loot chest + crafting station, nothing, or the breakable
  cobble wall hiding a key-locked safe. The safe mirrors the legacy key
  expression verbatim: `mGeneratedKeys[2]` is never written anywhere in
  legacy, so key #3 is never consumed (dead code) and the corridor safe
  answers the matching barracks key.
- **`ToolCoinBlockEntity.stockPile`** (GAP-12 wiring, S4 repayment) — the
  dungeon places coin piles with pre-rolled per-cell counts, bypassing the
  one-cell-at-a-time `initialize` path; blank engraving, pool-selected
  material.
- The feature's S7 hardcoded room roll is replaced by the catalog picker.

## Verification (FNOS, eclipse-temurin:21-jdk docker, fresh container)

- `:core:test` + `:neoforge:test` — BUILD SUCCESSFUL, 1477 tests including
  the nine new DungeonRoomCatalogTest cases (pool order, tag guards,
  exhausted-pool fallback, draw coverage, loot mapping, coin pool weights,
  pile-roll invariants across 200 seeds).
- `:neoforge:runGameTest` — the four DungeonGameTests still pass; 15
  failures = the issue #325 known-red set (same family set as the S7 run;
  the solar-EU entry and the solid-cover chunk-dirty entry swap within the
  documented 16-then-15 instability band). None new.

## Deviations (all recorded)

1. **Mod rooms excluded**: Mystcraft/Thaumcraft libraries and
   Twilight/Aether/Myst portals drop out of the pools; the pools keep the
   legacy order otherwise.
2. **MiningBedrock representative**: the pump/drain MTEs (8408/8410/32104/
   32712/32713) and the live `WorldgenOresBedrock.generateVein` call have no
   standalone modern hook; the room keeps the barred pit and the raw-ore
   mound with vanilla raw-block stand-ins.
3. **FarmMobs representative**: the GT item-pipe network (25377/6009 lanes)
   and the machine spawner are omitted; the buffer inventories survive as
   chests with the same item pools.
4. **LibraryNormal trim**: the Hexorium pots, drink cups and the rare ZPM
   stand-in are omitted; shelves become loot chests, coins and slabs stay.
5. **Fish traps**: the HaC fish-trap lane (guarded by a mod-presence check
   in legacy) is omitted.
6. **Key #3 dead code preserved**: legacy never writes `mGeneratedKeys[2]`,
   so the corridor3 safes answer the barracks keys; key #3 stays minted and
   unconsumed, exactly like legacy.
7. **Room loot chests are vanilla chests** (loot table + S3 injection) —
   the S4 dungeon-chest block with its XP shower stays on the chest-
   replacement lane only.

## Tests

- `core/src/test/java/org/gt6modern/core/worldgen/dungeon/DungeonRoomCatalogTest.java` (9)

## S8 commits

- `909ed9dfc` feat(dungeon): S8 lane — room catalog pools, remaining rooms, coin piles, loot integration, corridor3 safes
- `1eb96014f` fix(dungeon): RandomGenerator lives in java.util.random
- (plus the List-import and test-expectation fixes on the same lane)
