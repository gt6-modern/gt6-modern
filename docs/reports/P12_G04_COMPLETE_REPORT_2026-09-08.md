# P12-G04 — Complete stone-layer package

## Task

P12-G04 complete clean-install ordered stone layers and layer-owned ores.
Implementation, full test/build, directed validation and normal-world natural/lifecycle
gates have passed. Final assembly of the reviewed QA-driver commit and exact combined-head
validation remain with the root integration lane; publication has not occurred.

## Changed

- Core models all 123 source layer shares, 123 active inline calls and 83 interface
  occurrences over 40 directed entries. The seven-slot window compares layer identity,
  not just material, and preserves source wide/narrow interface decisions.
- 33 necessary material definitions and independent sparse host/material/size demand
  tables provide 5160 layer ore carriers. All natural, deep, cobble and mossy targets
  resolve through the layer-owned physical host, including the exact vanilla fallback.
- The real feature consumes the complete tables, explicit targets, configuration and
  noDeep state; existing indicator block/entity and atomic placement are reused.
- Formal providers produce registration consumers, models, translations, exact normal
  and small ore tags and self-drop loot. The two obsolete mushroom-shore tags now use
  the approved modern Mushroom Fields successor.

## Legacy references

Pinned GT6 commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

- `gregtech/loaders/b/Loader_Worldgen.java`: layer adds L110-L472, inline calls
  L133-L475, explicit vanilla targets L163-L173, deep sites L61-L104 and interfaces L481-L571.
- `gregapi/worldgen/StoneLayer.java`: constructors L55-L123 and config/maps L128-L155.
- `gregapi/worldgen/StoneLayerOres.java`: constructors, checks and placement L50-L117.
- `gregtech/worldgen/WorldgenStoneLayers.java`: column and ore/indicator state L58-L199.
- `gregtech/loaders/a/Loader_Rocks.java`, material definitions and `CS.java` biome groups.

## Behavior preserved

The 123 adds are ordered independent shares, not deduplicated rock names. Semantic
materials remain distinct from physical hosts (for example Chalk on Marble and
Dolomite on Limestone). All 156 inline source calls are accounted for: 123 clean-install
active calls and 33 positive optional-mod calls, which remain inactive. Nineteen
both-sides and two top/bottom registrations yield 40 directions and 83 site occurrences.
Only 26 directions have both endpoints in the natural layer list; the other 14 remain
available source definitions, not invented natural layers.

Existing 36 deep sites, 60 random-small-gem materials, vertical translation, noDeep
sentinel rules, per-column indicator state and band/roll/biome/placement ordering remain.
Disabled configuration makes no world mutation, and directional site configuration
reaches the actual feature. The nine explicit-target sites retain the duplicate Gold
share and exactly eight target IDs while all 18 original placed-feature removals remain.

## Intentional differences

D139 records the exact vanilla target allowance, modern mushroom biome mapping and
unambiguous unpublished carrier IDs. D092/D095/D118 remain unchanged.

The approved scope is full worldgen, not all PrefixBlock physics. Modern rocks retain
1.5/6 and ores retain temporary 3/3 properties with a single own-item drop. Source
host values differ (Granite 3/6, Basalt 2/3, Marble 0.5/0.75); legacy tier, raw/broken
drops and related harvest behavior are not represented as equivalent. No released
carrier IDs or old-world schemas are migrated.

## Validation

All execution occurred on the authorized remote Docker validator; no local Gradle ran.

- Full core: 635 tests GREEN, including complete source fixtures, host-demand coverage,
  exact eight-ID policy and all 5160 unique/reversible carrier identities.
- Directed platform: six tests GREEN covering carrier ownership, configuration codec,
  cobble targets, vanilla stone indicators and layer-identity orchestration. Original
  exact vanilla fallback test also explicitly GREEN.
- Formal datagen: final carrier generation 20765 writes followed by 0; subsequent exact
  item-tag generation 285 followed by 0. Returned resource archives were imported in
  order (21054 changed resource files, then the later 1803-entry item-tag subtree).
- Actual server GameTests: `g04-complete-harvest-green.log`, 2026-09-08 15:52:21 UTC,
  all 11 required tests GREEN in 51 seconds. Includes the five complete feature/tag
  cases, disabled-world and 18-feature-removal guards, two loaded biome checks, every
  one of 5160 loaded loot/tool checks and every one of 5160 actual survival player
  `gameMode.destroyBlock` operations with one correctly identified drop.
- Independent 73-path source review: zero critical/important findings, including the
  full survival-mining test. Subsequent known biome fix has actual GREEN evidence.
- Ore-only `Outcome.changed`: dedicated earlier RED regression freshly rerun GREEN.
- Complete `test build`: `g04-package-full-r2.log`, BUILD SUCCESSFUL in 36 seconds,
  1464 tests / zero failures / zero errors / zero skips. Breakdown: core 635, NeoForge
  600, migration 226, localization 3. The final run executed all 600 NeoForge tests
  freshly; the other suites were up-to-date from the preceding successful executions.
  Its first run exposed 13 historical fixture/manifest failures. The narrow correction
  retained exact counts and unions, added the layer ore map to the block-key asset
  census, and formally regenerated the unchanged freshness oracle's manifest. That
  eleven-test-file correction and the three biome paths passed a separate narrow
  independent review with zero critical/important findings.
- Formal visual and reviewed manifests: two derivations produced identical outputs;
  the three reviewed JSON outputs and one visual JSON output were imported through
  their exact approved paths. Shared semantic adjudication was not regenerated.
- D139 QA-driver integration: internal commit `990353e46096a15d6bcedb83bfd0273ce41ce601`
  builds on PR198's configuration binding and two-sided comparison fixes. The original
  42 driver assertions plus 24 exact target/dimension assertions pass (66 total), after
  four expected RED failures for ordinary iron/gold in the Overworld. Independent
  review reports zero critical/important findings. Only the source-declared targets'
  intersection with existing tracked IDs is allowed; original totals remain visible.
- The final tested ordinary registry guard is now present locally: it compares the
  exact declared stone/deepslate/small/Nether/End ID union, rather than the old count
  928. Local source matches the full-build snapshot. The item-tag provider also
  matches that snapshot without any G02 sediment-family dependency.
- Normal-world audit: two independent normal-terrain worlds with seed `602214076000`,
  chunks 64..76 on both axes (169 chunks each), passed on 2026-09-08 at 16:40:18 UTC.
  Both exact digests are `9cdfbfbe05e5877454b49dfeafa86af34459af05e19a19ca1746233c404f7be0`;
  every block/Y/biome bucket delta is zero. Raw tracked vanilla count is 318, all 318
  are source-allowed, and forbidden count is zero. Total GT6 ore count is 300840;
  the layer-carrier subset is 213859 instances across 1751 distinct IDs. These are
  observed natural IDs, not a claim that all 5160 registered carriers generated.
  The general surface-rock audit counted 56 with equal payload/position digests;
  that count is not presented as layer-specific indicator coverage.
- Natural lifecycle: `g04-natural-lifecycle.log`, 16:47:48 UTC, manual-only normal-world
  test passed using the first audit world's untouched natural chunks. It observed
  `gt6modern:stone_layer_deepslate_granite_black__redstone_small_ore` at `(1024,-60,1024)`
  without placing a host/block or calling a feature. After saving, the chunk really
  unloaded, reloaded as a different chunk instance, and preserved the complete block
  state. A real survival-player mining request produced one correctly identified item;
  a repeated request produced no additional item. The server exited normally at
  16:47:51 UTC. This is one natural lifecycle sample, separate from the prior all-5160
  constructed-carrier survival/loot coverage. The second audit world was left untouched.
- Pending: final assembly and exact combined-head validation only.

TDD evidence is chronological: an initial Bone fixture addressed the wrong source
layer/band and its failure was withdrawn. Production had already been written, so
the later corrected old-skeleton RED is recorded as post-implementation replay, not
as an earlier valid RED. A similarly vacuous configuration GREEN was withdrawn and
replaced by a valid positive-control RED before the configuration implementation.
The ID collision, five feature gaps and two live biome failures all had valid RED
before their corresponding production changes.

## Documentation updated

`DECISIONS.md` D139, `LEGACY_MAPPING.md` current package mapping, `PARITY_MATRIX.md`
stone-layer row and this permanent report. Shared adjudication and final QA-driver
assembly remain root-owned; historical partial-slice audit records are not silently rewritten.

## Risks / TODO

- Integrate the verified QA-driver commit on the PR198 base into the final branch;
  preserve configuration binding and both-side key union while enforcing D139's
  exact allowed/forbidden separation. No G02 sediment-family implementation is required.
- Run the final exact combined-head validation after that assembly. All implemented
  source-domain and natural-world gates above have already passed on their recorded candidates.

## Next task

Root completes final G04 assembly/publication gates. Do not start another package.

## Workflow self-assessment

1. Complete source-domain census, implementation, directed runtime and normal-world
   lifecycle evidence are present; final assembled-head/publication gates remain separate.
2. Invalid fixture evidence and later replay timing are disclosed above.
3. Remaining work is final QA-driver integration and exact-head validation, not missing
   source tables or unregistered carriers.
4. Explicit snapshot ownership kept the ordinary and layer registration domains separate.
