# B04 — Four Filter blocks30256–30259

## Scope and base

This candidate implements the ordinary item/fluid Filter family as one functional B04 stage. It is based independently on main7b39c0fcaec60b953c48b380330abfa85347abb9 (tree19427b17e47adffb5553362ddd37a071ddd6f999), whose only change from8d576c549a5d5a810a10be913c35461156d70898 is the approved same-B04 CLAIMS scope update. Pending Storage Inserter PR385 is not stacked or copied into this stage. Existing B10 PR383 is read-only background. Later main commits2e6f4f7f6ef3fe1ebad06f68932cc058763800d9 and52986cedc25170dbf66d0ede596f549935753794 only append this stage’s required generated-accounting and UI-inventory windows to the same B04 CLAIMS row; they add no production code.

The70approved paths include four strict profiles, matching/state codecs, server runtime, real ghost menus and tools, exact capabilities, copied drops and placement, source acquisition recipes and its narrow bending-cylinder dependency, dynamic world-face presentation, translations, provenance, tests and these migration records. Three official generated language-accounting outputs and the strict T113 screen-inventory/audit update are necessary build-gate consequences. No static B10 model generator/model resources or general transport scheduler are changed. D172 specifies the finite component/prefix/fluid adapter contract and intentional differences.

## Behavior implemented

-30256items,30257fluids,30258both,30259prefix items plus unrestricted fluid predicate. Empty normal lists block; inversion admits nonmatches. An unset prefix still blocks items when inverted.
-54ghost rules or one rotating prefix representative, count-one samples, exact optional components → metadata-only → legacy carrier wildcard. Actual held-item sampling and shift-copy rules preserve source distinction, with no item consumption or fake obtainable display items.
-Primary access bypasses only the Filter predicate and routes to the secondary neighbor. Every other side, including null, routes to the primary neighbor. All36direction pairs are valid; current endpoint faces are opposite the outbound direction.
-Existing ordinary chest, furnace, catalog storage, drum and real catalog pipe capabilities remain the consumers. Every operation re-resolves current FULL host/endpoint identity. Extender/bridge/filter/paired-portal targets are masked; cover gates still apply, including after a facade has been acquired.
-World schema1 is staged before commit. Drop configuration omits facings; real placement recomputes inverse yaw with exact±65°vertical thresholds. Fresh and reset recipes erase ghost configuration. Samples are never host inventory or content drops.
-Real screwdriver/soft-hammer/wrench/monkey-wrench/magnifier interaction charges source work. Main-hand ownership, use/build permission, current host/container, distance and click type are server checked. Menu snapshots and mode/directions synchronize through normal container facilities.
-Two source GUI images and an exact-four-ID world model wrapper show the true independent faces; per-bake caches are bounded to36pairs per texture family and preserve source color/overlay rules. Missing ModelData uses the existing model; item models remain unchanged.

## Acquisition

The15recipes are the four Filters, four one-item resets, blank/item/fluid filter covers, two cover resets and the actual electrum medium item/galvanized medium fluid pipes. Source shaped layouts remain unmirrored and tool-gated. Canonical technological cover items are used; a Filter block is not being substituted with an existing side-cover function.

The dedicated acquisition case processes four actual casing batches and one curved-plate batch in real Laser Welders20333/Baths22002, running natural recipe durations. Normal/robust welding is1536/2688ticks at16LU; galvanizing normal/robust casings is1152/2016ticks, and curved plates144ticks. Four galvanized casings and18galvanized curved plates feed eight covers,12medium pipes and all four Filters, followed by real survival crafting, placement, menu sampling, tool inversion and registered transport. Materials, energy and usable tools are supplied fixture inputs, not a complete mining-to-tool survival proof. Cylinder manufacturing is outside this stage.

## Source references

Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `src/main/java/gregtech/tileentity/extenders/MultiTileEntityFilter.java`, `MultiTileEntityFilterPrefix.java`, `MultiTileEntityExtender.java`: filters, delegation, ghost menus, tools, persistent configuration and visual faces.
- `gregapi/gui/ContainerCommon.java:498–559`: phantom slots and shift-click behavior.
- `gregapi/tileentity/base/TileEntityBase09FacingSingle.java` and `gregapi/util/UT.java`: inverse placement and facing selection.
- `gregapi/oredict/OreDictPrefix.java:102–115`, `OreDictMaterial.java:920–943,1294–1304`, `gregapi/data/FL.java:1071–1086`: selection and ambient-phase conversion.
- `gregtech/loaders/b/Loader_MultiTileEntities.java:1963–1967`; `gregtech/items/MultiItemTechnological.java:133–139,162–163`; `gregapi/tileentity/connectors/MultiTileEntityPipeItem.java:77`, `MultiTileEntityPipeFluid.java:94`: registrations and source recipes.
- `gregtech/items/tools/crafting/GT_Tool_BendingCylinder.java:43–45`, `gregtech/loaders/a/Loader_Tools.java:145`, `gregapi/item/multiitem/tools/ToolStats.java:178–187`, `gregtech/loaders/c/Loader_Recipes_Handlers.java:351–352,722`: required tool wear/materials and upstream machine processing.

## Validation status

### Main relevant baseline

Actual unchanged coordinated main ran the same21existing extender, sensor, portal-cover and forwarding cases using official `/test run` commands, exact test metadata and official lime result markers.21/21passed, process exit0, forceload removed. The targeted development driver used an explicitly reported180-second startup watchdog; assertions and per-case timeouts were unchanged. This is relevant-subset baseline evidence only.

The earlier complete main929-case attempt remained INVALID after1800seconds, so there is no valid complete native baseline for this stage. Do not substitute old882-case results or assume unobserved baseline failures equal zero.

### Initial candidate execution

The evidence in this subsection binds the initial published head `ddba0f106ded484633fbb39eb46b5fe439c401a1`; the later review repair and its separate validation are recorded below.

Fresh Java tests passed: **4,208**, with no failures, errors or skips: core1,999, NeoForge1,878, localization3 and migration328. The initial `test build --rerun-tasks` observation expired at1,800seconds after the first2,330tests completed; it remains INVALID. Java/build has no project30-minute gate. The same-source continuation used3,600seconds and reused the completed modules, then completed all1,878NeoForge tests. Its885fresh XML files are preserved. The continuation’s build failed at the stale translation-accounting verifier, after tests passed.

The existing official `:migration-tools:generateReviewedContent` was independently projected over1,090outputs and changed exactly three current accounting files: canonical language counts15,208→15,243 and their derived payload digest. Its normal build verifier then passed. That build next reached the existing T113 gate, which correctly rejected a fifth unreviewed Screen. The deliberate UI comparison found no second equivalent GT6 widget contract, so only the strict inventory, both actual Filter menu bindings, and the UI audit were updated. Original screens, bindings, tests and gate behavior remain. Final `build` passed in52seconds (4tasks executed,52up-to-date), preserving all885fresh XML bytes. This is combined same-source evidence across the initial and continued commands, not one uninterrupted all-fresh invocation.

Python QA: **53PASS**. Focused core25tests passed; final platform focus87passed. Earlier focused failures remain preserved: r1had3failures (two test-fixture expectations and strict empty-count decoding); r2exposed native numeric-list/array codec normalization. Exact matching and world/whole-item portable roundtrips now preserve typed NBT for all four native CustomData-valued components using their supported codec representation. Independent static review followed these repairs.

The same21existing native targets also passed on the candidate. New native coverage is **25PASS as23+1+1 split evidence**:23ordinary cases have exact metadata and official lime markers from an executor-interrupted capture; the new supplied-block consumer preflight and original natural manufacturing chain subsequently completed with official markers, forceload cleanup and normal server exit0. These are not a single complete25-case capture. Original natural6000ticks and long900second external observation were retained; supplied materials/energy/tools and actual consumers are detailed above.

Native development failures are retained: the initial300second external window ended before the long recipe chain; targeted-r2 on runtime r4 returned19PASS/5FAIL, exposing accepted-input aliasing in InvWrapper plus one unsupported item fixture. Forwarding an accepted insertion copy fixed actual caller ownership, and independent expectations assert conservation. A later23-pass capture was interrupted by exec-server key change. A separate long run crashed in the test fixture by applying a horizontal FACING property to the real bronze drum; it stayed INVALID with no official case terminal marker. The minimal fixture correction and new consumer preflight passed before the final natural chain. Cross-exec localhost/PID observations do not establish OS restart or process termination.

Both actual data-generation runs succeeded. The second executed the Filter provider and wrote0files: all47,504generated resources and37native HashCache entries (47,541total) have zero added, removed or changed bytes.

Built runtime and source JARs match93changed compiled classes, source files and resources, including the packaged core dependency. Runtime:38,881,787bytes, SHA256`c35038d00392b2fe0ce29392133ef6097c7946a49b8eb9ab317aed71d2be7ab1`. Sources:33,916,080bytes, SHA256`8b55412989573aa139ecba47b7c4ac9eab4108d5f22b089598d5a76833b8ae1b`. The70-path r8manifest is`8a7e326a8baef299779d32f14e265fcba0141f82bb4732c4ae8eada0b44344e8`;67,601protected modern paths are unchanged. Legacy real HEAD/tree,21,743tracked files, clean working tree and fsck0were verified. All runtime/resources/tests remain byte-identical to the targeted r6candidate; later changes are reviewed accounting, gate registration and documentation.

### Formal native capture

The single original-configuration attempt is **INVALID / incomplete**. It launched at17:34UTC with the unchanged1,800second observation/default60second watchdog and discovered **954IDs**, including all25new Filter cases; unmerged PR385’s21cases are excluded. On recovery at18:06UTC, the same executing worker could no longer resume session91677 (`Unknown process id`). The last native log is17:39:11UTC. No official results XML, COMPLETE marker, summary, captured console or driver exit was produced. Existing discovery, native logs, configuration, world and interruption receipt are retained.

This proves an unrecoverable execution chain, not a normal1,800second timeout, OS restart or confirmed JVM termination. There are no valid full-run pass/fail totals, and no additional full attempt was made. The actual main929baseline is also INVALID, so official per-ID regression comparison remains **BLOCKED / not executed**. The draft retains an unmet formal-native gate; focused and25-case split coverage do not establish a complete-suite pass or no-regression result.


### Explicit proof limits

- The two-actor and packet-rejection cases use ordinary in-process `ServerPlayer` objects and server packet handlers; they are not external TCP client sessions.
- Physical save/unload/new-`LevelChunk`/new-BE reconstruction remains in one server process. It does not establish independent-process restart.
-45natural-tick unavailable-chunk windows isolate held facade queries using FULL-but-non-block-ticking tickets. Existing normally ticking attachment signal refresh is unchanged; whole-host no-force-load parity is not claimed.
-Manual visual inspection is user-waived. Resource and automated face-mapping validation are still required and cannot be called client screenshot acceptance.
-Unsupported mod OreDictionary/commonTag aliases, ambiguous legacy carriers and unrepresented ambient/plasma bindings remain bounded gaps in D172.

### PR386 review repair: prefix display cadence

The independent Codex review of the initial published head identified one P2: every prefix-menu broadcast rebuilt the material/provider/transport candidate lists even though the representative changes only every ten ticks ([review](https://github.com/gt6-modern/gt6-modern/pull/386#discussion_r4242773949)). `FilterMenu` now owns one private copied display snapshot keyed by prefix and ten-tick bucket. Prefix selection/clearing and any time rewind invalidate it immediately. A fixed supplier is created once per server prefix menu. Cache hits still return copies and run normal ghost reconciliation, full-state broadcasts and DataSlot synchronization; the 54-slot menu path is unchanged. Closing releases the cached snapshot. Provider/tag changes are sampled at the next bucket, at most nine subsequent ticks later, while transport matching remains live. No global tag cache or new UI framework was introduced.

Post-repair candidate r10 passed all **90 focused platform tests**, including three new tests for exact resolution counts, actual representative rotation, prefix switching/clearing, same-bucket/backward/negative time, private copy ownership, provider refresh and real off-world menu reconciliation. All **six original menu native cases passed again** with exact metadata and official lime markers; forceload cleanup, normal stop and process exit0 were verified in the same session. These are targeted development checks with the previously documented180second startup watchdog, not another formal full capture.

Normal `build` then passed in 867.3 seconds with the unchanged3,600second observation and no skipped test tasks. All **1,881 NeoForge tests** were freshly executed after the repair; the unchanged core1,999/localization3/migration328 results reused their prior fresh XML byte-for-byte. The combined current-source total is **4,211 tests**, zero failures/errors/skips, with 396 newly written NeoForge XML and 489 reused unchanged XML. The original4,208-test execution history remains intact. Data generation is unaffected by this menu-only repair; the prior two actual runs remain bound to unchanged generated resources.

The rebuilt runtime/source artifacts match **94 actual entries**, including the additional menu cache class. gt6modern-neoforge-0.0.1-dev.jar: 38,883,619 bytes, SHA256 `8084220dce87861aa1ab54e39479cf17cf17f3cbacd917c461454b29bd8b97db`; gt6modern-neoforge-0.0.1-dev-sources.jar: 33,916,490 bytes, SHA256 `2673d1359f9a226ef6dcf50a5440302ea880b3c26cc951dba3d066ccd9068369`. The earlier JAR hashes above remain historical evidence. The single954-ID formal capture remains INVALID, and official full-baseline comparison remains BLOCKED; this repair does not turn either result green.

## Package status

B04 remains ACTIVE. This stage neither closes the complete transport/sensors/covers package nor replaces independent review, draft-PR publication or main verification. No PR merge is authorized by this task. Formal native completion and a valid baseline comparison remain open, alongside the explicit proof limits above.
