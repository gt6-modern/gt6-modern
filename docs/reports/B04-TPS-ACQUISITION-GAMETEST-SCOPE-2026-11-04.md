# B04 TPSmeter acquisition GameTest scope — 2026-11-04

Base main: `b4d8939949298476f9b9610e3dfd9091416a0d61`. Owner: GPTdot, within B04. This is a test-maintenance stage, not a new delivery package or B04 closure.

The full native run reported by the parent had 1,653 passes and 14 failures among 1,667 tests; that report is context, not a new run here. `paidTpsmeterReadsNaturalServerTickBoundary` currently assumes the naturally sampled value cannot exceed 2,000 and configures `SMALLER` at 2,001 while requiring the lamp on. The fixed maximum is a reporting scale, not an admission cap. Pinned `legacy-reference/src/main/java/gregtech/tileentity/sensors/MultiTileEntityTPSmeter.java` computes `(20 * 100000) / deltaMillis` for positive deltas, falling back to 2,000 for non-positive deltas; it does not clamp fast readings. `core/src/test/java/org/gt6modern/core/machine/sensor/B04TpsMeasurementWindowTest.java` independently verifies 10,000 / 2,000. `SensorRedstoneLogic` compares the actual sampled value with the configured set point, so a 2,001 threshold does not imply the lamp is always on.

## Exact implementation scope

Only `paidTpsmeterReadsNaturalServerTickBoundary` and necessary local test support within `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04SensorAcquisitionGameTests.java`, and this report's validation status. Preserve the real paid assembly, placed sensor, natural Post tick, fixed reported maximum, actual panel and all-face output/lamp assertions. Derive the expected comparison from the observed natural reading with the actual panel conversion; retain meaningful positive and negative output assertions where feasible without assuming a particular wall-clock rate. Do not clamp production, fabricate runtime sampling, change other tests or paths, or alter shared `CLAIMS`/`DECISIONS` beyond this registration. If a production defect or wider path is needed, report it first.

Scope must receive ordinary independent review, merge and synchronization before test edits. Preserve all existing claims including #537 and B03; parent coordinates the native JVM.

## Validation required

Compile and run required full Java test/build checks against the final code tree; run the exact renamed/unchanged native method ID plus suitable targeted TPS and sensor-control regressions with real server tick sampling. Record source head/tree, commands, actual bound IDs and terminal outcomes. Report unrun full GameTest and multiplayer honestly; do not treat a full build as native test evidence or a stage as B04 completion.

## Validation — 2026-11-04

Code commit `6d2fd8d0a1a0b07556b7f329b49f8254a6bd027f`, tree `829a75a117091295b0135e601edc0789b02d69df`. Only the named GameTest method changed. Real paid assembly, natural Post sampling, the fixed reporting maximum, sampled panel values and actual all-side/lamp output remain; the expected `SMALLER` signal follows the current sampled panel value rather than assuming the sample is capped.

- Java 21 `./gradlew :neoforge:compileJava --no-daemon --max-workers=1`: passed (1 task executed, 2 up-to-date).
- Java 21 `./gradlew build --no-daemon --max-workers=1`: passed in 21m 6s (7 tasks executed, 49 up-to-date). Core and NeoForge XML contain 2,394 and 2,690 tests respectively, with zero failures, errors or skips; counts include reused tasks.
- Java 21 `./gradlew test --no-daemon --max-workers=1`: passed (24 tasks up-to-date).
- In an isolated real dedicated server, the following IDs were individually launched and each bound to its own structure and passed: `paidtpsmeterreadsnaturalservertickboundary`, `tpsmetercommitsonrealposttick`, `tpsmeterreplacementatpostprunesstaleoriginal`, `tpsmetersurfacesreadingontickboundary`, `paidchronometerreadsactualdaytimeandrestoresworld`. These receipts do not establish that the observed TPS reading exceeded 2,000; the existing deterministic core test `fasterPositiveWindowIsNotCappedAt2000` covers the uncapped formula.
- Full GameTest and multiplayer were not run in this stage. The parent-reported 1,667-test run and 14 failures above remain historical context; this stage does not claim they all passed.

This report-only update changes no code or test inputs; the named code-tree evidence applies to it. Independent ordinary Codex review is required on the updated PR head.
