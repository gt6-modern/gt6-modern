# T128 `Loader_Recipes_Foreign` 语义边界审计（2026-08-31）

- 任务：`T128-RCP-SRC-FOREIGN`
- 固定旧版：GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`
- 唯一 sourcePath：`src/main/java/gregtech/loaders/c/Loader_Recipes_Foreign.java`

输入：T120 inventory 与 T127F recipe catalog；输出：`026-t128-recipes-foreign.json`、批次局部测试及本报告。

## 结论

文件名中的 `Foreign` 不是兼容边界。58 个调用点逐项按固定源码控制流分桶后，只有 **5 个 Forestry-only 调用**满足“纯外模依赖且无独立 GT6 base 配方面”的 `PHASE_13_COMPAT` 条件；其余 **53 个保持 `UNREVIEWED`**。本批没有可由现有 runtime 与等价测试证明的 recipe slice，因此没有创建 `migration/reviewed/batch-015-foreign.json`，也没有把 blocker-only 审计伪装成 `PARTIALLY_MIGRATED`。

| 分桶 | 固定行 | 数量 | 026 状态 | 理由 |
|---|---:|---:|---|---|
| `GT_BASE_CANNER_GAP` | 44、47 | 2 | `UNREVIEWED` | 两个循环均无外模 gate；它们为所有已登记流体容器提供 GT Canner 装/卸配方，是 GT6 base 行为 |
| `FORESTRY_ONLY_COMPAT` | 49–51、67、76 | 5 | `PHASE_13_COMPAT` | 均受 `MD.FR.mLoaded` 包围；输入/源 recipe manager 来自 Forestry，Forestry 缺席时没有该调用的 clean-install 配方面 |
| `IE_ARC_GT_RECIPE_GAP` | 86–91、93–124 | 38 | `UNREVIEWED` | 虽受 IE gate 包围，但 GT6 明确清空并重建钢、Netherite 与 10 组合金规则；这是 GT6-authored recipe semantics，不能因输出到 IE API 而延后 |
| `IE_CRUSHER_GT_RECIPE_GAP` | 131–138、140、141、144、147、150 | 13 | `UNREVIEWED` | GT6 明确清空并重建石材、玻璃、煤、Blaze、羊毛及 36 材料 ingot→dust 规则；不是单纯外模数据桥 |

`026` 的 `audit.buckets` 保存全部 58 个 T120 key；真正进入语义覆盖账本的 `entries` 只有上述 5 个 Forestry key。因此 T128 生成账本对本 sourcePath 的预期是：`PHASE_13_COMPAT=5`、`UNREVIEWED=53`、`PARTIALLY_MIGRATED=0`、其他终态为 0。

## 边界证据

固定 `gregapi/data/MD.java` L81 与 L124 分别把 `MD.IE` 定义为 Immersive Engineering、把 `MD.FR` 定义为 Forestry；下文不从缩写或文件名猜测模组归属。

### GT6 base Canner：不得延后

固定源码 L42–47 先遍历 `FL.EMPTY_TO_FLUID_TO_DATA` 与 `FL.FULL_TO_DATA`，L44/L47 无条件调用 `RM.Canner.addRecipe1`。`MD.FR.mLoaded` 直到 L48 才出现。因此 L44/L47 即使位于 `Loader_Recipes_Foreign`，也不是 foreign-only compat。

现代 core 已有稳定的 `gt6modern:canner` recipe-map ID，但这不等于上述动态容器矩阵已经迁移。T127F 完成报告只证明 39 条 reviewed 配方（加 1 条手写 Bronze starter），没有这两个 Canner 动态调用的 runtime/proven slice。它们保持 `UNREVIEWED`，等待可表达容器矩阵、资源守恒并与固定旧版展开对拍的后续批次。

### Forestry：仅延后五个纯集成调用

- L49–51 位于 L48 的 `if (MD.FR.mLoaded)` 内，分别识别 `IL.FR_TinCapsule`、`IL.FR_WaxCapsule`、`IL.FR_RefractoryCapsule`。
- L67 位于 L54 的 Forestry gate 内，数据源是 `RecipeManagers.centrifugeManager.recipes()`。
- L76 位于同一 Forestry gate 内，数据源是 `RecipeManagers.squeezerManager.recipes()`。

这五个调用没有 Forestry-free 分支，也没有独立 clean-install 配方。`PHASE_13_COMPAT` 只裁定这五个 foreign bridge call site；它不宣称 Canner、Centrifuge 或 Squeezer 的 GT6 base recipe/runtime 已完整，也不扩大到本文件的其他调用。

### Immersive Engineering：有 gate 不等于纯兼容

L81 的 `if (MD.IE.mLoaded)` 确实限制了执行环境，但 L84/L129 先清空 IE recipe list，随后由 GT6 写回整套替代规则：

- Arc Furnace 38 个调用覆盖 Steel、MeteoricSteel、Netherite、Constantan、Electrum、TinAlloy、PurpleAlloy、Invar、Bronze、Brass、RedAlloy、BlueAlloy、ElectrotineAlloy；
- Crusher 13 个调用覆盖固定 vanilla/GT 输入、三个材料族循环、16 色羊毛循环和 36 材料 ingot→dust 循环。

这些规则的数值、输入族与循环展开均由 GT6 源码拥有。T127F D078 还明确规定：`ArcFurnaceRecipe`、`CrusherRecipe` 是 non-RM receiver，不能套用 `RM.RecipeMap` 参数位置猜签名；当前 catalog 因而将 51 个调用全部标为 `status=unresolved`、`unresolvedReason=non-rm-receiver`。在专用 adapter/prover 与 runtime parity tests 出现前，既不能 `MIGRATED`/`PARTIALLY_MIGRATED`，也不能用 `PHASE_13_COMPAT` 隐藏 GT6-owned recipe gap。

## Ready/parity 实现检查

本批逐项核对了现代 recipe map、reviewed recipe 生成物与 T127F 报告：

- core 有 Canner、Centrifuge、Squeezer 的 canonical recipe-map ID；
- 已迁移集合含 4 条 Crusher、23 条化学/流体、12 条 Autoclave、15 条 CokeOven 与 1 条 Bronze starter，合计 55 条；
- 本 sourcePath 的 58 个调用没有任何一项同时具备“现代 runtime target + 固定旧版语义展开 + parity test”。

所以 ready 且可对拍的实现子集为 **0**。这是一项受证据约束的零实现结论，不是完成声明；53 个 `UNREVIEWED` 仍是 T129 前必须处理的真实缺口。

## 批次门禁

`ForeignRecipesResolutionLedgerTest` 锁定：

1. 026 的四个分桶无重复、并集精确等于该 sourcePath 的 58 个 T120 inventory key；
2. 只有 L49/L50/L51/L67/L76 五项进入 `PHASE_13_COMPAT`，每项证据都包含 `MD.FR.mLoaded`；
3. 语义覆盖生成器实际产生该 sourcePath 的 `PHASE_13_COMPAT=5` 与 `UNREVIEWED=53`；
4. recipe catalog 对 38 个 Arc 调用和 13 个 Crusher 调用仍是 `non-rm-receiver`，禁止误升格；
5. L44/L47 保持 GT base Canner 缺口。

本批没有修改 `docs/COORDINATION/CLAIMS.md`、其他 sourcePath、外部 012–016 resolution、服务器宿主或兼容依赖范围。
