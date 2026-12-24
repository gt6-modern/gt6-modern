# PR 协作入口

2026-10-03：旧 captain 单队队列、按 PR 号推进和“DONE 即可接下一任务”的手册已停用。原会话工具、模型与权限安排不再作为全仓库当前工作流。

- 当前任务范围：[正式交付计划](../plans/PROJECT-DELIVERY-2026-10-03.md)。
- 唯一任务认领：[CLAIMS 当前看板](CLAIMS.md#current-delivery-board)。
- 当前执行与代码 PR 规范：[WORKFLOW](../workflow/WORKFLOW.md)、[CONVENTIONS](../workflow/CONVENTIONS.md) 及根 AGENTS.md。
- [原手册全文](../archive/coordination/PER-PR-TEAM-PLAYBOOK-before-2026-10-03.md)保留历史生成顺序、重复 ID 与 ZIP64 的实测记录，仅用于相关问题的证据查阅，不再提供任务队列或认领规则。

每包由一个 owner 协调实现、验证、文档和审查，包内可有完整功能阶段 PR；内部预审不替代独立外部审查，合并仍按 Owner 指令。候选待审记 DELIVERED_PR；是否可领取新包以依赖条件、用户任务边界、owner 归属、精确写入范围及共享文件冲突为准，不从历史 PR 队列自动开工。
