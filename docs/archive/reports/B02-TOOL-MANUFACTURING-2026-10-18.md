# B02 early hardhammer manufacturing stage

Status: implementation candidate; focused tests, datagen and targeted native acceptance PASS. B02 remains ACTIVE.

## Playable chain and boundaries

The candidate adds two source-backed native recipes: `gt6modern:b02/stone_hardhammer`
(six material-tagged Stone rocks plus a vanilla wooden stick, mirrored source shape)
and `gt6modern:b02/iron_hammer_head` (six canonical iron ingots with a real hardhammer,
unmirrored source shape). The Stone hardhammer carries version1 tool state, Stone
primary material, Wood secondary material, 1600 maximum durability and zero initial
wear/energy. Each head craft pays the existing 400 tool wear. The resulting Iron
hammer head is consumed by the existing B01 Prospector recipe.

The initially proposed Iron hardhammer shapeless recipe was removed during independent
static review: its Iron head + vanilla stick inputs collide with the intentional,
user-approved B01 recipe in D148. D148 and the B01 provider remain unchanged. Iron
hardhammer assembly remains deferred from this PR. The Owner has now approved an
explicit result-selection feature that preserves both recipes’ materials and costs;
that separate B02 stage must be registered and implemented before adding the recipe. No alternative ingredient is invented.
No generated Iron hardhammer crafting recipe is part of this stage.

## Source contracts

Pinned GT6 commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

- `gregtech/loaders/a/Loader_Tools.java:279–285`: ANY.Stone rock bootstrap, mirrored
  `XX /XXS/XX ` hardhammer pattern. This stage implements Stone and ordinary Wood only.
- `Loader_Tools.java:327,422,514–574`: Iron-eligible hardhammer head, six ingots and
  paid hardhammer; no direct full-hardhammer shaped recipe is registered on line327.
- `gregapi/data/MT.java:1631`: Stone tool durability16; `MultiItemTool.java:182`
  multiplies material durability by100, and the hardhammer inherits multiplier1.
- `gregtech/items/tools/early/GT_Tool_HardHammer.java:70`: container crafting wear400.
- `gregapi/recipes/AdvancedCraftingTool.java:64–108`: ToolHeads display registration
  and material-aware shapeless assembly. `RM.java:125,176` and
  `Loader_Recipes_Hints.java:46` identify crafting-table/pickaxe display entries, not
  a verified dedicated machine route. Shapeless assembly conflicts with D148 for
  this finite Iron/Wood combination and is not emitted in this stage.

Existing compressor/dense-plate and rolling/extrusion definitions and registration
remain in place. This stage does not close advanced parts, other material/tool
variants, basic-machine UI/sides, powered forming reachability or whole B02 acceptance.

## Acceptance implementation and execution

The candidate tests cover provider output/provenance/durability and deterministic
second generation; pinned source eligibility/patterns; real surface-rock collection;
actual crafting-table input consumption and repeat-click protection; existing safe
shift-click no-op behavior; ordinary RecipeManager selection of the B01 Prospector;
actual inventory serialization followed by a second paid head transaction; a real
anvil hammer operation; and broken-tool rejection without ingredient consumption.

`git diff --check`: PASS. Production and test compilation PASS. Focused tests:
`B02ToolManufacturingRecipeProviderTest` 1/1 and
`B02ToolManufacturingSourceParityTest` 2/2 PASS, zero failures/errors/skips.
The focused invocation used the verified Gradle9.2.1/JDK21 managed launcher,
`--no-daemon --max-workers=1 --no-parallel -Dorg.gradle.jvmargs=-Xmx1g`.

Official `:neoforge:runData` ran twice successfully. Full generated-tree SHA256
manifests establish exactly two new recipe resources and zero pre-existing resource
changes/deletions on run1; 61 ignored datagen cache records were initialized.
Run2 changed zero bytes across the full tree, including those cache records; the
native generator reported `written: 0`.

Generated recipe SHA256:
- `iron_hammer_head.json`: `954235bf9ed45950288d392e73239aa7d33c5e65bb9c2e4a898604d8929ef24f`
- `stone_hardhammer.json`: `792689c0d099d27204f4614f551bd6f7c38e7180d7b44c0d478274f25db2eea0`

Runs completed 2026-10-18 at11:33–11:35 UTC against base
`e09112988e7cc8a321130df5a5fc85b36f5d8c85` plus this candidate. The runtime logger's
local timestamps are six hours behind UTC. Targeted native gameplay/lifecycle tests subsequently passed2/2 on2026-10-18
12:36–12:38 UTC, using the existing acceptance server and official `/test run`
commands. Each result has an official lime glass marker and exact native structure
metadata before/after observation. The server saved all dimensions and exited0.

Executed methods:
- `collectedrocksmanufacturerealhammersthroughpaidheadcraft`
- `restoredinventorycraftssecondheadandoperatesrealanvil`

The first method also uses the actually manufactured Prospector on real Stone,
requiring server CONSUME, initial damage0/max256, then exactly10 wear and one retained
Prospector. This is the real-produced B01 consumer evidence, not a seeded hammer head.
The second reconstructs player inventory and makes another paid head, then performs
a real anvil operation and rejects broken-tool crafting.

Native source binding: local commit `932bad8ef21e26a9dbd3a526dba1e41cc030511f`
(tree `f86f301f68beede27d5ef661250955403d9001b3`, identical to first remote head
`851fea29bd118bf0a303b640633efe53fff8590f`) plus the Prospector-use extension patch
SHA256 `be37bf425a6446324ae748523bd8e02937f286cecb4f44b3ba52f340327f2620`.
Manufacturing-class SHA256:
`38f730384fc253991b5e6bd4f15756afb60b475e2f1c7afb97c9d7607d257050`;
lifecycle-class SHA256:
`f701f2d74cb96b7553bd9b543ad2491e7c4c5c257ce52fb7c02b406c5da40498`.
The report-only update does not change those executed classes.

Full local `test`/`build` were not run in the shared lane. Hosted CI is tracked against
its exact remote head separately; older-head success is not latest-head acceptance.
Real multiplayer belongs to MP01; none is claimed.
