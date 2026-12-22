# 历史归档（FROZEN）

本目录保存 2026-12-22 文档重构前已存在的历史材料。它们只作为审计证据保留，**不再维护、不得据以认领任务或宣告当前验收**。当前事实以 `main`、[`../plans/PROJECT-DELIVERY-2026-10-03.md`](../plans/PROJECT-DELIVERY-2026-10-03.md) 与 [`../coordination/CLAIMS.md`](../coordination/CLAIMS.md) 为准。

## 目录

| 路径 | 来源（重构前） | 内容 |
| --- | --- | --- |
| [`reports/`](reports/) | `docs/reports/` | 全部阶段交付报告、审查与验收证据、数据表与截图（含 `reports/data/`、`reports/screenshots/`） |
| [`plans/`](plans/) | `docs/PLANS/archive/` | 已停用的旧计划全文：Phase 12 能力包、Survival M1、T127F/T127G、十任务批次 |
| [`coordination/`](coordination/) | `docs/COORDINATION/archive/`、`B06-WITHDRAWAL` | 旧 CLAIMS 与协作手册快照、B06 撤回记录 |
| [`testing/`](testing/) | `docs/testing/` | 单次组件级测试记录 |
| [`slices/`](slices/) | `docs/topics/` | 早期纵切片记录：Steam、青铜/黄铜管道、入门配方、侧挂、批量迁移 |
| [`guides/`](guides/) | `docs/topics/CODEX_TASK_PROMPT.md` | 针对旧 `Txxx` 任务的提示模板（已不适用当前 Bxx 流程） |
| [`superpowers/`](superpowers/) | `docs/superpowers/` | 旧设计规格与实现计划 |

## 使用规则

1. 报告中的日期、提交 SHA、PR/Issue 编号是当时的快照；其中的"当前"一律指该文撰写时点。
2. 正文不改写。仅修正因目录迁移导致失效的相对链接路径，不改语义；仍无法解析的旧引用列于 `tools/docs/archive-link-baseline.txt`，不得作为活文档链接依据。
3. 数据文件（`reports/data/`、`reports/screenshots/`）仍被部分测试与生成工具读取，路径常量已随重构同步；文件内容未变。
4. 原路径 → 新路径见 [`../reference/MIGRATION_MAP.md`](../reference/MIGRATION_MAP.md)。
5. 旧 `docs/PLANS/archive/`、`docs/COORDINATION/archive/`、`docs/superpowers/`、`docs/testing/`、`docs/reports/`、`docs/topics/` 不再作为写入位置。
