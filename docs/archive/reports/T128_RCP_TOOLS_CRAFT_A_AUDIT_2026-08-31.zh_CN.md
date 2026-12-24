# T128 AdvancedCraftingTool 配方分片 A 审计报告（2026-08-31）

### Task

`T128-RCP-TOOLS-CRAFT-A — Loader_Tools.java L332–340 动态工具配方审计`

### Changed

- 新增 `AdvancedCraftingToolRecipeAuditTest`，锁定本分片 9 个 inventory 键、旧版动态配方契约、现代输入/输出身份的当前边界，以及账本 9/9 保持 `UNREVIEWED`。
- 新增本报告，逐项记录 9 个调用的工具、工具头、材料条件/推荐默认材料与共同 blocker。
- ready 子集为 0；因此未创建预留的 `migration/resolutions/032-t128-tools-craft-a.json`，也未添加运行时配方或替换既有工具物品。

逐项结论：

| Legacy 行 | 工具 | 工具头 | 附加条件/推荐头材 | 审计结论 |
|---:|---|---|---|---|
| 332 | `MAGNIFYING_GLASS` | `lens` | `typemin(1)`；Glass | `UNREVIEWED` |
| 333 | `HARDHAMMER` | `toolHeadHammer` | 非 Wood/Bouncy/Stretchy；默认 Steel | `UNREVIEWED` |
| 334 | `SOFTHAMMER` | `toolHeadHammer` | Wood/Bouncy/Stretchy；Rubber | `UNREVIEWED` |
| 335 | `SWORD` | `toolHeadSword` | 默认 Steel | `UNREVIEWED` |
| 336 | `BUILDERWAND` | `toolHeadBuilderwand` | Yellow Sapphire | `UNREVIEWED` |
| 337 | `CONSTRUCTION_PICK` | `toolHeadConstructionPickaxe` | 默认 Steel | `UNREVIEWED` |
| 338 | `GEM_PICK` | `toolHeadPickaxeGem` | Amber | `UNREVIEWED` |
| 339 | `PICKAXE` | `toolHeadPickaxe` | Bronze | `UNREVIEWED` |
| 340 | `SHOVEL` | `toolHeadShovel` | Bronze | `UNREVIEWED` |

共同 blocker：旧版 `AdvancedCraftingTool` 不是九条静态 shaped/shapeless JSON。它监听工具头矿辞注册，接收恰好一个指定工具头和一个 `stick`，检查头材条件以及柄材是否为头材的 handle material/重注册材料，再用实际头材与柄材调用 `getToolWithStats` 生成带材料状态的工具。现代目录虽然已有九种 standalone 工具身份和九种输入 form 身份，但工具仍明确标为 `DEFERRED_RECIPE` + `VANILLA_DURABILITY`，没有等价的头材/柄材输出状态与动态 matcher。因此“物品已注册”不能作为 recipe parity 证据。

### Legacy references

- 固定只读 legacy commit：`3703e40308c8c030763fd6297dea8b210d2a77b1`。
- `src/main/java/gregtech/loaders/a/Loader_Tools.java` L332–340：本分片九条 `GameRegistry.addRecipe(new AdvancedCraftingTool(...))`。
- `src/main/java/gregapi/recipes/AdvancedCraftingTool.java`：
  - 构造器以推荐头材建立展示配方，并向工具头 prefix 注册 listener；
  - `onOreRegistration` 按实际头材及可接受柄材向 `RM.ToolHeads` 扩展配方；
  - `matches` 要求恰好一个工具头 + 一个 rod，并验证材料条件和柄材关系；
  - `getCraftingResult` 把实际头材与柄材传给 `getToolWithStats`。
- 现代边界：`migration/generated/form-item-block-catalog.json`、`LegacyFormContentCatalogGenerator` 与 `Gt6Items.standaloneItem`；九种工具当前仅有 catalog identity / generic durability item，obtainability 均为 `DEFERRED_RECIPE`。

### Behavior preserved

- 审计锁定 L332–340 全部九个 T120 recipe 键，逐行保留工具 ID、工具头 prefix、材料条件与推荐默认头材。
- 锁定旧版两输入匹配、矿辞 listener 动态扩展、头材条件、柄材重注册兼容及输出头材/柄材状态语义。
- 锁定当前 recipe catalog 对九条调用的诚实分类：`GameRegistry` 非 RM receiver、dynamic expression、`unresolved/non-rm-receiver`。
- 锁定现代九种输入 form 和九种工具输出身份均存在，但不把 identity presence 提升为 recipe parity。

### Intentional differences

- None。本批只记录当前 blocker，不新增或接受玩法差异。
- 9 个 recipe 键继续保持 `UNREVIEWED`；未写 `PARTIALLY_MIGRATED` 或终态 resolution。

### Validation

- `gradlew :migration-tools:test --tests org.gt6modern.tools.migration.AdvancedCraftingToolRecipeAuditTest --console=plain --no-daemon --max-workers=4`（JDK 21）：`BUILD SUCCESSFUL`，5 tests 通过。
- `gradlew test build --console=plain --no-daemon --max-workers=4`（本地 JDK 21）：`BUILD SUCCESSFUL in 1m 59s`，48 actionable tasks；新 exact head 的远端门禁仍由控制者执行。
- `git diff --check`：通过。
- 语义账本/summary：candidate-base diff 确认两个 blob 均未修改；这是一项候选提交证据，不是永久 SHA oracle。定向测试只锁本分片九键仍为 `UNREVIEWED`、无 `reviewSource`，并确认未创建 resolution032。

### Documentation updated

- 新增本审计报告。
- `docs/LEGACY_MAPPING.md`、`docs/DECISIONS.md`、`docs/PARITY_MATRIX.md` 均未改：没有 runtime 行为、终态 resolution 或 intentional gameplay difference。

### Risks / TODO

- 后续实现需先设计现代工具的头材/柄材状态所有权、序列化与属性派生，再实现动态两输入 matcher；单纯把 recipe 输出指向当前 generic standalone 工具会丢失材料语义。
- 材料条件（如 `typemin`、Wood/Bouncy/Stretchy）与 handle-material/re-registration 关系必须来自材料目录的可验证语义，不能用任意 tag 近似。
- 本批不接管 L341–350、其他 `Loader_Tools` 配方、外部 resolution012–016 或运行时工具行为。

### Next task

由 T128 控制者选择下一独占分片；本实现不开始 L341–350 或动态工具运行时设计。

## 自评

1. 合规清单：✅ 只覆盖 L332–340 九键；✅ 完整核对固定 legacy；✅ audit-only；✅ ready=0 不建 resolution032；✅ 不改 CLAIMS、L341–350、外部012–016或运行时。
2. 偏离与原因：无。
3. 已知风险点：测试把当前 modern catalog 的 `DEFERRED_RECIPE`/`VANILLA_DURABILITY` 作为 blocker 证据；未来真正实现该模型时必须与 resolution 同批更新测试，不能只改目录标签。
4. 改进建议：后续 AdvancedCraftingTool 运行时批应统一覆盖 A/B 两分片的十九条调用，避免重复设计头材/柄材组件与 recipe serializer。
