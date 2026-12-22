# T127G Potassium Nitrate no-deep completion

## Scope

This batch registers the single clean-install runtime material
`gt6modern:potassium_nitrate` and activates the adjacent Granite-hosted
`granite_kno3` stone-layer definition. It does not import the closed/unmerged
stone-site batch, add an optional-mod carrier, or create a nitrate stone-layer
block.

## Pinned legacy evidence

- `gregapi/data/MT.java` L1148: legacy id 8205, `Potassium Nitrate`,
  `SET_FINE`, RGBA 230/230/230/255, aliases Saltpeter/Nitrate/Salpeter,
  `K + N + O3`, priority 2 and `heat(607)`.
- `gregtech/loaders/b/Loader_Worldgen.java` L367/L369/L371: exact global order
  sulfur, KNO3, lignite; each is Granite-hosted on a clean install and calls
  `setNoDeep()`.
- `gregapi/worldgen/StoneLayer.java` L131 and
  `gregtech/worldgen/WorldgenStoneLayers.java` L75-L78/L193-L196: the initial
  seven-slot window substitutes every no-deep layer unconditionally; rolling
  candidates substitute only below Y 24.

## Modern boundary

- Pure core owns the immutable material and ordered layer definition.
- The existing NeoForge stone-layer feature consumes the unchanged no-deep
  sentinel oracle and existing Granite/deepslate-Granite host blocks.
- The material exposes only `ORE_FORMS`, `DUST_FORMS`, `DECOMPOSABLE` and
  `MORTAR_GRINDABLE`. No flammable, brittle or electrolyser tag/API is added.
- The T127A material catalog already retains legacy aliases and factory text;
  this batch does not invent a second runtime alias or priority system.
- The current static renderer has no `SET_FINE` family, so it follows the
  established extension policy: METALLIC placeholder shape with the exact core
  RGBA tint.

## Ledger

Stable id `sl-nodeep-potassium-nitrate` moves from `DEFERRED-MATERIAL` to
`MIGRATED_NOW`. The 219-row ruling totals become 31 migrated and 46
material-deferred; all other categories are unchanged.

## Validation evidence

Validation ran on the isolated remote image
`local/gt6-modern-builder:java21` with a task-unique container, checkout and
Gradle cache:

- Focused core material/layer tests and focused NeoForge
  registration/resource tests passed after generation.
- `./gradlew test --rerun-tasks --no-daemon --console=plain` passed 1,005 tests:
  core 439, localization 3, migration 54 and NeoForge 509, with zero failures.
- `./gradlew build --rerun-tasks --no-daemon --console=plain` passed all 48
  tasks. The produced NeoForge JAR SHA-256 is
  `b04cff09578acbf95d90f2d2209ce2ee0e5ddb6e7787c5966d01e14376401556`.
- Two successful `:neoforge:runData` calls completed; the second reported
  `written: 0`. The generated-resource tree SHA-256 stayed
  `593371b4027a9093883254ae006bd9c765170b0cb12509d7d1bd52dd119c7422`
  before and after that second call.
- Two local adjudication-ledger generations both produced SHA-256
  `c6f7dbcf1f61f9a63239ddd3380d5c742035990b6b2e967ce699ca9d5aca642e`
  and the same 219-row totals (31 migrated / 46 material-deferred).
- `verifyLegacyInventory` passed digest
  `fa221400106b964e14cd3ebf1371bff63c93fe80070a4289231af3b734232d63`;
  generated reviewed content verified at digest
  `b6c64a7bd8b12899e437427df601c85033e24e45b9361a08495bd2621eb69c6f`.

No dedicated-server world audit, headless client, or optional MIN/UB mod-stack
run was performed. The clean-install Granite path and no-deep boundaries are
covered by focused unit/registration/resource tests; optional legacy hosts and
their nitrate target remain intentionally outside this batch.
