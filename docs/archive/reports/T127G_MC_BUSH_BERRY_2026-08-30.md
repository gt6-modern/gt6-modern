# T127G-MC-BUSH-BERRY integration evidence

Date: 2026-08-30
Legacy pin: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`

## Scope

This batch closes only deferred ledger item `mc-bush-berry` on the existing
`gt6modern:bush` identity. It does not change tree/sapling growth, tree taps,
resin or syrup, vegetation distribution, bush side-facing/support geometry,
other crops, materials, or translations.

## Exact legacy evidence

- `Loader_Worldgen.java` L633 registers `plant.bush`, enabled by default, with
  amount 1 and probability 4.
- `Loader_MultiTileEntities.java` L2030 registers Berry Bush MTE 32759.
- `CS.java` L1581-L1590 gives `BushesGT` one clean-install default entry:
  `Items.string`. No optional-mod berry identities are introduced here.
- `WorldgenBushes.java` L66 selects the berry and L71-L94 passes stage `3` to
  every generated core and side cell. Modern worldgen therefore writes the
  mature blockstate explicitly; ordinary BlockItem placement retains stage 0.
- `MultiTileEntityBush.java` L60-L76 persists `mStage` and byte `mGrowth`.
  L126-L139 assigns clean-install ground speed 1 and, only on the server at
  `SERVER_TIME % 128 == 0`, advances immature bushes by byte overflow: 256
  increments per stage. Exposed sky grows once, rain adds one more pass, and a
  covered bush grows only at light strictly greater than 9. Ground bushes use
  the legacy `pos+2` rain/light sample; rain is global weather gated only by
  precipitation height, without a separate biome-precipitation exclusion.
- `MultiTileEntityBush.java` L165-L180 makes client activation predictive,
  rejects stage `<3`, gives `1+rng(2)` of the configured berry, and resets
  `mStage=0` without resetting `mGrowth`. The berry-valid branch precedes the
  held-stack configuration branch, so mature picking accepts both held items
  and an empty hand. The modern adapter preserves that gate.

## Modern translation and safety

- Pure core `BushGrowthState` owns the Minecraft-free stage/progress, growth
  environment and atomic harvest decision. The immature path never evaluates
  its RNG supplier; a first mature transition makes a repeated transition
  produce zero output.
- NeoForge `BushBlockEntity` owns the sub-stage counter and ticks only on the
  logical server. The visible stage remains a four-value blockstate and both
  are saved; malformed NBT is ignored atomically.
- `BushBlock` changes the state before a subsequent interaction can harvest.
  It offers the 1-2 String stack to the player's inventory and drops any
  remainder at the clicked side, preserving the legacy no-loss intent without
  creating a second reward path.
- No player-visible text was added, so the stable translation catalogs are
  intentionally unchanged.

## Explicit remainder

The legacy side cells copied berry/speed from a facing core and removed
themselves when support disappeared (`MultiTileEntityBush.java` L110-L124).
That is the separately deferred bush multi-tile side-geometry domain. The
existing modern body-only core/side placement stays unchanged apart from its
explicit mature stage.

## Verification

- Focused core and NeoForge JUnit: `BushGrowthStateTest`,
  `BushBlockEntityTest`, and `BushWorldgenStateTest` pass.
- NeoForge GameTest: all 55 required tests pass, including immature held-hand
  no-op, mature held/empty-hand harvest, full-inventory remainder, mature
  block-only destruction, real BlockItem immature placement, production
  feature mature placement, and forced chunk save/unload/reload persistence.
- Full `gradlew test` and a separate `gradlew build` pass.
- Datagen runs twice; the second run reports `written: 0`. The tracked bush
  blockstate contains exactly `age=0`, `age=1`, `age=2`, and `age=3`, all
  resolving to the existing model.
- Deferred-ledger generation runs twice with identical SHA-256
  `ee296a54b3a1dd62c0794a0cc4e7114acbdade1a22429ccfc5bd4fb56d6e2efe` and
  totals `MIGRATED_NOW=31`, `DEFERRED-MACHINE=6`.
