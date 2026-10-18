# B02 early hardhammer manufacturing stage

Status: implementation candidate; focused tests and datagen PASS, native acceptance pending. B02 remains ACTIVE.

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
hardhammer assembly is deferred within B02 to the source ToolHeads machine route or
a separately approved recipe-selection design. No alternative ingredient is invented.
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
- `gregapi/recipes/AdvancedCraftingTool.java:64–108`: source ToolHeads machine route
  and material-aware shapeless assembly. The latter conflicts with D148 for this
  finite Iron/Wood combination and is not emitted.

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
local timestamps are six hours behind UTC. Native gameplay/lifecycle tests and full
`test`/`build` remain NOT_RUN. No native behavior is claimed executed from compilation
alone. Real multiplayer belongs to MP01; none is claimed.
