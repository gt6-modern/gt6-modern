# 维护中的证据数据（`evidence/data/`）

本目录保存仍会被工具重新生成的证据数据表；与 [`../../archive/reports/data/`](../../archive/reports/data/README.md) 的静态历史数据不同，这里的文件随工具运行更新。

| 页面 | 负责内容（Owns） | 消费者 / 校验 |
| --- | --- | --- |
| [`PXL-PIXEL-LOCK.tsv`](PXL-PIXEL-LOCK.tsv) | 由 `tools/pxl/PxlPixelLock.java all` 生成、`tools/pxl/VerifyPixelLock.java` 校验 | `PxlPixelLockTableTest` |
| [`tint-targets.tsv`](tint-targets.tsv) | 由 `tools/pxl/PxlPixelLock.java all` 生成 | PXL 管线交叉校验 |
| [`material-family-primary-colours.tsv`](material-family-primary-colours.tsv) | 由 `tools/pxl/PxlPixelLock.java all` 生成 | PXL 管线交叉校验 |

## 规则

- 不要手动编辑；重新生成用 `tools/pxl/PxlPixelLock.java all`（表头不记录自身路径，文件按 `out` 排序、可字节级重现）。
- 三个表由同一工具写入 `docs/evidence/data/`；移动本目录需同步修改 `PxlPixelLock.java`、`VerifyPixelLock.java`、`PxlPixelLockTableTest.java`、`AGENTS.md` 与决策 D194 中的路径。
- 其余数据文件（B00 审查 run 日志、`P12-H02-*.tsv` 等静态快照）仍在 [`../../archive/reports/data/`](../../archive/reports/data/README.md)。
