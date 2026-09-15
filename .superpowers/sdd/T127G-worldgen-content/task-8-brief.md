# Task 8 简报 — W-F2 StoneLayerOres 赋矿批（244 条）

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127G 第八批：岩层系统的 StoneLayerOres 赋矿（Task 7 剥离的 244 条）。先读 `docs/reports/T127G_RECCE_2026-08-23.zh_CN.md` 岩层节、Task 7 报告（`.superpowers/sdd/T127G-worldgen-content/task-7-report.md`）与 WORLDGEN_MODEL 的 244 分解。

## 分支纪律（硬约束）
- 任务分支 `agent/dsh-glm/t127g-w-f2`；全部提交 push 该分支；禁止直推 main；完成后控制者 verifier→merge。

## 前序接口
- Task 7（merged 0c0134e）：岩层本体 8 岩型 + 噪声端口（bit 级一致）+ 宿主标签替换；digest `94e9e869…`（86,461）为当前基线；D093。
- **Task 7 verifier 差分表**（`.superpowers/sdd/T127G-worldgen-content/task7-counts-a.csv` 等）：+126 = +134/−8、31/1,194 桶、~85% dripstone_caves——本批完成后预期矿石分布大幅变化，差分方法沿 verifier 模式执行并**逐桶闭合**（不再接受「量级吻合」归因）。
- 244 分解（verifier 独立行级计数核实）：DEEPSLATE 层 42（L62-103）+ 层内 156（L104-480）+ 界面区 46（L481-569），配置门控键与 1/128、1/100 概率已在 WORLDGEN_MODEL 记录。

## 需求
1. **机制核实**：legacy StoneLayerOres 如何在层生成时赋矿（表层替换？额外放置？概率语义 1/128/1/100 的确切含义？deepslate/界面/层内三区的触发差异）——对照 WorldgenStoneLayers/StoneLayer 原文独立确认后设计 core 模型。
2. **材料与切片**：244 条所需矿材料对照现有 136 目录；就绪者迁，缺失者按 T120 最小集补或仲裁留痕。**单批可审为度**——如 244 全量超出，按三区（deepslate 42 → 界面 46 → 层内 156）或多批切片，选取理由写报告；本批至少完成 deepslate 42 全量。
3. **迁移**：赋矿定义（core）+ 层 feature 集成（neoforge）→ scanner 两跑新 digest + **逐桶差分闭合**（沿 verifier 方法：对 task7 基线 counts.csv 差分，每桶变化给出机制归因，无「量级吻合」级主张）。
4. 测试：赋矿定义锁定 + 概率语义断言（1/128/1/100 的确定性测试）+ scanner 两跑 + 差分闭合表入报告。
5. 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（预计 D094，fetch 确认）/ WORLDGEN_MODEL / CLAIMS。

## 边界与约束
- 只做 StoneLayerOres；岩层余额 115 层（123-8）、泉/岩石/树木植物等后续批。
- core 无 MC/NeoForge import；构建/两跑按 CONVENTIONS §4。
- 完成后 `gradle test build` 全绿，提交在任务分支。

## 报告契约
完整报告（含 WORKFLOW 自评四段）写 `E:\src\gt6-modern\.superpowers\sdd\T127G-worldgen-content\task-8-report.md`。回传：状态 + 分支名 + 最终提交 hash + 一行统计（迁移条数/材料增量/digest/差分闭合）+ 疑虑。
