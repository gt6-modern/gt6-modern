## Task
B04 — Drain1020 isolated source preparation, not runtime or environment delivery.

Product parent: `54f817fe345a84f873f389bc284489c994d07bc4`.
Coordination main: `585cce4f840ea044690267b199ae36d8334005f6`, CLAIMS blob
`7dcaa37cdbe0c157b1c16651ccde92cac9b1628c`. The fixed remote CLAIMS tail was
read before edits. This family's seven new files are part of the reserved21-path
fluid-cover source window, in a separate normal sparse worktree. No shared file,
active Retriever tree, generated file, asset, registration or remote was changed.
Pinned legacy HEAD was verified as `3703e40308c8c030763fd6297dea8b210d2a77b1`.

## Changed
Seven new files: pure DrainCoverProfile, its test and source TSV; unregistered
DrainCoverCraftingRecipeProvider, its test and recipe TSV; this report. Core
expresses only deterministic identity, timing, quantity and gravity contracts.
No fake consumer, world mutation, persistence or fluid/entity provider was added.

## Legacy references
All paths below are under pinned `src/main/java/`:
- `gregapi/cover/covers/CoverDrain.java:64–159`: host, rain, XP orbs, independent
  block-update/world-fluid tick, quanta, vanilla and special world-fluid branches.
- `gregapi/cover/covers/CoverDrain.java:162–224`: players, golems, squid, slime,
  magma cube, compatibility slime classes and adult animal sewage.
- `gregtech/items/MultiItemTechnological.java:79,159`: exact1020 and recipe.
- `gregapi/data/ANY.java:60,119`: ANY.Iron is the specific iron/steel family.
- `gregapi/util/CR.java:163–164`: DEF_REV excludes MIR.
- `gregtech/items/tools/machine/GT_Tool_Wrench.java:59` and
  `GT_Tool_Screwdriver.java:70–71`: crafting tool damage800/400.
- `gregapi/cover/covers/AbstractCoverAttachment.java:34–42`: host tool forwarding.
- `gregapi/tileentity/base/TileEntityBase06Covers.java:145–151`: crowbar10000.
Modern RuleMaterialProfiles.members("Iron"), CompleteContentCatalog,
SourceCraftingRecipe and ToolCraftingStateAdapter are reused without edits.

## Behavior preserved
Placement needs ticking plus fluid handler. Server/not-stopped/fluid gates precede
pre-tick work. Rain uses signed global%100==10, XP orbs%100==50, world fluid%20==5
or block update; entity yields%20==5 and player XP%5==0 are separate. There is no
floorMod or host-local replacement. Rain quantity floors max(1,rainfall*10000),
then doubles in thunder; dry/cold (<0.2) conditions reject. Ordinary fluid gravity
allows horizontals, all gases, or up for heavy/down for light fluid. Quanta instead
use BlockBaseFluid density direction and do not inherit the gas exception.
Special/infinite world branches request16000. Slime min1 and sewage
max(1,(long)(20*width*width*height)) are pure quantity helpers.

Recipe RRR/RwR/RRR: eight ANY.Iron sticks, one wrench, one exact1020 output.
The actual RuleMaterialProfiles family is used, with component-aware stick inputs
and a missing-form failure rather than silently narrowing the family. It includes
iron and steel, not only elemental iron and not all metals. Wrench remainder
uses existing crafting800 work, separate from inherited cover crowbar10000.
DEF_REV is not mirrored. No synthetic tag is added; provider is unregistered.
Catalog forms do not prove natural manufacture/acquisition.

## Intentional differences
None introduced by these unconsumed contracts. Invalid modern side indices fail
closed. No partial rain/water implementation is presented as a complete Drain.

## Validation
- `git diff --cached --check`: static whitespace/scope check before commit.
- Four profile and four recipe JUnit methods authored: eight total, NOT_RUN.
- Authored tests cover actual catalog/source TSV, signed independent phases and
  block-update bypass, host/server/stopped gates, rain and entity amounts, all
  six gravity/density directions, actual source serializer, every ANY.Iron member,
  rejection of unrelated metals/wrong forms/missing parts/tools, copied wrench
  remainder800 and isolated provider output without tags.
- Compile, focused/full JUnit, Gradle test/build, datagen, world/native/lifecycle,
  client, ABC and formal validation: NOT_RUN. No JVM was started.

## Documentation updated
This report only. LEGACY_MAPPING.md, DECISIONS.md and PARITY_MATRIX.md unchanged.

## Risks / TODO
Every platform consumer remains OPEN, including these distinct source branches:
- Rain: top/horizontal side; real rain and biome; front must not be liquid/fluid
  nor solid on opposing/top face; meta/slab/stair raised exposure versus ordinary
  exposure plus horizontal support block. Covered-face then ANY acceptance.
- XP orbs: source AABB around the point two blocks ahead, live-orb checks;
  OpenBlocks ratio attempt then fallback XP20 per point or Mob floor(points*200/3).
  Full acceptance must precede orb removal/death; no free duplicate or lost XP.
- World fluids: density-aware BlockBaseFluid per-quanta full acceptance, updating
  metadata/removal only for committed quanta and requesting fluid-block updates;
  vanilla source-only water/lava1000, infinite-water16000, River/waterstream16000,
  Ocean16000 and Swamp dirty-water16000; simulated IFluidBlock drain and gravity,
  with whole-fluid acceptance before destructive drain/removal. Special infinite
  branches do not remove the world source and may partially fill the host.
- Walk-over: top/server/not-stopped/fluid gate; sneaking player XP via OpenBlocks,
  max1000 liquid, simulated acceptance rounded through XP ratios, full commit
  before deducting player XP; golems excluded, exact squid1 ink, exact green
  slime max(1,size), magma cube same amount Blaze, MazeSlime green,
  KingBlueSlime4, BlueSlime1, PinkSlime1, unknown slime rejection; available sewage
  from adults/non-ageable animals only. Preserve source return-value behavior.
- Current loaded owner, permission/controller paths, conservation/rollback,
  registered fluid identities, optional-mod integrations, persistence and actual
  unload/restart/native evidence must be resolved at runtime integration.
No branch can be closed by testing the pure arithmetic/timing subset. Natural
ANY.Iron stick and wrench manufacture, full acquisition and B04 acceptance OPEN.

## Next task
Explicit B04 Drain runtime integration after review and serial validation handoff;
not implemented here.

## Finite runtime continuation (source-only, 2026-10-13)

The seven Drain-only prep paths were imported from mixed commit `2c174619` into
an independent candidate based on reviewed Valve `9b43d507`; none of that mixed
commit's Valve prep files were imported. The finite runtime continuation is
recorded in [the runtime report](B04-DRAIN-COVER-RUNTIME-2026-10-13.md).
Earlier OPEN consumer statements in this source-prep report describe that prep
checkpoint, not a claim that the later candidate has no consumers. Neither
report claims tests ran, acquisition closed, or whole B04 parity. The recipe
provider remains unregistered and generated output is unchanged in this window.
