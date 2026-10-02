# 历史归档 — 不可认领

> HISTORICAL：本文件保留旧记录，不再提供当前任务、状态或执行顺序。当前只按 [正式交付计划](https://github.com/gt6-modern/gt6-modern/blob/main/docs/PLANS/PROJECT-DELIVERY-2026-10-03.md) 与 [CLAIMS 看板](https://github.com/gt6-modern/gt6-modern/blob/main/docs/COORDINATION/CLAIMS.md#current-delivery-board) 领取。

归档于 2026-10-03（UTC+8）；[固定源版本](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/PLANS/T127F-recipes-plan.md)。原文如下，相对 Markdown 链接改指源版本。

---

# T127F 实施计划 — Complete recipes and progression

> 状态（2026-08-31）：本文件保留为历史六批执行记录，不再提供新的可认领任务。未完成能力已重映射到 `PHASE12-capability-packages.md` 的 P12-F01–P12-F09；禁止继续按 map、源文件或 ≤300 条账本切片新增项目任务。

依据：`docs/reports/T127F_RECCE_2026-08-22.zh_CN.md`（旧源勘察，全部结论附符号路径）。
基线：HEAD `05c8e2c`；旧参考 `legacy-reference@3703e403` 只读。

## 全局约束

- 每批一个提交，`./gradlew test build` 全绿后才算完成；不升级 NeoForge/Gradle。
- core 禁止 `net.minecraft.*`/`net.neoforged.*` import（已有 verify 门禁）。
- 配方来源必须可追溯：每条迁移配方能指回旧版文件+符号（生成器输出 provenance）。
- compat 配方（~1,500+）整块 DROP_PENDING，记 DECISIONS，不混入主链。
- fake/NEI-only 配方不进核心模型（展示层留待 Phase 13）。
- 值模型能量语义必须绑定 map 能量类型（联表 machine-catalog 的 `NBT_ENERGY_ACCEPTED`）。
- 审核批按「map × 域」切片，每批 ≤ ~300 条。
- 每批完成即更新 HANDOFF/账本；本计划完成后停在 T127G 之前。

## 任务

### Task 1（批 A）：core 配方值模型扩展
扩展 `ProcessingRecipe` 为通用值模型：多物品输入（`List<MaterialFormStack>`，含 0 数量模板语义）、流体输入/输出（引用 core FluidCatalog 身份）、chance outputs（万分比）、`specialValue`（按 map 类型化 K/LU）、泛化 `EnergyRequirement`（对齐旧 `mEUt` + map `mPower`）、标志（needsEmptyOutput/noNBTChecks/canBeBuffered）。同步扩展 `RecipeIndex` 多输入/流体匹配，保持确定性。纯 core + 测试；不迁移数据。旧语义出处：`gregapi/recipes/Recipe.java` L662–714。

### Task 2（批 B）：旧版配方提取工具
`tools/migration` 新增 `LegacyRecipeCatalogGenerator`：解析 `gregtech/loaders/` 静态 `RM.X.addRecipeN(...)` 调用，输出 `migration/generated/recipe-catalog.json`（+summary）；OP/MT/FL/IL/ST 符号走 resolutions 仲裁表；静态无法求值的调用（循环展开、OreDict 回调）标 `unresolved` 并计数报告。确定性：两次运行零 diff。

### Task 3（批 C）：矿石处理链审核批
Crusher/Shredder/Sluice/Byproduct 矿石链（`Loader_Recipes_Ores.java` + `Loader_OreProcessing.java` 静态部分）：完整 ore→crushed→dust 链 reviewed batch → `GeneratedReviewedProcessingRecipes` → neoforge datagen JSON。端到端验证管线。

### Task 4（批 D）：化学与流体域
Chem/Alloys/Decomp 域（Smelter/Mixer/DistillationTower/Electrolyzer/Centrifuge/Roasting）：chance + 流体模型实战；`MT.X.liquid` 映射 core FluidCatalog。

### Task 4b（批 D2）：形态/材料目录扩展批
批 C 审查独立核实：矿石域剩余静态条目的阻塞是**目录缺口**而非动态性。按 unlock 顺序小批扩展：form-pending 先行（crushedPurified/crushedCentrifuged/chunkGt/dustTiny 等 + SluiceSand/Basalt 等材料 + Lava/Pyrotheum 流体映射），随后重跑批 C 的 007 仲裁解锁新可迁条目。每批 ≤ ~300 条，reviewed batch 模式不变。

### Task 5（批 E）：形变矩阵 + vanilla 交互
Other/Extruder/Woods/Vanilla/Furnace 镜像；`CR` vanilla 改写清单单列 DECISIONS；Prefix×Material 规则化（规则+特例清单，不全展开）。

### Task 6（批 F）：进度链校验收口
`ProgressionReachabilityChecker`（tools/migration，离线闭包）：recipe-catalog + 初始物品集 → 可达性报告、死端/环检测；Food/Potions 裁剪决策；PARITY_MATRIX/LEGACY_MAPPING/DECISIONS 收口；R1 规则 DSL（动态 Handler 域）如未覆盖则明确 DECISIONS 延后项。

