# B04 packet and Chest safety combined validation — 2026-10-09

## Scope

Validated source commit: `af9d4c99c45131d29cd1ce4f0a3fa883c0ac544a`.

This is a validated development stage of PR #381, not completion of B04 and not authorization to merge. The current stage adds compact block-entity packet dispatch and preserves the prior default stack size of 64 for the three Chest item registrations until a lossless legacy-stack migration is available. The Chest rollback does not restore items already lost by an earlier build.

Compared with the previous 636-test native snapshot, the frozen tree differs in two production files (MachineBlockEntity and Gt6Items), two platform test files (the new compact-packet tests and the Chest host test), and the previously validated ExtrusionPrefixSourceParityTest oracle correction. No generated resource changed.

## Aggregate gates

- Full `test build`: **PASS**, 5 minutes 44 seconds; 56 actionable tasks, 7 executed and 49 up-to-date.
- Java XML total: **3,472 tests**, zero failures, errors, or skips.
- **1,412 NeoForge tests ran in this invocation.** Core 1,729, migration 328, and localization 3 reused previously successful results; they are not described as fresh runs.
- Python gate-tool tests: **53/53 freshly passed**.
- Build validation included locale validation (3 catalogs, 30,369 translations) and the machine UI extraction gate. Up-to-date verification tasks retained their normal Gradle input checks; no gate was disabled or loosened.

## Complete native registration gate

The unmodified native gate ran the entire registered list with a 4 GiB game heap, a 1 GiB Gradle heap, one worker, and the existing 900-second process timeout.

Result: **636 total, 632 passed, 4 required failures, process exit 1**. The report is complete and valid, but the full native gate is not all-green.

Exact-ID comparison against the previous complete 636-test run found no missing tests, new failures, changed failures, or required-flag changes. The same four required failures remain:

1. `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`: normal terrain required, flat fixture rejected.
2. `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`: normal terrain required, flat fixture rejected.
3. `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`: normal terrain required.
4. `verifytreeproductsafteractualserverrestart`: same-JVM prepare/verify rejected; an actual stop and restart is required.

These failures were not removed, skipped, made optional, or treated as passed.

## Supplemental normal-world and restart gates

**NOT_RUN / environment blocked.** An isolated ordinary development server successfully started a fresh normal-terrain world with seed `602214076000`. No new EULA acceptance was written. Before any supplemental test could execute, the separate command process could not reach the server's local RCON endpoint because its execution environment was isolated. The launch session had closed standard input, so it could not accept console commands. Supported process inspection also could not identify the server across the isolation boundary.

No second server was started. The first server's shutdown has not been confirmed; its QA world and logs have been retained. No normal-world or cross-JVM restart success is claimed for this snapshot. The intended remaining sequence is the three natural-world tests, followed by successful tree-product preparation, save/stop, a new JVM using the same world, and restart verification without repeating preparation.

## Snapshot integrity and review boundary

All **19,310 source files and 47,370 generated files** in the recorded manifests retained their pre-run hashes through aggregate and native validation. The native registration count remained 636; compact-packet coverage was added to platform unit tests.

This evidence supports independent review of the current coherent development stage. It does not establish complete B04 delivery, complete acquisition for every source variant, unrestricted legacy-stack migration, genuine multiplayer acceptance, or completion of the four supplemental world/restart gates. Client visual acceptance is outside this work's requested scope.
