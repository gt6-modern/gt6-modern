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
│    └─ 任何新 HEAD（含一行勘误/report-only）都须独立复审；可只审增量并以 tree identity 继承未变产品证据
│    └─ 第 5 轮仍不净 → 熔断：控制者逐条裁定（搁置/延后/上报人工）
│
├─ ④ 验收门（触发式）：每 N 个任务或批次涉 neoforge 运行时 →
│    全量 `gradle test` + 单独 `gradle build` + GameTest / 专服冒烟（GameTest 产物、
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

1. **实现者最多两席（试点）**：同一时刻最多两个 implementer/fixer 写代码；每席只能写一个独立任务的专属分支与 worktree，fixer 占用原任务席位。禁止两个 writer 写同一分支/worktree；主要写面共享 generator、全局 ledger、registry 或决定其事实数字的输入时不得并行 dispatch。只有小范围共享输出可在指定单一语义所有者、集成顺序与后合并方重算责任后放行。读文件类子 agent 可并行且不占实现席位。
2. **账本可恢复**：`.superpowers/sdd/<plan>/progress.md` 是唯一进度真相；上下文压缩后信账本与 git log，不信记忆。
3. **产物用文件交接**：简报/报告/diff 包全部落盘，分派提示词只带路径与增量上下文。
4. **简报逐批手写**：角色模板管流程与规范；简报含该批特有的精确取值（参数序、行号、阈值、硬性要求），由控制者手写。
5. **修复循环上限 5 轮**：R≤3 唤回原实现者；R≥4 换新实现者；第 5 轮后熔断裁定，每条裁定入账本（静默丢弃禁止）。
6. **Minor 不进循环**：延后进账本，由终审统一甄别。
7. **审查者输入三件套**：brief + report + diff 包（BASE 用分派前记录的 commit，绝不用 HEAD~1）。
8. **不预先定性**：分派审查时不得指示「不要标记 X」；疑似误报留给修复循环裁定。
9. **文档失真即发现**：决策文档中的事实性数字错误 = Important（本工作流实测最高频失败模式）。
10. **提交身份**：`git -c user.name=Codex -c user.email=codex@local.invalid commit`。
11. **模型分层与四槽拓扑（试点）**：两个 implementer/fixer 使用 `gpt-5.6-terra`、reasoning `medium`；root/controller 同时担任 `gpt-5.6-sol`、reasoning `high` integrator；另一个稳定 agent/session 身份担任 `gpt-5.6-sol`、reasoning `high` verifier。对同一精确 HEAD，writer/fixer、verifier、integrator 三种身份必须互不相同并记录在 report/PR/integration record；同一 Sol actor 不得先写 final review 再批准/合并。
12. **集成者不写产品修复**：Sol high integrator 负责资源租约、审查编排、精确 HEAD/base、独立 review artifact 与可用 GitHub review 状态核对、串行合并，不直接修改生产代码，也不充当该 B/H 的 verifier。发现冲突或门禁失败时退回对应 Terra medium implementer/fixer；新 HEAD 必须重新接受另一个 Sol high verifier 的独立审查。

## 双实现者试点

本试点只把写代码并发从一席提升为两席，不放宽任务边界、独立审查、测试或文档门禁。

1. 控制者一次最多持有两个**占用中**实现席位；`IMPLEMENTING`、`IN_REVIEW`、`FIXING`、`MERGE_PENDING` 都占席。每个任务必须先在 `CLAIMS.md` 单独认领并记录 controller/seat、分支、pinned base、主要子树、共享面所有者、heartbeat 与集成顺序。只有实际合并、明确 `ABANDONED`，或记录 writer 已停止且 exact HEAD 已冻结的真正无 writer `PAUSED` 才释放席位；有 successor 的转交保持原席 `FIXING`，不产生空席。
2. 每个席位使用独立 Git worktree/checkout、独立远端 scratch 和可区分的临时容器名；禁止共享可写工作树或复用另一个任务的未提交状态。
3. 两个任务的**主要**写面不得包含同一个 generator、全局 ledger、registry 或决定其事实数字的共享输入；这种 pair 在 dispatch 前直接判不适合并行，暂停一席或改选任务，而不是留到合并时“ours/theirs”。小范围共享输出必须在两个 brief 中指定单一语义所有者、`A → B` 集成顺序和 B 在最新 main 上的重算责任。
4. fixer 继续占用其原任务席位；同一任务不会因进入审查/修复循环而释放席位。R4/R5 更换 fixer 时，controller 必须先停止/撤销旧 writer identity/session 并冻结远端 exact HEAD，再以同一远端协调提交保留原 seat、把当前 owner 换为新 identity 并直接保持 `FIXING`；successor 重读确认后才取得重新租约的分支/worktree/cache 写权。禁止短暂释放席位或两个 fixer 同时拥有写权。只读 verifier 可与两席并行。
5. root integrator 是唯一远端资源租约授权者。dispatch 前写 ignored pilot manifest，记录两席的 worktree、branch、base、scratch、**不同的可写 cache**、容器 prefix/label、主要子树、共享面所有者、资源租约和集成顺序。远端总预算为 **16 vCPU / 32 GiB**；两席同时运行时默认各不超过 **8 vCPU / 16 GiB**。单席 burst 前须证明另一租约已释放；验证容器使用 `--rm`，保留既有 GT6 镜像、历史 cache 与已停容器。
6. main 集成严格串行，一次只合并一个 PR。后合并任务必须集成实际 merge commit，重算共享产物、重跑受影响门禁，并在新 `VALIDATED_BASE` + `REVIEWED_HEAD` 上取得另一个 Sol high verifier 的 fresh review。
7. 本治理规则生效前已存在的 `ACTIVE` 行不自动成为试点席位，也不能因缺远端分支被静默接管。owner 必须先将其明确确认、转交或放弃，并补齐 controller/seat/heartbeat/base/order；未完成时状态视为 `ACTIVE_NEEDS_CONFIRMATION`，试点 blocked。
8. 试点只允许两席；扩大到三席或更多必须另做治理修改并经 owner 审核。两项试点任务结束后，按固定指标记录耗时、暂停/等待、修复轮、文本/语义/生成冲突、main 再集成次数、审查失效次数、测试/验收、CPU/RSS/cache、身份/合并恢复和逃逸 C/I；缺指标不算试点成功。

## 全部门禁后的自动合并授权

本治理修改经 owner 审核合入后，owner 授权独立 Sol high verifier 对普通实现任务给出审查结论，并授权 Sol high integrator 在**全部**以下条件满足时无需再次请求人工确认即可合并：

1. 远端 `CLAIMS.md` 认领有效且席位仍占用，controller/seat、heartbeat、分支、pinned base、主要子树、共享面所有者和集成顺序明确；
2. brief、implementer/fixer report、自评和 exact-base diff 包齐全；
3. final review 明确记录 `VALIDATED_BASE = B` 与 `REVIEWED_HEAD = H`；远端 main 当时等于 B，B 是 H 的祖先，PR 无未解决冲突；
4. 与 writer 和 integrator 身份都不同的 Sol high verifier 针对 H 给出 `MERGE_READY`，`Critical = 0`、`Important = 0`，无未解决的必需证据 `⚠️`；Minor 已修复或按现行规则明确记入账本延后；
5. exact HEAD 的任务验收、独立 generate/verify、双跑 datagen（如适用）、`gradle test` 与单独 `gradle build`、运行时/专服/客户端/世界生成门禁（按任务触发）全部通过，且报告数字与产物一致；
6. PR 描述记录 brief/report/review 路径、验证摘要、B/H 与 writer/verifier/integrator 身份；没有 scope expansion、未披露风险、未授权破坏性操作或门禁绕过；
7. 独立 verifier 结论必须以 remote-reachable 的 tracked review report，或绑定精确 B/H、可由 API 回读的 PR comment 留下可审计证据；仅存在于默认不入库 `.superpowers` 的本地文件不够。Tracked 路径须记录 remote refname、exact commit OID、report path 与 blob OID；comment 路径须记录 comment ID/URL，以及对 API JSON 字段解码后的**原始 body 字符串**直接做 UTF-8 编码所得字节的 SHA-256（不 trim、不改换行）。integrator 在合并前重新 fetch/API 回读并逐项匹配；若 GitHub 允许不同账号提交 formal approval，还须由 API 回读为 `APPROVED`。仓库共用一个 GitHub 提交账号时不得伪造或声称 formal approval，但在本治理授权下，身份分离的 agent/session review artifact 可满足普通实现任务的独立审查门禁；
8. integrator 按下述 base/head CAS 事务合并。H、B、remote main、review artifact/formal approval（如有）或验证产物任一变化时，原批准失效，返回 latest-main 集成、受影响验证与 fresh review。

自动合并授权**不适用**：

- `AGENTS.md`、`docs/WORKFLOW/**`、`docs/COORDINATION/CLAIMS.md` 协议本身的治理修改（普通任务状态回填除外）；
- 许可证/第三方来源策略、依赖或构建基线升级、发布/上传、密钥与权限、生产基础设施或不可恢复的破坏性操作；
- 需要扩大 brief 范围、跳过门禁、force push、覆盖他人工作，或由 integrator 自己编写产品修复的情况。

这些例外仍须 owner 明确审核/授权。本次双实现者治理 PR 自身属于第一类例外，必须停在 PR 等待 owner 审核。

## Base/head CAS 合并事务

当前私有仓库没有可依赖的 GitHub native auto-merge、branch protection 或 merge queue；“自动合并”指 Sol high integrator 在门禁满足后主动执行以下 fail-closed 事务，而不是开启 GitHub `--auto`：

1. 获取单一 integration mutex，记录 `B = VALIDATED_BASE`、`H = REVIEWED_HEAD`；tracked review artifact 记录 remote refname + exact commit OID + report path + blob OID，PR comment artifact 记录 comment ID/URL + 按上述原始 UTF-8 body 规则计算的 SHA-256；另记录 validation artifact hash、writer/verifier/integrator agent/session identity 与实际 GitHub actor。
2. 在独立 clean integration checkout 中立即 fetch；要求 remote main **仍严格等于 B**、PR head **仍严格等于 H**，并以 `git merge-base --is-ancestor B H` 证明 H 已包含 B。`CLEAN` / `MERGEABLE` 只作辅助信息，不能替代这些检查。
3. 从 exact B 与 H 构造普通 `--no-ff` merge commit M；要求 M 的父提交包含 B/H，且 M tree 与 H tree 完全相同。然后以普通、非 force push 将 M 推到 main；若 remote main 已前进，push 必须被 non-fast-forward 拒绝并退回 fixer。
4. 不使用 `--admin`、`--auto`、force、rebase 或 GitHub 冲突编辑器。网络超时/未知结果先重读 PR state、mergedAt、mergeCommit 和 remote main：只有 remote main 仍等于 B、PR 仍 OPEN 且 H/review artifact/formal approval（如有）全部未变时才允许记录一次重试；remote main 等于预期 M 时只做 post-read，不再写产品合并；remote main 既非 B 也非 M 时立即 `BLOCKED`/退回 fixer。
5. 合并后读取实际 M/main/PR 状态与父提交，确认 reviewed H 和 validated B 均被包含；再更新 CLAIMS。产品已合并但协调提交失败时记 `MERGED_PENDING_CLAIMS_SYNC`，只重试协调更新，不重复产品合并。

## 试点停止条件

出现 ownership/heartbeat 不明、两个任务主要写面重叠、writer 跨 worktree/branch/scratch/cache 写入、总资源超限/OOM、cache 损坏、无法解释的生成漂移、缺独立 verifier identity/review evidence、HEAD/base 竞态、门禁绕过或合并结果不确定时，立即停止两个产品 writer 并保留证据。不得自动接管、自动回滚或扩大权限。

## 文件清单

- `CONVENTIONS.md` — 代码规范与已知反模式（implementer/fixer 硬约束）。
- `roles/implementer.md` / `roles/verifier.md` / `roles/fixer.md` / `roles/integrator.md` — 常设角色分派模板。
- 触发式角色不设常驻模板：验收门由控制者按 qa 脚本组织；debugger 失败时以 systematic-debugging 方法临时唤起。
- 会话本地（默认不入库）：`.superpowers/sdd/<plan>/` 下的 brief/report/diff 包/账本。它们可用于实现与复审，但 final merge verdict 必须另行发布到 remote-reachable tracked ref（固定 commit/blob）或可回读并按原始 UTF-8 body 规则校验 SHA-256 的 PR comment。

## 多 agent 并行（异地/异构）

当多个独立 agent 并行开发本仓库时，适用 `docs/COORDINATION/CLAIMS.md` 的最小协议：开工前认领广播（commit + push 先到先得），并持续遵守占席生命周期、隔离、heartbeat、安全转交与串行集成约束；其余事项在这些约束内自主。本文件的循环角色适用于各 agent 内部；跨 agent 的协调面是 CLAIMS.md、远端分支与 PR 审查。

### 跨 agent PR 审批

其他 owner（外部 agent/人类）提交的 PR，由当前控制者会话承担审批编排：控制者**分派一个独立 Sol high verifier** 审查（同一三重核对标准：规格/代码/文档数字；该 PR 的 owner 不得自审）。verifier 对精确 B/H 输出 `MERGE_READY`/`CHANGES_REQUESTED`；integrator 将 verdict 发布为 remote-reachable tracked report，并记录 refname/commit/path/blob，或发布为带 verifier identity/B/H 的 PR comment，并记录 comment ID/URL 与按原始 UTF-8 body 规则计算的 SHA-256。具备不同授权 GitHub 身份时 verifier 还可提交 formal approve/request changes。满足「全部门禁后的自动合并授权」时由独立 Sol high integrator 自动合并；否则保持 PR 开放并上报 owner。审查输入 = PR diff + PR 描述中的任务声明 + 本仓 WORKFLOW/CONVENTIONS 约束。共用 GitHub 账号时不得把 agent review artifact 伪报成 GitHub formal approval，但也不得因此省略独立 agent/session 审查。

## 与 SDD 技能的关系

本目录是 subagent-driven-development 技能在本仓库的**实例化与增强**（增加文档核对、验收门、自评披露、流程自迭代）。冲突时以本目录为准。
