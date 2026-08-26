# GT6 Modern 多角色 Agent 工作流（Multi-Role Agent Workflow）

状态：生效中（自 T127G 起执行）。版本随流程改进建议迭代，修改须单独提交以便追溯。

双实现者试点须由 owner 审核本治理修改并合入后才生效；承载本次治理修改的 PR **不适用自动合并授权**。

## 目的

把「控制者 + 子 agent 流水线」的完整约定落盘，使任何会话、任何模型接手时，只读本目录即可获得全部约束与流程框架。本文件是所有角色的**共同世界观**——每个角色的分派都会附带本文件路径。

## 循环框架总览

每个任务（task）走一遍内循环；每个 T 任务（如 T127G）结束时走一次终审。

```
┌─ 控制者：手写 task-N-brief.md（逐批特化的精确取值，禁止模板化填空）
│
├─ ① 实现（implementer，最多两席）：读 WORKFLOW+CONVENTIONS+brief → 实现/测试/提交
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

1. **实现者最多两席（试点）**：同一时刻最多两个 implementer/fixer 写代码；每席只能写一个独立任务的专属分支与 worktree，fixer 占用原任务席位。禁止两个 writer 写同一分支、同一 worktree，或在未声明集成顺序时并写同一主要子树/全局生成产物。读文件类子 agent 可并行且不占实现席位。
2. **账本可恢复**：`.superpowers/sdd/<plan>/progress.md` 是唯一进度真相；上下文压缩后信账本与 git log，不信记忆。
3. **产物用文件交接**：简报/报告/diff 包全部落盘，分派提示词只带路径与增量上下文。
4. **简报逐批手写**：角色模板管流程与规范；简报含该批特有的精确取值（参数序、行号、阈值、硬性要求），由控制者手写。
5. **修复循环上限 5 轮**：R≤3 唤回原实现者；R≥4 换新实现者；第 5 轮后熔断裁定，每条裁定入账本（静默丢弃禁止）。
6. **Minor 不进循环**：延后进账本，由终审统一甄别。
7. **审查者输入三件套**：brief + report + diff 包（BASE 用分派前记录的 commit，绝不用 HEAD~1）。
8. **不预先定性**：分派审查时不得指示「不要标记 X」；疑似误报留给修复循环裁定。
9. **文档失真即发现**：决策文档中的事实性数字错误 = Important（本工作流实测最高频失败模式）。
10. **提交身份**：`git -c user.name=Codex -c user.email=codex@local.invalid commit`。
11. **模型分层（试点）**：implementer/fixer 使用 `gpt-5.6-terra`、reasoning `medium`；独立 verifier 与 integrator 使用 `gpt-5.6-sol`、reasoning `high`。不得用模型层级替代角色独立性或门禁证据。
12. **集成者不写产品修复**：Sol high integrator 负责审查编排、精确 HEAD 核对、批准与串行合并，不直接修改生产代码。发现冲突或门禁失败时退回对应 Terra medium implementer/fixer；新 HEAD 必须重新接受独立 Sol high 审查。

## 双实现者试点

本试点只把写代码并发从一席提升为两席，不放宽任务边界、独立审查、测试或文档门禁。

1. 控制者一次最多持有两个 `ACTIVE` 实现席位；每个任务必须先在 `CLAIMS.md` 单独认领并声明不同分支、主要子树和集成顺序。
2. 每个席位使用独立 Git worktree/checkout、独立远端 scratch 和可区分的临时容器名；禁止共享可写工作树或复用另一个任务的未提交状态。
3. 优先选择主要子树不重叠的两项任务。若发现共享生成器、全局账本、注册表或同一文档会产生语义冲突，控制者必须暂停其中一席或在 brief 中先冻结合并顺序与重算责任。
4. fixer 继续占用其原任务席位；同一任务不会因进入修复循环而释放席位。只读 verifier 可与两席并行。
5. 远端构建总预算仍为 **16 vCPU / 32 GiB**。两席同时运行时默认各不超过 **8 vCPU / 16 GiB**；单席独占更高额度前必须确认另一席没有运行作业。验证容器使用 `--rm`，保留既有 GT6 镜像与已停容器。
6. main 集成严格串行，一次只合并一个 PR。后合并任务必须集成最新 main，重跑受影响门禁，并在新精确 HEAD 上取得 fresh Sol high 审查。
7. 试点只允许两席；扩大到三席或更多必须另做治理修改并经 owner 审核。两项试点任务结束后，记录耗时、修复轮数、冲突、远端资源峰值与回归发现，供 owner 决定是否保留该上限。

## 全部门禁后的自动合并授权

本治理修改经 owner 审核合入后，owner 授权 Sol high integrator 对普通实现任务在**全部**以下条件满足时，无需再次请求人工确认即可 approve 并合并：

1. 远端 `CLAIMS.md` 认领有效，任务边界、分支、主要子树和集成顺序明确；
2. brief、implementer/fixer report、自评和 exact-base diff 包齐全；
3. PR 已集成最新 main，状态为 `CLEAN` / `MERGEABLE`，且无未解决冲突；
4. 独立 Sol high verifier 针对远端精确 HEAD 给出 `MERGE_READY`，`Critical = 0`、`Important = 0`，无未解决的必需证据 `⚠️`；Minor 已修复或按现行规则明确记入账本延后；
5. exact HEAD 的任务验收、独立 generate/verify、双跑 datagen（如适用）、`test build`、运行时/专服/客户端/世界生成门禁（按任务触发）全部通过，且报告数字与产物一致；
6. PR 描述记录 brief/report/review 路径、验证摘要、精确 HEAD；没有 scope expansion、未披露风险、未授权破坏性操作或门禁绕过；
7. integrator 在合并前再次读取远端 head/base/reviewDecision/mergeability，并使用 expected-head 保护合并。HEAD 或 main 在审查后变化时，原批准失效，返回最新 main 集成、受影响验证与 fresh review。

自动合并授权**不适用**：

- `AGENTS.md`、`docs/WORKFLOW/**`、`docs/COORDINATION/CLAIMS.md` 协议本身的治理修改（普通任务状态回填除外）；
- 许可证/第三方来源策略、依赖或构建基线升级、发布/上传、密钥与权限、生产基础设施或不可恢复的破坏性操作；
- 需要扩大 brief 范围、跳过门禁、force push、覆盖他人工作，或由 integrator 自己编写产品修复的情况。

这些例外仍须 owner 明确审核/授权。本次双实现者治理 PR 自身属于第一类例外，必须停在 PR 等待 owner 审核。

## 文件清单

- `CONVENTIONS.md` — 代码规范与已知反模式（implementer/fixer 硬约束）。
- `roles/implementer.md` / `roles/verifier.md` / `roles/fixer.md` / `roles/integrator.md` — 常设角色分派模板。
- 触发式角色不设常驻模板：验收门由控制者按 qa 脚本组织；debugger 失败时以 systematic-debugging 方法临时唤起。
- 会话本地（不入库）：`.superpowers/sdd/<plan>/` 下的 brief/report/diff 包/账本。

## 多 agent 并行（异地/异构）

当多个独立 agent 并行开发本仓库时，适用 `docs/COORDINATION/CLAIMS.md` 的最小协议：开工前认领广播（commit + push 先到先得）、完成后状态更新 + PR、其余自主。本文件的循环角色适用于各 agent 内部；跨 agent 的唯一协调面是 CLAIMS.md 与 PR 审查。

### 跨 agent PR 审批

其他 owner（外部 agent/人类）提交的 PR，由当前控制者会话承担审批：控制者**分派一个独立 Sol high verifier** 审查（同一三重核对标准：规格/代码/文档数字；该 PR 的 owner 不得自审），审查结论回传 Sol high integrator 后由其裁定 approve/request changes。满足「全部门禁后的自动合并授权」时可自动合并；否则保持 PR 开放并上报 owner。审查输入 = PR diff + PR 描述中的任务声明 + 本仓 WORKFLOW/CONVENTIONS 约束。无 GitHub API 令牌时，以远端分支 fetch + diff 方式执行同等审查，结论记录在 CLAIMS/账本，但不得把本地结论伪报成 GitHub approval。

## 与 SDD 技能的关系

本目录是 subagent-driven-development 技能在本仓库的**实例化与增强**（增加文档核对、验收门、自评披露、流程自迭代）。冲突时以本目录为准。
