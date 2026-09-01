# T128 RM utility recipe-map identity 分片报告（2026-08-31）

## 范围

- 固定旧源：`GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`。
- 唯一旧源范围：`src/main/java/gregapi/data/RM.java` L98、L103、L104、L105、L106、L108，共 6 个 T120 recipe-map 候选。
- 本分片只裁定 recipe-map **身份**，不迁移配方、不补机器运行时、不新增未被当前代码消费的 `StarterRecipeMaps` 常量。

## 逐项裁定

| 旧源行 | 旧符号 / legacy id | 裁定 | 现代身份 / 阻塞 | 边界 |
|---|---|---|---|---|
| L98 | `PressureWasher` / `gt.recipe.pressurewasher`（`Debarker` 同 map 别名） | `UNREVIEWED` | 常量是 `gt6modern:pressure_washer`，但 D075 catalog 是 `gt6modern:recipe_map/pressurewasher`；bridge 产生 `.../pressure_washer`，join 不等 | 不修改 canonical bridge/runtime；不能仅凭常量存在结案 |
| L103 | `Furnace` / `mc.recipe.furnace` | `MODERN_REPLACEMENT` | `StarterRecipeMaps.FURNACE` → `gt6modern:furnace` | **仅 identity**；vanilla smelting-table mirror、GT 直加/监听器、datapack recipe 与运行时均未证明；D083 输入侧 component 匹配阻塞继续有效 |
| L104 | `Microwave` / `gt.recipe.microwave` | `UNREVIEWED` | 当前无 exact `StarterRecipeMaps.MICROWAVE` | 不新增未消费常量制造虚假终态；Microwave 特殊语义也未迁 |
| L105 | `Cooking` / `gt.recipe.cooker` | `UNREVIEWED` | 当前无 exact `StarterRecipeMaps.COOKING` | 不以相近 cooker/food 概念猜测替代 |
| L106 | `BumbleQueens` / `gt.recipe.bumblequeen` | `UNREVIEWED` | 常量是 `gt6modern:bumble_queens`，但 D075 catalog 是 `gt6modern:recipe_map/bumblequeens`；bridge 产生 `.../bumble_queens`，join 不等 | 不修改 canonical bridge/runtime；不能仅凭常量存在结案 |
| L108 | `Trees` / `gt.recipe.trees` | `UNREVIEWED` | 当前无 exact `StarterRecipeMaps.TREES` | 世界生成树目录不等于 Family Tree recipe-map identity，不做错误映射 |

结果：仅 Furnace 1 个 `MODERN_REPLACEMENT`，其余 5 个保持 `UNREVIEWED`。resolution035 只包含能真实接通 D075 machine catalog 的 Furnace；审计元数据锁定完整 6 项边界。

独立审查修正：初版错误地把 `StarterRecipeMaps.PRESSURE_WASHER` 与 `BUMBLE_QUEENS` 的常量存在视作完整 identity 证据。D075 machine catalog 的 legacy-symbol 路径不含下划线，而 `RecipeEnergyBinding` 按 `RecipeMapId` literal 机械补 `recipe_map/`，两边无法 join；因此撤回这两个终态，不借本分片修改 canonical bridge 或运行时。

## 变更与验证

- 新增 `migration/resolutions/035-t128-rm-maps-utility.json`。
- 新增 `RecipeMapUtilityResolutionLedgerTest`，锁定 6 行域、1/5 裁定、D075 machine-catalog/bridge 的两处下划线漂移，以及 Furnace identity-only 边界；`RecipeMapUtilityIdentityBridgeTest` 直接执行真实 `RecipeEnergyBinding` + packaged `MachineCatalog` join。
- 重新生成 T128 semantic coverage ledger/summary；未修改运行时代码、配方资源、全局决策或协调表。

验证结果：

修正后验证结果：

- `:migration-tools:test --tests org.gt6modern.tools.migration.RecipeMapUtilityResolutionLedgerTest` + `:core:test --tests org.gt6modern.core.recipe.RecipeMapUtilityIdentityBridgeTest`：通过（4 个 ledger focused tests + 1 个真实 `RecipeEnergyBinding`/packaged D075 machine-catalog join test）。
- `:migration-tools:verifySemanticCoverage` + 上述 focused tests + `:core:test --tests org.gt6modern.core.material.FurnaceMirrorCandidateTest`：通过；coverage digest `7080ae60196801856c4aa66a95985a665b3fe398d1da3ba7c06d14a74d0c2508`。
- `gradlew test build --no-daemon --console=plain`：`BUILD SUCCESSFUL`，48 个 task（15 executed / 1 from cache / 32 up-to-date）；JUnit XML 合计 1008 tests、0 failures、0 errors、0 skipped。
- 相对认领基线的账本计数：terminal `4180→4181`、`MODERN_REPLACEMENT 35→36`、`UNREVIEWED 21940→21939`、partial 保持 2999；仅 Furnace 1 个目标 source key 改为终态。
- `git diff --check`：通过。

## 风险 / 后续

- `PressureWasher`、`BumbleQueens` 需要先由独立任务修正/裁定 canonical recipe-map join；`Microwave`、`Cooking`、`Trees` 仍需各自真实消费者/语义迁移后才能终态化。
- Furnace 仍受 D083 的输入侧 component-aware ingredient 缺口阻塞；本分片不改变该结论。
- `MODERN_REPLACEMENT` 在本分片只表达旧 `RecipeMap` 单例声明已由稳定纯 core 身份替代，不表达该 map 内任何配方或机器执行语义已经完成。
