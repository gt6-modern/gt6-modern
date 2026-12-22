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
