# Task 3（批 C）简报 — 矿石处理链审核批（第一批真实配方迁移）

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127F 第三批：把旧版矿石处理链配方作为第一个 reviewed batch 端到端迁入。先读仓库根 `AGENTS.md`。

## 前序接口
- 批 A（提交 70100a7）：core `ProcessingRecipe` 通用值模型（多输入/模板/流体/chance/specialValue/EnergyRequirement+RecipeEnergyBinding/三标志）。报告：`.superpowers/sdd/T127F-recipes-plan/task-1-report.md`。
- 批 B（先读 `.superpowers/sdd/T127F-recipes-plan/task-2-report.md` 获取其提交号与 recipe-catalog 结构）：`migration/generated/recipe-catalog.json` 已含静态提取的矿石域条目。

## 需求
1. 从 recipe-catalog 中选取 `Loader_Recipes_Ores.java` + `Loader_OreProcessing.java` 的**静态可解析**条目，建立 `migration/resolutions/`（仲裁表）+ `migration/reviewed/` 审核批文件（沿用机器目录/材料批的模式；每条含旧源 provenance）。
2. 矿石链范围：ore→crushed→dust（Crusher/Shredder/Sluice/Byproduct 相关 map）。现有 4 条 Crusher 配方（Cu/Au/Fe/Sn）必须被新批次覆盖并保持语义一致（可重新生成替换， ratios/duration/EUt 不得变）。
3. reviewed batch → 生成 `core/.../recipe/generated/GeneratedReviewedProcessingRecipes.java`（复用 ReviewedContentGenerator 模式）→ neoforge datagen JSON（如现有 4 条 Crusher JSON 的生成路径）。
4. 能量绑定走 RecipeEnergyBinding（crusher=KU/RU 已联表）；副产品 chance 语义按旧版万分比。
5. 动态 Handler 展开的条目（R1 风险，静态抓不到）**不迁**，在报告中列出缺口清单供后续批次。
6. 每条迁移配方可追溯：recipe-catalog 条目 id → 旧文件:行号。
7. 测试：core 级整链测试（ore→crushed→dust 每种材料 ratio/duration/chance 断言）+ 生成器确定性（两次零 diff）。
8. 更新 `docs/LEGACY_MAPPING.md`（涉迁符号分类）与 `docs/PARITY_MATRIX.md`（如适用）。

## 边界与约束
- 本批只迁矿石处理域；化学/食物/vanilla 不碰。
- core 无 Minecraft/NeoForge import；配方数据放 core 生成代码 + neoforge datagen。
- `gradle.bat` 直连（见 HANDOFF「远端编译环境」节）；生成与验证分开两次 Gradle 调用。
- `test build` 全绿后提交（`-c user.name=Codex -c user.email=codex@local.invalid`）；需要时记 DECISIONS 下一个编号。

## 报告契约
完整报告写 `E:\src\gt6-modern\.superpowers\sdd\T127F-recipes-plan\task-3-report.md`（实现摘要、迁移条数与缺口、旧版引用、测试清单与结果、提交 hash、自审）。回传：状态 + 提交 hash + 一行统计与测试小结 + 疑虑。
