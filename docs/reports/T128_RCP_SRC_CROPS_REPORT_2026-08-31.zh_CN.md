# T128 Loader_Recipes_Crops 仲裁报告（2026-08-31）

## 1. 范围与基线

- 任务：`T128-RCP-SRC-CROPS`；现代基线 `e5626cbcff5089bc4ca455cde178b4c2a0c1f8c1`。
- legacy 基线：`3703e40308c8c030763fd6297dea8b210d2a77b1`；只读源文件 `src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java`，SHA-256 `0b8cc4c0eaee0c58458486fe350693306141a8969ad54e7a2aa3296a7161b527`。
- 独占盘点：T120 `recipes` 类别中该 sourcePath 的 133 个 `sourceEntryKey`；不含其他 sourcePath。
- 本批未创建 reviewed recipe batch、未增加运行时配方、未修改 `CLAIMS.md`、未修改 012–016 resolution。

## 2. 结论

current-main 可证明的 **runtime-ready 子集为 0**。133 个键的逐项分类写入 `migration/generated/t128-recipes-crops-adjudication.json`：

| 分类 | 数量 | 账本结果 | 精确阻塞 / 终态理由 |
|---|---:|---|---|
| `T128-CROPS/runtime-oredict-listener` | 120 | 保持 `UNREVIEWED` | 调用位于 `IOreDictListenerEvent` 回调并消费 `aEvent.mStack`；具体栈及首次注册顺序仅在运行时确定。current-main 尚无 OreDict listener/tag rule DSL 与 legacy 展开对拍证明。 |
| `T128-CROPS/runtime-loop-context` | 11 | 保持 `UNREVIEWED` | 除 `aEvent.mStack` 外还展开 `tWater`、`tMat` 或 `tFluid`；静态冻结任一循环项都会改变展开集合或注册顺序。行号精确为 160、176、193、210、226、242、377、456、463、810、827。 |
| `T128-CROPS/extractor-addreciplex-gap` | 1 | 保持 `UNREVIEWED` | L49 的双名称 listener 使用 `addRecipeX` 与 `ST.array(aStack1, aStack2, ...)`；T120 inventory 有键，但 `recipe-catalog.json` 没有该行，且 current-main 无双名称首次注册语义模型。 |
| `T128-CROPS/optional-harvestcraft-phase13` | 1 | `PHASE_13_COMPAT` | L742 受 `MD.HaC.mLoaded` 守卫，输入 `grapeItem` 与输出 `raisinsItem` 均属 HarvestCraft；未加载该 mod 时不注册任何内容。GT6 侧 Drying map 与 `distilled_water` 已存在，因此没有 base-content 缺口。 |

resolution 019 只改变如下一个键：

`recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-742-c32-addrecipe1-4124a7aed8c50674`

其余 132 个键不伪造 `PARTIALLY_MIGRATED`：该状态要求 source entry 已有 proven slice，而本批只完成了 fail-closed 分类，没有实现这些 listener 的任何完整切片。

## 3. 语义边界

- 保留 OreDict 回调时机与首次注册栈身份；不把 `aEvent.mStack` 替换成手写静态 item/tag 列表。
- 保留 listener 注册顺序、L49 双名称汇合、11 个循环族的展开顺序；不做机械静态展开。
- 遵循 D086：动态 handler/listener 表面需要 rule DSL 与 pinned legacy-expansion parity proof 后才能迁移。
- HarvestCraft 行仅作 Phase 13 隔离裁决；本批不实现或模拟 HarvestCraft 兼容配方。

## 4. 可复现产物与验证

- `tools/migration/scripts/generate-crops-adjudication.ps1` 从 pinned `legacy-inventory.json` 与 `recipe-catalog.json` 生成分类目录；`-Verify` 做逐字节陈旧检查。
- `CropsRecipeResolutionLedgerTest` 锁定 133 键全集、四桶 120/11/1/1、唯一 changed-key、019 唯一条目、ledger 中 132 `UNREVIEWED` + 1 `PHASE_13_COMPAT`，并确认 Drying map / distilled-water 不构成 GT6 base gap。
- 本地轻量验证：生成器、`-Verify`、精确 changed-key PowerShell 检查和 `git diff --check` 均通过。
- 本机 JDK 21 Gradle：`:migration-tools:generateSemanticCoverage` 生成 ledger SHA-256 `65a287bb9bebb7b089bda6956a81c101843ad0160658ead4ea6f8bb8b5df03c4`；focused `CropsRecipeResolutionLedgerTest`（4 tests）与 `:migration-tools:verifySemanticCoverage` 通过。生成后全局仅发生 `UNREVIEWED 21940 -> 21939`、`PHASE_13_COMPAT 298 -> 299`、terminal `4180 -> 4181`；recipes 类别仅发生 `UNREVIEWED 1460 -> 1459`、`PHASE_13_COMPAT 0 -> 1`。
- full `build` 不在本机执行；按批次协调留给远端 builder。

## 5. 剩余风险与解锁条件

132 个 GT6-owned 调用点仍是 T129 阻塞，不是任务完成声明。解锁条件至少包括：(1) OreDict/listener 规则 DSL；(2) 对 pinned legacy 的展开集合与注册顺序对拍；(3) 任意 item/tag identity、两名称 listener、循环 fluid/material 参数的模型；(4) `addRecipeX` 多输入提取器补口。任何后续状态提升仍须逐键附 target 与测试证据。
