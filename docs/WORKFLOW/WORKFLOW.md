# GT6 Modern 多角色 Agent 工作流（Multi-Role Agent Workflow）

状态：生效中，2026-10-03 对齐[当前项目交付计划](../PLANS/PROJECT-DELIVERY-2026-10-03.md)。当前任务 ID 仅为 B00–B13：B00–B11 是 12 个本体包，B12 是可选兼容，B13 是发布加固。

唯一认领入口是 [CLAIMS 当前看板](../COORDINATION/CLAIMS.md#current-delivery-board)，全仓最多 3 个 ACTIVE 实现包。当前优先领取 B00；B10 仅可先处理 #367 资源 ID、对应引用/provenance 和 #369 文档落点，其余实现等 B00 注册/资源合同稳定后推进。其他包按正式计划的前置证据解锁。旧计划与归档不授权新认领。

已有在途工作保留原 owner，先核对分支、PR 与共享文件再迁入新包；不抢占、不重复开发。允许具有真实功能边界的阶段 PR，整包状态仍按正式计划的完成标准更新。代码通过任务分支、独立审查与 PR 合入；纯文档直接 main 的范围遵守根 AGENTS.md。

## 目的

把「控制者 + 子 agent 流水线」的共同流程落盘；接手时先读根 AGENTS.md、当前正式计划和 CLAIMS，再按角色读取本目录。本文件随角色分派提供，不替代项目认领与验收入口。

## 循环框架总览

每个包内功能阶段走一遍必要的实现/审查循环；Bxx 整包交付时按当前计划的完整验收边界终审。阶段不是新增认领行。

```
┌─ 控制者：手写 task-N-brief.md（逐批特化的精确取值，禁止模板化填空）
│
├─ ① 实现（implementer）：读 WORKFLOW+CONVENTIONS+brief → 实现/测试/提交
│    └─ 强制自评 = 结构化披露（见下），不是自我验证
│
├─ ② 验证（verifier）：控制者生成 diff 包 → 规格+代码+文档三重核对
│    └─ 发现分级：Critical / Important / Minor / ⚠️（无法核实）
│
├─ ③ 修复循环（fixer，≤5 轮）：逐字转发发现清单 → 修复+覆盖测试
│    └─ 定向复审（re-verify）：只核实修复是否 ADDRESSED + 修复 diff 新破坏
│    └─ 一行勘误类小修复：控制者可直接读 diff 核验代替复审
│    └─ 第 5 轮仍不净 → 熔断：控制者逐条裁定（搁置/延后/上报人工）
│
├─ ④ 验收门（触发式）：每 N 个任务或批次涉 neoforge 运行时 →
│    全量 gradle test build + GameTest / 专服冒烟（GameTest 产物、
│    保存重启、专服场景，参见 qa/run-acceptance.sh；本机沙箱跑不了
│    WSL/图形时，累积到可运行环境集中执行并如实标注未实机项）
│
├─ ⑤ 账本记账：progress.md 记完成行 + deferred Minor + 实现者改进建议
│
└─ 全部任务完成 → ⑥ 终审：最终宽范围审查（全量 diff + 跨批接口漂移
     + deferred 甄别 + 文档诚实性 + 仓库卫生）→ 单一收口修复分派
```

## 状态契约（每个实现/修复角色回传，不超过五行）

- `DONE` / `DONE_WITH_CONCERNS`（附疑虑）/ `NEEDS_CONTEXT`（说明缺什么）/ `BLOCKED`（说明阻塞）
- + 提交 hash + 一行统计/测试小结 + 疑虑（如有）

## 自评契约（implementer/fixer 报告的强制段落）

自评是**结构化披露**，为 verifier 缩小审查范围提供情报，**不能替代独立验证**：

1. 合规清单：简报需求逐条 ✅/❌；
2. 偏离与原因：何处未按简报/规范执行、为什么；
3. 已知风险点：实现者自认为最可能被挑战的 1-3 处；
4. 改进建议：对简报/规范/流程本身的建议（控制者采编后回流修订本目录文件）。

## 核心规则（不可违反）

1. **所有权与写入边界明确**：每包一个 owner，全仓最多 3 个 ACTIVE 实现包。同包协作者不新增任务名额；共享入口同一时段只有一个写入者，写入范围在 CLAIMS 声明。已有在途工作超额时先协调收敛，不撤销现有 owner，也不再开新实现包。
2. **进度可恢复**：CLAIMS 当前看板是项目认领、状态和占用范围的唯一协调入口；`.superpowers/sdd/<plan>/progress.md` 只保存包内检查点，不能覆盖当前看板或主线/PR 证据。上下文压缩后读取这些文件与 git log，不靠记忆重认领。
3. **产物用文件交接**：简报/报告/diff 包全部落盘，分派提示词只带路径与增量上下文。
4. **简报逐批手写**：角色模板管流程与规范；简报含该批特有的精确取值（参数序、行号、阈值、硬性要求），由控制者手写。
5. **修复循环上限 5 轮**：R≤3 唤回原实现者；R≥4 换新实现者；第 5 轮后熔断裁定，每条裁定入账本（静默丢弃禁止）。
6. **Minor 不进循环**：延后进账本，由终审统一甄别。
7. **审查者输入三件套**：brief + report + diff 包（BASE 用分派前记录的 commit，绝不用 HEAD~1）。
8. **不预先定性**：分派审查时不得指示「不要标记 X」；疑似误报留给修复循环裁定。
9. **文档失真即发现**：决策文档中的事实性数字错误 = Important（本工作流实测最高频失败模式）。
10. **提交身份**：`git -c user.name=Codex -c user.email=codex@local.invalid commit`。

## 文件清单

- `CONVENTIONS.md` — 代码规范与已知反模式（implementer/fixer 硬约束）。
- `roles/implementer.md` / `roles/verifier.md` / `roles/fixer.md` — 常设角色分派模板。
- 触发式角色不设常驻模板：验收门由控制者按 qa 脚本组织；debugger 失败时以 systematic-debugging 方法临时唤起。
- 会话本地（不入库）：`.superpowers/sdd/<plan>/` 下的 brief/report/diff 包/账本。

## 多 agent 并行（异地/异构）

当多个独立 agent 并行开发本仓库时，适用 `docs/COORDINATION/CLAIMS.md`：开工前认领广播（commit + push 先到先得）、完成后状态更新 + PR，并遵守当前阶段的有限任务清单与并行上限。本文件的循环角色适用于各 agent 内部；跨 agent 的协调面是能力包计划、CLAIMS.md 与 PR 审查。

### 当前交付包（2026-10-03 起）

项目任务采用 `docs/PLANS/PROJECT-DELIVERY-2026-10-03.md` 的 B00–B13，实时状态只在 CLAIMS 顶部看板更新。历史 T/P12 编号、文件/key/账本分片只能作为来源或包内检查点。

- 全仓最多 3 个 `ACTIVE` 实现包，每包一个 owner；同域 Issue、测试和协作者不能另立认领绕过上限。
- 当前可领范围为 B00，以及正式计划限定的 B10 前置工作；其他包记录对应接口的已合并证据后再解锁，不根据旧计划开工。
- 代码在包的任务分支完成；共享接口、注册入口和生成器按已声明的唯一写入者串行集成，不用旧整份文件覆盖他人新提交。
- semantic ledger/summary/triage 等全局聚合产物由 B00 恢复 owner 暂管，随后显式交给 B11 集成者；其他包提供领域来源和 resolution 增量，不各自提交冲突的整份聚合文件。
- 允许可独立审查、有完整功能边界的阶段 PR。阶段须说明剩余整包范围；分析、测试、审计和少量 key 裁定不单独产生项目任务。
- `COMPLETE_ON_MAIN` 仅用于完整范围已合入当前 main 且符合正式计划第 5 节完成标准的包。阶段合并保持未完状态；等待审查可记 `DELIVERED_PR`，恢复写入则转 `ACTIVE` 并检查名额。

### 跨 agent PR 审批

其他 owner（外部 agent/人类）提交的 PR，由当前控制者会话承担审批：控制者**分派一个独立 verifier 子 agent** 审查（同一三重核对标准：规格/代码/文档数字；该 PR 的 owner 不得自审），审查结论回传控制者后由控制者裁定 approve/request changes，并可在 GitHub 上留审查评论（有令牌时）。审查输入 = PR diff + PR 描述中的任务声明 + 本仓 WORKFLOW/CONVENTIONS 约束。无 GitHub API 令牌时，以远端分支 fetch + diff 方式执行同等审查，结论记录在 CLAIMS/账本。

## 与 SDD 技能的关系

本目录是 subagent-driven-development 技能在本仓库的**实例化与增强**（增加文档核对、验收门、自评披露、流程自迭代）。任务划分、认领、并行与验收以根 AGENTS.md 和当前正式计划为准；本目录提供对应的角色协作流程。
