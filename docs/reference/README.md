# 权威参考记录（`reference/`）

本目录是项目的**权威记录（APPEND_ONLY）**：决策、验收状态矩阵、旧版符号映射、保留的移植范围与文档迁移对照。编号与既往条目是审计锚点，只追加或写 `Correction`，不删改旧编号与旧语义。

## 内容导航

| 页面 | 负责内容（Owns） | 使用建议 |
| --- | --- | --- |
| [`DECISIONS.md`](DECISIONS.md) | 全部决策 `Dxxx` 与 Correction（单文件、编号稳定；`D130` 有历史重复编号，按原文保留） | 新决策取下一个编号追加；改动前先搜索既有决策 |
| [`PARITY_MATRIX.md`](PARITY_MATRIX.md) | 领域行为验收状态矩阵 | 评估交付状态与缺口时读；只追加新证据或 `Correction` |
| [`LEGACY_MAPPING.md`](LEGACY_MAPPING.md) | 旧 GT6 符号 → 现代归属/分类（`KEEP_LOGIC` 等） | 判断旧行为哪些保留/迁移/重写时读 |
| [`PORTING_PLAN.md`](PORTING_PLAN.md) | 保留的项目目标、里程碑与行为要求 | 与正式交付计划配合使用 |
| [`MIGRATION_MAP.md`](MIGRATION_MAP.md) | 本次文档重组的旧路径 → 当前路径全量对照（右列目标全部存在并由检查脚本验证） | 找旧文档去向时读 |

## 相关位置

- 仍会被工具写入或窗口追加的证据在 [`../evidence/`](../evidence/README.md)，不在本目录也不在归档中。
- 静态历史报告/旧计划在 [`../archive/`](../archive/README.md)。
- 当前计划与看板：[`../plans/`](../plans/README.md)、[`../coordination/`](../coordination/README.md)。

## 维护规则

- 只追加新条目或具名 `Correction`，不改写历史结论；引用报告时用相对链接指向 `../evidence/reports/` 或 `../archive/reports/` 的实际位置。
- 测试与文档中的 `DECISIONS.md#...` / `PARITY_MATRIX.md` 锚点依赖标题 slug；改名或拆分前必须检查全仓引用。当前保持单文件不拆分。
