# B04 Codex P2 repair checkpoint — 2026-10-09

Source commit: `cf795f93f5bdaf96c113cf52d199bc0c9f14c2ec`. This is an open WIP stage, not B04 completion or authorization to merge.

## Review findings and bounded repairs

- [Sensor capability boundary](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4226772800): five container sensor families previously called convenience capability overloads that could fetch target state/entity through Level. SensorRuntime now obtains the existing ServerLevel neighbor chunk via getChunkNow, reads state/entity only from that loaded chunk, then calls the explicit state/entity capability overload. Missing neighbors retain the existing zero-reading semantics. No sensor formula or family expansion is included.
- [Transport compact packets](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4226772806): CatalogTransportBlockEntity now forwards nonempty packets to its existing handleUpdateTag decoder. This distinct transport host was not covered by the earlier MachineBlockEntity fix. Empty handling, payload validation, persistent schema and packet format remain unchanged.

Exactly four files were published: SensorRuntime, CatalogTransportBlockEntity, new B04SensorBoundaryGameTests and new B04TransportCompactPacketTest. Each remote file was read back and matched the approved candidate's complete contents, SHA256 and Git blob. No selector/Hopper candidates are included.

## Validation

- Three real encoded/decoded transport packet regression tests first failed by assertions, then passed. They cover successive six-side masks, malformed/empty payloads and preservation of recipient inventory/counters/origin. They are not a full rendered-client or ClientPacketListener acceptance test.
- Focused combination: **109/109 passed**, zero failures/errors/skips.
- Full test/build: **3475 Java XML tests passed**, zero failures/errors/skips. NeoForge 1415 ran in the successful retry. Core1729, migration328 and localization3 succeeded in the first invocation and were cached in the retry. Initial NeoForge process exit137 is retained as an interrupted attempt with unconfirmed cause; it is not described as proven out-of-memory. Reducing Gradle heap to512MiB permitted the bounded retry to succeed, with the test JVM still3GiB.
- Python gate tests: **53/53 freshly passed**. Content/locale/UI build gates passed without weakened assertions.
- New native boundary test is registered: it invokes all five SensorRuntime families across45 server ticks while requiring neighbor getChunkNow to remain absent and no UNKNOWN tickets. This is direct runtime-entry coverage, not placed-machine or physical-unload acceptance.
- The complete **637-test native attempt is INVALID / incomplete**: game process exited137, reporter COMPLETE marker and results.xml were absent, QA driver exit2. No pass count or native success is claimed for this new tree. Cause is not established; a bounded resource retry is being investigated.
- Previous complete636/632 passed/4 unchanged prerequisite failures applies only to source af9d4c99, before these P2 fixes. Supplemental normal-terrain/cross-JVM gates remain NOT_RUN due execution-environment control-session interruption; shutdown of earlier QA sessions was not confirmed. Their historical evidence is not substituted for this snapshot.

## Review boundary

This checkpoint requests independent review of the two concrete fixes while native validation continues. The review threads are not formally marked resolved. No PR merge. Client visual acceptance was canceled by the user and is outside this task; static rendering/packet checks remain in scope.
