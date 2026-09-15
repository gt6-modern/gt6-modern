# Task 7 简报 — W-F 岩层系统首批（Overworld Stone Layers）

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127G 第七批：勘察 W-F 的岩层系统（stone layers/strata）——首批做 Overworld 部分。先读 `docs/reports/T127G_RECCE_2026-08-23.zh_CN.md` 岩层节与 `migration/generated/worldgen-audit.json` 对应条目。

## 分支纪律（首次执行，硬约束）
- 开工前创建任务分支 `agent/dsh-glm/t127g-w-f` 并在其上工作；全部提交 push 到**该分支**；
- **禁止直推 main**；完成后控制者安排 verifier 审查，通过后由控制者（或你在控制者指令下）merge 进 main；
- CLAIMS 认领行 Branch 列填 `agent/dsh-glm/t127g-w-f`。

## 前序接口
- 材料目录现状：128 注册材料（37+71+12+7 含锌铋 extraTags）。
- 勘察岩层口径：123 LAYERS.add + 19 bothsides + 2 topbottom + **244 StoneLayerOres**（层内矿石赋矿）。规模大——**本批只做岩层本体（layer 定义/方块/放置），StoneLayerOres 赋矿剥离为 Task 8**，避免单批过大。
- digest `44199354…`（86,335 方块）为当前基线。

## 需求
1. **先核实岩层机制**：legacy 岩层（WorldgenStoneLayers？audit 指明类）如何划分地层（深度带？噪声？权重？）、与 vanilla 安山岩/花岗岩/闪长岩的关系（替换还是并存）、StoneLayerOres 的赋矿时机（层生成时注入矿石 vs 独立通道）——机制确认后设计 core 语义模型（层定义：材料/权重/Y 带/厚度）+ neoforge 适配。
2. **材料与方块**：岩层所需石系材料对照现有目录（granite/basalt/marble/limestone 等 GT6 石系大概率未注册）——按 Task 4/5 模式补材料批（T120 逐字、最小集：仅本批岩层所需）；岩层方块注册（normal/deepslate 变体按 1.21.1 语义）。
3. **首批切片**：Overworld 岩层的首个可审切片（建议覆盖主要 5-8 种岩型）；异维度层/特殊层留痕延后。**如果审计显示岩层本体远大于可审尺寸，自行缩减到 5-8 种并说明选取理由**。
4. **vanilla 石关系裁定**：GT6 岩层与 vanilla 三种石头（andesite/diorite/granite）的并存/替换关系必须在 DECISIONS 明确（这是行为语义，不是实现细节）。
5. scanner 两跑新 digest；StoneLayerOres 延后留痕（Task 8 素材：244 条的分布统计）。
6. 测试：材料/层定义锁定 + scanner 两跑 + 生成器确定性。
7. 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（预计 D093，fetch 确认无预声明）/ WORLDGEN_MODEL / CLAIMS。
8. Task 6 遗留 3 Minor 顺手清零：WorldgenAuditPolicyTest L215 注释「19 GEN_GEMS」→20；旗标普查分项 62→61（fluorite 10 非 11）；WORLDGEN_MODEL/LEGACY_MAPPING task-6 尾句改「~41 未注册旗标材料延后」措辞。

## 边界与约束
- 只做 Overworld 岩层本体 + 支撑材料；StoneLayerOres（Task 8）、泉/岩石坑穴/树木植物、异维度层延后。
- core 无 MC/NeoForge import；构建/两跑按 CONVENTIONS §4。
- 完成后 `gradle test build` 全绿，全部提交在任务分支并 push。

## 报告契约
完整报告（含 WORKFLOW 自评四段）写 `E:\src\gt6-modern\.superpowers\sdd\T127G-worldgen-content\task-7-report.md`。回传：状态 + 分支名 + 最终提交 hash + 一行统计（岩型数/材料增量/scanner digest）+ 疑虑。
