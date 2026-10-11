# B04 Portal Cross-World Stage Report

**Stage:** B04 storage transport and automatic control — real portal cross-world resources, redstone control and lifecycle
**Date:** 2026-10-11
**Base commit:** `a64b03b419e845dff6f3e62ab11bde934691cd5c`
**Code base:** `c59939ea8cd71eb0cf3ad5f7eec3232df42ef7ef`
**Legacy commit:** `3703e40308c8c030763fd6297dea8b210d2a77b1`
**Base delta:** CLAIMS only; independent from unmerged thermal PR382

## Task

The B04 portal stage delivers real cross-world storage transport and automatic control for portals: redstone relay and lifecycle behavior across actual Overworld and Nether portals, six-face media relay for items, fluids and native energy, late cover installation, null-cache recovery, and physical chunk lifecycle for source and partner portals. This is a candidate stage on an active B04 package, not a package-closure claim. Historical P12-E08 S3 / S3b adjacency-and-sampling anchors remain permitted references for the sampling, latch and comparator lineage.

The scope intentionally excludes any claim of independent-process restart, all 19 survival acquisition paths, whole normal-tick no-load behavior, thermal dependency, or new sensor transparency / multihop delegation.

## Changed

Six Java paths were modified and three Java paths added.

**Modified**
1. `core/src/main/java/org/gt6modern/core/machine/portal/PortalRedstoneRelay.java` — adds the disable-path pending override (`stageFreshZero`), which overrides pending redstone and comparator arrays only; normal max latch and 20-hold / 21st-clear debounce preserved.
2. `core/src/test/java/org/gt6modern/core/machine/portal/PortalRedstoneRelayTest.java` — one unit regression for fresh zero overriding staged 15 while current stays until commit.
3. `neoforge/src/main/java/org/gt6modern/neoforge/machine/PortalRuntime.java` — calls `partner.stageFreshZero` on unregister and adds a read-only registered-endpoint accessor; it does not own the watcher or null-cache algorithm.
4. `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java` — portal-only wiring of raw three-media queries, tick and removal into the new facade; public capability policy wrappers unchanged.
5. `neoforge/src/test/java/org/gt6modern/neoforge/machine/PortalLifecycleTest.java` — two unit regressions: `registeredEndpointIsReadOnlyIdentityAccessor` (inactive/active-unregistered null, registered-endpoint identity, repeated read without mutation) and `runtimeUnregisterReleasesPairingAndZeroesPartnerPendingNotCurrent` (runtime unregister overriding pending while receiver current stays until commit); these are unit cases, separate from the native holders.
6. `neoforge/src/main/java/org/gt6modern/neoforge/machine/PortalCoverGameTests.java` — updates only the old two controlled same-level fixtures with actual portal BEs; no new cross-world route methods.

**Added**
7. `neoforge/src/main/java/org/gt6modern/neoforge/machine/PortalRelayAccess.java` — dynamic three-media facade, per-side wrappers, null mask, official weak-listener lifecycle.
8. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04PortalCrossWorldGameTests.java` — nine new native cross-world cases.
9. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04PortalLifecycleGameTests.java` — five new native lifecycle cases.

**Documentation**
- `docs/LEGACY_MAPPING.md` append (historical line anchors, classification table, modern parity notes)
- `docs/PARITY_MATRIX.md` append (parity rows, classifications, boundaries)
- `docs/reports/B04-PORTAL-CROSS-WORLD-STAGE-2026-10-11.md` (this report)

## Legacy references

- `src/main/java/gregtech/tileentity/portals/MultiTileEntityMiniPortal.java:111-165` `onTickStart` commits the pending sample at receiver tick start and, only when no fresh sample arrives, uses the 20-tick debounce; pending zero anchored at `disableThisPortal` `213-225` with fresh sampling at `170-181`; `328-335` `getDelegateTileEntity` / `isExtender` maps the modern delegated native-energy capability contract; `355-463` maps the item surface; `469-514` maps the fluid surface.
- `src/main/java/gregtech/tileentity/portals/MultiTileEntityMiniPortalTwilight.java:66-112` `findTargetPortal` / `addThisPortalToLists` (512m / tie-break). The Nether class was inspected for class-specific side lists and directed targets, but its 128m / x8 dimension rule is not what the modern D149 channel uses.
- `src/main/java/gregapi/tileentity/base/TileEntityBase01Root.java:210-225,288-292` adjacency / unloaded boundary.
- D149 keeps the modern Overworld-to-any-other-dimension / channel split, diamond activation and runtime pairing rebuild; D151 keeps the unsided max comparator, adjacent direct sampling and in-memory relay. No new DECISIONS entry.

## Behavior preserved

- Core stage-fresh-zero overwrites only pending redstone and comparator arrays; the normal max latch and the 20-hold / 21st-clear debounce are preserved. Runtime unregister overrides a pending sample so the next receiver commit differs, while the current value remains unchanged immediately at removal.
- Six-face media relay keeps exact actual target slot-limit match, complete `ItemStack` / `FluidStack` components, read / SIMULATE / EXECUTE conservation, both fluid drain overloads, and native energy packet counts with wrong-type / oversize rejection. Actual Chest, InfinityDrum 32067, PassiveBattery 14000 and replacement endpoints are exercised; the same held views resolve replacements.
- Null cache: initially unpaired portals recover on natural pair / reconnect, and an independently absent remote container recovers when it appears. Adjacent pairs were observed across 45 distinct ticks with no notification loop.
- Late cover installation: real source and target late item / fluid filters are installed through player interaction; the same initially uncovered held view follows the current covers. The item target is a catalog Chest 32745; the fluid target is a Bronze Fluid Pipe with a real filterable `SideAttachmentHost`.
- Cross-world control: mass storage 6996 and Progressmeter 31018 feed portal redstone to a real 1025 controller / 1026 shutter on receiving mass storage, with two natural stop / resume cycles and a held item receiver view progressing 2→4→6, without manual production ticks or temporary cover removal.
- Directed channel: the real third portal transports A1→B while B→A0; removing A0 makes B→A1 naturally; a different channel C stays isolated. The 512m distance / tie-break oracles in the existing core suite are retained.
- Actual source/partner save/unload removes the old BE; a source or partner non-FULL state advances 45 distinct natural gameTime increments with no query-forced load and no resource changes; the old three-media view rejects; explicit reload yields a different `LevelChunk`, new BE and new node, with activation persisted in both reload cases and the configured source cover persisted in the source reload case; natural pairing re-forms. After a source rebuild the old source-owner facades stay permanently dead; after a partner rebuild the old source views recover.
- Independent adjacent Chest query boundary: a FULL remote portal that is not block-ticking isolates capability queries for 45 natural ticks, with no UNKNOWN ticket, no transfers and no full 27-slot snapshot change. Explicit reload restores the same held view. This is a query-layer guarantee, not whole-BE normal-tick no-load or independent-process restart evidence.
- The old two-portal cover fixtures remain controlled same-level tests; real portal BEs were added so the original controlled assertions stay valid. All new route tests use real Overworld / Nether survival FakePlayer diamond activation and natural pairing.

## Intentional differences

None new. The inherited D149 / D151 entries are not erased and continue to govern the modern channel split and the unsided max comparator / in-memory relay. No reciprocity requirement and no scheduler changes were introduced. No multihop and no sensor-transparent delegation claim is made.

## Validation

- Existing focused Java: 43 total (20 core, 23 NeoForge). The core first attempt passed; the NeoForge test compile failed with GC thrash at a 256MiB daemon, then a 1GiB daemon retry produced a fresh 23 while the core 20 was reused. All outcomes retained.
- Python: fresh 53, exit 0.
- Main native baseline: 882 total, 878 passed, with four REQUIRED failures retained exactly:
  1. `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce` — `(14616249, -60, -11640449) Natural layer lifecycle requires normal terrain, not flat fixtures` (required, failed).
  2. `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` — `(14616249, -60, -11641255) Natural ore lifecycle requires normal terrain, not flat fixtures` (required, failed).
  3. `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks` — `(14616249, -60, -11641268) natural gate requires normal terrain` (required, failed).
  4. `verifytreeproductsafteractualserverrestart` — `(14616273, -60, -11640501) restart verification refuses same-JVM prepare/verify; stop and restart required` (required, failed).
- Two true original product failures: (1) the same legal `BlockCapabilityCache` / held item handler still changed a live remote chest 5→13 after the remote portal was removed; (2) unregister max-latch 0 could not override pending 15, so the next receiver commit was 15. The current value must remain unchanged immediately at removal and become 0 only on the receiver's next commit.
- Fixture / error chronology: expanded targeted 8/9 and coverage 9/10 kept six-face failures. The first masked message was a neighbor not AIR; the later unmasked earliest failure was a slot limit 99 versus hardcoded 64. A separate mutable-input alias oracle bug was real but not the earliest failure. Fixed by independent immutable pre-call snapshot and exact real target slot-limit comparison.
- INVALID distinctions retained: two default 60-second dedicated-server startup watchdog INVALID 0-case runs at `NativeRecipeEditBootstrap`. A bounded 180-second scratch-only final six-face run reached 1/1 PASS; that is not default-60 startup proof and is not reported as such.
- Targeted final: all 14 new methods and the old two cover cases have latest targeted PASS on retained historical source bindings. The most recent six-face pass used only the scratch bounded 180-second startup watchdog. No repository or runtime test timeout and no 45-tick assertion was changed. Current production bytes are unchanged since the first repair.

- Full Java `test build`: 4,047 fresh tests passed, with 0 failures/errors/skips (core 1,961; localization 3; migration 328; NeoForge 1,755), exit 0. All four Java test tasks executed; no cached test result is presented as fresh. The build completed in 29m20s.
- First complete native capture: 896 discovered, 888 PASS, 8 REQUIRED FAIL; COMPLETE present, no reporter error, no timeout; original 60-second watchdog, 1,625.853 seconds, capture exit 1. All 14 new portal cases passed in this run, but official comparison to the real 882 baseline exited 1 because four unchanged old unload cases also failed: `tpsmeterrealchunkunloadstopsoldpostcommits`, `physicallyunloadedchestreloadswithsavedcontentsandstaleviewsreject`, `drumclockphysicallifecycle`, and `crosschunkdoublechestpartnerunloadrejectsextenderfacade`. This capture is preserved and is not reported as a passing regression gate.
- Those four old cases then passed together in a fresh isolated targeted world, with unchanged holders, assertions and original 600/600/900/600-tick case timeouts. That isolation used the already bounded 180-second scratch startup watchdog and normal stop/exit 0; it did not replace the first complete capture.
- Final complete native capture, on one further fresh world with unchanged sources: 896 discovered, 892 PASS, the four original REQUIRED prerequisite failures above; COMPLETE present, no reporter error, no timeout; original 60-second watchdog and 1,800-second capture limit, duration 1,364.010 seconds, captured 2026-10-11 09:44:56 UTC. Capture exit 1 is retained for the four real failures. Official comparison against the actual 882/878/4 baseline exited 0: 14 added passing portal cases, no unexpected failures, no missing IDs, no changed failure messages or required flags. The four old unload cases and both old portal-cover cases passed in this same complete capture.
- The cause of the first complete run's four extra old failures is not established by the later successful isolation/repeat; no assertions were relaxed and no failures were added to a whitelist. All failed, INVALID and successful runs are retained separately. Normal server shutdown saved all dimensions; full-run forced-chunk evidence retains the native structure-grid entries rather than asserting a globally empty list.

Source binding: all nine changed Java paths have identical SHA-256 values in the final six-face targeted run, full Java build, both complete native captures and the JAR binding. Earlier targeted batches retain their own historical source bindings and are not presented as fresh runs of the final holder bytes. Only the three documentation paths were populated afterward. The 67,571 protected baseline blobs/modes, 64,746 resource files and 47,506 generated files were unchanged. The real legacy Git checkout remains at `3703e40308c8c030763fd6297dea8b210d2a77b1`, tree `a164302f62a326208fd2076de6fb7cdb0b4602ee`; `git fsck` passed and 21,743 working blobs/modes matched the pinned tree.

Built artifact: `gt6modern-neoforge-0.0.1-dev.jar`, 37,301,568 bytes, SHA-256 `814d19ece9c9222d80c889dab2ea33341d52aabb55a86c7e3cca911a22ff0c95`. Its 1,256 NeoForge class files and the embedded core JAR's 990 classes match compiler output byte-for-byte; changed NeoForge main sources also match the sources JAR.

## Documentation updated

- `docs/LEGACY_MAPPING.md` appendix — historical line anchors, classification table and modern parity notes.
- `docs/PARITY_MATRIX.md` appendix — parity rows, classifications and bounded-evidence notes.
- `docs/reports/B04-PORTAL-CROSS-WORLD-STAGE-2026-10-11.md` — this report.

Relative links from the ledgers point to this report under `docs/reports/`.

## Risks / TODO

- Nineteen registered catalog identities / channels are metadata only; 19 survival acquisition paths are not proven.
- The adjacent endpoint non-FULL case is a bounded capability-query isolation, not a whole normally-ticking no-force guarantee.
- Source and partner chunk reload evidence is same-JVM only; independent-process restart is not claimed.
- The bounded 180-second scratch startup watchdog is not default-60 startup proof.
- B04 remains ACTIVE; source-bound publication and independent review are pending.

## Next task

Package-level remaining acceptance and independent review for the B04 portal cross-world stage. No further implementation is proposed by this report.
