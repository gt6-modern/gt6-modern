# 静态历史数据（FROZEN）

本目录保存不再被工具写入的历史数据文件（日志、XML、TSV、JSON 等），来自原 `docs/reports/data/`：

- **B00 审查运行记录**：`B00-REVIEW-2026-10-03/`、`B00-REVIEW-ROUND2-2026-10-03/`、`B00-REVIEW-ROUND3-2026-10-03/`、`B00-REVIEW-ROUND4-2026-10-03/`、`B00-gametest-2026-10-03/`（各 run 子目录含 `COMPLETE`、`results.xml`、`summary.json` 等）；
- **B00 汇总**：`B00-GAMETEST-CANDIDATE-2026-10-03.tsv`、`B00-ROUND*-GAMETEST-TRIAGE-*.tsv`、`B00-VALIDATION-SUMMARY-*.json`、`B00-test-build-*.log` 等；
- **批次记录**：`MERGED-73-*`、`PR-BATCH-*.tsv`；
- **P12 快照**：`P12-H02-ASSET-SHA256.tsv`、`P12-H02-B3-VANILLA-CENSUS.tsv`、`P12-GAMETEST-KNOWN-RED-BASELINE.tsv` 等（部分被测试读取，路径常量随重构同步）。

**仍会被工具重新生成的数据表**（`PXL-PIXEL-LOCK.tsv`、`tint-targets.tsv`、`material-family-primary-colours.tsv`）和视觉截图清单在 [`../../../evidence/`](../../../evidence/README.md)，不在本目录。本目录内容不改写、不追加。
