# T128 RM forming map identity 仲裁报告（2026-08-31）

## 1. 范围与基线

- 任务：`T128-RCP-RM-MAPS-FORMING`；现代基线 `d63fc8daee9b78630eacbbbf02c52ca65921868b`。
- legacy 基线：`3703e40308c8c030763fd6297dea8b210d2a77b1`；只读源文件 `src/main/java/gregapi/data/RM.java`。
- 独占范围：L112、113、114、115、116、118、119、120、125、126、128、129，共 12 个 T120 `sourceEntryKey`；不含 RM.java 其他行，不含外部 resolution 012–016。
- 本批只仲裁现代 `RecipeMapId` 身份；没有新增、迁移或验证任何实际 recipe、machine consumer、能量约束、运行时注册或 progression parity。

## 2. 逐项结论

| legacy 行/符号 | modern `StarterRecipeMaps` | 结果 |
|---|---|---|
| L112 `ClusterMill` / `gt.recipe.clustermill` | `CLUSTER_MILL` = `gt6modern:cluster_mill` | `MODERN_REPLACEMENT` |
| L113 `RollingMill` / `gt.recipe.rollingmill` | `ROLLING_MILL` = `gt6modern:rolling_mill` | `MODERN_REPLACEMENT` |
| L114 `RollBender` / `gt.recipe.rollbender` | `ROLL_BENDER` = `gt6modern:roll_bender` | `MODERN_REPLACEMENT` |
| L115 `RollFormer` / `gt.recipe.rollformer` | `ROLL_FORMER` = `gt6modern:roll_former` | `MODERN_REPLACEMENT` |
| L116 `LaserEngraver` / `gt.recipe.laserengraver` | `LASER_ENGRAVER` = `gt6modern:laser_engraver` | `MODERN_REPLACEMENT` |
| L118 `Anvil` / `gt.recipe.anvil` | 无对应常量 | 保持 `UNREVIEWED` |
| L119 `AnvilBendSmall` / `gt.recipe.anvil.bend.small` | 无对应常量 | 保持 `UNREVIEWED` |
| L120 `AnvilBendBig` / `gt.recipe.anvil.bend.big` | 无对应常量 | 保持 `UNREVIEWED` |
| L125 `ToolHeads` / `gt.recipe.toolhead` | 无对应常量 | 保持 `UNREVIEWED` |
| L126 `Sharpening` / `gt.recipe.sharpener` | `SHARPENING` = `gt6modern:sharpening` | `MODERN_REPLACEMENT` |
| L128 `CrucibleAlloying` / `gt.recipe.cruciblealloying` | `CRUCIBLE_ALLOYING` = `gt6modern:crucible_alloying` | `MODERN_REPLACEMENT` |
| L129 `CrucibleSmelting` / `gt.recipe.cruciblesmelting` | `CRUCIBLE_SMELTING` = `gt6modern:crucible_smelting` | `MODERN_REPLACEMENT` |

resolution 027 因此只收录 8 个已证明的 identity replacement；另外 4 个键不创建伪 target，也不以相邻 `PRESS` 等常量代替。modern target 使用 `RecipeMapId.gt6Modern(...)` 的 exact namespaced value，不使用 legacy machine-catalog 的 `gt6modern:recipe_map/...` 派生标签。

## 3. 证据与测试边界

- `FormingRecipeMapResolutionLedgerTest` 从 `legacy-inventory.json` 锁定 12 个 claimed 行、key 与 legacy id。
- 同一测试从 `StarterRecipeMaps.java` 锁定 8 对常量名 + literal path，并断言四个未证明常量不存在。
- resolution 与生成 ledger 守卫锁定 8 `MODERN_REPLACEMENT` + 4 `UNREVIEWED`，所有 terminal target 均为 exact `gt6modern:<modern_path>`，且 evidence 必须明确“identity only；no runtime recipe or parity claim”。
- 本批不会把 map value object 的存在解释为 machine catalog 已连线、recipe 已加载、machine 已消费或完整 GT6 配方相等性。
- 本地 JDK 21 验证：focused `FormingRecipeMapResolutionLedgerTest` 4/4；完整 `:migration-tools:test` 58/58；`:migration-tools:verifySemanticCoverage` 通过，canonical ledger SHA-256 `e76c47250bd9aede6782fd31bd7dfa37e585dc4b1336a8d875e7d0f36f491bc6`。
- 聚合计数仅发生预期变化：全局 terminal `4180 -> 4188`、`UNREVIEWED 21940 -> 21932`、`MODERN_REPLACEMENT 35 -> 43`；recipes 类别 terminal `0 -> 8`、`UNREVIEWED 1460 -> 1452`、`MODERN_REPLACEMENT 0 -> 8`。

## 4. 聚合产物与冲突风险

resolution 027 需要机械更新 `migration/generated/semantic-coverage-ledger.json` 与 `semantic-coverage-summary.json`。预期唯一语义变化为本范围 8 个键从 `UNREVIEWED` 转为 `MODERN_REPLACEMENT`；recipes 类别仍保留本范围 4 个 `UNREVIEWED`。这两份聚合文件会与并行 resolution 012–026 产生机械合并冲突；集成时必须从全部 resolution 重生成，不能选择任一分支的整文件版本覆盖其他批次。

## 5. 剩余风险与解锁条件

Anvil、两个 Anvil bending map 与 ToolHeads 共 4 个键仍阻塞 T129。它们需要先出现经审查的 modern `RecipeMapId` 身份及其独立测试；在此之前不得借用 `PRESS`、`SHARPENING` 或其他近似 map。即使本批 8 个 identity 已终态，实际 recipe/runtime/parity 仍由 T127F/T129 的独立迁移与验收门负责。
