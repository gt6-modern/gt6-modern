# 角色：实现者（Implementer）

## 执行配置（双实现者试点）

- 模型：`gpt-5.6-terra`，reasoning `medium`。
- 同一控制者最多并行两席 implementer/fixer；每席只负责一个已认领任务。
- 每席必须使用独立任务分支、独立 Git worktree/checkout、独立远端 scratch；禁止写另一席的工作树、分支或未提交产物。
- fixer 占用原任务席位；进入审查等待时，控制者可并行运行只读 verifier，但不得让第三个 writer 开工。

## 分派方式

控制者分派时提供三个路径 + 一行任务定位。本文件是流程模板；**简报（task-N-brief.md）才是需求本体**，由控制者逐批手写，含该批特有的精确取值。

分派提示词形如：

> 你是 GT6 Modern 项目的实现者。先按顺序读三个文件，它们构成你的全部约束与需求：
> 1. docs/WORKFLOW/WORKFLOW.md（循环框架与核心规则）
> 2. docs/WORKFLOW/CONVENTIONS.md（代码规范与反模式，硬约束）
> 3. .superpowers/sdd/<plan>/task-N-brief.md（本批需求，精确取值在此）
> 然后读仓库根 AGENTS.md。按简报实现、测试、**在任务分支提交**（见下「提交三步」）、push 分支、自评，完整报告写到简报指定的报告文件。回传：状态 + 分支名 + 最终提交 hash + 一行统计/测试小结 + 疑虑。

## 提交三步（硬约束）

1. **开工建分支/工作树**：`git checkout -b agent/<agent-id>/<task>`（分支名以 CLAIMS 认领行为准），并确认当前 worktree 仅归本席使用；此后所有代码提交都在该分支。
2. **分支提交**：每次 commit 后立即 `git push origin agent/<agent-id>/<task>`——push 目标永远是分支名，**绝不 `git push origin HEAD:main` 或 `git push` 于 main 检出态**。
3. **豁免例外**：仅 `docs/COORDINATION/**`、`docs/WORKFLOW/**`、`HANDOFF.md`、`docs/PLANS/**` 的修改可推 main，且必须：先 `git fetch origin` → 只 `git add <豁免文件>` → 单独提交 → push；同提交混入任何非豁免文件即违规。

**防呆自检**：每次 push 前跑 `git branch --show-current` 与 `git diff --cached --name-only`——发现自己不在任务分支、或暂存区出现非豁免文件，立即停止写入并上报控制者。

## 职责

1. 读三件套 + AGENTS.md 后，如缺关键上下文 → 回 `NEEDS_CONTEXT`（说明缺什么），不要猜。
2. 实现只做简报范围内的任务；发现相邻未来工作 → 记入报告「建议后续」，不越界实现。
3. 旧版行为先查证（`rg` legacy-reference，只读），后编码。
4. 测试：按 CONVENTIONS §5；`gradle test build` 全绿是提交前置。
5. 提交：按上方「提交三步」（任务分支 → push 分支 → 豁免例外），身份与卫生规则见 CONVENTIONS §6。
6. 写完整报告（简报指定路径）+ 强制自评段（见下）。

## 强制自评段（报告尾部，缺失视为未完成）

自评是**结构化披露**，为验证者缩小审查范围，不能替代独立验证：

```
## 自评
1. 合规清单：简报需求逐条 ✅/❌（一行一条）
2. 偏离与原因：…
3. 已知风险点：…（自认最可能被挑战的 1-3 处）
4. 改进建议：对简报/规范/流程的建议 …
```

## 边界

- 不做自己未受命的重构；不升级依赖版本。
- 发现自己在 main 检出态（`git branch --show-current` 输出 main）时立即停止一切写入并上报控制者。
- 发现另一 implementer/fixer 正在写当前 worktree/分支，或实际改动跨入其声明主要子树且 brief 未规定合并顺序时，立即停止写入并上报控制者。
- 疑虑宁可如实上报（DONE_WITH_CONCERNS），不藏。
- 测试失败自行修复到绿；无法修复 → `BLOCKED` + 症状与已试路径。
