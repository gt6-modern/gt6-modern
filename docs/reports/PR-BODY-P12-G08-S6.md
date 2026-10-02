# P12-G08 S6 — GAP-3 + GAP-4: the entity slice (arrows + prefix falling block)

Branch: `agent/captain/p12-g08-s2-bee-close` (rolling, S2-S5 precede this slice)
Ruling: D164 item 4 — **D-1 full fidelity**: three custom EntityTypes with client
renderers, material damage and NBT restoration semantics intact.

## Delivered

### GAP-3 — the GT arrow family (legacy EntityArrow_Material / EntityArrow_Potion / Behavior_Arrow)

- **core** `org.gt6modern.core.entity.Gt6ArrowSpecs` — the legacy-fidelity data:
  specs WOODEN (speed 1.00x, precision 6.0, base damage 2.0), PLASTIC (1.50x),
  POTION (base damage 0.5, breaks on impact); the material-damage round-up
  formula `ceil(v * (base + max(0, quality - 1)))` (legacy L178); the crit bonus
  bound `nextInt((int)(d/2 + 2))` (L180); fire damage `(burning?5:0) + 4*fireAspect`
  (L184); falling-block damage `min(i*2, 40)`; the potion quartet record and the
  `nextInt(100) < chance` application roll; lifetimes (arrow 3000, falling 600);
  `TFC_DAMAGE_MULTIPLIER = 80`.
- **neoforge entities** (`org.gt6modern.neoforge.entity`):
  - `MaterialArrowEntity extends AbstractArrow` — the payload rides the vanilla
    `pickupItemStack` machinery (the `item` NBT key, returned verbatim on
    pickup), reproducing legacy `mArrow` + `onCollideWithPlayer` recovery.
    `doPostHurtEffects` applies the legacy fire formula from the payload's Fire
    Aspect. `tick` discards at the legacy 3000-tick lifetime.
  - `PotionArrowEntity extends MaterialArrowEntity` — the legacy quartet array
    (`mPotions` int[] NBT), the chance roll on entity hit, breaks on impact
    (`onHitBlock` + `discard`), never recovered whole.
  - `PrefixBlockFallingEntity extends FallingBlockEntity` (GAP-4) — vanilla
    landing already restores the carried state and `TileEntityData`; fall
    damage tuned via `setHurtsEntities(160, 3200)` so the vanilla
    `min(i * perDistance, max)` equals `80 * min(i * 2, 40)`; the over-600-tick
    payload drop is reproduced by discarding one tick early with a drop.
- **launch entries**: `Gt6ArrowItem extends ArrowItem implements ProjectileItem`
  x3 (`wooden_arrow`, `plastic_arrow`, `potion_arrow`). The vanilla
  `ProjectileDispenseBehavior` DEFAULT config (power 1.1, uncertainty 6.0) is
  exactly the legacy `speed * 1.10F` + precision 6.0, registered via
  `DispenserBlock.registerProjectileBehavior` on common setup. Dispensed
  arrows are pickup-allowed (legacy `canBePickedUp = 1`).
- `Gt6ArrowMeleeHandler` — the left-click poke (AttackEntityEvent): Fire Aspect
  ignition + one arrow consumed outside creative.
- Client renderers: both arrows reuse the vanilla arrow quad geometry/texture;
  the falling block uses `FallingBlockRenderer`.
- item-state audit: +3 STATELESS_STANDALONE declarations; lang +6 keys
  (canonical 15126 -> 15132).

### GAP-4 — the prefix falling block entity

Covered above (`PrefixBlockFallingEntity`, the GAP-3/4 shared slice entity).

## Verification (FNOS, eclipse-temurin:21-jdk docker, gradle-home persistent)

- `:core:test` — all green, including the 13 Gt6ArrowSpecsTest formulas
  (one expectation fixed: the crit bound uses int truncation, `(int)(1/2 + 2) = 2`).
- `:neoforge:test` — 977 tests, 1 failure: `VisualFamiliesManifestTest`, the
  same known-red as S5 (environmental, documented in the S5 report).
- `:neoforge:runData` — green; lang diff exactly the six S6 keys, coverage
  manifest 15132 canonical keys with empty missing/extra.
- `:neoforge:runGameTest` — the four new ProjectileGameTests pass
  (payload NBT round-trip, pickup recovery, launch-type binding, falling-block
  placement); 16 failures = the issue #325 known-red set (S4 reported 16, D164
  notes 16-then-15 instability).

## Deviations (all recorded, none block S7/S8)

1. **Per-material arrows**: the legacy arrow catalog (`arrowGtWood:Bronze`, ...)
   needs the material tool-quality table; the modern `Material` record has no
   `toolQuality` field. The S6 slice ships three standalone arrows and keeps
   the quality channel in `materialDamage(speed, baseDamage, toolQuality)`;
   the per-material catalog wiring lands with the S5 S5b/S8 UnavailableRef
   repayment (same table).
2. **Melee enchantment simulation**: legacy `applyBullshitA/B` (Sharpness/
   Smite/Bane-of-Arthropods style extra damage on the poke) is not ported; the
   poke applies Fire Aspect + consumes the arrow. The vanilla punch still
   resolves on top.
3. **Potion ids**: the quartet uses modern MobEffect registry ids; the legacy
   1.7-era numeric ids are not migrated. The potion payload table (which
   arrows carry which effects) lands in S8 with the potion-arrow launcher.
4. **Falling-block visual**: legacy rendered the falling entity as gravel
   (`func_145805_f` disguise); the modern entity renders its true state via
   `FallingBlockRenderer`. D-1's semantics gate (material damage + NBT
   restoration) is unaffected.
5. **Looting arrows**: the legacy FakePlayer kill path (Looting enchantment on
   the arrow) is superseded by the modern mechanism already shipped in S5
   (`Gt6MobDropHandler` reads Looting from the killing weapon).
6. **600-tick drop timing**: implemented as discard-at-599-with-drop (the
   vanilla silent discard at 600 leaves no hook); observable behaviour matches
   legacy (payload drops, entity dies).

## Tests

- `core/src/test/java/org/gt6modern/core/entity/Gt6ArrowSpecsTest.java` (13)
- `neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ArrowItemsTest.java` (2)
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ProjectileGameTests.java` (4)
- audit count update: STATELESS_STANDALONE 616 -> 619.
