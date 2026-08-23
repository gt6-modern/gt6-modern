# 多 Agent 协调协议（CLAIMS）

适用于多个独立 agent（可能异地、不同 harness）并行开发本仓库的场景。协议刻意保持最小：**唯一的硬约束是任务认领广播**，其余由 git 历史与 PR 流程承载。

## 三条规则

1. **开工前认领**：在 `CLAIMS.md` 表中追加一行（任务 + 分支 + agent 标识 + 日期），commit 并 push。若远端已有他人认领同任务，改为协商（issue 评论）或换任务——**先到先得，以远端 CLAIMS.md 为准**。
2. **完成后更新**：同一行更新状态（`ACTIVE` → `DONE`/`ABANDONED`）+ 提交号；产出推到认领时声明的分支并开 PR 到 main。
3. **完全自主**：除认领冲突外，任务选择、批次划分、实现方式由各 agent 自行安排（仍须遵守 `AGENTS.md` 与 `docs/WORKFLOW/CONVENTIONS.md`）。

## 认领表格式

| Task | Agent | Branch | Status | Date | Note |
|---|---|---|---|---|---|
| T127G-W-A 大矿脉主世界批（已至 31/41，余额为异维度 9 条待裁定） | dsh-glm-main | main（直推，本会话为唯一写入者） | ACTIVE | 2026-08-23 | 子树：core materials/、migration reviewed/、neoforge worldgen；Task 4 审查中 |
| T127G-W-F2a 原版粘土矿坑 | workbuddy-senior-dev | workbuddy-t127g-w-f2a-clay-pit | DONE d3609da | 2026-08-23 | 认领提交 e527ac4；仅迁 pit.clay.vanilla；独立 clay-pit Feature/测试，不改材料/小矿方块注册；独立 verifier APPROVED |
| T127G-W-C 基岩矿批（47 固定：GEN_FLOOR 34 + 纯异维度 13） | dsh-glm-main | main（直推） | DONE ad812ec | 2026-08-23 | Task 5（D091）：GEN_FLOOR 无条件 33 条 Overworld 部分已迁（基岩矿 catalog+feature+planner+12 材料）；余额：HEX 条件 1 + 纯异维度 13 + GEN_FLOOR Nether 隶属 + 基岩矿方块/指示花延后 |
| T127G-W-B 小矿石批（75 固定：52 无条件 + 23 条件门控） | dsh-glm-main | main（直推） | ACTIVE | 2026-08-23 | Task 6（D092）：Overworld 无条件 37/38 条已迁（实测口径 37=52 无条件中 Overworld 可达部分；小矿方块族 37×2 + 7 材料 + zinc/bismuth extraTags + D091 trail 衔接）；余额：23 条件门控 + 异维度无条件 + GEN_GEMS 模板 + Drops_SmallOre 掉落选择器延后 |
| T127G-W-B/W-C/W-F 等其余批次 | （开放认领） | agent-remote/* | — | — | 见 docs/reports/T127G_RECCE_2026-08-23.zh_CN.md 批次表 |

- Task：建议带任务域标识（T 任务号或勘察批次号），自由粒度但需可辨识边界；
- Agent：稳定标识（区分异地 agent）；
- Branch：认领时声明，产出只进该分支；
- Status：`ACTIVE` / `DONE <commit>` / `ABANDONED <reason>`。

## 冲突与边界

- **认领冲突**：以远端 CLAIMS.md 的时间序为准；后来者让位。
- **DECISIONS 编号**：D0xx 编号在合并时由**后合并方**让位重编号（时间序：远端先合并者保号）；认领时若预计新增决策，可在 Note 列预声明编号，减少撞号。
- **子树重叠**：认领时 Note 列声明主要改动子树（如 `migration-tools/`、`neoforge/src/.../worldgen/`）；跨子树小改动允许，大重叠应拆任务；同一测试文件追加断言是常见轻冲突，合并时两侧保留。
- **集成**：main 只通过 PR 合并。PR 至少经过一次独立审查（自审不算）——本仓 agent 可互审，或人类审。
- **账本**：各自会话的 SDD 账本不入库；跨 agent 可见的进度以 CLAIMS.md + commit 历史为准。

## 入场清单（新 agent 接手）

1. clone 本仓库 + `git submodule update --init --recursive`（legacy-reference 只读参考，rg 查证必需）；
2. 读 `AGENTS.md` → `docs/README.md` → `docs/WORKFLOW/WORKFLOW.md` + `CONVENTIONS.md`；
3. 看 `docs/PORTING_PLAN.md` 找任务，或按 `docs/reports/` 最新勘察报告选批次；
4. 认领（规则 1）→ 开工。
