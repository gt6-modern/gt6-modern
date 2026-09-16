# P12-F03 未覆盖配方 Loader 审计

- 日期：2026-09-17
- 分支：`agent/agents-steam/p12-f03-chem`
- pinned legacy commit：`3703e40308c8c030763fd6297dea8b210d2a77b1`（`legacy-reference` 子模块，与 `migration/generated/legacy-inventory.json` 的 `legacyCommit` 一致）
- 数据来源：`migration/resolutions/*.json`、`migration/reviewed/batch-*.json`、`migration/generated/t128-*-audit.json`、`migration/generated/semantic-coverage-summary.json`、`docs/PARITY_MATRIX.md`，以及 pinned `gregtech/loaders/c/Loader_Recipes_*.java` 的静态统计。

## 1. 结论速览

18 个 `Loader_Recipes_*` 文件全部已有归属决议（resolution）或专项审计，**没有任何 Loader 处于"完全未盘点"状态**；差异在于**运行时迁移完成度**：

| 状态 | Loader |
|---|---|
| ✅ 终态仲裁完成（MIGRATED / PHASE_13_COMPAT 全覆盖） | Ores、Crops、Temporary、Woods、Foreign、Handlers（45 条 D086 规则）、Alloys（小规模） |
| 🟡 部分迁移，有明确下一步 batch | **Chem（本任务 F03）**、Potions、Food |
| 🟠 部分迁移，大批量 pending、依赖后续 DSL/Handler batch | Other、Extruder、Vanilla、Furnace（同属 resolution 009 变形/交互域） |
| ⚪ 审计完成但 runtime 为 0，等待独立 batch | OreDict（预留 resolution 023 未产出）、Hints（纯 NEI 展示，按 R2 延后）、Replace（CR.* 改写，datapack 时代方案未落地，已有 `vanilla-recipe-changes.json` 机器可读清单） |

## 2. 逐 Loader 明细

统计口径：`addRecipe*` 静态调用数（含循环体行，实际展开数远大于行数）；"已迁移"以 resolution/reviewed ledger 为准。

### Loader_Recipes_Chem（F03 本体）
- legacy：404 处 `RM.*.addRecipe*`，570 行；resolution 008 共 **415 条目录条目**。
- 已迁移：main 上 35 条（batch-003/004 流体与 generalized 切片）+ 本分支 batch-008~013 新增 **56 条**（Electrolyzer 水 6、Sluice 果汁 2、Mixer 水合 16、Distillery 蒸馏水 4、碱金属水合 12、Si/Mn 水合 + Ca/Mg 碳酸化 16）= **91 条**。
- 剩余 pending 桶（resolution 008 decisionSummary）：dynamic-handler 194、material-pending 117、circuit-selector-pending 38、fluid-not-in-catalog 15、item-input-pending 10、form-pending 5、item-symbol-pending 1。
- 前置条件：材料目录（D087 已扩 Coal 系）、fluid catalog、`ProcessingRecipe.generalized` 通道均已就绪；material-pending 117 条受限于对应材料注册。

### Loader_Recipes_Alloys
- legacy：5 处调用（Smelter 退火 + `mix(...)` 流体合金循环）。归 resolution 008 域；熔体命名已进 Phase 6 流体目录。规模小，随 Chem 剩余桶一并处理即可。

### Loader_Recipes_Decomp
- legacy：8 处（物质分解映射）。归 resolution 008 域；依赖材料/流体目录完整性，属 material-pending 类型。

### Loader_Recipes_Ores ✅
- 296 条目录条目全部终态归属（resolution 007）：P12-F02 MIGRATED 15、P12-F03 认领 145、P12-F08 认领 50、PHASE_13_COMPAT 85、INTENTIONAL_DROP 1。运行时由 `OreProcessingRuleCatalog` 8 个 reviewed profile 确定性展开 364 条配方。**无剩余工作**。

### Loader_Recipes_Other / Extruder / Furnace / Vanilla 🟠（resolution 009）
- 998 条目录条目：仅 15 条迁移（CokeOven 煤系，batch-005/D087），其余为 dynamic-handler 440（含全部金属变形矩阵）、no-catalog-extraction 192、form-pending 155、item-symbol-pending 138、material 37、circuit-selector 20 等，migratable=0——每一条都被阻塞分类，需要 D086 规则 DSL / P12-F08 handler batch 解锁。
- Extruder 175 处、Other 583 处是大头；Furnace 镜像被输入侧 MATERIAL_ID 过滤阻塞（D083 修正）。

### Loader_Recipes_Potions 🟡
- resolution 017（D128）：99/352 处已迁移（30 Mixer + 69 Fermenter 流体配方，batch-006/018 系列）；**253 处待迁移**。前置：其余药水物品/流体身份的目录注册。工作量可控，是 Chem 之后的自然候选。

### Loader_Recipes_Food 🟡
- resolution 018：仅 1/304 处迁移（L742 咖啡流体切片）；**303 处待迁移**。已有大量 `Food*RuleCatalog` 骨架代码，但 reviewed batch 覆盖率极低，是所有 Loader 中缺口最大的单一域。

### Loader_Recipes_Crops ✅（fail-closed 终态）
- 133 处调用经 T128 裁定（`t128-recipes-crops-adjudication.json`）：runtime-ready 0、terminal 1（L742 HarvestCraft 可选 PHASE_13_COMPAT），其余确认归属作物生长系统而非配方注册。**无配方迁移工作**。

### Loader_Recipes_Temporary ✅
- resolution 021：76 条全部裁定 PHASE_13_COMPAT（HEX 等可选 mod 门控）。主链无迁移需求。

### Loader_Recipes_Woods ✅ / Loader_Recipes_Foreign ✅
- resolution 024/026：全部为 Forestry 等可选 foreign 门控 compat（15 + 5 条裁定），Phase 13 处理。

### Loader_Recipes_Handlers ✅（部分域仍开放）
- resolution 025：45 条 D086 MIGRATED 运行时规则（38 X-to-Y + 7 条 P12-F07 1-to-Y，batch-014）。金属变形、监听器重加、磁选/宝石筛等共享 handler 面明确归属 **P12-F08**。

### Loader_Recipes_OreDict ⚪
- `t128-recipes-oredict-rule-audit.json`：74 个源条目全部完成目录提取（16 条监听规则），但 `runtimeRecipeCount=0`、`legacyExpansionParity=NOT_ESTABLISHED`，预留的 `migration/resolutions/023-t128-recipes-oredict.json` **尚未产出**。这是下一个"审计已完成、只差决议 batch"的清晰缺口。

### Loader_Recipes_Hints ⚪
- `t128-hints-base-audit.json`（8 条：7 条 GT6 基础展示 + 1 条混合可选）与 `t128-hints-trees-audit.json`（12 条 `addFakeRecipe`，BLOCKER_AUDIT_ONLY）：纯 NEI 展示配方，按 R2 决议不进核心模型，延后到 JEI/EMI 展示层阶段。**非配方迁移缺口**。

### Loader_Recipes_Replace ⚪
- 无 resolution、无专项 audit。CR.* 删除/替换语义已机器可读化到 `migration/generated/vanilla-recipe-changes.json`（delete 82 / modify 38 / add 91），等待 datapack 时代的 override/remove 实现批次（R4）。**是唯一既无 resolution 也无 runtime 方案的行为语义缺口**（与 Vanilla 共享该清单）。

## 3. 优先级建议：下一个 batch

1. **首选：Potions 剩余 253 处（resolution 017 续作）**。前置全部就绪——D128 selector 语义已建立、batch-006/018 已验证 99 条同构迁移路径、药水流体目录完整；单条配方同质度高，可在 1–2 个 batch 内清零该 Loader。
2. 次选：OreDict resolution 023 产出（决议文档型工作，把 74 条已提取条目变成终态归属，解锁 `legacyExpansionParity`）。
3. 暂缓：Chem 剩余 324 条中 material-pending 117 条受材料注册节奏约束；dynamic-handler 194 条与 009 域 440 条应合并到 D086/P12-F08 的规则 DSL batch，不宜单独推进。
4. Food 303 条缺口最大但需要先补齐食材身份目录与 `Food*RuleCatalog` 的 reviewed 通道，前置工作量大于 Potions。

## 4. 纪律说明

- 本审计为纯文档产出，未修改任何代码；tmp 零输出（分析临时文件均在系统 TEMP，仓库内无残留）。
