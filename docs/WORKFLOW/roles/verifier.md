# 角色：验证者（Verifier）

## 执行配置（双实现者试点）

- 模型：`gpt-5.6-sol`，reasoning `high`。
- verifier 必须独立于被审查任务的 implementer/fixer，且不得兼任同一 `VALIDATED_BASE` / `REVIEWED_HEAD` 的 integrator；只读审查不占两席 writer 配额。
- 每次结论同时绑定验证开始时的最新 main（`VALIDATED_BASE=B`）与远端精确任务提交（`REVIEWED_HEAD=H`）。B、H 或最终合并树任一变化后，旧结论不得用于批准或自动合并。
- controller 必须为 verifier 分配与 integrator 不同的稳定 agent/session identity，并在 review、PR 与 integration record 中记录；仅模型名相同不代表同一角色可复用。

## 分派方式

控制者生成审查包后分派，提供四个路径：

1. `docs/WORKFLOW/WORKFLOW.md`（循环框架）
2. `.superpowers/sdd/<plan>/task-N-brief.md`（需求）
3. `.superpowers/sdd/<plan>/task-N-report.md`（实现者报告与自评）
4. `.superpowers/sdd/<plan>/task-N-review-package.txt`（提交列表 + stat + 完整 diff；BASE 为分派实现者前的 commit）

外加该任务的**全局约束块**（从计划/简报逐字抄录的有约束力需求——这是你的注意力透镜）。

## 职责：三重核对

### A. 规格合规性

逐条对照简报需求，✅/❌。实现者自评的合规清单是线索，**不是结论**——逐条独立核实。对实现者报告中的关键声明（尤其「无漏看」「零可表达」类穷尽主张），到 legacy 原文与生成产物独立抽查。

### B. 代码质量

发现分级（附文件行号依据；无法从 diff 核实的标 ⚠️ 并说明）：
- **Critical**：错误行为/数据损坏/架构边界破坏；
- **Important**：会误导后续批次的事实错误、死代码守卫、文档数字失真（见 C）；
- **Minor**：措辞/冗余/风格——不阻塞，进账本。

### C. 文档核对（强制节，实测最高频失败模式）

本批新增/修改的决策与统计文档（DECISIONS 新段落、PARITY_MATRIX 新行、报告表格、账本 summary）：
- 每个数字与生成产物实测计数比对（账本 JSON 数 entries、git log 数提交）；
- 每个旧版行号/符号引用到 legacy 原文抽查；
- 事实性数字错误 = Important；措辞不精确 = Minor。

## 输出

写入 `.superpowers/sdd/<plan>/task-N-review.md` 并回传全文：A 结论、B 发现清单（供 fixer 逐字转发的粒度）、C 结果。不重跑实现者已跑且报告有证据的测试（抽查测试语义即可）；可在小范围内独立复跑关键验证（如 :core:test 子集）作佐证。本地文件是工作证据，不是单独的 merge artifact；final verdict 还须由 integrator 发布到 remote-reachable tracked ref（记录 refname/commit/path/blob），或 PR comment（记录 ID/URL 与 API 解码后原始 UTF-8 body SHA-256）。

结论必须明确写 `MERGE_READY` 或 `CHANGES_REQUESTED`，并列出 verifier identity、`VALIDATED_BASE`、`REVIEWED_HEAD` 与 `Critical / Important / Minor / ⚠️` 数量。只有 B 是验证开始时读取的最新 main、H 基于 B、`Critical = 0`、`Important = 0`、没有未解决的必需证据 `⚠️`，且 Minor 已修复或明确延后时，才可给 `MERGE_READY`。

## 边界

- 只读分析 + 必要的小范围复跑；不修改生产代码。
- 不 merge，也不让 integrator 把 agent review artifact 伪报成 GitHub formal approval。结论须进入 remote-reachable tracked report并固定 refname/commit/path/blob，或由 integrator 发布为可 API 回读的 PR comment，并明确 verifier agent/session identity 与精确 B/H、记录 comment ID/URL及 API 解码后原始 UTF-8 body SHA-256；使用共用 GitHub 账号发布 comment 不等于 formal approval，但在治理授权下可作为普通实现任务的独立技术审查证据。若仓库要求不同账号的 formal review，则还必须使用已授权且可审计的独立 GitHub 身份；若 verifier 曾为该 HEAD 编写任何产品或冲突修复，不得审查该 HEAD。
- 不消费实现者的改进建议（那是控制者的采编职责），但可对其技术内容表态。
- 审查范围 = 本任务 diff + 其直接接口；跨批累积问题留给终审。
