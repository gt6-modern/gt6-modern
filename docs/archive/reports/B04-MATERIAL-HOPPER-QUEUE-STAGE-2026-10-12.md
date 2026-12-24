# B04 Material Hopper and Queue Hopper stage — validated family

## Task
B04 — complete60 material Hopper＋60 Queue family, within the existing single-owner package.

## Changed
Finite120 products/118 added identities; catalog target2082, STORAGE_ITEM736, MIGRATED2042. Core holds exact identity/capacity semantics. NeoForge consumes source recipes, level0 harvest/work, shared inventory/transfer, tint/glow/names/tooltips and source explosion-to-garbage-pool lifecycle. No new inventory framework or PNG.

## Legacy references
Pinned3703e40308c8c030763fd6297dea8b210d2a77b1: Loader_MultiTileEntities L101,145–146,186–245; full MultiTileEntityHopper and MultiTileEntityQueueHopper classes; FacingSingle/Directional/Paintable/Covers/Base05Inventories inheritance; CS.GarbageGT.trash and persistence; MultiTileEntityDump recovery.

## Behavior preserved
Exact independent60-row slots/H/R/material table; source level0; old64/new16; actual chest/trapped_chest and wrench/hardhammer recipe inputs; ANY.W per-cell mixing; existing facing/Queue FIFO/sided access/scheduling/rail/anvil/snow/menu/covers/settings-only drops. Explosion draws for every slot including empties, deposits selected stacks once, and drops surviving stacks once.

## Intentional differences
Published8000190/8200191 retain64 rather than source16. Existing modern UP-cover filtering for loose pickup and refusal-without-debit for destructive ejection remain; no comparator expansion. GLOWING is colored-quad fullbright, not emitted world light. Owner waived real-client visual acceptance; automatic model/tint checks remain.

## Validation
- Formal1964 parent860ce54cd82495bae903a9dd6c651d272a21f24b and committed fixture successor d5e2b9203bea41b47df5eee69c12e5cf84c289f9 inherited through Git objects; generated resources remain sparse-excluded until the serial JVM lane transfers.
- Independent parent1964 TSV minus two old Hopper rows:1962 lines, SHA256 `43ad3826c5e0136a2a5baee5d4faa2ad61b809b5fd36b871936a78da2cf0e1df`. Pinned in B00MachineIdentityTest before this candidate's generator runs.
- Static source pass:1188 total GameTest declarations including fully qualified annotations, all unique;16 new methods =13 default＋3 opt-in manual restart. Namespace/batch do not isolate IDs.
- Exact approved window1250 product/test/derived/docs paths; current diff checked path-by-path within window. Java class uppercase names retained.
- Independent static review closed two confirmed fixture defects: all-capacity menu coverage and settings-only harvested-shell comparisons. No open confirmed P1/P2 remained after correction.
- Java/Gradle/datagen/native/fulltest/build/restart: NOT_RUN. Static declarations do not establish native PASS. Parent owns the only heavy JVM lane.

## Documentation updated
LEGACY_MAPPING.md, DECISIONS.md, PARITY_MATRIX.md and ASSET_PROVENANCE.md append this source-candidate boundary without closing B04.

## Risks / TODO
Committed parent all-storage max-stack fix is inherited and the precise Hopper branch added. Remaining: officially generate2082 and runData twice byte-stable; focused/fulltest/build,13 actual native methods＋affected regressions, independent3-process same-world/player.dat restart with official PASS markers. Drivers must terminate owned process groups on failure; forced shutdown cannot establish PASS. Safe publication restriction remains pending: no product push/PR or merge.

## Next task
Finish this family's authorized serial validation after explicit JVM handoff. No next family is begun by this worker.

## Official generation checkpoint (2026-10-13)

Inherited final Drawer/Mass parent59b50b6cbae7fe41405f23b10223b32fff61938c with all append-only findings retained. This supersedes the source-checkpoint NOT_RUN status only for generation: fresh official machine catalog produced2082/120 family/1962 byte-identical nonfamily rows; corrected Queue recipe namespace to the previously claimed `b04/queue_hopper`, and official datagen removed the60 temporary wrong-path files. Corrected runData r3/r4 produced51638 resource files with byte-identical SHA manifests (r4 wrote0/removed0). Official reviewed-content generation/verification and machine verification passed; visual census reports10 families/9868 blockstates/0 skipped. Java compilation for datagen passed. Focused/full tests, build, native13 and three-process restart remain pending; no default full-suite native run is claimed.


## Final serial validation (2026-10-13)

Final tested production commit: `cd674249196824c30ed4c49b26a12ff839516219`, tree `b685fbab69d4d8bf41970f857115ff94fc4d65fc`. This section supersedes the historical source-checkpoint pending statuses above. Official catalog is2082, including120 family products/118 added IDs and1962 unchanged nonfamily rows. All1205 derived changes and the complete1243-path stage diff are within the approved1250-path scope.

- Focused:181 PASS, zero failures/errors/skips. After the final production change NeoForge126 ran fresh; core28/migration27 were UP-TO-DATE from their previous fresh pass.
- Full Java test:4545 PASS, zero failures/errors/skips. Core2069, migration349 and NeoForge2124 executed fresh; localization3 restored FROM-CACHE. Raw JUnit XML retained.
- Build: PASS,30 executed/26 UP-TO-DATE; official locale, reviewed-content, catalog and UI checks passed.
- Targeted native:13/13 fresh actual PASS, including all120 craft/place and slots/stacks, six facings/covers/menus, FIFO/transfer modes, real pipe flow/worldDOWN, scheduling/rail, source ejection/snow, harvesting, explosion-to-pool/Dump, and all120 chunk unload/reload. Every case binds actual class/method invocation to official GameTest metadata and lime marker; normal stop/exit0, source unchanged.
- Three-process restart: A/B/C actual PASS in distinct OS PIDs197/488/783 and unique process UUIDs. Same saved world and saved process chain verified; actual player.dat, old64/new16, settings shell, EnderChest, pooled inventory and real Dump recovery persisted without replay. Each phase flushes and exits normally with official lime marker. Only the final C-terminal world is included in the final archive.
- Final independent runData: PASS,1 executed/10 UP-TO-DATE,51638 resources, written0/removed0. Complete SHA manifest identical to corrected r3/r4, manifest SHA256 `8ab4cb5bad2cc34a8540d9973786a4249f3d11c4678a9ed2793f526f495bec1f`.
- Global annotation parser:1188 declarations, including qualified annotations; no duplicate or unresolved IDs. New16 =13 default and3 opt-in restart methods.

### Findings resolved, with original evidence retained
Initial focused migration fixture incorrectly expected aMachine at L102; pinned source proves L101 and fixture now checks its actual line. Initial targeted run produced12 PASS/1 FAIL because typed crowbar could not recover a paid Hopper cover. A narrow Hopper interaction route now checks permission, plans exactly10000 work, removes and returns once, and uses existing host callbacks. Independent review found no confirmed P1/P2. The full13 native suite and affected focused tests were rerun after this production correction. Both original failure logs remain archived.

### Remaining boundary
The inherited Drawer parent formal native run remains1143 =1135 PASS/8 FAIL: six environment findings, WeightSensor's unclaimed old-property fixture, and LU's formal waiting16/got0 result. LU's same-source isolated pass does not erase that formal failure. No default whole-repository native gate was run for this stage; the owner schedules the combined gate with the next family. B04 is still open. Product push/PR remains blocked pending the parent's publication handoff; no merge occurred.

### Durable recovery
The final archive replaces the existing Hopper/Queue Library item, retaining the source-only prior version. It contains the complete current overlay, bounded Git bundle relative to final Drawer parent `59b50b6cbae7fe41405f23b10223b32fff61938c`, raw failure/pass logs, JUnit evidence, drivers and the single final restart world. Required parent archive: `libfile_204a7703a8508191b1b1393492b56e0d` version1, SHA256 `7c16d61869fefe93045f46a56daf999bdaab453df9027d0606b5d024db8e4703`; restore its preceding chain before importing this bundle. Runtime credentials and build/cache outputs are excluded.
