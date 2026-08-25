# Task 4（批 D）简报 — 化学与流体域配方批

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127F 第四批：迁移化学/流体域的首批真实配方，检验批 A 值模型的流体/chance 实战。先读仓库根 `AGENTS.md`。

## 前序接口
- 批 A（70100a7）：core 值模型（多输入/模板/流体/chance/specialValue/EnergyRequirement/三标志）。报告：`task-1-report.md`。
- 批 B（55c3235/8866a14）：`migration/generated/recipe-catalog.json`。报告：`task-2-report.md`。
- 批 C（650aa4f/c2841dc）：reviewed batch 双类型管线 + resolutions/007 仲裁模式（含新增 form-fluid-item-pending 分类）。报告：`task-3-report.md`。

## 需求
1. 从 recipe-catalog 选取 Chem/Alloys/Decomp 域（Smelter/Mixer/DistillationTower/Electrolyzer/Centrifuge/Roasting 等 map）中**当前目录可表达**的 resolved 静态条目：材料在 core 材料目录内、形态在形态目录内、流体可映射 T127C FluidCatalog（`MT.X.liquid` 按材料液体身份解析；Lava 等 vanilla 流体走显式映射表）。目录不满足的条目按批 C 007 模式建 resolutions 仲裁表留痕，不迁。
2. reviewed batch（batch-003-chem-fluids 或按域拆分）→ `GeneratedReviewedProcessingRecipes` 扩展 → neoforge datagen JSON。
3. chance outputs 实战：至少一批非 100% 万分比条目（如离心/冶炼副产品），语义按旧版 `mChances`。
4. 流体输入/输出实战：含 `MT.X.liquid/gas` 与 `FL.make` 两类来源的解析。
5. 每条配方 provenance：catalog 条目 id → 旧文件:行号。
6. 测试：core 级配方断言（ratio/duration/EUt/chance/流体量）+ 生成器确定性。
7. 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（如需）。

## 选择范围指引
目标 30–80 条可表达条目（宁少勿凑数）；若某 map 可表达条目为 0，仲裁表记录后跳过。凡需要 chunkGt/crushedPurified 等未注册形态的，留给批 D2。

## 边界与约束
- 只迁化学/流体域静态条目；不碰矿石域（批 C 已仲裁）、vanilla/形变（批 E）、动态 Handler（R1）。
- core 无 Minecraft/NeoForge import。
- `gradle.bat` 直连（见 HANDOFF）；生成与验证分开两次 Gradle 调用。
- `test build` 全绿后提交（`-c user.name=Codex -c user.email=codex@local.invalid`）；需要时记 DECISIONS 下一个编号。

## 报告契约
完整报告写 `E:\src\gt6-modern\.superpowers\sdd\T127F-recipes-plan\task-4-report.md`（实现摘要、迁移条数与仲裁留痕统计、旧版引用、测试清单与结果、提交 hash、自审）。回传：状态 + 提交 hash + 一行统计与测试小结 + 疑虑。
