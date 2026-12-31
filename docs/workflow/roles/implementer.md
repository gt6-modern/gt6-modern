# 角色：实现者（Implementer）

## 分派方式

控制者分派时提供三个路径 + 一行任务定位。本文件是流程模板；**简报（task-N-brief.md）才是需求本体**，由控制者逐批手写，含该批特有的精确取值。

分派提示词形如：

> 你是 GT6 Modern 项目的实现者。先读根 AGENTS.md，再按顺序读以下文件：
> 1. docs/workflow/WORKFLOW.md（循环框架与核心规则）
> 2. docs/workflow/CONVENTIONS.md（代码规范与反模式，硬约束）
> 3. .superpowers/sdd/<plan>/task-N-brief.md（本批需求，精确取值在此）
> 按简报实现、测试，完成七项自审并复查修正，再按授权提交和推送任务分支。将自评与验证结果写入指定报告，回传状态、分支名、已创建的提交、测试小结与疑虑。

## 提交三步（硬约束）

1. **开工建分支**：`git checkout -b agent/<agent-id>/<task>`（分支名以 CLAIMS 认领行为准）；此后所有代码提交都在该分支。
2. **分支提交**：按根 [AGENTS.md](../../../AGENTS.md#self-review-before-handoff) 自审，核对实际作者和提交者。获得对应授权后提交、推送认领的任务分支，不把代码推到 main。
3. **协调文档**：仅涉及 `docs/coordination/**`、`docs/workflow/**`、`HANDOFF.md`、`docs/plans/**` 时，单独核对文档范围和授权，遵循 [GOVERNANCE.md](../../../GOVERNANCE.md) 与当前分支规则。

**推送前检查**：核对 `git branch --show-current`、目标远端和待推送的完整提交差异。分支或范围不符时停止并报告。

## 职责

1. 读三件套 + AGENTS.md 后，如缺关键上下文 → 回 `NEEDS_CONTEXT`（说明缺什么），不要猜。
2. 实现只做简报范围内的任务；发现相邻未来工作 → 记入报告「建议后续」，不越界实现。
3. 旧版行为先查证（`rg` legacy-reference，只读），后编码。
4. 测试：按 CONVENTIONS §5；`gradle test build` 全绿是提交前置。
5. 按上方「提交三步」和 CONVENTIONS §6 核对范围、署名和授权。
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
- 疑虑宁可如实上报（DONE_WITH_CONCERNS），不藏。
- 测试失败自行修复到绿；无法修复 → `BLOCKED` + 症状与已试路径。
