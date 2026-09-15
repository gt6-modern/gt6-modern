# Task 9 简报 — W-F3 岩层余额 + W-E 泉（Overworld 部分合并批）

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127G 第九批：岩层剩余 Overworld 层 + 流体泉 7 条（Overworld）。先读 `docs/reports/T127G_RECCE_2026-08-23.zh_CN.md` 对应节、Task 7/8 报告、WORLDGEN_MODEL。

## 分支纪律（硬约束）
任务分支 `agent/dsh-glm/t127g-w-f3`；push 分支；禁直推 main（协调文档豁免除外）；完成后控制者 verifier→merge。

## 前序接口
- **新 main 基线 = `fb1a205`**（含 Task 8 层内赋矿 + **PR #3 surface rocks（codex-gpt5，第三个 agent）**）——审计数字已变，开工前先跑一次基线 scanner 确认当前 digest/方块数（不要假设 Task 8 的 95f28bbf/231,121 仍是基线；surface rocks 会加表面岩石计数）。
- 岩层现状：8/123 已迁（Task 7）；StoneLayerOres 36+11 已迁（Task 8），层内 156 条的剩余部分随层扩展自然解锁。
- 泉口径（勘察）：Overworld 族 7（4 油 + 气 + 地热水 + 岩浆），依赖流体目录（T127C 已有）+ 泉 TileEntity（机器域——**放置本体先行，TE 行为按 D091 地板方块先例延后留痕**）。
- 材料 144 注册在案。

## 需求
1. **岩层余额切片**：从剩余 115 层中选取下一批（材料就绪优先；建议 10-20 层一个可审切片，报告写选取理由与首现序对照）；每层带其 StoneLayerOres 内联 site 解锁（材料就绪的 site 随层迁，缺材料的留痕）。
2. **泉 7 条**：core 泉定义（流体/Y 带/生物群系）+ neoforge 放置 feature；TE 行为（实际产流）延后 DECISIONS 记录。流体身份用 T127C 目录（oil 走 legacy-name 解析先例）。
3. scanner 基线先行 + 两跑新 digest + **逐桶差分闭合**（沿 Task 8 修复后标准，无「量级吻合」主张）。
4. 测试：层/泉定义锁定 + 确定性 + 差分闭合表。
5. 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（编号 fetch 后确认，当前预期 D096+）/ WORLDGEN_MODEL / CLAIMS（含 Elapsed）。

## 边界与约束
- 只做 Overworld 层余额 + 泉放置本体；岩石坑穴蜂巢/树木植物（Task 10）、条件门控矿/异维度（Task 11）不碰。
- core 无 MC/NeoForge import；构建/两跑按 CONVENTIONS §4。
- **合并前 fetch 确认无新 PR 动了 worldgen 子树**（三 agent 并行期，Task 9 周期长）。

## 报告契约
完整报告（含 WORKFLOW 自评四段）写 `E:\src\gt6-modern\.superpowers\sdd\T127G-worldgen-content\task-9-report.md`。回传：状态 + 分支名 + 最终提交 hash + 一行统计（层数/泉数/digest/差分闭合）+ 疑虑。
