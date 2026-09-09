# GT6 Modern 多角色 Agent 工作流（Multi-Role Agent Workflow）

状态：生效中（自 T127G 起执行）。版本随流程改进建议迭代，修改须单独提交以便追溯。

最新并行规则：[2026-09-08 十任务计划](../PLANS/TEN-TASKS-2026-09-08.md) 经 Owner 确认，允许本批九个完整功能 owner + 一个 Issue owner 在隔离分支并行，覆盖旧 3/5 上限。该计划的“包内独占文件助手”条款覆盖旧同包单 implementer 限制；认领 owner、分支与整包 PR 仍唯一。共享接口/登记点按 owner 串行集成；配套测试审查不占十任务名额。整包验收未通过不得以阶段 PR 收口，PR 不自行合并。

2026-09-08 并行与阶段交付修订：[Survival M1](../PLANS/SURVIVAL-M1-2026-09-08.md) 覆盖本文旧 3 包上限与整包单次交付限制。能力包 owner、独立审查、真实验收和不可夸大完成度的要求保持不变。

## 目的

把「控制者 + 子 agent 流水线」的完整约定落盘，使任何会话、任何模型接手时，只读本目录即可获得全部约束与流程框架。本文件是所有角色的**共同世界观**——每个角色的分派都会附带本文件路径。

## 循环框架总览

每个任务（task）走一遍内循环；每个 T 任务（如 T127G）结束时走一次终审。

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

1. **能力包内实现者不并行**：同一能力包同一时刻最多一个 implementer/fixer 写代码；全仓最多 3 个 ACTIVE 能力包可各有一个 writer。只读核对与独立 verifier 可并行。
2. **账本可恢复**：`.superpowers/sdd/<plan>/progress.md` 是唯一进度真相；上下文压缩后信账本与 git log，不信记忆。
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

### Phase 12 有限能力包（2026-08-31 起）

T127E–T129 的项目任务单位固定为 `docs/PLANS/PHASE12-capability-packages.md` 的 40 个 `P12-*` 能力包。历史文件/key/账本分片仍可作为包内检查点，但不再生成新的项目任务、CLAIMS 行或最终 PR。

- 全仓同时最多 3 个 Phase 12 能力包 `ACTIVE`；每包一个写入 owner、一个最终分支、一个 Ready PR。
- 10 个 agent 应围绕这 2–3 个包承担实现、旧版核对、测试设计、独立验证、修复和集成角色，而不是形成 10 个项目任务。
- 同一能力包仍遵守「同一时刻最多一个 implementer/fixer 写代码」；只读核对和独立 verifier 可以并行。
- semantic ledger/summary/triage 等聚合产物由包 owner 或 P12-R02/R03 集成者统一重生成；禁止并行分片各自提交整份聚合文件。
- 纯审计、纯计数、保持 `UNREVIEWED` 或少量 key 裁定不能宣告能力包完成；必须回到对应运行时/资源能力包，满足整包验收。
- 能力包未进入 `main` 前，开放 PR 只记为 `DELIVERED_PR`/`PARTIAL` 证据，不能记 `COMPLETE_ON_MAIN`。

### 跨 agent PR 审批

其他 owner（外部 agent/人类）提交的 PR，由当前控制者会话承担审批：控制者**分派一个独立 verifier 子 agent** 审查（同一三重核对标准：规格/代码/文档数字；该 PR 的 owner 不得自审），审查结论回传控制者后由控制者裁定 approve/request changes，并可在 GitHub 上留审查评论（有令牌时）。审查输入 = PR diff + PR 描述中的任务声明 + 本仓 WORKFLOW/CONVENTIONS 约束。无 GitHub API 令牌时，以远端分支 fetch + diff 方式执行同等审查，结论记录在 CLAIMS/账本。

## 与 SDD 技能的关系

本目录是 subagent-driven-development 技能在本仓库的**实例化与增强**（增加文档核对、验收门、自评披露、流程自迭代）。冲突时以本目录为准。
