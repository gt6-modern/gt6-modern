# 参与 GT6 Modern 开发

[English](CONTRIBUTING.md)

感谢参与 GT6 Modern。参与即表示同意遵守[行为准则](CODE_OF_CONDUCT.zh-CN.md)。

## 先读这些

1. [`AGENTS.md`](AGENTS.md) — 使命、架构边界、测试与完成报告规则。
2. [`docs/plans/PROJECT-DELIVERY-2026-10-03.md`](docs/plans/PROJECT-DELIVERY-2026-10-03.md) — 当前正式交付包。
3. [`docs/coordination/CLAIMS.md`](docs/coordination/CLAIMS.md) — 开始实现前先领取既有包行；写入范围登记在 [`docs/coordination/windows/`](docs/coordination/windows/)。
4. [`docs/reference/DECISIONS.md`](docs/reference/DECISIONS.md) 与 [`docs/reference/PARITY_MATRIX.md`](docs/reference/PARITY_MATRIX.md) — 已记录决策与行为验收状态。

## 基本规则

1. `core` 是纯 Java 21，禁止 import `net.minecraft.*`、`net.neoforged.*`、客户端/渲染类或模组 API；`neoforge` 负责平台集成。
2. `legacy-reference/` 中固定提交的旧版 GT6 源码是只读行为规范，不得复制或编译。
3. 工作先在当前认领看板登记既有 Bxx/MP01 行；没有行就不新开任务、分支或范围。
4. 代码改动走独立分支和 PR，至少一次独立审查，自评不能代替独立审查。
5. 保持确定性：不得用哈希迭代序生成序列化输出；datagen 与生成器必须可重复。
6. 改动同时新增/更新测试。每个非文档 PR 说明验证成本三行（`new @Test`、`new assertions`、`full test/build time`）。
7. 行为、决策或验收状态变化时同步更新对应文档。
8. 不新增生产运行时依赖；新的发布/构建工具依赖必须有明确决策记录。

## 提交前自审

检查完整差异、新增文件、提交消息和附件。使用 AI 时，先让它按 [自审规则](AGENTS.md#self-review-before-handoff) 检查并修正本次引入的问题，再由人核对。每次修订后重跑受影响的检查，在 PR 中写明相关证据和未验证项。

- **仓库卫生**。排除本机配置、备份、调试输出和无用途的补丁。保留规定入库的生成资源、对应 PXL 源文件、清单和来源记录。
- **文档卫生**。优先更新现有指南，避免重复说明、工作流水和未经确认的结论。决策、认领窗口、行为对照和验收证据仍按要求归档。
- **防御性编程**。校验应对应真实失败条件，保留诊断信息，避免重复检查或掩盖错误。保留服务端权威、网络输入校验和恢复路径。新增或收紧安全限制前，说明风险依据、方案、受影响的用户和流程、兼容性影响，取得维护者明确批准后再实施。
- **避免过度工程化**。用满足当前需求的最小合理改动解决问题。在 core 和 NeoForge 各自的职责范围内复用已有实现。分开处理无关重构，不为假想需求引入抽象层、开关或依赖。
- **提交卫生**。每次提交围绕一个目的，标题写清组件和变化。由实际作者署名，保留人类共同作者、原有签署、许可和来源。更换模型不改变作者身份，去掉无关工具前缀、AI 署名和生成水印。
- **注释质量**。解释不明显的约束和取舍，删去复述代码和过时的说明。保留旧版行为依据和有意差异的原因。
- **脱敏**。检查补丁、帖子、回复、日志、截图和附件，移除凭据、个人信息、私有路径和内部地址。保留相关版本、复现步骤和脱敏后的证据。
- **目录结构**。新增或移动文件前先找同类文件，沿用所在目录和命名方式。根目录只放项目入口、许可证和仓库级配置等必要文件。
  - 领域逻辑放在 `core/`，平台集成放在 `neoforge/`，测试放在对应模块的 `src/test/`。PXL 源文件放在 `neoforge/src/main/pxl/`，生成资源沿用配置指定的输出路径。资源路径使用小写 `snake_case`。`legacy-reference/` 保持只读。
  - 按[文档索引](docs/README.md)归类，每个新增的 `docs/` 子目录都要带 `README.md`。获准更新的证据放在 `docs/evidence/`，`docs/archive/` 保持冻结。
  - 在现有模块范围内，有独立用途即可新建子目录。避免多余层级和 `scripts_v2/` 这类重复目录。不要按个人、AI 工具或临时任务分目录。临时报告和本地构建产物不入库。
  - 新增顶层目录（含隐藏目录）前，先说明要放什么、现有目录为何不合适，获得维护者明确同意后再创建。在 PR 中说明这项调整。
  - 移动或重命名后，搜索旧路径，更新并验证受影响的导入、Gradle 任务、资源标识、清单和文档引用。

求助和设计讨论使用普通 Issue。先搜索已有讨论，明确的问题请使用 [Issue 表单](https://github.com/gt6-modern/gt6-modern/issues/new/choose)，并关联相关工作。详见[支持说明](SUPPORT.zh-CN.md)。

## 本地验证

使用 Java 21 与仓库内 Gradle wrapper：

```console
./gradlew test
./gradlew build
```

在具备条件的 Linux 构建机上可运行完整隔离验收环境：

```console
bash qa/run-acceptance.sh
```

GitHub Actions 基线与各项合并门禁见 [`docs/guides/CI.md`](docs/guides/CI.md)。在 PR 中如实报告实际运行的命令与被跳过的检查。

## 提交 Pull Request

使用 [PR 模板](.github/PULL_REQUEST_TEMPLATE.md)。说明范围、关联的包行与证据、实际验证记录，以及文档与生成物影响。治理与合并规则见 [`GOVERNANCE.md`](GOVERNANCE.md)。
