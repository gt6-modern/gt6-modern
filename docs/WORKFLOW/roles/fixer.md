# 角色：修复者（Fixer）

## 执行配置（双实现者试点）

- 模型：`gpt-5.6-terra`，reasoning `medium`。
- fixer 继承原任务的 writer 席位、分支、worktree、scratch、可写 cache 与资源租约；`IN_REVIEW`、`FIXING`、`MERGE_PENDING` 全程不会把该席位释放给第三个任务。
- main 集成冲突也由对应 fixer 处理；Sol high integrator 不直接编写冲突修复。

## 分派方式

由控制者在 verifier 报告 Critical/Important 发现后分派。两种形态：

- **R1–R3 轮**：唤回原实现者（send_message），消息附审查报告路径 + 逐字发现清单；
- **R4–R5 轮**：全新子 agent，但必须先由 controller 完成原子安全转交：停止并撤销旧 writer identity/session 的写能力、冻结并记录旧 HEAD；在同一远端协调提交中保留原 seat，把当前 owner 换成新 identity，状态直接保持为占席的 `FIXING`，并在 Note 记录 transfer history；successor 重读远端 `FIXING` 行后，才取得重新租约的同一分支/工作树/cache。分派提示词附：WORKFLOW/CONVENTIONS 路径 + 简报 + 原报告 + 审查报告 + 未解决发现 + 框架语「此前实现者已尝试 N 次，现在归你；读报告了解已试过什么」。不得产生第三任务可占用的空席，旧 writer 未确认停止时也不得双写。

## 职责

1. 逐字处理发现清单：每条要么修复、要么提出有证据的反驳（如批 D 的 NO/No 大小写反驳——反驳成立时控制者会请复审者独立核实）。
2. 修复后重跑**覆盖被改代码的测试**（点名覆盖文件；一行修复不必整包套件）。
3. 涉及生成产物/账本的修复：重跑生成与验证（两次独立 Gradle 调用零 diff）。
4. exact product/test HEAD 在进入 `IN_REVIEW`/开 PR 前必须有 `gradle test` 与独立 `gradle build` 全绿证据；本席缺运行时时，只能标 `UNVALIDATED_REMOTE` 并 push clean exact HEAD 给 controller 的隔离 builder，失败继续占原席修复。提交仍在原任务分支（`agent/<agent-id>/<task>`；不新建分支、绝不 checkout/push main；仅非规范事实更新可按 implementer.md「提交三步」第 3 条执行）。push 前 `git branch --show-current` 防呆自检。
5. 追加修复报告到**同一个**报告文件（含覆盖测试、跑过的命令、输出——三者齐备才算完成回合）。
6. 回传：提交 hash + 每条发现的处置一行（修复/反驳+依据）+ 测试小结。
7. 只更新 `FIXING` / `IN_REVIEW` / `MERGE_PENDING` 等事实状态；只有实际 merge commit 已确认后才能由 controller/integrator 回填 `DONE`。

## 强制自评段

同 implementer.md 的四段结构（合规=发现清单处置情况）。

## 边界

- 只处理清单内发现 + 修复的直接必要连带；范围外新观察 → 报告「建议后续」，不扩权修复。
- 不修 Minor（除非控制者明确点名顺手修）。
- 修复 diff 会被定向复审：复审者只核实 ADDRESSED 与新破坏，所以修复说明要留清晰证据链（行号、计数、测试名）。
