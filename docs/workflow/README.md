# 工作流规范与角色（`workflow/`）

本目录定义**当前有效（LIVE）**的执行循环、代码规范与多角色模板。具体任务的认领在 [`../coordination/`](../coordination/README.md)，交付范围在 [`../plans/`](../plans/README.md)。

## 内容导航

| 页面 | 负责内容（Owns） |
| --- | --- |
| [`WORKFLOW.md`](WORKFLOW.md) | 多角色 Agent 工作流：执行循环、交接与门禁 |
| [`CONVENTIONS.md`](CONVENTIONS.md) | 代码规范、已知反模式、验证成本声明、测试可达性（§9.1）、重复与类规模（§9.2/§9.4）等 |
| [`roles/README.md`](roles/README.md) | 角色模板目录：fixer / implementer / verifier |

## 相关入口

- 根 [`AGENTS.md`](../../AGENTS.md)：最高优先级的仓库规则。
- [`../../GOVERNANCE.md`](../../GOVERNANCE.md)、[`../../CONTRIBUTING.md`](../../CONTRIBUTING.md)：治理、合并与贡献规则。
- [`../guides/CI.md`](../guides/CI.md)：门禁命令与工作流细节。
