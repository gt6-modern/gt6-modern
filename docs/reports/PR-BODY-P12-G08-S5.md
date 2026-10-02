# PR Record — P12-G08 S5 addendum (GAP-5 + GAP-11 drop half): mob-drop overrides

Same rolling branch `agent/captain/p12-g08-s2-bee-close`; this section records the
S5 slice on top of S2/S3/S4 (see those sections below).

## Scope

- **GAP-5**: legacy `gregtech/entities/Override_Drops.handleDrops` (pinned
  `3703e403`) — the per-entity extra drop rolls (loot bags, matches, mud,
  tusks/hooves/horns, the rare `UT.Code.select` tables) and the drop
  sanitising post pass.
- **GAP-11 drop half**: the legacy `MOBS_DROP_*` behaviour switches — lead
  replacement, meat-variant cuts, wooden/stone tool collapse, named-mob name
  tag — legacy defaults all `true`, kept fixed (not configurable) in the port.

## Data decode

- Roll semantics decoded from legacy: `nextInt(n) == 0` idiom →
  `(denominator n, chance 1)`; percent rolls `nextInt(100) <= 25 + looting*5`
  → `(denominator 100, chance 25, lootingChance 5)`; `UT.Code.select(...)` is
  a **uniform** pick over all its arguments (verified in
  `gregapi/util/UT.java` L1458-L1477), so rare tables decode as equally
  weighted option lists.
- The rare `tRandomNumber == 0` tables (`max(36, 144 - looting*3)`) collapse
  to a fixed 1/36 (no-looting denominator) — explicit deviation.
- Modern item audit: matches (5000), mud (12300), pomeraisins + the four
  raisins (101/61/71/64/67), both loot bags (13000/13001), hoglin tusk
  (12401), cow hoof/horn (12501/12601), guide/matdict books (32765/32002),
  raisin cookie (2003), milk bottle (1100), ham/bacon/rib/rib-eye
  (1100/1112/1200/1210), scrap meat (1998) all resolve; `rockGt` (no modern
  form), GT arrows, the loot bottle, the chocolate raisin cookie and the
  crimson stick stay as `UnavailableRef` (D-6).

## Core (pure data)

- `core/.../loot/Gt6MobDrops.java` — `DropRule(target, rolls, denominator,
  chance, lootingChance, playerKillOnly, noPlayerKillOnly, options, minCount,
  maxCount, legacyLine)`; `resolvable(DropRule)` consulting the same
  `supports()` guard; the post-processing tables (`toolToStick`,
  `ironSteelToLead`, `porkVariants`, `beefVariants`, `scrapMeat`).
- 28 rules over 11 vanilla targets: zombified_piglin 6, zombie 8,
  zombie_villager 2 (books), spider 2, skeleton 1 (8-slot milk/arrow select),
  witch 2 (player kill + rare roll), hoglin/zoglin tusks (2× looting-scaled
  percent), rabbit carrot, cow/mooshroom hooves+horns.
- 9 core tests: per-target counts, positive chance/count-band invariants,
  28/22/8 guard statistics, the 1/50 bag rolls, the hoglin/zoglin
  looting-scaled rolls, the three rare select tables, the cow/mooshroom
  symmetry, the guarded witch bottle, the post-processing tables.

## NeoForge (platform)

- `Gt6MobDropHandler` — a game-bus `LivingDropsEvent` listener: resolves the
  vanilla entity type to a rule target, rolls the extra drops (uniform option
  pick, guarded refs vanish from that attempt), then runs the post pass over
  the existing drop stacks: wooden/stone tools → sticks (non-player kills),
  iron/wrought-iron/steel plate/ingot/chunk/nugget → lead (same form, via the
  `material_id` component), porkchop → ham/bacon and beef → rib/rib-eye
  (1/3 keep, bacon scales with the stack), raw/cooked meat may leave scrap
  meat, and named mobs drop their name tag.
- The 1.21.1 drop event no longer carries a looting level; the handler reads
  the Looting enchantment off the killing weapon
  (`DataComponents.ENCHANTMENTS` → `ItemEnchantments.getLevel`).

## Verification (FNOS temurin:21-jdk container, rounds 1-7)

- `:core:test` green (1446 tests, +9 mob-drop tests + 1 S4 test).
- `:neoforge:test`: 977 tests, 1 failure — `VisualFamiliesManifestTest`, the
  pre-existing main-line red baseline (same single red as S2/S3/S4).
- Follow-up to S4: the generated `lang/coverage/zh_cn.json` manifest had been
  left at 15125 (only the lang JSONs were pulled back); the refreshed
  manifest now records 15126 canonical keys with empty missing/extra lists.

## Deviations (explicit, legacy fidelity)

1. **Targets restricted to vanilla entities**: the GT6 special zombies
   (ZombieFarmer/Miner/Soldier), the TF/MoC/Aether animal branches and the
   horse-family AMOUNT-mode rolls stay deferred to the entity slice (S6).
2. **Rare tables at a fixed 1/36**: legacy scaled the denominator with
   Looting; the modern rare rolls do not scale (they are separate from the
   per-attempt looting-scaled rolls, which do scale).
3. **Beheading head-drops not ported**: the legacy
   `DamageSourceCombat.mBeheadingDamage` has no modern counterpart yet.
4. **MOBS_DROP_* switches fixed true**, not configurable.
5. **Fish → cooked-fish smelting swap dropped**; the meat post pass keeps the
   pork/beef cuts, scrap meat and the vanilla meat list for intestines only.

## S5 commits

- `111563d09` feat(loot): data-catalog the vanilla mob-drop override rolls and the living-drops handler (GAP-5/11 drop half)
- `82e107f40` fix(loot): pin the multi-option drop pools to the LootRef element type
- `013a66606` fix(loot): collapse the drop-rule options to LootRef varargs and restore the resolvableRef guard
- `dc3f13494` fix(loot): correct the mob-drop test expectations and the handler imports (core MOD_ID, registration Gt6DataComponents, EnchantmentHelper looting)
- `34ee44aac` fix(loot): read the looting level off the killing weapon and use the record accessor for the material path
- `93d2630aa` test(loot): index the raisins select at the red-raisins slot
- `025b090fa` data(lang): refresh the zh_cn coverage manifest for the dungeon-chest key (15126 canonical keys, S4 follow-up)
