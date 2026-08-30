# T128 RM utility recipe-map identity 分片报告（2026-08-31）

## 范围

- 固定旧源：`GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`。
- 唯一旧源范围：`src/main/java/gregapi/data/RM.java` L98、L103、L104、L105、L106、L108，共 6 个 T120 recipe-map 候选。
- 本分片只裁定 recipe-map **身份**，不迁移配方、不补机器运行时、不新增未被当前代码消费的 `StarterRecipeMaps` 常量。

## 逐项裁定

| 旧源行 | 旧符号 / legacy id | 裁定 | 现代身份 / 阻塞 | 边界 |
|---|---|---|---|---|
| L98 | `PressureWasher` / `gt.recipe.pressurewasher`（`Debarker` 同 map 别名） | `MODERN_REPLACEMENT` | `StarterRecipeMaps.PRESSURE_WASHER` → `gt6modern:pressure_washer` | 仅共享 map identity；Pressure Washer / Debarker 配方与运行时未宣称完成 |
| L103 | `Furnace` / `mc.recipe.furnace` | `MODERN_REPLACEMENT` | `StarterRecipeMaps.FURNACE` → `gt6modern:furnace` | **仅 identity**；vanilla smelting-table mirror、GT 直加/监听器、datapack recipe 与运行时均未证明；D083 输入侧 component 匹配阻塞继续有效 |
| L104 | `Microwave` / `gt.recipe.microwave` | `UNREVIEWED` | 当前无 exact `StarterRecipeMaps.MICROWAVE` | 不新增未消费常量制造虚假终态；Microwave 特殊语义也未迁 |
| L105 | `Cooking` / `gt.recipe.cooker` | `UNREVIEWED` | 当前无 exact `StarterRecipeMaps.COOKING` | 不以相近 cooker/food 概念猜测替代 |
| L106 | `BumbleQueens` / `gt.recipe.bumblequeen` | `MODERN_REPLACEMENT` | `StarterRecipeMaps.BUMBLE_QUEENS` → `gt6modern:bumble_queens` | 仅 map identity；Bumblebee Queen recipes 与 Bumbliary 运行时未宣称完成 |
| L108 | `Trees` / `gt.recipe.trees` | `UNREVIEWED` | 当前无 exact `StarterRecipeMaps.TREES` | 世界生成树目录不等于 Family Tree recipe-map identity，不做错误映射 |

结果：3 个 `MODERN_REPLACEMENT`，3 个保持 `UNREVIEWED`。resolution035 只包含 3 个有现成精确现代身份的终态项；审计元数据锁定完整 6 项边界。

## 变更与验证

- 新增 `migration/resolutions/035-t128-rm-maps-utility.json`。
- 新增 `RecipeMapUtilityResolutionLedgerTest`，锁定 6 行域、3/3 裁定、exact `RecipeMapId` literal，以及 Furnace identity-only 边界。
- 重新生成 T128 semantic coverage ledger/summary；未修改运行时代码、配方资源、全局决策或协调表。

验证结果：

- `:migration-tools:test --tests org.gt6modern.tools.migration.RecipeMapUtilityResolutionLedgerTest`：通过（3 个 focused tests）。
- `:migration-tools:verifySemanticCoverage` + focused `RecipeMapUtilityResolutionLedgerTest` + `:core:test --tests org.gt6modern.core.material.FurnaceMirrorCandidateTest`：通过；coverage digest `d5d311546a0b0be691883f6a08f9cbe2958bce88f8c577635d608c89f49b793a`。
- `gradlew test build --no-daemon --console=plain`：`BUILD SUCCESSFUL`，48 个 task（37 executed / 6 from cache / 5 up-to-date）；JUnit XML 合计 1006 tests、0 failures、0 errors、0 skipped。
- 账本计数：terminal `4180→4183`、`MODERN_REPLACEMENT 35→38`、`UNREVIEWED 21940→21937`、partial 保持 2999；仅 3 个目标 source key 改为终态。
- `git diff --check`：通过。

## 风险 / 后续

- `Microwave`、`Cooking`、`Trees` 仍需各自真实消费者/语义迁移后才能终态化。
- Furnace 仍受 D083 的输入侧 component-aware ingredient 缺口阻塞；本分片不改变该结论。
- `MODERN_REPLACEMENT` 在本分片只表达旧 `RecipeMap` 单例声明已由稳定纯 core 身份替代，不表达该 map 内任何配方或机器执行语义已经完成。
