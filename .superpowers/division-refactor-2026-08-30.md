# 2026-08-30 分工重构日志（AgentTeams 计划 gt6-t127g-resume）

## 背景

本会话此前用 `agent_teams_add_member` 建立了 8 名成员，但把**本批一次性事实**（W-END 的 9 条小矿、D103/D104 决策号、106 个在途文件、`.tmp/wt-wjk` 路径、PR #6-#9 状态等）写进了成员的 `executionPrompt`（角色常设入场词）。用户指出编排抽象错误：角色应可复用，任务才携带批次事实。

## 问题

1. **角色不可复用**：成员名 `end-salvager`/`wjk-finisher`/`pr9-reverifier` 等本质是 implementer/verifier 的具名副本，却焊死在本批事实上；换批次需重建整个 team。
2. **与仓库既有范式冲突**：`docs/WORKFLOW/roles/{implementer,verifier,fixer}.md` 已定义常设角色，且 implementer.md 明写「本文件是流程模板；简报才是需求本体」。重复造角色造成双份维护。
3. **耦合代价已实际发生**：main 前进 263 提交、PR #6-#9 被合并、D 号撞车后，我被迫批量改写 8 处 `executionPrompt`——若事实留在任务里，只需改任务。

## 修改内容

### 1. 角色收敛为可复用常设角色（8 名，按模型路由）

| 成员 | 角色 | provider/model | 说明 |
|---|---|---|---|
| `implementer-glm52-a` | implementer | zai-coding-cn / glm-5.2 | 写代码（W-END、Minor 收口） |
| `implementer-glm52-b` | implementer | zai-coding-cn / glm-5.2 | 写代码（W-JK、后续 issues 修复） |
| `fixer-glm52` | fixer | zai-coding-cn / glm-5.2 | 写代码（基线测试缺口修复） |
| `verifier-hy4-a` | verifier | codebuddy-cn / hy4-preview-x | 验收（构建/双跑/账本） |
| `verifier-hy4-b` | verifier | codebuddy-cn / hy4-preview-x | 验收（Docker 实机 + PR #9 核验） |
| `reviewer-hy4` | reviewer | codebuddy-cn / hy4-preview-x | 审查（W-END / W-JK PR，非自审） |
| `researcher-hy4` | researcher | codebuddy-cn / hy4-preview-x | 只读调研（数字核查 + GitHub issues） |
| `division-reviewer` | reviewer | codebuddy-cn / hy4-preview-x | **新增**：评审分工本身 |

`executionPrompt` 全部重写为**常设入场词**：只含阅读顺序、环境与 git 硬约束、状态契约、本角色专属职责与禁止项，**不含任何批次事实**。批次事实下沉到各任务 `description`（t1-t11 均以「批次事实一律来自本 description」+ 通用前提块开头）。

### 2. 新增「分工反馈回流」机制

- 每个角色的 `executionPrompt` 追加【强制：分工反馈】段：完成任务正文后必须回传「## 分工意见」，回答四项——①任务边界宽窄与依赖是否成立；②与谁的子树可能冲突；③模型路由是否匹配实际负载；④建议新增/合并/拆分哪些任务或角色。无意见也要明示「无」。
- 新增成员 `division-reviewer` 与任务 **t12**（依赖 t2-t11）：汇总各方「分工意见」+ 独立核对，评审角色集冗余/缺失、任务粒度与依赖、模型路由、CLAIMS 认领映射、与仓库既有 roles 文档的一致性；产出「分工修改提案」逐条 现状 → 建议 → 理由 → 影响面，并分级【必须改】【建议改】【可不动】。**该角色只评审，改计划由 captain 用 `agent_teams_edit_plan` 执行。**

### 3. 任务重新分派（t1-t11）

| 任务 | 负责人 | 要点 |
|---|---|---|
| t1 基线测试缺口 | fixer-glm52 | 禁 skip 掩盖 |
| t2 W-END 抢救 | implementer-glm52-a | 106 文件先判可提交性，冲突大则重做；D 号重编 |
| t3 W-JK | implementer-glm52-b | 接管 `.tmp/wt-wjk` 半截工作（+83/−21，D104 全文已成型） |
| t4 Docker 验收 + PR #9 核验 | verifier-hy4-b | 无法实机项必须标注 |
| t5 Minor 收口 | implementer-glm52-a | 改为对已合并代码开后续 PR |
| t6 数字核查 + issues 清单 | researcher-hy4 | 只读 |
| t7/t8 三批验证 | verifier-hy4-a | 双跑幂等 |
| t9/t10 PR 独立审查 | reviewer-hy4 | 非自审 |
| t11 issues 修复 | implementer-glm52-b | 依赖 t6 |
| t12 分工评审 | division-reviewer | 依赖 t2-t11 |

## 执行方式

- 成员上限为 8：先通过 `update_task(assignee:"")` 把 11 个任务全部归池，再 `remove_member` 删除 8 名旧成员，最后新增 8 名常设角色并重新分派。
- `edit_plan` 的 `add_task` 不接受 `kind`/`round`/`objective` 字段（`additionalProperties: false`），故 t12 用 `agent_teams_create_task` 单独创建。

## 待办

- [ ] 分工文档 `docs/PLANS/T127G-resume-division-2026-08-26.md` 仍**未落盘**（只读沙箱拒绝写入，workspace-write 升级被拒），需用户放行或改用其他方式入库。
- [ ] `ZAI_CODING_CN_API_KEY` 未配置（用户称半小时后到位）；未到位时 zai-coding-cn 成员无法启动。
- [ ] CLAIMS 第 39/40 行孤儿认领行（ACTIVE 已 4 天，声明分支从未推送）待接管后更新。
