# B04 — Vent1022 source preparation (2026-10-13)

## Task

B04 storage, transport and automation: independent Vent source-only preparation,
under the existing owner. Fixed modern parent:
`54f817fe345a84f873f389bc284489c994d07bc4`.
Remote claim read at `585cce4f840ea044690267b199ae36d8334005f6`,
`CLAIMS.md` blob `7dcaa37cdbe0c157b1c16651ccde92cac9b1628c`:
2026-10-13 21:32 UTC+8 fluid-cover window, exactly these seven new Vent paths.

## Changed

- Pure core `VentCoverProfile`, source-pinned six-phase TSV and authored tests.
- Unregistered `VentCoverCraftingRecipeProvider`, recipe TSV and authored codec,
  matching, material-component, remainder and isolated-output tests.
- This report. No existing/shared source, resources, locale, registries or generated
  output changed. No runtime hook, world consumer or provider registration.

Core owns identity, ticking/fluid eligibility, signed global phase, stopped/server
collection gates, native-dimension fluid selection and the two-attempt fill contract.
NeoForge preparation owns the real existing source-crafting serializer and form
component ingredients. World inspection, capability access and installed-cover
integration belong to a later explicitly registered platform consumer.

## Legacy references

All paths below are under pinned `GregTech6/gregtech6`
`3703e40308c8c030763fd6297dea8b210d2a77b1`, inspected read-only:

- `src/main/java/gregapi/cover/covers/CoverVent.java:40-84`:
  placement41, pre-tick44-65, native dimensions48-50, custom biome branches52-62,
  tooltip/physical/render requirements68-84.
- `src/main/java/gregapi/util/WD.java:399-400`: collectable air requires no collision,
  no liquid and no Galacticraft world provider; it is not simply `isAir`.
- `src/main/java/gregapi/data/CS.java:677`: covered face then ANY (`6`).
- `src/main/java/gregapi/data/FL.java:828`: stop on first strictly positive actual
  acceptance; do not supplement a partial positive fill through another side.
- `src/main/java/gregapi/data/FL.java:64-66`: native air identities.
- `src/main/java/gregtech/items/MultiItemTechnological.java:81,93,161`:
  existing1022 identity, informational fake recipe, and the actual shaped recipe.
- `src/main/java/gregapi/data/ANY.java:119`: Iron group is exactly Fe, WroughtIron,
  IronCast, IronCompressed, PigIron, MeteoricIron, Meteorite, Enori, Steel,
  Knightmetal and MeteoricSteel. Test fixture pins all eleven modern mappings.
- `src/main/java/gregapi/cover/covers/AbstractCoverAttachment.java:42`:
  inherited host tool forwarding, no Vent screwdriver mode or soft-hammer setting.
- `src/main/java/gregapi/tileentity/base/TileEntityBase06Covers.java:145-151`:
  successful crowbar removal returns work10000 and the paid cover.

## Behavior preserved

- Exact existing `cover_vent` and `standalone_multi_item_technological_1022`.
- Placement needs both ticking and a fluid handler, not a fluid-pipe-only rule.
- Server pre-tick, not stopped, global signed `%360 == 30+60*side` for physical
  faces0..5. Negative global values are not floor-mod normalized.
- Each collection offers256000mB environmental gas. Overworld/Nether/End select
  actual catalog fluids `air`, `netherair`, `enderair`; none is a fake fluid.
- Covered face then ANY; no six-face iteration and no partial-fill top-up.
- Recipe `RRR/RXR/RRR`: eight independently matching ANY.Iron sticks and one
  ANY.Iron rotor, fresh fixed count1 output, no mirror flag and no tools.
- Existing `RuleMaterialProfiles.members("Iron")` and `CompleteContentCatalog`
  resolve supported real form carriers with exact material components. No tag,
  elemental-iron-only approximation or all-metal substitution is introduced.

## Intentional differences

None declared as completed gameplay parity. Custom dimensions return unresolved
in this preparatory profile rather than pretending that their environment has been
implemented. The legacy biome priority (space rejects, then End, then Nether,
otherwise normal air) and Galacticraft exclusion remain explicit OPEN consumers.

## Validation

Execution status: **NOT_RUN** for compilation, focused/core/platform tests,
`./gradlew test`, `./gradlew build`, datagen, native GameTests, physical client,
independent multiplayer and restart. Retriever holds the sole JVM lane. No JVM,
Gradle or generator was started, and no generated resources were materialized.
Authored tests are specifications, not passing evidence. Source/API inspection,
exact changed-file count and `git diff --check` are the only preparation checks.
No publish or merge was performed.

## Documentation updated

Only this report. `LEGACY_MAPPING.md`, `DECISIONS.md`, `PARITY_MATRIX.md` and
all shared coordination documents are unchanged. Classification for later owner
integration: pure cover rules KEEP_LOGIC/TRANSLATE_MODEL; world, capability,
render and installed-cover interfaces REWRITE_PLATFORM.

## Risks / TODO

- Runtime is OPEN, including real pre-tick dispatch, source-side and unsided
  capability/policy interaction, stopped control, six faces and actual tank/pipe hosts.
- Environmental predicates, loaded-only world access, custom dimensions/biomes,
  optional Galacticraft integration, connector opacity/render and textures are OPEN.
- Inherited host tool forwarding, paid crowbar removal, persistence, unload/reload,
  packet/render lifecycle and real multiplayer remain unimplemented here.
- Provider remains unregistered. Tests must actually decode the source recipe and
  real ingredients before registration. Existing catalog support is not proof of
  natural stick/rotor manufacturing or survival acquisition; B02 production OPEN.
- B04 and this gameplay stage remain incomplete. This preparation changes no
  package closure or acceptance verdict.

## Next task

Owner review of these seven paths, then separately reserved Vent platform integration
and source-bound execution after the serial JVM handoff. Do not begin it here.


## Later finite runtime candidate (2026-10-13)

The seven preparation-only paths were cherry-picked without copying the old
whole tree onto Retriever baseline `0ce9d8d521f1a923331e2702debf049f6d2cc57a`.
The separately registered runtime window is documented in
[B04-VENT-COVER-RUNTIME-STAGE-2026-10-13.md](B04-VENT-COVER-RUNTIME-STAGE-2026-10-13.md).
The source-crafting provider remains unregistered, and the natural B02
stick/rotor manufacturing chain remains OPEN. This note does not retroactively
upgrade the preparation's NOT_RUN evidence.
