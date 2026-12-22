# 仍被授权追加的证据报告（`evidence/reports/`）

本目录保存**当前认领窗口仍明确授权追加**的收口/阶段报告。它们是活证据：历史段落不得改写，只允许对应窗口指名的 owner 在末尾追加注明日期的证据段。

| 报告 | 授权来源（`docs/coordination/windows/`） | 允许的修改 |
| --- | --- | --- |
| [`B02-CLOSURE-EVIDENCE-2026-10-29.md`](B02-CLOSURE-EVIDENCE-2026-10-29.md) | `B02.md` 多轮登记（2026-12-16 / 2026-12-17 / 2026-12-19 等） | 只在末尾追加注明日期的收口对照章节，不改历史段落 |
| [`B02-HAND-FORMING-SURVIVAL-STAGE-2026-10-19.md`](B02-HAND-FORMING-SURVIVAL-STAGE-2026-10-19.md) | `B02.md` 的 "Existing report only" / "Existing evidence windows" | 追加 CI155 失败与后续修复/验证证据、方法级可达性 |
| [`B04-MECHANICAL-SAFE-STAGE-2026-10-12.md`](B04-MECHANICAL-SAFE-STAGE-2026-10-12.md) | `B04.md` 的 Safe integration 窗口 | Safe 集成证据只在既有阶段报告追加 |

## 规则

- 只有上表授权来源窗口点名允许时才能写入；其他文件、历史结论、状态一律不动。
- 当某份报告不再被任何窗口允许追加时，由所有权人将其移入 [`../../archive/reports/`](../../archive/reports/README.md) 并更新 [`../../reference/MIGRATION_MAP.md`](../../reference/MIGRATION_MAP.md)。
- 已完成的阶段报告（如 `B02-TOOL-MANUFACTURING-2026-10-18.md` 等）仍冻结在归档中，本目录内的报告可链接到它们。
