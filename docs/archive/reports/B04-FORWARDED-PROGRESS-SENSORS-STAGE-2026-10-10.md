# B04 — One-hop extender/bridge Progressmeter stage (2026-10-10)

## Task

B04 — Storage, transport and automatic control: existing Progressmeter 31018 one-hop forwarding through the eight existing extender/bridge profiles. This is a bounded functional stage within the retained sensor/control requirements of `PORTING_PLAN.md` and the active `PROJECT-DELIVERY-2026-10-03.md` package. Whole B04 remains **ACTIVE**, not COMPLETE_ON_MAIN; no all-sensor-forwarding completion is asserted.

The clean predecessor is `bb9608332b7752c363aca5a6221bcc177e788971`, tree `1d026902d334e1dba297ac2ca5dbc177f75fca52`. CLAIMS-only main `d62df58da932ce08ca963205804a1a286a3bdd76` registers exactly five code/test paths and these three documents. Commit/tree provenance is supplied by the coordinating owner and bound to the validator's clean snapshot; the intentionally git-less build mirror does not independently establish Git HEAD.

## Changed

- `neoforge/src/main/java/org/gt6modern/neoforge/machine/ExtenderTargetResolver.java`: package-visible progress target selection and exact-profile qualification; the existing `Target` record becomes package-visible without field changes.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorProgressMeasurements.java`: only world-level first-relay recognition, one-hop selection and invocation of the original leaf reader.
- New `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ForwardedProgressMeasurementsTest.java`: 13 focused tests using real registered BE types for qualification, sides, null/invalid world and host arguments, unsupported sources and leaf isolation.
- New `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ForwardedProgressSensorGameTests.java`: six operating native cases.
- New `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ForwardedProgressSensorLifecycleGameTests.java`: six lifecycle native cases.
- Append-only `docs/LEGACY_MAPPING.md` and `docs/PARITY_MATRIX.md`, plus this new report.

All production changes belong to NeoForge world target selection. Pure-core measurement/state arithmetic and the provider runtimes need no changes. Existing `resolve`, item/fluid facades and readers, `isExtender`, and the complete `measureSource` leaf remain byte-identical. No MachineBlockEntity, SensorRuntime, post event, core, registry, capability, recipe, generated-resource, schema or other-sensor edit is part of this window.

The Java candidates were produced through the authorized Viito `CodeBuddy-CN/deepseek-v4.1-flash` workflow, with planning/review and mechanical assembly by GPT. Requests and full raw responses were retained before parsing; rejected generated drafts are retained source-review history, not executed test failures. No model/service fallback is claimed.

### Exact candidate bindings

| Artifact | SHA-256 |
| --- | --- |
| Production + unit-test three-path patch | `48067096fb27d6589dee2b540e15af6469b7bd5332127727178e8f8328d92651` |
| Repaired operating native add-file patch | `ac823b04fa9aa006dfd1eef7af9e86ab3b3c8457eacf6683e7c8fbc99fbb587a` |
| Repaired operating native Java file | `f42b2ed5d88c7d5f00401ba84f2947a2a7751bacf0207b5af8d0e137855889dc` |
| Operating compile-only correction patch | `867c136d4d4965342d615367334aabee043fdc6557daa43b6bf56053adea2e5c` |
| Operating item fixture correction patch | `a7989352c77716d2c50e7be1bacc33e32b535eb3317c9f12ca9c6443038909fc` |
| Lifecycle v2 add-file patch | `62c98889ee896fcc350216ec2ad8a0a8be8404a174df461a7978655e133c5070` |
| Lifecycle v2 Java file | `89cfe78e8dd5acd1b1097f0c693a18bcb2ce60e39366065e403e4620c68b7d3f` |

These are source artifact bindings, not Git commits or independent-review results. The two modified production preimages are `a87de68f6a2739d21137757385f3e1e87b12e2578dda5103effe6643a3f2a4ff` (resolver) and `c4bb5f1a0c9848d30d5e95c82e45be074d96439e2e30a4dc9f1dd97af0f6d387` (measurement); the three test preimages are absent. The historical document preimages are `fcd2d499a0390fd4e8bfe4cd5e3a9b281431a93151c485091f5693eeb43b3402` and `adc4013fc1183311a3d9015deac7563fb5b4e2ade4cc2af0dd0b7b64a56c9284` respectively.

## Legacy references

Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`; paths are under `legacy-reference/src/main/java`. Legacy source is LGPL-3.0-or-later; this is a behavioral adaptation, not a whole-tree copy. Modern code remains AGPL-3.0-or-later.

- `gregapi/tileentity/base/TileEntityBase01Root.java:210,219–225,288–292`: adjacent delegation before provider selection, opposite access face, non-delegating target lookup and unloaded-chunk default.
- `gregapi/tileentity/machines/MultiTileEntitySensorTE.java:124–160`: server Post, delegated terminal, signed-int binding, averaging/latest maximum and modes including FULL's 0>=0.
- `gregtech/tileentity/sensors/MultiTileEntityProgressmeter.java:43–58`: progress provider followed by vanilla mob-spawner delay / `Long.MAX_VALUE` fallback.
- `gregtech/tileentity/extenders/MultiTileEntityExtender.java:143–149,405–422`: Universal/INV-item-pipe transparent delegation, separate CONTROL interface path and front/second selection.
- `gregtech/tileentity/extenders/MultiTileEntityBridge.java:127–138,382–399`: corresponding transparency and opposite-access target.
- `MultiTileEntityExtenderController.java:30` and `MultiTileEntityBridgeController.java:30` in the same directory: explicit progress-interface declarations; these do not limit the transparent Universal/INV delegation path.
- `MultiTileEntityFilter.java:90`, `MultiTileEntityFilterPrefix.java:101`: self-delegating filters; `gregtech/tileentity/portals/MultiTileEntityMiniPortal.java:328–335`: paired portal delegation and paired-only extender identity.
- `gregtech/loaders/b/Loader_MultiTileEntities.java:1954–1975`: all eight exact profile IDs and mode masks.

## Behavior preserved

### Qualification and world boundary

| Relay profiles | Allowed progress terminal |
| --- | --- |
| Universal 30255 / 30755 | Every already-supported direct provider, including vanilla spawner. Unsupported terminals remain 0/0. |
| INV/BOTH 30000 / 30002 / 30500 / 30502 | Actual catalog ITEM_PIPE or Brass item-pipe targets. Catalog item pipes supply progress; Brass routing eligibility does not create telemetry and its leaf remains 0/0. |
| TANK 30001 / 30501 | No forwarded progress. |

The sensor sends `inputSide.getOpposite()` to the first relay. Extender access==front selects second; any other access selects front, with equal facings still legal. Bridge always chooses access.opposite. The resolver keeps terminal face=outbound.opposite even though current progress leaves do not require that face. Null input remains rejected by the outer sensor gate.

Only current loaded chunks and live BE identities are accepted. Removed/missing source, stale relay host and non-FULL source/relay return no reading. No second relay, bridge, filter or paired portal is followed; returning to the sensor terminates at an unsupported leaf. There is no cache, other-face/network scan, provider tick, transfer, recipe discovery or save/load operation in the measurement path.

All existing provider formulas and units remain intact: mass-storage whole count, redstone progress, electric packet accounting, D167 catalog item-window/fluid-epoch projection, both barrel clocks, and signed live spawner delay with raw `Long.MAX_VALUE`. Existing sensor saturation, Post-only commit, value averaging/latest maximum, mode output, panel/sync and dirty behavior are reused. Unavailable raw 0/0 does not force output off: FULL remains 15, and averaging may retain prior values.

### Operating fixtures: synchronous evidence and natural time are separate

The six native test IDs are:

1. `forwardedUniversalProviderMatrix`: two Universal profiles × nine real terminal representatives.
2. `forwardedRestrictedProfileMatrix`: four INV/BOTH and two TANK profiles × the same nine representatives; only the real item pipe succeeds for INV/BOTH.
3. `forwardedSixInputsAndLiveRotation`: six input directions, access==front and !=front, equal facings, live front/second changes and bridge invariance, with unequal positive mass-storage readings and exact selected position/BE/face.
4. `forwardedCatalogBarrelNaturalPost`: catalog barrel 32070 through Universal Extender 30255.
5. `forwardedBronzeBarrelNaturalPost`: Bronze barrel 32102 through Universal Bridge 30755.
6. `forwardedNaturalAverageLatestMaximum`: three natural Post commits after live selection among mass 6, spawner 18 and mass 14.

The nine terminal representatives cover seven provider families: mass storage, redstone, electric wire/cable, catalog item pipe, catalog fluid pipe, catalog/dedicated barrel and vanilla spawner. The matrices naturally wait for actual server gameTime%20==10, then execute their loops synchronously. Real packet reception, inventory/handler movement and explicit synchronous provider tick calls establish the readings. The item case invokes its real ticker twice in the same eligible epoch: first to settle received-side state, then to route exactly one item. No game time or telemetry counter is fabricated. Barrel matrix state is deliberately restored to 7/0; spawner delay is deliberately seeded. These establish target routing and repeated-read purity against the real providers, not naturally elapsed transport or fermentation scheduling. Source and auxiliary NBT/state checks preserve contents, components and telemetry during repeated reads. Brass qualification is unit-covered, not a new positive native progress provider.

The two natural fermentation cases use actual loaded recipes: `potion_thick`→`potion_weakness` (2→1 mB) and `milk`→`spoiledmilk` (2→2 mB). They observe natural discovery 0/41, increments through 41/41, the full tick and completion 0/0 with exact fluid output. HIGHEST Post observes the source and confirms ordinary ticking has not yet committed the new sensor sample; the following HIGHEST Pre checks production LOWEST Post's result. Threshold, percent, FULL, non20 timing, panel state, six physical signal/direct-signal queries and a real lamp are included. No explicit ticker or manual commit substitutes for these natural observations.

The averaging case uses averaging length two, not three: the three successive raw samples 6,18,14 commit averages 3,12,16. The maximum comes from the latest source, including normal saturation of the spawner's `Long.MAX_VALUE`, rather than averaging maxima. The spawner is a stable no-player terminal in this test; natural countdown activation remains the predecessor's direct-clock evidence, not a newly repeated forwarding-countdown claim.

### Lifecycle fixtures and proof limits

The six lifecycle IDs are:

1. `forwardedReplacementRejectsStaleRelay`: natural spawner sampling, actual source removal and same-position replacement with distinct delay, actual relay replacement and retained stale-reference rejection. After real replacement, a bounded clearRemoved/try/finally check isolates the live-chunk identity guard; it does not replace physical removal evidence.
2. `forwardedRejectsRelayChainsWithoutLoadingDownstream`: extender, bridge, filter, active paired-portal blockers and a finite sensor-return leaf. Eight natural Post observations retain absent downstream chunks and no UNKNOWN tickets.
3. `forwardedSourceNonFullKeepsFullMode`: loaded sensor+relay, source non-FULL for 45 natural Post commits, raw 0/0 and FULL=15, stable saved source and retained identity recovery.
4. `forwardedRelayNonFullKeepsFullMode`: three distinct chunks; sensor and positive source remain FULL while relay is absent. Held-relay direct resolution is also rejected through the same 45-Post window.
5. `forwardedExtenderPhysicalReload`.
6. `forwardedBridgePhysicalReload`.

The non-FULL and chain fixtures keep relevant chunks FULL-only and explicitly call `SensorPostTickEvents.register(sensor)` once after absence is established. Subsequent samples are production natural Post events. This is explicit fixture registration, not proof that a non-block-ticking host registers naturally. Retained BE identity at non-FULL is not described as physical destruction.

The two physical cases use normal ticking forced chunks, without manual registration/commit/ticker. They establish old source, relay and sensor all removed; capture final panel/ring after removal; explicitly recover a new LevelChunk and three new BEs; and restore front/second plus last-saved panel/ring. Old objects stay frozen, and the recovered sensor advances its ring with one dirty event per natural sample. Reload evidence is separate from detached save/load shells or retained non-FULL identities.

The portal rejection fixture contains one physical portal BE, with test-owned same-level A/B `PortalEndpoint` registrations and its real active runtime. It asserts paired state and an absent concrete downstream target. This proves refusal to traverse a paired portal; it does not prove cross-dimension pairing discovery or two physical portals' lifecycle. Cleanup removes only test-owned nodes and fixture resources.

Before any source-only v1 native execution, static review identified an unrelated vanilla comparator path: `Level.updateNeighbourForOutputSignal` checks its first neighbor but can query a second position through a conducting relay. The final fixture turns NORTH, placing the source outside that straight second hop and asserting the relay's real conductor property. This is a narrow fixture repair, not a resolver change or an observed runtime failure. Resolver loaded-only evidence must not be generalized into an all-layout promise about unrelated vanilla callbacks.

## Intentional differences

None newly introduced. Existing modern loaded-only/live-identity policy, D167 provider accounting lifetimes and all previously recorded provider differences remain unchanged. The bounded stage does not claim full legacy parity for unsupported providers or other sensor types. Manual client visual acceptance is waived; automated panel/renderer/resources/codec/server-synchronization checks remain applicable.

## Validation

**Evidence cutoff: 2026-10-10 12:50 UTC.** Evidence capture key: `b04-forwarded-progress-validation-20261010-1203`. Tests below belong to the final bound candidate; predecessor results are used only for explicit comparison.

### Final results

| Gate | Observed result |
| --- | --- |
| Focused NeoForge `:neoforge:test` selectors | **306/306 freshly PASS**, exit 0, zero failures/errors/skips; includes all 13 new unit tests plus existing extender, provider, sensor, panel, capability, transport and barrel regressions. |
| Official-command targeted lifecycle | **6/6 PASS**, exact method metadata and lime markers, normal stop / process exit 0. Bound v2 Java `89cfe78e8dd5acd1b1097f0c693a18bcb2ce60e39366065e403e4620c68b7d3f`; no executed lifecycle failure or runtime fixture repair. |
| Official-command targeted operating-r2 | **6/6 PASS**, exact method metadata and lime markers, normal stop / process exit 0. Final repaired Java `f42b2ed5d88c7d5f00401ba84f2947a2a7751bacf0207b5af8d0e137855889dc`; no further source correction after this capture. |
| Full `qa/gametest_gate.py run` | **811 discovered/reported cases: 808 PASS, three required prerequisite FAIL**; native `discovered.tsv`, `results.xml`, `COMPLETE` and consistent terminal evidence retained. Driver exits 1 for the actual required failures. All 12 forwarded IDs PASS. |
| Full Gradle `test build` | **3,981 Java tests PASS**, zero failures/errors/skips, exit 0. **1,710 NeoForge fresh**; **2,271 UP-TO-DATE/reused** = core 1,940 + migration 328 + localization three. This is not an all-fresh Java run. |
| `python3 -m unittest discover -s qa/tests -p test_gametest_gate.py` | **53/53 freshly PASS**, exit 0. |
| Protected source / resource comparison | **89,308 protected paths, zero drift**, including generated resources. No datagen rewrite or new generated-content claim is made. |

The full native command is the repository's official driver, `python3 qa/gametest_gate.py run --repo-root <repo> --report-dir <fresh-report> --timeout 1800`; it launches `./gradlew :neoforge:runGameTest --no-daemon --console=plain -Pgt6GameTestReportDir=<fresh-report>`. Targeted development captures are kept separate from this full native reporter gate. Full aggregate tests use the existing configured Java 21/Gradle runner and normal `test build` tasks.

### Exact old-ID comparison and residual required failures

Against the **799-case** direct-clock predecessor, the full capture adds exactly the 12 forwarding IDs above, removes none and changes one old status: `verifytreeproductsafteractualserverrestart` **FAIL→PASS**. That result uses the existing world; it is not evidence of a fresh independent process-restart scenario. The comparison does not assert every old status was unchanged. Existing direct-clock 11, pipe 14, electric seven, predecessor Progressmeter five and pressure 16 cases all PASS.

The three remaining required failures are still actual normal-terrain prerequisite failures, not skipped or reclassified as passes:

- `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`
- `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`
- `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`

No full-green native, independently repeated restart, human multiplayer or waived-client-visual completion claim is added.

### Retained unsuccessful development attempts

1. Initial operating source `45475685f3a15a210931f5faddc05b8b68d477e7adf155dc1c250e8e1551b18a` fails `compileJava`, exit 1, with **ten package-access errors** from machine-package test access to transport `fluidPipeRuntime`/`itemPipeRuntime` and their inaccessible methods. No operating native run starts from this source. Same-model repair 23 changes only the test: public fluid handlers retain exact 1650/150 mB observations; full-metadata equality retains item inventory, counter/window, transfers, received-side and mask purity instead of an inaccessible duplicate runtime snapshot. Production APIs are not widened.
2. Compile-repaired source `2888a9a4ba037f512b18bd0323c9a0240e65f5a65edf1cf47cc95c9771ce2882` compiles but its first targeted case, `forwardedUniversalProviderMatrix`, **FAILS** with `item pipe slot 0 not empty after sync tick`. The driver stops at the first red; the other five cases are **not run** in this attempt. Normal server stop / process exit 0 does not turn that test failure into a pass.
3. Diagnosis confirms the existing item provider routes only at gameTime%10==0 and must first settle received-side state. Same-model repair 24 waits naturally for gameTime%20==10 before the synchronous matrix loops and invokes the actual item ticker twice in that epoch. Empty pipe, chest count one, reading 64 and full read-purity assertions remain. No game time, production algorithm or telemetry counter is fabricated. This final source passes all six cases in the fresh operating-r2 capture and all six again in the complete native gate.

The source-only lifecycle v1 straight layout was never executed: static review found an unrelated vanilla comparator second-hop load risk through the solid relay, and the approved corner layout corrected that fixture before the successful lifecycle capture. It is not a fourth failed runtime attempt. Rejected generated drafts and memory-admission waits are not runtime test failures. No model fallback occurred.

### Evidence files and scope

The final `validation-result.json` is SHA-256 `a44df47bf3183c10fddd6945360d91c559197c6f763a1e6cbd1ca3d090dc78bd`. The frozen source-generation provenance contains **122 files / 2,085,734 bytes**, with manifest SHA-256 `8bb6e18710f96e0bf584c41363fa5f26fc5930ba915b40d1b4d9f0b7f8809483`; original requests/raw responses, rejected candidates, repairs 23/24 and never-run lifecycle v1 remain retained.

The capture retains `focused-result.json`, `native-lifecycle/targeted-result.json`, `native-operating/targeted-result.json` (failed first attempt), `native-operating-r2/targeted-result.json`, compilation logs/exit records, `full/native-result.json`, `full/native-per-id-comparison.json`, `full/native-report/{discovered.tsv,results.xml,COMPLETE,summary.json,console.log}`, `full/test-results.json`, `full/python-tests.log` and `full/protected-source-drift.json`. Source bindings and original/model-corrected candidates remain available with the coordinating owner. Validation JVMs have exited.

The documentation preparation itself used static source and append/preimage checks only, with no JVM or shared-source write. The two existing document byte prefixes and unchanged `DECISIONS.md` are separately verified; final publication and independent review remain subsequent gates.

## Documentation updated

`LEGACY_MAPPING.md` and `PARITY_MATRIX.md` receive append-only stage sections. All old bytes remain prefixes of the new files, including historical counts and B00 aggregate totals. This report is new. `DECISIONS.md` is unchanged, including D167. The eight-path claim is not expanded.

## Risks / TODO

- Exact-source publication/backup and independent review remain pending; no merge or COMPLETE_ON_MAIN claim.
- Other B04 sensor forwarding remains open, including electrometer/laser/pressure wiring and environment-coordinate/weight special-terminal semantics. Portal sensor forwarding and its cross-dimension loaded/lifecycle contract are separate work.
- Brass item-pipe and named Bronze transport progress telemetry remain absent; route eligibility is not a provider implementation.
- Basic-processing progress remains paused for B02's authoritative phase/work and successful-output contract. A ticks/duration approximation does not establish legacy OUTPUT_BLOCKED work/work.
- B03 battery/charger already exposes usable source getters but requires the narrow ownership handoff; axle/gearbox needs authoritative current-power and prior-epoch RU telemetry. These are distinct from waiting for all B03 work.
- B07 requires a read-only live, valid part→controller target contract that preserves side; B08 requires real completed neutron counts/rod maxima and lifecycle evidence. Generic machine shells do not satisfy these sources.

## Next task

Finish this same validated candidate's exact-source publication and independent review. Do not begin another sensor stage or close the whole B04 package from this report.
