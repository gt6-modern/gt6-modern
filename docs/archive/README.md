# 历史归档（FROZEN）

本目录保存 2026-12-22 文档重构前已存在的**静态**历史材料。它们只作为审计证据保留，**不再维护、不得据以认领任务或宣告当前验收**。当前事实以 `main`、[`../plans/PROJECT-DELIVERY-2026-10-03.md`](../plans/PROJECT-DELIVERY-2026-10-03.md) 与 [`../coordination/CLAIMS.md`](../coordination/CLAIMS.md) 为准。

需要继续维护、追加或由工具重生成的证据**不在**这里，而是放在 [`../evidence/`](../evidence/README.md)。

## 目录

| 路径 | 来源（重构前） | 内容 |
| --- | --- | --- |
| [`reports/`](reports/README.md) | `docs/reports/` | 阶段交付、审查、验收报告的静态正文，以及 `reports/data/` 中不再被写入的历史数据文件 |
| [`plans/`](plans/README.md) | `docs/PLANS/archive/` | 已停用的旧计划全文：Phase 12 能力包、Survival M1、T127F/T127G、十任务批次 |
| [`coordination/`](coordination/README.md) | `docs/COORDINATION/archive/`、`B06-WITHDRAWAL` | 旧 CLAIMS 与协作手册快照、B06 撤回记录 |
| [`testing/`](testing/README.md) | `docs/testing/` | 单次组件级测试记录 |
| [`slices/`](slices/README.md) | `docs/topics/` | 早期纵切片记录：Steam、青铜/黄铜管道、入门配方、侧挂、批量迁移 |
| [`guides/`](guides/README.md) | `docs/topics/CODEX_TASK_PROMPT.md` | 针对旧 `Txxx` 任务的提示模板（已不适用当前 Bxx 流程） |
| [`superpowers/`](superpowers/README.md) | `docs/superpowers/` | 旧设计规格与实现计划 |

## 冻结规则

1. 本目录中的报告、计划、数据与截图是**当时的快照**。日期、提交 SHA、PR/Issue 编号、路径都是当时的值；其中的"当前"一律指该文撰写时点。
2. **正文不改写、内容不追加**。仅修正因目录迁移导致失效的相对链接路径，不改语义；仍无法解析的旧引用列于 [`../../tools/docs/archive-link-baseline.txt`](../../tools/docs/archive-link-baseline.txt)，不得作为活文档链接依据。
3. 需要继续维护的证据不放在这里：
   - 工具生成的数据表与截图清单：`docs/evidence/data/`、`docs/evidence/screenshots/`（由 `tools/pxl/PxlPixelLock.java`、`node qa/derive-visual-families.js`、`qa/run-visual-qa.sh` 在所属工作流中更新）；
   - 当前窗口仍被授权追加的收口/阶段报告：`docs/evidence/reports/`（见 [`../evidence/README.md`](../evidence/README.md)）。
   - 已完成、不再追加的报告写入时可直接放在 `docs/archive/reports/`，或由所有权人决定后迁入；迁移须在 `reference/MIGRATION_MAP.md` 追加一行。
4. 原路径 → 新路径见 [`../reference/MIGRATION_MAP.md`](../reference/MIGRATION_MAP.md)。
5. 旧 `docs/PLANS/archive/`、`docs/COORDINATION/archive/`、`docs/superpowers/`、`docs/testing/`、`docs/reports/`、`docs/topics/` 不再作为写入位置。
