# B02 low-tier hand-forming survival stage — 2026-10-19

Status: local acceptance passed; final-head hosted CI/review pending. B02 remains ACTIVE. The
registered scope was merged in #471; implementation starts from main
`561b3a3664998a43394950d23cb88cc0050543f1` (tree
`03bc1c143b687cbe475fbaff30ce0f13f5241206`). No whole-B02, B01 or B03 completion
is implied by this bounded stage.

## Source behavior and architecture

Pinned reference: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`.
The existing `B02ToolManufacturingRecipeProvider` adds six recipes using the
existing native source-crafting serializers and paid tool-state components.
It was already registered; `Gt6DataGenerators` is unchanged. The three previously
shipped B02 recipe files must remain byte-for-byte unchanged. No shared runtime,
core recipe rule, menu, registry, translation or asset is changed.

| Recipe | Source | Exact cost and result |
| --- | --- | --- |
| `b02/stone_anvil` | `Loader_MultiTileEntities.java:2185`; `MultiTileEntityRegistry.java:208` | Source rows `RRR`, `hR `, `RRR`, no mirror: seven vanilla Stone plus 400 hardhammer wear → one Stone anvil 32025, initial durability 10000. No Iron input. |
| `b02/flint_knife` | `Loader_Tools.java:256–258` | Wood-handle branch, mirrored `SX`: one wooden stick + one Flint → one Flint/Wood knife, durability 4800. The separate rock-knife loop is Obsidian-only; there is no Stone knife recipe. |
| `b02/iron_file_head` | `Loader_Tools.java:304,401–558` | Rows ` P `, ` Pk`, no mirror: two Iron plates + 100 knife wear → one material-tagged Iron file head. First-registration/toolTypes>0 listener and not-antimatter/not-Wood/not-coated/types≥2/quality≤2 gates retained. |
| `b02/iron_file` | `Loader_Tools.java:347`; `AdvancedCraftingTool.java:85–132` | One actual Iron file head + Wood stick, shapeless → one Iron/Wood file, durability 25600. The Pb registration argument is only the display sample. |
| `b02/iron_stick` | `Loader_Recipes_Handlers.java:418`; `Loader_OreProcessing.java:512–554` | Rows `X `, ` f`, no mirror: one Iron ingot + 400 file wear → **one** Iron stick. Not-antimatter/not-coated gate; no two-rod shortcut. |
| `b02/iron_wrench` | `Loader_Tools.java:310,451` | Rows `PhP`, ` P `, ` P `, no mirror: four Iron plates + 400 hardhammer wear → one Iron/Iron wrench, durability 25600. `mUseNormalHandle=false`; no wooden handle. |

`MT.java:582,1058`, `MultiItemTool.java:182`, `ToolStats` and the Knife/File/Wrench/
HardHammer stats supply material durability, multipliers and container costs.
The existing crafting adapter preserves final-use material scraps, including
1–25 Stone scraps when a real Stone hammer reaches 1600 paid wear. Wrench
container use costs 800; the existing axle consumer's 10000-work action costs
100. Those adapters are not modified.

Existing `AnvilRuleDefinitions` source175/193/208/214 supplies Iron ingot → double
ingot → plate, plate → curved plate, and stick → ring. Iron's smithable/self-forging
material predicates remain enforced. Source `MultiTileEntityAnvil.java:95–133`
and the current runtime use `Long.MAX_VALUE` recipe lookup; Stone does not have
an Iron-tier gate. All these recipes have 4096 raw work. Without buffs, each
operation returns 10000 work, charges 100 actual hammer durability and exhausts
the 10000-durability Stone anvil. Every exhausted anvil disappears and drops
48–63 Stone scraps. Plate/ring recipe scraps are separate partial per-item rolls,
not guaranteed full stacks. No artificial durability, haste or cheaper anvil
is used to make the successful chain pass.

## Native fixture boundary and exact accounting

The main case starts with a real unbuffed Survival server player and an existing
GT crafting-table fixture. It places natural Oak Log, Stone, Coal Ore, Iron Ore,
Gravel and B01 Stone surface-rock fixtures, then exercises their actual harvest
or collection behavior. This establishes acquisition **from placed fixtures**;
it does not establish natural generation, exploration or a fresh-world all-tech
playthrough. The crafting table is supplied as an existing consumer, not claimed
as manufactured by this stage.

- Eighteen harvested logs become planks/sticks through native RecipeManager
  selection and legal D177 TAKE transactions. Vanilla wooden and Stone pickaxes
  are manufactured and really wear while harvesting; none of the six new outputs
  or intermediate Iron forms is seeded. The existing log recipe yields two planks
  per log: 36 planks pay eight for stick crafting, three for the wooden pickaxe,
  and 24 for three single chests, leaving one plank. Each chest is actually
  crafted and placed, with 27 ordinary slots. Scrap stacks retain the source
  maximum18: 16 anvils can yield1008 Stone scraps, plus at most65 Iron recipe
  scraps, so three chests provide enough capacity for every allowed roll. Native
  ChestMenu QUICK_MOVE transfers preserve material totals after each operation;
  the final ledger checks every scrap remains in physical storage. No inventory
  slot/stack limit is increased and no debris is discarded.
- 126 Stone harvests supply six cobblestone for two Stone pickaxes, eight for the
  manufactured vanilla furnace, and 112 that are smelted into Stone. Twenty-one
  Iron Ore harvests supply raw Iron; 17 mined coal fuel actual furnace ticks for
  the 112 Stone and 21 Iron ingots. The test drives the ordinary furnace ticker
  directly to avoid waiting for real-time cooking; it never writes timers,
  progress, output or free fuel. Gravel uses ordinary unenchanted loot rolls.
- Six collected B01 Stone rocks and a derived wooden stick manufacture the real
  Stone hardhammer. The first Stone anvil is crafted before an Iron tool and
  consumes no Iron. Six acquired Iron ingots then form a paid hammer head and
  the D177-selected Iron/Wood hammer. The worn Stone hammer is physically retained.
- Fourteen ingots and fourteen new one-shot anvils produce seven Iron plates.
  One plate and a fifteenth anvil make a curved plate. Two plates and the actual
  manufactured Flint knife make a file head; a Wood stick completes the file.
  The final ingot and 400 file wear make one stick; a sixteenth anvil makes one ring.
  Four remaining plates and 400 hardhammer wear make the Iron/Iron wrench.
- Exact full-chain costs: **21 Iron ingots, 112 smelted Stone, 16 Stone anvils**;
  Stone hammer damage800, Iron hammer damage8000, knife damage100, file damage400.
  The produced wrench changes exactly one connection on an explicitly supplied
  existing B03 axle fixture and pays100 wear, after an Adventure-mode denial is
  shown to preserve the connection/tool. Acquisition of that axle remains B03.
- Actual player inventories are saved, cleared and restored between manufacturing
  stages. A separate case manually breaks a fresh crafted anvil containing two
  actual Iron ingots, collects normal self-loot plus both contents, restores the
  inventory, replaces the same fresh block and successfully forms once. It never
  revives an exhausted anvil.
- Current-revision rejection cases cover wrong material, wrong slot, extra input,
  Spectator permission and deliberately invalid fully-broken tool state. That
  altered state exists only in the rejection fixture; no successful survival
  operation uses modified durability. Bottom-face and Spectator anvil interactions
  leave both physical inputs and durability unchanged. A separate zero-Iron case
  crafts four anvils using four actual400-wear Stone-hammer uses; its exact final
  use returns an anvil plus source scraps, with no tool/output duplication.

## Validation

- Candidate r2 compilation passed. Focused tests:25 passed, zero failures/errors/
  skips. Official datagen passed twice:51776 generated files; the first run added
  exactly the six authorized recipes with no previous changes, and the second
  changed no bytes.
- Native r1 stopped at the2GiB available-memory guard before any case began;
  all eight were NOT_RUN. Save/stop completed normally.
- Native r2 used this worktree's verified official Java argv, classpath and71962
  hashed compiled inputs, without a resident Gradle process. All eight cases
  reached terminal markers: three new lifecycle cases and all four old anvil
  regressions passed; the complete chain failed on real inventory capacity.
  The source scrap stack size is18, not64. The preserved failed player's NBT
  has35 occupied inventory slots after seven operations. The test incorrectly
  tried to retain all16 anvils' scrap in that inventory. This is a fixture
  resource-budget failure; it did not justify changing production stack limits.
  Server exit0, with normal save/stop at2026-10-19T07:00:47Z.
- Candidate r3 corrects that fixture with the three fully paid chests and native
  transfers described above. Compilation and focused25/25 tests passed; all
  **eight native cases passed** on2026-10-19, with exact structure metadata and
  official lime result markers. The server saved and stopped normally at
  10:50:08Z, exit0. Frozen case names/count and all original resource, wear and
  output assertions remain. r3 independently reviewed CLEAR before execution.
- r3's five-Java-file patch SHA256 is
  `6f9aaeab894a6b749ed08d55efc9e2519352068f56fa60ebf1fa386ac2fcea36`.
  The changed Survival GameTest SHA256 is
  `fb4d29e1ef1a85383aac25e9e4f0d9fe782bc09bdf72468a8891ea748cda9bb6`;
  the other four Java files and all recipe outputs remain r2-identical.
  The exact official prepared-launch/71962-input receipt SHA256 is
  `c94a5eb7df5631eee3b06b98e9f8276b6ba73c18416c8ef34964df7200846cee`.
  Runtime retained the2560m heap and2GiB RAM/disk guard. Removing the resident
  Gradle process changed launch overhead only, not official argv/classpath or
  compiled product inputs. Each run's actual source and manifests are retained.
- Original native-r1 guard stop, native-r2 failure and both saved worlds remain
  preserved alongside native-r3, validation-r1 (compile/focused/two datagens),
  and validation-r3 (compile/focused). No failed receipt was replaced by a pass.
  The retained original-evidence archive SHA256 is
  `095585d82637f0da294448465a50a56eb00c93c5be0cd41de769e49ca54c2fcc`.
- Full local `test`/`build` were not run in the shared JVM lane. Mandatory final-head
  hosted test/build and latest-head Codex code/security review remain pending.
  No merge-ready claim is made until those gates complete.

The frozen native set contains four new cases and four existing anvil regressions:

1. `naturalmaterialsreachpaidironwrenchcurvedplateandring`
2. `freshanvilbreakreacquireandinventoryrestoreconservecontents`
3. `invalidmaterialslotpermissionandbrokentoolcannotpayorcraft`
4. `fourthpaidanvilcraftbreaksactualstonehammerintosourcescrap`
5. `anviltopplayeractionacceptsandreturnsitsinput`
6. `actualhammercombinestwosourcecopperingotsandchargesbothtoolandanvil`
7. `actualsideclickreturnsoddremainderthensplitstherestacrosstwoslots`
8. `actualtopacceptsvanillaironthroughitslegacymaterialalias`

The provider test checks exactly nine outputs, literal source whitespace and
mirror flags, material/handle/count/state, the three existing output bytes and
stable rerun bytes. The source-parity test inspects the complete enclosing
handle/material/listener conditions rather than isolated recipe lines.
Official datagen is required twice with whole-generated-tree manifests: exactly
six new recipe JSONs on the first run, no previous byte changes, then zero changes.
Mandatory full test/build CI and latest-head independent review remain gates.

## Remaining scope and observation limits

No intentional gameplay difference is introduced. D177's previously approved
result-selection behavior is reused unchanged. The stage provides low-tier
manufactured forms and usable tools to B01/B03; it does not close Bronze/Brass
alloying, powered forming, turbine-rotor supply, Titanium/TungstenSteel parts,
all tool/material families or B02 as a package.

Client visuals remain **NOT_OBSERVED** under the retained Owner waiver. Automated
runtime/resource/CI requirements are not waived. In-process Survival players and
permission regressions are not MP01 real-network multiplayer acceptance.

## 2026-10-21 CI audit compatibility repair

PR #474 was marked ready with Owner continuation; both Codex code and security
reviews completed without findings on `65a2a7eda98e42afcfe89c76db20ace6861c4a92`.
Hosted CI155/run39649840408 nevertheless **FAILED**: raw artifact12369019117
contains1026 XML files,4986 tests,1 failure,0 errors and0 skips. Its ZIP SHA256 is
`8909ce1fe245a152e0d7416a7ef6d548fd469d132471a024803ba73be1f708fe`.
The only failure was `ToolsCraftBAuditTest`'s historical assertion that none of
the ten tools had any runtime recipe; B02 now supplies the real Iron file.

The #487 registered repair preserves all ten historical UNREVIEWED ledger keys
and all nine other tools' no-recipe assertions. It requires exactly one complete
Iron/Wood file JSON, including component-aware head input, count, full tool state
and pinned source provenance. It neither marks the dynamic all-material family
complete nor changes production behavior, recipe resources or paid-tool costs.
Independent static review found no P1/P2 issues before application.

Current main `7f159b8931983fc8c7ca5f923dbaf9bffaa4ff86` was integrated by a clean
three-way merge using GitHub-confirmed merge base
`561b3a3664998a43394950d23cb88cc0050543f1`; B03/B04 work and all coordination
entries are preserved. Focused migration audit plus both B02 source-parity
classes passed8/8 with0 failures/errors/skips under the existing2GiB resource
floor. The first command used nonexistent project path `:tools:migration:test`
and stopped before tests; corrected `:migration:test` resolves to
`:migration-tools:test` and passed. Original failure logs and raw XML remain
retained rather than overwritten by this successful narrow run.

The earlier25 focused and8/8 native evidence remains attributed to its original
candidate; no native rerun or double datagen rerun is claimed for this test-only
repair/main integration. Latest-head Codex reviews and full hosted test/build
remain mandatory before merge; old-head clean reviews cannot satisfy them.

The post-integration `:neoforge:test --tests
org.gt6modern.neoforge.data.B02ToolManufacturingRecipeProviderTest` also passed
1/1 with0 failures/errors/skips; platform main/test compilation succeeded.
Thus this repair's narrow validation is9/9, not a replacement for full CI.

## B04 assembly coexistence integration (2026-10-21)

The validated B04 #489 candidate `01a418891823206381d3b389bf40594ba9711f3a`
was integrated additively using verified common base
`90bb6d5230bb2dd25fefa02696e403d680ac8b36`. There were no conflicts. All B02
production/recipe bytes match `c77b7897baade776ce426fa887b7db7738fc51aa`; all
B04 production/recipe/registration bytes match its reviewed candidate. Both
ledger sections, every existing provider and #487 scope remain present.
Independent integration review is CLEAR; merge order is #489 then #474.

The first two combined provider attempts stopped at the unchanged2GiB resource
floor before a complete result. Their logs remain retained and do not count as
passes. An external Gradle init script then bounded the actual test/data worker
at1536MiB and the Gradle daemon at512MiB without changing repository build files,
assertions or the resource floor. Both provider classes passed4/4, zero
failures/errors/skips. Two official `:neoforge:runData` runs exited0; all51793
non-cache generated files match the pre-run integrated inputs byte-for-byte,
and the second run has zero content delta. Only ignored `.cache` bookkeeping
changed. This is current combined-provider/datagen evidence, not a new native
survival or multiplayer run. Earlier native evidence remains attributed above.

Intermediate-head CI162/run39661451093 was submitted on `c77b7897`; the final-head
run will supersede it once dispatched under the workflow's existing cancel-in-progress policy.
Its actual terminal result will be retained separately when available; no old or cancelled run is
counted as final-head full test/build evidence.

The combined tree also re-ran the migration audit and both source-parity classes:
8/8 PASS, zero failures/errors/skips; combined focused total is12/12.


## Actual-supplier tool wear repair — 2026-10-21 (native verification blocked)

PR474 security discussion4341222815 identified a real transaction error: the displayed pristine tool supplied the recipe remainder even when storage supplied a worn tool. Source `gregapi/tileentity/tools/MultiTileEntityAdvancedCraftingTable.java:407–413,435–476` chooses actual suppliers in order and obtains their containers from the consumed slot. PR490 registered this narrow repair and merged at `05e15fe904c08e5b628ef5da4026b014541e6d8a`; the integration into this candidate changed only CLAIMS, preserving all B03/B04 product bytes.

`ToolCraftingTransaction.craft` now validates each eligible actual supplier against the selected recipe, computes that slot's remainder from a copied effective input, and immediately routes the remainder in the original sequence. It preserves legitimate same-craft remainder reuse, slot-release order, fluid refill planning, cursor/revision checks and existing inventory/adjacent simulation/commit semantics. The final actual input must still match and assemble the selected output. `supplyingSlot` retains own excess-grid, other excess-grid21–29, storage70–35, consumption20–0, then last-grid21–29 order, while trying the next supplier when the selected recipe rejects a candidate. There is no global broken-tool rejection or global tool-state wear; ordinary ingredients keep the recipe's own consumption semantics. No general external-handler rollback, new recipe API, provider or source serializer is introduced.

Current dynamically registered shapeless crafting-tool recipes are the Saw + distinct wood-item recovery family (`VanillaNativeRecipeDefinitions`, source623–636); generated source-shapeless recipes have no tool ingredients. No currently supported recipe with overlapping tool/ordinary ingredient assignment was found. This repair does not claim a general proof for arbitrary third-party recipes with side-effecting or ambiguous remainder APIs. Whole-input remainder calls create copies; only the current slot's result is retained. Random draw sequence identity is not claimed.

### Frozen native verification and method reachability

Nine new methods in `B02ToolSupplyWearGameTests` cover the two changed production methods through actual Survival menus and revision-bearing TAKE, not direct transaction calls:

1. `storedFilePaysItsOwnAccumulatedWearWithoutRepairingOrSpendingTemplate`: actual `b02/iron_stick`, stored5000 →5400 →5800, exact ingots/output, pristine grid and tool conservation.
2. `finalStoredFileUseReturnsIronScrapAndKeepsPristineTemplate`: final usable supplier breaks into correct-material1–7 scrap.
3. `brokenStorageFileCannotMaskNextLegalSupplierOrBeResurrected`: recipe-specific rejection of broken supplier with legal later fallback.
4. `rejectedCursorAndStaleRequestsCannotMutateActualSuppliers`: incompatible/full cursor and stale revision rejection, then valid payment.
5. `oneStoredStackSuppliesMultipleRecipeSlotsWithoutDoubleSpending`: actual plank-to-stick recipe pays a shared storage stack exactly twice.
6. `nativeShapelessWoodRecoveryChargesActualStoredSaw`: actual native wood recovery charges the supplied Saw rather than the pristine template.
7. `sameCraftReusesStoredToolRemainderAndAccumulatesWear`: two tool positions reuse one physical supplier's remainder within the same TAKE.
8. `ordinaryIngredientConsumesWornAndBrokenToolsWithoutToolWear`: ordinary ingredient consumption is not confused with a crafting-tool role.
9. `sourceSupplyPriorityPreservesGridExcessAndChargesEachLegalToolSupplier`: legal stackable plank inputs test both excess-grid branches; differentiated-wear unstackable files test storage/consumption/last-grid ordering. Charged candidates are explicitly removed between transactions to expose the next tier. No illegal stack-of-two tool is claimed as playable input.

Cases7–8 use narrowly isolated temporary SourceCraftingRecipe fixtures because no current production recipe has those combinations. They run through the real RecipeManager/menu and restore the original recipe set in `finally`; they are transaction regressions, not production recipes or acquisition evidence. Cases1–6 and9 use actual recipes with explicit supplied/worn input fixtures. The new nine methods plus14 unchanged source-lifecycle, supply, external-atomicity and D177 regressions form the frozen23-case list. All23 remain **BLOCKED / NOT RUN** on this revision; the source-based coverage above is planned reachability, not observed execution.

### Actual validation evidence and remaining gates

- Reproducible test-only red source: local commit `61226a201c55406371bfe4ef5db2648412003b46`, tree `13cb8ad365df6fb4fc1554339670927a13b8f234`. It contains the new native tests and unchanged original transaction. It compiled successfully through the official runAcceptanceServer preparation task. The final candidate retains that test source; replay the red source separately before testing the fixed candidate.
- Three bounded native launch attempts on that unchanged product used1792,1536 and1280MiB heaps with SerialGC. All stopped during startup at the unchanged2GiB available-memory guard (2104016896,2089922560 and2118221824 bytes respectively), executed zero test methods, and exited143 after terminating only the owned server. They are resource-blocked attempts, **not observed red assertion failures**. Original logs, source/compiled launch proofs and driver receipts are retained; prepared binary proofs are historical and must be regenerated if their inputs are recompiled.
- The fixed production and new test class completed `compileJava`/`compileTestJava`. A focused SourceCraftingRecipeTest/SourceShapelessRecipeTest invocation with1536MiB test-worker heap and512MiB Gradle daemon was also stopped by the same guard before JUnit XML existed. It is **not a focused PASS**. An earlier invocation failed before task execution because of an incorrect external init-script path; the path was corrected, and that initial failure is retained.
- Independent static review of the actual transaction and all nine new native methods is clear. It does not replace runtime validation.
- CI163 on old head72c9e933 passed1034 XML /5019 tests with zero failures/errors/skips before this repair. It remains historical evidence, not proof for the changed transaction. Exact-new-head full test/build CI and Codex code/security review are required after publication.
- Merge remains blocked until the preserved red candidate actually reproduces the defect, the fixed candidate passes the frozen23 native methods, latest-head full CI succeeds, and the security finding plus any new review findings are resolved. Do not resolve discussion4341222815 merely because this unverified fix is present. B02 remains ACTIVE; supplied inputs, B01 advanced manufacturing and MP01 boundaries are unchanged.

## Actual-supplier native gate closed — 2026-10-24

The 2026-10-21 blocked attempts above remain historical, not red reproductions. After the execution environment was replaced, the published `91f687e2375ff241e5a12eed0270cedf1ab51da7` tree was restored through GitHub Git objects with exact blob/tree hashes. The former local-only `61226a20` object and its old runtime files were not available in this snapshot; no identity with that candidate is claimed. The real pre-fix `ToolCraftingTransaction` at `72c9e933` was retrieved and verified identical to its unchanged counterpart on main `38557b8e910360b741c45fd36c8f7dcdf15ba402`.

- **Observed red:** reconstructed local candidate `d227f2c59524350b4a69923e7c298ea5e63a56f2` combines that original transaction with the published nine native cases. The main regression's diagnostic now prints observed wear without changing its assertion. Official server execution of `storedFilePaysItsOwnAccumulatedWearWithoutRepairingOrSpendingTemplate` failed with `actual=400` instead of required5400 after the real recipe/menu TAKE. The exact-name structure and red marker agreed with `LogTestReporter`; server exit0, no resource guard, minimum available memory5508194304 bytes. This is an observed product regression, not a compilation result or fabricated JUnit failure.
- **Retained harness failure:** the first restored launch supplied class-prefixed names despite `@PrefixGameTestTemplate(false)`, yielding `No such test` and zero executions. The external runner was corrected to the actual method names; the failed launch log/receipt remain separate. This was not treated as the red reproduction.
- **Retained fixed-suite failure:** the first repaired23 run was22 PASS/1 FAIL. The temporary two-file fixture also matched vanilla repair, but the test had not selected its own recipe; its subsequent storage-state read failed. The new test class now uses bounded, revision-bearing `NEXT_RESULT` requests to select the fixture's CLAY result before TAKE and verifies the output identity. This changes neither production nor the nine-case denominator; recipes are still restored in `finally`.
- **Observed green:** local validation commit `922c698b1957f3a2cd75835f91e10be6d2098809`, tree `1be4344238a7123a61d4eae541db05586dabd7ee`, passes **23/23 native cases**, zero failed/timed-out cases, server exit0, guard=null, minimum available memory5588606976 bytes. All nine named methods in the preceding reachability section actually executed, plus the frozen14 unchanged supply/source-lifecycle/external-atomicity/D177 methods. Thus `craft` and its private `supplyingSlot` eligibility flow have observed actual-supplier, cumulative-wear, same-craft-reuse, ordinary-ingredient, priority and rejection coverage; the existing public-method reachability table elsewhere in this report remains applicable. Production transaction bytes are unchanged from reviewed `91f687e`.
- **Focused validation:** on that same commit, `:neoforge:test --tests '*SourceCraftingRecipeTest' --tests '*SourceShapelessRecipeTest' --tests '*B02ToolManufacturingRecipeProviderTest' :migration-tools:test --tests '*ToolsCraftBAuditTest' --tests '*B02HandFormingSourceParityTest'` passed14 tests in5 raw JUnit XML suites, zero failures/errors/skips. Official `:neoforge:runServer` preparation compiled each candidate before its native run; the launch uses the exported official classpath, argument providers and environment, not a substitute server. Java21.0.13+9, Gradle9.2.1, Minecraft1.21.1, NeoForge21.1.230 and exact legacy3703e403 remain the observed runtime/baseline. Both local runners retained the2GiB available-memory/disk floor and serialized heavy JVM work.
- **Integration:** main38557 is integrated. Its CLAIMS and DECISIONS are retained verbatim; the D188 compatibility-policy mapping rows are preserved. No compatibility behavior or policy is changed. Subsequent publication documentation adds no production/test changes to the validated tree.
- **Evidence:** recovery directory `b02-wear-recovery-20261024/evidence` contains `native-red-r2-{source,receipt,results}.json`, `native-red-r2.log`, both `native-fixed23*` attempts with commands/receipts/results, the frozen23-case list, official preparation logs and `focused-junit-summary.json` plus raw XML. Native observations are server logs and exact structure/marker probes, not JUnit XML. Historical CI166 on91f687 passed5019 tests; fresh final-head full test/build CI and independent code/security review remain required before merge.

No additional production class, structural clone, recipe API or intentional gameplay difference is introduced. Supplied/worn tool and temporary recipe fixtures remain transaction evidence, not a whole B02 survival-chain or MP01 claim. B02 remains ACTIVE; this closes only the actual-supplier native verification gate and does not itself authorize merge before latest-head CI/reviews.
