# 仓库整理政策

## .superpowers/ 归档政策（2026-09-09，处置 issue #191）

1. 已跟踪的 9 份 `.superpowers/` 报告**保留原位**，作为历史审计证据，不迁移、不改写；
2. 后续需要长期保存的报告一律写入 `docs/archive/reports/`；
3. `.superpowers/` 其余路径（会话临时产物、review 工作区快照）加入 `.gitignore`，不再进入版本控制；
4. 不批量提交 60+ 未跟踪文件——未跟踪内容不代表当前验收状态；引用历史报告时保留其任务/日期/commit 上下文。

## 文档目录重构（2026-12-22）

1. 活文档按用途分层：`docs/architecture/`、`docs/assets/`、`docs/guides/`、`docs/plans/`、`docs/coordination/`、`docs/workflow/`、`docs/reference/`；仍被维护的证据在 `docs/evidence/`；静态历史材料冻结在 `docs/archive/`（`reports/`、`plans/`、`coordination/`、`testing/`、`slices/`、`superpowers/`）。
2. 不再新建 `docs/reports/`、`docs/topics/` 等旧顶层目录；新报告写入 `docs/evidence/reports/`（仍会被继续追加的）或 `docs/archive/reports/`（已完成、冻结的）并按当前包窗口登记，新决策追加到 `docs/reference/DECISIONS.md`。每个 `docs/` 子目录都有 `README.md` 说明用途与维护规则，新增目录必须同时新增该页。
3. 旧路径对照见 [`docs/reference/MIGRATION_MAP.md`](../reference/MIGRATION_MAP.md)。
4. 本地临时审查报告（未跟踪的 `R*`/`REVIEW-*` 文件、抓取缓存、树快照）不进入版本库；工作区已按此清理。
