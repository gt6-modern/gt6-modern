# Task 2 简报 — 世界生成旧源勘察 + 迁移审计清单

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127G 第二批：对 legacy 全部 GT6 自有世界生成注册做确定性勘察，产出后续批次排序依据。**本任务只读 + 文档/清单产物，不写任何生产代码、不注册任何内容。**

## 前序接口
- T100–T103 已迁基线：4/41 大矿脉 + 8 个 Copper/Iron/Gold/Tin 主机方块（`docs/topics/WORLDGEN_MODEL.md`、`docs/reports/WORLDGEN_T102/T103_REPORT.zh_CN.md`、PARITY_MATRIX 世界生成行）——勘察须以「41 大矿脉注册清单」为锚，标明哪 4 条已迁、37 条余额的参数。
- Task 1（2419cea）：煤系材料/矿石方块涟漪（6 个生存不可得矿石方块）——勘察中标注其世界生成归属。

## 需求（范围逐字来自 PORTING_PLAN T127G 节）

对以下每类注册，从 pinned legacy（`legacy-reference/src/main/java/`，rg 检索）给出**确切符号/文件/行号、数量、参数结构**：
1. **41 大矿脉注册**余额 37 条：材料/权重/尺寸/Y 范围/维度/生物群系/关联矿物（对照已迁 4 条的参数格式）。
2. **77 小矿**注册：同参数结构；与 Large Vein 的调度差异。
3. **48 基岩矿**注册：参数与维度分布。
4. **35 vanilla 式矿**注册：与原版 ore feature 的关系（替换/新增）。
5. **流体泉**（spring）：符号/数量/参数。
6. **岩层**（stone layers/strata）：符号/生成机制概貌。
7. **岩石/矿坑/蜂巢**（rocks/pits/hives）：符号/数量。
8. **树木/植物/原木**（trees/plants/logs）：注册入口与规模。
9. **河流/沼泽/海洋**装饰：符号/规模。
10. **维度归属分类**：以上每类中哪些是 Overworld/Nether/End/GT6 自有维度/纯外国维度（后者标 PHASE_13_COMPAT 候选）。

## 产出
1. `docs/reports/T127G_RECCE_2026-08-23.zh_CN.md`——人类可读报告：每类一节（符号表+规模+参数样例+迁移复杂度粗估），结尾给出**建议批次划分**（每批一个可审 PR 尺寸，含依赖顺序，如材料依赖）。
2. `migration/generated/worldgen-audit.json`——机器可读清单：每类一个数组，每条含 legacy 文件/行号/符号/关键参数/维度归属/建议批次。**如生成需要脚本，脚本入 tools/migration/scripts/ 并幂等；如纯手工整理 JSON，在报告注明手工与核对方法**。
3. HANDOFF 不动（控制者职责）；DECISIONS 不新增（纯勘察）。

## 边界与约束
- 只读 legacy；不写 core/neoforge 生产代码；不做任何注册。
- 每个数字来自实测（rg -c / 逐条计数），报告数字与 JSON 条目数一致（文档核对规则适用）。
- 如某类数量与 PORTING_PLAN 所述（77/48/35 等）不符，如实报告实测值并注明差异——计划数字可能是近似。

## 报告契约
完整报告（含 WORKFLOW 自评四段）写 `E:\src\gt6-modern\.superpowers\sdd\T127G-worldgen-content\task-2-report.md`。回传：状态 + 提交 hash + 一行统计（各类实测数量）+ 疑虑。
