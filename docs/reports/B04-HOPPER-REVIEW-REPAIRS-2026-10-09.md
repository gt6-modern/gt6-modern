# B04 Hopper review repairs — 2026-10-09

## Task
B04: address review comments 4227466862 (loot) and 4227466871 (top cover) on PR #381. Integrated into the recovered 6af3804 working tree after exact base-hash checks; publication is tracked separately.

## Changed
CatalogHopperBlock calls normal loot evaluation once and attaches hopper settings only to surviving self-item entries, preserving list order, counts and unrelated components. HopperWorldRuntime applies the current owner’s UP access policy and item filter before loose-stack inventory/entity mutation.

## Legacy references and behavior preserved
Pinned legacy 3703e40308c8c030763fd6297dea8b210d2a77b1: MultiTileEntityHopper.java:190–208 and MultiTileEntityQueueHopper.java:177–193 directly pick up world items into an empty slot. Queue uses only its last slot; ordinary Hopper searches empty slots in reverse. The existing modern 64/item-max admission independent of lowered mode remains unchanged. No geometry, comparator or other-family behavior is changed.

## Intentional differences
The new loose-item cover gate enforces this project’s existing covered capability access contract. Legacy loose pickup directly used WD.suck and did not apply that gate; this is a modern consistency repair, not exact source parity.

## Validation
The same 50 tests ran against separate RED/GREEN class directories using the real NeoForge forgejunitdev registration harness and a private dependency snapshot. Mechanical extraction of old logic produced 47 passes and three expected assertion failures: empty loot manufactured a self-drop; rejected filter/shutter stacks were accepted. Fixed code passed 50/50 (19 core, 31 platform), with no skipped tests. The previous 47 tests and three new regression methods were all discovered.

Tests cover both templates, retained settings without inventory, multiple self loot entries/counts/components, real Item Filter and Shutter policies, queue tail/ordinary reverse-empty slots, lowered-mode 64-stack pickup and full inventories. Static review confirms actual getDrops and exchange/pickup call sites use the tested helpers and current owner UP predicate. Helper tests do not constitute real explosion/RNG or ItemEntity tick execution; native remains NOT_RUN. The historical isolated run did not modify shared source files.

## Risks / TODO
World-level explosion and loose-item execution remain unverified. Comparator inventory fullness is not added: legacy MultiTileEntityBlock.java:210–211 falls back to sided weak power; TileEntityBase06Covers.java:405–418 returns cover output/default zero. Current Minecraft ComparatorBlock#getInputSignal first reads DiodeBlock’s Level#getSignal and replaces it only for analog-output blocks. No B04 decision requiring all-storage fullness was found.

## Documentation updated
This report only; no change to LEGACY_MAPPING.md, DECISIONS.md or PARITY_MATRIX.md in this isolated candidate.

## Next task
Run the combined final validation gate before publication.

## Recovered-tree integration validation (2026-10-09 12:16 UTC)

The exact reviewed two production files and regression test were integrated into the recovered `6af3804` working tree with the sensor persistence repair present. Official Gradle focused tests freshly passed 50/50 (19 core, 31 NeoForge), zero failures/errors/skips. All three sensor repair paths remained byte-identical throughout. No native or full-suite result is claimed by this focused run.

## Combined sensor, Hopper and contract repair validation (2026-10-09 12:31 UTC)

This final checkpoint supersedes the pending combined-gate instruction above. It combines the three sensor persistence files, four Hopper repair files (including this report), and four contract/census corrections on source6af3804 with coordination-only headb7126731. No Quad80, USB or MassStorage candidate is included.

Sensor persistence repair addresses review4227466866: the runtime reports actual persistent sampling and MachineBlockEntity marks dirty only for such a sample; TPS transient-window ticks and unsupported sources do not force persistence. TPS post-phase commits and compact packet handling remain. The five regression tests first had three assertion failures and two passes; the official focused combination then passed88/88. These are detached-host tests, not native world tests.

The independent Extruder helper now resolves the seven real native pipe prefixes while retaining all25 source calls and quantity, energy, duration and predicate assertions. The cover lock preserves all31 earlier entries and adds75 pinned selector textures; the visual census changes only the two Hopper templates from single to multi-variant (total9176 unchanged, family count9 to10), with the prior fields and families retained. All four contract corrections passed16 focused tests.

Full test/build completed successfully in9m44s, exit0: **3611 Java tests freshly executed**, zero failures/errors/skips (core1808, localization3, migration328, NeoForge1472). All four test tasks ran; Gradle39 executed/17up-to-date is task metadata, not a cached-test count. Python53/53 freshly passed. The frozen19901 source,47366 generated and21743 legacy files retained every hash through the gate; the seven sensor/Hopper repair paths remained unchanged. The built NeoForge artifact SHA256 is1142ff7cfa28dafc2ad31318f634e32d464798a1a4056f6e70f7490006ec9a3b.

The three concrete review findings have source repairs and the above regression evidence. The comparator suggestion was answered with pinned source-contract evidence in discussion reply4229923657; that is not a reviewer acceptance or formal resolved state. Native was **NOT_RUN** for this final tree. Earlier637 invalid attempts and normal-terrain/restart limitations are not replaced by fresh native proof. Complete B04 remainsWIP; this checkpoint requests independent code review, not merge or package completion.
