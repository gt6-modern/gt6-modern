## Task
B04 — PressureValve2000 isolated source preparation, not runtime delivery.

Product parent: `54f817fe345a84f873f389bc284489c994d07bc4`.
Coordination main: `585cce4f840ea044690267b199ae36d8334005f6`, CLAIMS blob
`7dcaa37cdbe0c157b1c16651ccde92cac9b1628c`. The fixed remote CLAIMS tail was
read before edits. This family's seven new files are part of the reserved21-path
fluid-cover source window, in a separate normal sparse worktree. No shared file,
active Retriever tree, generated file, asset, registration or remote was changed.
Pinned legacy HEAD was verified as `3703e40308c8c030763fd6297dea8b210d2a77b1`.

## Changed
Seven new files: pure PressureValveCoverProfile, its test and source TSV;
unregistered PressureValveCoverCraftingRecipeProvider, its test and recipe TSV;
this report. Core expresses identity, placement, timing, destination priority and
raw thermal magnitude. NeoForge expresses the existing source-crafting schema.

## Legacy references
All paths below are under pinned `src/main/java/`:
- `gregapi/cover/covers/CoverPressureValve.java:44–63`: placement, connection,
  post-tick, full-only transfer/exhaust and fluid-derived temperature.
- `gregapi/util/UT.java:2983–3010`: temperature magnitude and actual heat/frost
  entity protection predicates.
- `gregtech/items/MultiItemTechnological.java:176,178`: exact2000 and recipe.
- `gregapi/util/CR.java:163–164`: DEF_REV excludes MIR.
- `gregtech/items/tools/machine/GT_Tool_Wrench.java:59` and
  `GT_Tool_Screwdriver.java:70–71`: crafting tool damage800/400.
- `gregapi/cover/covers/AbstractCoverAttachment.java:34–42`: inherited host tool
  forwarding; no valve mode or screwdriver/soft-hammer settings.
- `gregapi/tileentity/base/TileEntityBase06Covers.java:145–151`: crowbar10000.
Modern `SourceCraftingRecipe` and `ToolCraftingStateAdapter` provide actual
copy-only tool remainders: crafting wrench800 and screwdriver400, not crowbar cost.

## Behavior preserved
Only a single-tank fluid pipe can accept2000; an adjacent fluid pipe is rejected
both on placement and connection. Post-tick runs only server-side, not stopped,
on a fluid pipe and with host-local age strictly greater than2. The source
actively disconnects the covered side before its full-tank check. Full tanks
first attempt an existing adjacent tank. A refusing tank does not trigger gas
exhaust. Only no-tank, gas and collision-free surroundings select exhaust.
Fluid temperature, not pipe-wall temperature, drives magnitude: above320 heat,
below260 frost, multiplier2, minimum1 and cap10. The pure magnitude helper is
not a damage consumer.

Recipe TCT/wPd: two Brass screws, one Brass curved plate and one Brass plate,
one wrench and one screwdriver, output one exact2000. DEF_REV is not mirrored.
Actual component-aware forms and existing source tool bindings are used; no tags
or fake materials are generated. Provider is deliberately unregistered.

## Intentional differences
None introduced. These unconsumed contracts do not change current gameplay.

## Validation
- `git diff --cached --check`: static whitespace/scope check before commit.
- Four profile and four recipe JUnit methods authored: eight total, NOT_RUN.
- Tests cover literal source rows/catalog, exact host/tank/neighbor truth table,
  server/stopped/local-age gates, all destination combinations, thermal boundaries,
  real recipe serializer, wrong/missing forms/materials/tools, mirror rejection,
  copy-only paid-tool remainder and isolated one-file provider output.
- Compile, focused/full JUnit, Gradle test/build, datagen, native/lifecycle/ABC,
  client and formal validation: NOT_RUN. Retriever retains sole JVM ownership.
  No test count here implies execution or acceptance.

## Documentation updated
This report only. LEGACY_MAPPING.md, DECISIONS.md and PARITY_MATRIX.md unchanged.

## Risks / TODO
Runtime remains OPEN: actual loaded/current single-tank ownership and disconnection,
transactional move/refusal/short accept, no-loss/full-only checks, no forced chunk
loads, gas classification, fluid temperature, vent sound/trashing, radius box
(-2,-2,-2) to (+3,+3,+3), living/alive checks, exact Blaze heat immunity,
fire-resistance/full heat hazmat, full frost hazmat and TFC damage multiplier.
Server authority, cover control, persistence/paid removal and unload/restart tests
need an explicitly registered integration window. No synthetic generic action is
provided. Component catalog availability is not natural manufacturing: Brass
parts, tools and acquisition remain OPEN. Rendering/assets are not part of this
source-only window.

## Next task
Explicitly scoped B04 PressureValve runtime integration after source review and
serial validation handoff; not implemented here.
