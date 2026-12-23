# T128 Loader_Tools AdvancedCraftingTool 分片 B 审计报告（2026-08-31）

### Task

`T128-RCP-TOOLS-CRAFT-B — Loader_Tools.java L341–350 AdvancedCraftingTool 审计`

### Changed

- 新增 `migration/generated/t128-tools-craft-b-audit.json`，逐键记录本分片 10 个 `AdvancedCraftingTool` 注册调用点、现代工具/工具头身份、建议头部材料和三个最小充分 blocker。
- 新增 `ToolsCraftBAuditTest`，锁定精确 10 键、旧 recipe catalog 调用、动态工具语义、现代身份/状态边界、运行时配方缺失，以及这 10 项在当前聚合账本中的 `UNREVIEWED`/无 `reviewSource` 状态。
- 10 项全部为 blocker-only 审计，ready=0；因此没有创建 `migration/resolutions/030-t128-tools-craft-b.json`，没有修改运行时或生成资源，也没有改语义账本。

逐项结论：

| 旧源行 | 工具 | 工具头 | 建议头部材料 | 现代工具身份 | 结论 |
|---:|---|---|---|---|---|
| 341 | `SPADE` | `toolHeadSpade` | `MT.Steel`（两参数构造默认） | `gt6modern:standalone_tool_spade` | `BLOCKED`，保持 `UNREVIEWED` |
| 342 | `AXE` | `toolHeadAxe` | `MT.Bronze` | `gt6modern:standalone_tool_axe` | `BLOCKED`，保持 `UNREVIEWED` |
| 343 | `DOUBLE_AXE` | `toolHeadAxeDouble` | `MT.Steel`（两参数构造默认） | `gt6modern:standalone_tool_double_axe` | `BLOCKED`，保持 `UNREVIEWED` |
| 344 | `HOE` | `toolHeadHoe` | `MT.WOODS.Birch` | `gt6modern:standalone_tool_hoe` | `BLOCKED`，保持 `UNREVIEWED` |
| 345 | `SENSE` | `toolHeadSense` | `MT.Steel`（两参数构造默认） | `gt6modern:standalone_tool_sense` | `BLOCKED`，保持 `UNREVIEWED` |
| 346 | `PLOW` | `toolHeadPlow` | `MT.WOODS.Spruce` | `gt6modern:standalone_tool_plow` | `BLOCKED`，保持 `UNREVIEWED` |
| 347 | `FILE` | `toolHeadFile` | `MT.Pb` | `gt6modern:standalone_tool_file` | `BLOCKED`，保持 `UNREVIEWED` |
| 348 | `CHISEL` | `toolHeadChisel` | `MT.Pb` | `gt6modern:standalone_tool_chisel` | `BLOCKED`，保持 `UNREVIEWED` |
| 349 | `SCREWDRIVER` | `toolHeadScrewdriver` | `MT.Steel`（两参数构造默认） | `gt6modern:standalone_tool_screwdriver` | `BLOCKED`，保持 `UNREVIEWED` |
| 350 | `SAW` | `toolHeadSaw` | `MT.Steel`（两参数构造默认） | `gt6modern:standalone_tool_saw` | `BLOCKED`，保持 `UNREVIEWED` |

所有 10 项共享三个 blocker：

1. `component-aware-dynamic-crafting`：旧配方不是一个固定 shapeless JSON；它从两格输入的 form + material 动态匹配工具头和手柄。
2. `handle-material-compatibility`：旧版要求头部材料的 `mHandleMaterial` 与杆材料相等，或杆材料的 `mReRegistrations` 包含该 handle；现代 material catalog 没有这套可执行关系。
3. `materialized-tool-output-state`：旧结果通过 `getToolWithStats(mToolID, rHead, rRod)` 同时保存头部和手柄材料；现代 10 个 standalone 工具只声明 `VANILLA_DURABILITY`，无法承载该结果语义。

### Legacy references

- 只读固定参考：`GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`。
- `src/main/java/gregtech/loaders/a/Loader_Tools.java` L341–350：本分片 10 个 `GameRegistry.addRecipe(new AdvancedCraftingTool(...))` 调用。
- `src/main/java/gregapi/recipes/AdvancedCraftingTool.java`：
  - L49–57：两参数构造默认 `MT.Steel`，构造输出含建议头/手柄材料；
  - L63–80：工具头监听器按材料与 handle 展开 `RM.ToolHeads` 配方；
  - L86–105：crafting grid 只接受一工具头 + 一杆，并执行 `mHandleMaterial`/重注册兼容检查；
  - L109–124：结果使用实际 `rHead`/`rRod` 生成带材料 stats 的工具。
- 现代边界：`form-item-block-catalog.json` 中 10 个 active `tool_head_*` form、active `stick` form 与 10 个 `DEFERRED_RECIPE`/`VANILLA_DURABILITY` standalone 工具；`Gt6Items.standaloneItem` 对 TOOL 只构造普通耐久 Item。

### Behavior preserved

- 审计逐项保留旧版工具符号、工具头 prefix、建议头部材料、源行和现代工具身份的对应关系。
- 守卫锁定旧 `AdvancedCraftingTool` 的三个关键语义：工具头监听扩展、head/rod 兼容匹配、实际 head/rod 材料写入结果。
- 现代工具头与杆的注册事实被作为“已有输入身份”记录，但没有被误当成已存在的动态 crafting recipe。

### Intentional differences

None。本任务没有实现或改变玩法；它只如实记录当前缺口，并保持 10 个 T128 键为 `UNREVIEWED`。

### Validation

- `gradlew :migration-tools:test --tests org.gt6modern.tools.migration.ToolsCraftBAuditTest --console=plain --no-daemon`（JDK 21）：`BUILD SUCCESSFUL in 14s`；4 tests，0 failures/errors/skipped。
- `gradlew test --console=plain --no-daemon`（JDK 21）：`BUILD SUCCESSFUL in 24s`；22 actionable tasks；本地 XML 合计 946 tests，0 failures/errors/skipped。
- `gradlew build --console=plain --no-daemon`（与 test 分开调用，JDK 21）：`BUILD SUCCESSFUL in 32s`；48 actionable tasks；`verifySemanticCoverage`、T120/T127A–F 全部 verify 门通过。
- `git diff --check`：通过。
- 审计 SHA-256：`a4a24d2d851cd9374d451b3a79c2704243524af3dd954914f4bc65b39a4d6613`。
- `git diff d63fc8daee9b78630eacbbbf02c52ca65921868b..HEAD -- migration/generated/semantic-coverage-ledger.json migration/generated/semantic-coverage-summary.json`：空输出，证明 base→candidate 未修改两个全局聚合物。该比较是本候选提交时的范围证据，不是长期 SHA oracle；其他合法 resolution 可更新聚合物而不应使本分片测试失败。
- `Test-Path migration/resolutions/030-t128-tools-craft-b.json`：`False`。

### Documentation updated

- 新增本报告。
- `docs/LEGACY_MAPPING.md`、`docs/DECISIONS.md`、`docs/PARITY_MATRIX.md` 均未修改：没有新增 runtime 行为、终态 resolution 或 intentional gameplay difference。

### Risks / TODO

- 忠实迁移需要先定义头部/手柄材料状态的工具 ItemStack 表示，并证明保存/重载、耐久与工具行为不会丢失或串料。
- 需要 component-aware 的 crafting matcher/serializer，按 form + material 匹配而不是只按单一容器 Item ID 匹配。
- 需要显式迁移 `mHandleMaterial`、`mToThis`/`mReRegistrations` 兼容关系；不能用固定 Steel/Bronze/Birch/Spruce/Lead recipe 替代动态全集。
- 本审计只证明当前 recipe parity 不成立，不评价 10 种工具的完整玩家交互行为。

### Next task

由 T128 控制者选择下一 source-owner 分片；本实现不接管 `Loader_Tools.java` L332–340、其他 sourcePath 或外部 resolution012–016。

## 自评

1. 合规清单：✅ 只审计 L341–350 的精确 10 键；✅ 未改 CLAIMS；✅ 未接管 L332–340；✅ 只读固定 legacy；✅ 0 terminal 未创建 resolution030；✅ 10/10 保持 `UNREVIEWED`；✅ 局部测试与全仓 test/build 均通过。
2. 偏离与原因：无。任务明确为 audit-only，因此未实现 speculative crafting serializer、工具状态组件或固定配方。
3. 已知风险点：最可能被挑战的是 blocker 分类是否足够细；测试直接锁定旧 source 关键表达式、现代 catalog 状态、运行时 recipe 缺失及本 10 键状态，分类仅作为当前迁移前置，不冒充未来 runtime contract，也不固定无关聚合物的全局 SHA。
4. 改进建议：后续工具 recipe 批应把“输入 material component 匹配、handle compatibility、结果双材料状态、save/reload/耐久行为”写成同一组验收条件，避免只生成固定 JSON 后误报 parity。
