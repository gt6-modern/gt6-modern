# Task 11 简报 — 条件门控矿 + 异维度/延后项收口裁定

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127G 第十一批（最后一个实现域）：条件门控矿石 + 全部延后项的收口裁定。先读 `docs/reports/T127G_RECCE_2026-08-23.zh_CN.md` 与各批 CLAIMS/账本中的延后清单。

## 分支纪律（硬约束）
任务分支 `agent/dsh-glm/t127g-w-closeout`；push 分支；禁直推 main；完成后控制者 verifier→merge。

## 前序接口
- **基线动态**：开工前 fetch + 基线 scanner（Task 9/10 及其他 agent 的 PR 可能已合并）。
- 累计延后清单（本批逐一裁定）：
  - 条件门控矿 23（AA/AE/ARS×2/HEX×5/TC×6/IHL×6/AncientDebris——目标 mod 在 1.21 缺失）；
  - 大矿脉异维度 9 + 基岩矿纯异维度 13 + GEN_FLOOR Nether 隶属 + 小矿异维度 15；
  - 基岩矿 HEX 条件 1；
  - ~41 未注册旗标材料的小矿余额；
  - 岩层异维度/特殊层余额（视 Task 9 完成度）；
  - 泉 TE 行为、树木生长逻辑、基岩矿地板方块/指示花（机器域延后）；
  - vanilla 式矿 35（全 Twilight）。

## 需求
1. **裁定为主、实现为辅**：每个延后项归入其一——
   - `PHASE_13_COMPAT`：纯外国维度/mod 条件（目标 mod/dimension 在现代目标不存在）；
   - `DEFERRED-MACHINE`：依赖机器/行为域（TE/生长/指示花），指明依赖批次；
   - `DEFERRED-MATERIAL`：材料未注册，指明解锁材料名；
   - **可迁**：本批直接迁（如 IHL/TC 等若有 1.21 等价则评估，无等价则 PHASE_13）。
2. 裁定结果机器可读：`migration/generated/t127g-deferred-adjudication.json`（每条：类别/legacy 引用/裁定/理由），生成脚本入 tools/migration/scripts/ 幂等。
3. AncientDebris 特例：门控是 `!IL.Ancient_Debris.exists()`——1.21 有原版远古残骸，语义反转（legacy 因无 BC 而注册），需明确裁定。
4. DECISIONS 汇总决策（视裁定数可能 1-2 个）；PARITY_MATRIX/LEGACY_MAPPING 对应行推进；CLAIMS 收口。
5. `gradle test build` 全绿。

## 边界与约束
- 本批不新增世界生成内容（除裁定为「可迁」的少量条目）；不做 T127H 资产。
- core 无 MC/NeoForge import。

## 报告契约
完整报告（含 WORKFLOW 自评四段）写 `E:\src\gt6-modern\.superpowers\sdd\T127G-worldgen-content\task-11-report.md`。回传：状态 + 分支名 + 最终提交 hash + 一行统计（各类裁定数）+ 疑虑。
