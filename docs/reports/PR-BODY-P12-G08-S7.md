# P12-G08 S7 — GAP-9 + GAP-11: the DungeonGT skeleton and the key-lock half

Branch: `agent/captain/p12-g08-s2-bee-close` (rolling, S2-S6 precede this slice)
Rulings: D166 (D-3 skeleton first: layout + corridors + entrance + barracks +
Storage/FarmCrop/Workshop; D-5 KEYS_CHEAP five-material keys + NBT lock rides
this slice) and D164 item 4 (**D-1 full fidelity** where the modern registry
allows).

## Delivered

### GAP-9 — the DungeonGT skeleton (legacy `WorldgenDungeonGT` + `DungeonChunk*`)

- **core** `org.gt6modern.core.worldgen.dungeon.DungeonLayout` — the pure-data
  port of the legacy layout pipeline (L137-295): size formula
  `2 + min + nextInt(1 + max - min)` per axis, the two important rooms
  (Barracks k=-1, Entrance k=-2) forced inside the ring, room seeding
  (`nextInt(roomChance) == 0` until ≥ 2 rooms), corridor spines drawn towards
  the centre, and both pruning passes (straight-through skip, connection ≤ 1
  delete, diagonal ≥ 7 delete, ==5 pattern delete, corner-hole delete). Room
  bytes: `ROOM=1, BARRACKS=-1, ENTRANCE=-2, CORRIDOR=-128`.
- **core** `DungeonKeyPlan` — the KEYS_CHEAP key plan: five consecutive
  decreasing key ids (`firstKeyId = 1 + max(nextInt(1e6), nanoTime)`, legacy
  L170-171), the shelf-slot roll `next(28)`, display names `Key #N`.
- **neoforge** `DungeonPalette` — the block-mapping context (level, random,
  origin, the random dungeon colour 0-15): bricks/tiles/redstoned/cobble/
  colored(concrete by colour)/air/lamp/glowglass helpers with the legacy
  flag-2 writes.
- **neoforge** `DungeonRoomPlacers` — pillar, roomEmpty (16x16 shell with
  2x3 doorways per connected neighbour), corridor (6x6 centre hall + arms +
  corner lamps), doorPiston (+X arm carries the sticky-piston circuit;
  mirrored arms get the decorative subset), barracks (quadrant carpets, beds,
  crafting tables), storage (shelf stacks), farmCrop (water + farmland + wheat),
  workshop (furnaces, anvil, grinding corner).
- **neoforge** `Gt6DungeonFeature` — the `Feature<NoneFeatureConfiguration>`:
  runs the legacy generation order (positive rooms first — connectionCount == 1
  dead ends roll Storage — then corridors, Entrance, Barracks), wraps the
  chunk random exactly like legacy L256 (`new Random(nextLong())`), and binds
  the key plan (below). Registered as `gt6modern:dungeon_gt` +
  placed feature + overworld biome modifier (`underground_structures` step).

### GAP-11 — the key-lock half (D-5; legacy MTE 3010 + `Behavior_Key`)

- **neoforge** `DungeonSafeBlock / DungeonSafeBlockEntity` (chest chain): the
  BE carries the legacy `gt.key` NBT field. Lock semantics: a blank safe binds
  the first key used on it, a bound safe only answers its own id, a zero id
  never binds. Open flow is gated — a bound safe refuses keyless and
  wrong-key use; the matching key opens (bind-on-first-use preserved).
- **neoforge** `DungeonKeyItem / DungeonKeyItems` — the five KEYS_CHEAP keys
  (`brass`, `bronze`, `iron`, `lead`, `tin`), the binding id in the
  namespaced `gt.key` custom data, the legacy `Behavior_Key` tooltip
  (`Can open certain regular Locks` + `Key ID: N` / `*BLANK*`).
- **key stocking** (`Gt6DungeonFeature.bindSafes`, legacy Barracks L113-154):
  the four barracks safes bind `keyIDs[0/1/3/4]`; each matching key stack
  (`Key #N`, its KEYS_CHEAP material) is hidden at slot `next(28)` in the
  loot container in front of the safe; the slot ≥ 14 cobble wall hint is
  reproduced.
- registration: `dungeon_safe` block + BE + BlockItem, five key items,
  `dungeon_gt` feature; item-state audit +5 ITEM_OWNED (the keys) +1
  STATELESS_BLOCK (the safe BlockItem); lang +6 keys
  (canonical 15132 -> 15138); the audit test count updated.

## Verification (FNOS, eclipse-temurin:21-jdk docker, gradle-home persistent)

- `:core:test` — all green (the 10 DungeonLayout/DungeonKeyPlan tests: size
  formula, exactly one Barracks/Entrance inside the ring, ≥ 2 rooms, flood-fill
  connectivity, post-prune corridors join ≥ 2 rooms, consecutive decreasing
  key ids, KEYS_CHEAP materials, 28 slots, `Key #N`).
- `:neoforge:test` — BUILD SUCCESSFUL, 979 tests (the earlier
  `VisualFamiliesManifestTest` red was environmental: the recreated container
  had no generated resources and no node; both resolved by runData + nodejs).
- `:neoforge:runData` — green; lang diff exactly the six S7 keys, plus the
  universal-recipe generator drift on the branch (committed as regeneration).
- `:neoforge:runGameTest` — the four new DungeonGameTests pass (gt.key NBT
  round trip through `saveWithFullMetadata`/`loadWithComponents`, blank-safe
  bind + own-id-only + zero-never-binds, key custom-data carry/rebind/blank,
  all five KEYS_CHEAP materials registered); 15 failures = the issue #325
  known-red set, none new.

## Deviations (all recorded, none block S8)

1. **Shelf 7110 → vanilla chest**: the legacy key carrier in front of each
   barracks safe is the GT Shelf (MTE 7110); the modern slice uses a vanilla
   chest. The shelf's `gt.dungeonloot.front` loot pools are S8 (loot-table
   integration per D166).
2. **Piston-door circuit**: only the +X arm carries the full legacy circuit
   (pistons + wire + lamp + colour); the mirrored arms get the decorative
   subset. The four hand-rolled legacy rotations collapse to one parametric
   arm.
3. **Key cloning**: the legacy `Behavior_Key` clone path (`canCloneKey`) is
   not granted on dungeon safes — a worldgen-placed lock has no owner to
   authorize a clone, and cloning would defeat the lock. Blank keys still
   mint-and-bind on a blank lock (legacy L53-57 verbatim).
4. **Palette stand-ins**: the legacy BlockStones primary/secondary metatype
   families collapse to the vanilla stone-brick family; glowglass → sea
   lantern; lamp → redstone lamp + redstone-block load-bearing; coloured
   accents → concrete in the dungeon colour.
5. **Key #3 unused in S7**: legacy mints five keys; the room consuming
   `keyIDs[2]` (mGeneratedKeys[2]) arrives in S8 — the id is minted and
   carried, matching legacy consecutivity.
6. **Dead-end room roll**: dead ends roll Storage only in the S7 scope; the
   remaining room kinds (MiningBedrock/LibraryNormal/FarmMobs/FarmFish/
   Portals) are S8 per D166.
7. **Storage room contents**: the legacy room places crates/tanks only (no
   safes — an earlier draft's two safes were removed per D-1); its loot is
   S8 integration.

## Tests

- `core/src/test/java/org/gt6modern/core/worldgen/dungeon/DungeonLayoutTest.java` (10)
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/DungeonGameTests.java` (4)
- audit count updates: ITEM_OWNED +5, STATELESS_BLOCK 177 -> 178 (test expression).
