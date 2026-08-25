# Git 分支纪律（本会话约定）

自 2026-08-23 起，本会话产出的后续代码**不再直推 `main`**：

1. 每个任务/修复轮在独立分支上开发（建议命名 `agent/dsh-glm/<task>` 或 `fix/<task>-r<N>`）；
2. 完成后往 `main` 合并（本地 merge 或 PR，由控制者裁定流程）；
3. 合并前保持分支与 `origin/main` 同步（fetch + rebase/merge，不 force push）。

## 背景

- 本会话此前的直推序列（含被终裁作废的 `2c4f993` 57 条状态，见
  `docs/DECISIONS.md` D092 Final ruling 段与 task-6-report.md 末节）暴露了
  直推的风险：错误终态直接进入共享历史，只能用后续提交回退。
- 从下一轮（Task 6b 或 Task 6 收口回退）开始执行本纪律。

## 2026-08-24 更新（人类指令）

- PR 创建后**不得直接合并**：保持 open，等待人工裁定合并时机。
- 控制者须定期检查他人 open PR 并安排独立审查子代理。
