# GT6 Modern 文档索引

入口顺序（新会话/新 agent 必读）：

1. 根目录 [AGENTS.md](../AGENTS.md) — 工作方法与边界。
2. [当前交付计划](PLANS/PROJECT-DELIVERY-2026-10-03.md) — B00–B13 的职责、依赖和验收。
3. [CLAIMS 当前看板](COORDINATION/CLAIMS.md#current-delivery-board) — 唯一实时认领、owner 与分支记录。
4. [HANDOFF](../HANDOFF.md) — 当前基线与下一步；[重基线报告](reports/PROJECT-REBASELINE-2026-10-03.md) — 旧包/历史认领/Issue 全量映射。
5. [PORTING_PLAN](PORTING_PLAN.md) — 保留的项目目标、里程碑和行为要求；[DECISIONS](DECISIONS.md) — 决策记录及 Correction。
6. [LEGACY_MAPPING](LEGACY_MAPPING.md) / [PARITY_MATRIX](PARITY_MATRIX.md) / [LEGACY_REFERENCE](LEGACY_REFERENCE.md) — 旧符号、证据状态与固定参考规则。

## 目录结构

| 目录 | 内容 | 时效规则 |
| --- | --- | --- |
| `WORKFLOW/` | 执行循环、代码规范与角色模板 | 当前工作流，与 Bxx 计划和看板一致 |
| `PLANS/` | 当前正式交付计划与旧路径停用通知 | 只有 PROJECT-DELIVERY-2026-10-03.md 定义当前任务；旧计划全文在 `PLANS/archive/`，不可认领 |
| `COORDINATION/` | 唯一当前看板与协作入口 | 只更新 CLAIMS 的既有 B00–B13 行；旧看板和手册在 `COORDINATION/archive/` |
| `reports/` | 冻结的来源核对、阶段交付与验收证据 | 以报告明确的提交/环境理解，不把历史结果当作当前 main 验收；旧交接在 `reports/archive/` |
| `topics/` | 架构、能源、世界生成、本地化、网络等主题参考 | 保留领域知识，不从主题文档另建项目认领 |

## topics/ 速查

- 构建/基础设施：`topics/BUILD_VERSIONS.md`、`topics/CI.md`
- 架构与模型：`topics/ARCHITECTURE.md`、`topics/DOMAIN_MODEL.md`、`topics/ENERGY_MODEL.md`、`topics/WORLDGEN_MODEL.md`、`topics/TRANSPORT_GRAPH.md`、`topics/FLUID_CATALOG.md`
- 平台专题：`topics/LOCALIZATION.md`、`topics/TRANSLATING.md`、`topics/NETWORKING.md`、`topics/MULTIPLAYER_HARDENING.md`、`topics/ITEM_STATE.md`、`topics/ASSET_PROVENANCE.md`、`topics/COMPATIBILITY.md`
- 纵切片记录（冻结快照性质）：`topics/STEAM_SLICE.md`、`topics/BRONZE_FLUID_PIPE.md`、`topics/BRASS_ITEM_PIPE.md`、`topics/STARTER_RECIPES.md`、`topics/FLUID_RECIPES.md`、`topics/MACHINE_VISUALS.md`、`topics/STATIC_MATERIAL_TEXTURES.md`、`topics/UI_COMPONENT_AUDIT.md`、`topics/SIDE_ATTACHMENTS.md`、`topics/BULK_MIGRATION.md`、`topics/WORLDGEN_QA.md`、`topics/CODEX_TASK_PROMPT.md`

