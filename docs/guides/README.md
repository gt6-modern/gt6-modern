# 操作指南（`guides/`）

本目录收录**当前有效（LIVE）**、可照着做的工程指南。需要理解设计动机时看 [`../architecture/`](../architecture/README.md)；权威结论看 [`../reference/`](../reference/README.md)。

## 内容导航

| 页面 | 负责内容（Owns） |
| --- | --- |
| [`BUILD_VERSIONS.md`](BUILD_VERSIONS.md) | 固定的构建版本与依赖基线（不要静默升级） |
| [`CI.md`](CI.md) | GitHub Actions 工作流、`CI required` 合并门禁、本地等价命令与分支保护说明 |
| [`TRANSLATING.md`](TRANSLATING.md) | 翻译流程与资源包机制 |
| [`BULK_MIGRATION.md`](BULK_MIGRATION.md) | 批量内容迁移流程 |
| [`LEGACY_REFERENCE.md`](LEGACY_REFERENCE.md) | 只读 legacy 参考的固定提交、初始化方式与规则 |
| [`REPO-HOUSEKEEPING.md`](REPO-HOUSEKEEPING.md) | 仓库整理政策：历史报告、临时产物、目录重构后的落位规则 |

## 相关入口

- 认领与协作：[`../coordination/README.md`](../coordination/README.md)
- 工作流规范与角色：[`../workflow/README.md`](../workflow/README.md)
- 治理与贡献：[`../../GOVERNANCE.md`](../../GOVERNANCE.md)、[`../../CONTRIBUTING.md`](../../CONTRIBUTING.md)、[`../github-settings.md`](../github-settings.md)
- 仓库根构建与验收命令：`./gradlew test`、`./gradlew build`、`bash qa/run-acceptance.sh`（见根 `README.md`）

## 维护规则

- 流程、命令、版本或 CI 行为变化时同步更新对应指南；`CI.md` 与实际工作流不一致视为缺陷。
- 操作指南不复制决策全文，只链接 [`../reference/DECISIONS.md`](../reference/DECISIONS.md)。
- 新增指南在本表登记一行。
