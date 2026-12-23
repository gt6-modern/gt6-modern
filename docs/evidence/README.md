# 维护中的证据（EVIDENCE）

本目录保存**仍需被工具写入、或仍被当前认领窗口授权追加**的证据。它们不属于冻结归档：内容随所属工具运行或所属工作包窗口更新，更新权限只来自该工具或该窗口的明确登记。

## 目录

| 路径 | 内容 | 维护方式 |
| --- | --- | --- |
| [`data/`](data/README.md) | PXL 像素锁表 `PXL-PIXEL-LOCK.tsv`、`tint-targets.tsv`、`material-family-primary-colours.tsv` | 由 `tools/pxl/PxlPixelLock.java all` 重新生成；读取与校验见 `tools/pxl/VerifyPixelLock.java`、`PxlPixelLockTableTest` |
| [`screenshots/`](screenshots/README.md) | `visual-families-manifest.json`、`t127h-family-*.png`、`t127h-capture-attestation.json` | 清单由 `node qa/derive-visual-families.js` 派生（`--check` 为新鲜度门禁）；PNG 与 attestation 由 `qa/run-visual-qa.sh` 在 PASS 后发布 |
| [`reports/`](reports/README.md) | 当前窗口仍允许追加收口/阶段证据的报告 | 只按 `docs/coordination/windows/` 中对应窗口的授权追加；自由改写或无关编辑一律禁止 |

## 与归档的分界

- 这里的报告是**活证据**：历史段落一旦写入不得改写，只能由窗口授权的提供者在末尾追加注明日期的证据段。
- 当某份报告不再被任何窗口允许追加、且工具不再写入时，由所有权人将其移入 `docs/archive/reports/` 并同步 `docs/reference/MIGRATION_MAP.md`。
- 路径常量分散在代码、测试、工具和文档中；移动本目录内容必须同步修改所有引用（可用 `git grep docs/evidence` 定位）。
