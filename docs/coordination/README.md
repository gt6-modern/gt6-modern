# 认领与协作（`coordination/`）

本目录是**唯一实时协作入口**。开始实现或改动任务之前，必须先在 [`CLAIMS.md`](CLAIMS.md) 核对当前看板、领取/更新既有行，并到对应窗口文件确认精确写入范围。

## 内容导航

| 页面 | 负责内容（Owns） |
| --- | --- |
| [`CLAIMS.md`](CLAIMS.md) | 认领规则与当前交付看板（唯一实时状态来源） |
| [`DEPENDENCIES.md`](DEPENDENCIES.md) | 交付包依赖关系视图（接口依赖/完成依赖；非授权来源） |
| [`PER-PR-TEAM-PLAYBOOK.md`](PER-PR-TEAM-PLAYBOOK.md) | 多角色 PR 协作手册 |
| [`windows/README.md`](windows/README.md) | 各包阶段窗口与精确写入路径清单 |

## 规则

- 看板只保留认领规则与当前包行；精确写入路径登记在对应窗口文件，不在看板单元格内联。
- 只有当前行对应的 owner 可以更新该行；旧快照（[`../archive/coordination/`](../archive/coordination/README.md)）不可用于认领。
- 已停用旧计划/旧看板/历史认领在 [`../archive/coordination/`](../archive/coordination/README.md)，只作审计证据。
- 工作流规范见 [`../workflow/README.md`](../workflow/README.md)，正式计划见 [`../plans/README.md`](../plans/README.md)。
