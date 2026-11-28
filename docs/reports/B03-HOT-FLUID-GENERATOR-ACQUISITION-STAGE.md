# B03 HOT exchanger acquisition stage

Implementation branch: `agent/dot/b03-hot-fluid-generator-acquisition`, base `b43ccd6f1e44d688376ff88796d9b17149873aef` (#565 scope merge). This stage does not complete B03.

## Behavior and source

Pinned GT6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `Loader_MultiTileEntities.java:709–717`: eight HOT exchangers 9103/9107/9108/9109/9153/9157/9158/9159 retain `PCP/OwO/PMP`, non-mirrored source flags and one output. Four lead plates, two copper pipes, one casing and one copper plate component are consumed; `GT_Tool_Wrench.java:59` specifies 800 container-crafting wear. Existing role/wear adapter supplies this behavior.

All added production behavior belongs to NeoForge datagen; no core changes. Existing registered copper pipes 26101/26103 are used rather than fabricated material forms. ANY.Cu plate choices are copper and annealed copper; ANY.W casing choices are tungsten and sintered tungsten. Annealed copper pipes are not registered and are not claimed. Inputs are supplied registered parts, tools, fuel and water; upstream self-sufficiency is outside this stage. Existing output stack64 compatibility is retained.

## Test reachability

Changed production method `B02ToolManufacturingRecipeProvider.hotFluidGeneratorRecipes`, called by `run`, is covered by `B03HotFluidGeneratorManufacturingRecipeProviderTest.eightRecipesUseRegisteredPartsExactSourceFlagsAndStableBytes`. Existing provider public methods retain existing tests; pure datagen is additionally subject to double-run byte verification. Native scenarios are `B03HotFluidGeneratorAcquisitionGameTests.allEightExchangersPayPartsAndWrenchThroughActualTake`, `invalidPartsAndMissingInputsNeverPay`, and `acquiredExchangerFeedsActualBoilerAndTurbine`. These use actual vanilla menu TAKE and actual acquired placement. Source assertions: `B03HotFluidGeneratorManufacturingSourceParityTest.eightPinnedExchangersRetainExactManufacturingContract`.

No structural clone or new production class over800 lines. Small fixture helpers are local stateless setup; no second runtime/lifecycle implementation. No DECISIONS/LEGACY_MAPPING/PARITY_MATRIX changes are required by this bounded scope.

## Validation

Logs are retained at `/tmp/b03-hot-evidence`. Initial red attempt failed before test execution because the system runtime lacked javac. Full JDK21 was selected from `/workspace/toolchains/jdk-21.0.11+10`; datagen initially failed TLS trust and was restarted with the environment CA trust store. A concurrent test/datagen compilation caused missing output classes; sequential verification is required. None of these attempts is reported as a passing test.

Java 21 `./gradlew test build --no-daemon` passed: 5,393 tests in 1,094 XML files, zero failure/error/skip, with NeoForge and migration provider/source tests included. Full run log: `/tmp/b03-hot-evidence/full.log`.

Two `:neoforge:runData` executions succeeded. The first produced only the eight new JSON files relative to the baseline; the second wrote zero files and SHA-256 comparison of all 51,796 generated files found zero differences (`generation-first.json` / `generation-second.json`). The `b03` recipe directory contains 57 files. The provider-specific `b02` directory count of 31 is not the total repository B02 payload count.

The three native scenarios were run individually against an isolated acceptance server. Their individual final lime beacon states were checked through server commands after each run (red beacon absent): all eight paid crafts and wrench wear, invalid parts without payment, and the acquired exchanger feeding the actual boiler and turbine passed. These are targeted GameTests, not a full GameTest suite. Initial overlapping commands yielded no attributable receipt and were rerun serially. Server log `/tmp/b03-hot-evidence/native-retry.log`. Existing #563 runtime/lifecycle evidence is reused only for unchanged runtime behavior; this report does not claim a new lifecycle run or process restart. Issue #569 remains separate author-reported full GameTest crash evidence.
