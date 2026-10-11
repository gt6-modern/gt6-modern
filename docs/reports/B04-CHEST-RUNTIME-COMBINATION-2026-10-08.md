# B04 Chest 内部库存与菜单组合验证

日期：2026-10-08 UTC。Minecraft 1.21.1、NeoForge 21.1.230、Java 21、Gradle 9.2.1。

## Task

B04 — 储存运输与自动控制：普通 Chest 内部库存/菜单适配及当前阶段组合验证。完整 B04 保持 **ACTIVE / WIP**。

本阶段三个文件已保存于 `0ea777e286690cfd9a6502c90634e6515053e1ab`；后续 `288a585dfe4350c579021f8f799ade722da525c1` 仅同步 CLAIMS，未改变实现。本文记录 22:05 UTC 完成的组合验证，不声明 Chest 已可在世界中使用。

## Changed

- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogChestRuntime.java`：同一 54 槽库存提供 Minecraft `Container`、NeoForge `IItemHandler` 和 vanilla `ChestMenu.sixRows` 视图；schema 1 保存/原子加载、dirty 回调、宿主有效性谓词及一次性清空交接。
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestRuntimeTest.java`：40 项内部库存、序列化与守恒测试。
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestMenuContractTest.java`：11 项真实 vanilla 菜单合同测试，覆盖六行/90 槽、共享库存及顺序 shift-click 余量。

core 无新改动；ItemStack、Container、菜单和平台序列化均留在 neoforge。没有世界宿主、注册、配方、ID 或资产接线。

## Legacy references

固定 `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`，相对 `src/main/java/`：

- `gregtech/loaders/b/Loader_MultiTileEntities.java`：`metalset` 的 Chest 注册，54 槽与独立的方块物品堆叠上限 16。
- `gregapi/block/multitileentity/example/MultiTileEntityChest.java`：`getGUIServer` / `getGUIClient` 的共享容器入口。
- `gregapi/tileentity/base/TileEntityBase05Inventories.java`：`readFromNBT2`、`writeToNBT2`、`getInventoryStackLimit`、库存变化与移除语义。

## Behavior preserved

54 槽；每槽上限 `min(64, ItemStack.getMaxStackSize())`，不把方块物品堆叠上限 16 误用于内部库存；完整组件身份与数量守恒；simulate 不修改库存或触发 dirty；插入不修改调用方源栈；坏数据加载保留原库存；清空交接重复调用不再返回物品。两个菜单视图共享同一库存，仍须由未来世界宿主接入服务端权限和有效距离检查。

## Intentional differences

使用现代版本化 schema 1 和平台 ItemStack 序列化，不承诺 1.7.10 NBT 兼容。当前适配层采用 vanilla 六行菜单；完整 Chest 世界交互、掉落、外观和获取流程尚未交付。模板 0177/500178 未改为 Lead 别名。

## Validation

### 隔离合同测试

基线 `034dc787c57359a5e0438d03c74a578c9419b874` 仅叠加上述三文件。执行 `:neoforge:test --tests org.gt6modern.neoforge.machine.CatalogChestRuntimeTest --tests org.gt6modern.neoforge.machine.CatalogChestMenuContractTest --console=plain`：最终 **51/51**，failure/error/skipped 均为 0，exit 0，29 秒。

首次执行为 50/51：稀疏槽位/组件 round-trip 暴露 `ItemStack.save(provider, tag)` 的返回 Tag 未被使用。保存列表及同因测试 fixture 改为使用实际返回值后重跑通过；未把先前失败隐藏为通过。

### 当前组合测试与构建

按既有环境封装执行等价命令：

`./gradlew --no-daemon --no-configuration-cache --no-parallel --max-workers=2 '-Dorg.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8' :neoforge:test build --console=plain`

21:58–22:05 UTC，exit 0，`BUILD SUCCESSFUL in 6m 1s`；56 actionable tasks：9 executed、47 up-to-date。逐份复核归档 JUnit XML 与 Gradle 日志：

| 模块 | suites | tests | 本轮执行口径 |
| --- | ---: | ---: | --- |
| neoforge | 316 | 1,241 | 实际执行，含 Chest 51 项 |
| core | 361 | 1,616 | UP-TO-DATE |
| migration-tools | 99 | 325 | UP-TO-DATE |
| localization-tools | 2 | 3 | UP-TO-DATE |

合计 778 suites、3,185 tests，failure/error/skipped 均为 0；其中 **1,241 项本轮实跑，1,944 项沿用 UP-TO-DATE 结果**。架构、语言和 UI gate 通过；语言门验证 3 个 catalog、30,355 条翻译。

证据来源为 `focused-final-summary.json`、`focused-final-xml`、`chest-focused-final.log`，以及 `combined-chest-summary.json`、`combined-chest-command-state.json`、`combined-chest-xml` 和 `combined-chest-test-build.log`。组合日志 SHA-256：`4bb544d8e3ccd02640e6784461343dd12e04ebd8e5da8e6a067be0f94c63ba89`。

### 候选身份与原生证据边界

加入前，原 F/G 候选的 2,062 个 Java 文件全部保持一致；新增 Chest 三文件后为 2,065 个。组合验证期间源码与纳入清单的 64,524 个资源文件均无字节变化。

- Java 清单 SHA-256：`bd7a5b973716da1073bbb8ade6f4d66f1868aae5b47309dd6ce1f17038d2533d`。
- 资源前后清单 SHA-256 均为 `f41e76d1a24ca050c9d0fba2566402c1e72af6d85fbfb2cca78a865ec9d6b38e`。
- `CatalogChestRuntime.java`：`ab6f994331ff5ec71b96173356ba16eec9895d95d94d29c86fa4330d653c7b5a`。
- `CatalogChestRuntimeTest.java`：`1ae4a6969f718aa739ba17dd6e882b6d3ce67fa00e55678684a4c1e05beaa2ce`。
- `CatalogChestMenuContractTest.java`：`a5d2092a59ab9665b251c7fad7b1abc723282062c4bda86de4bf32f7efd3044a`。
- `neoforge/build/libs/gt6modern-neoforge-0.0.1-dev.jar`：37,069,005 bytes，SHA-256 `813d89d36a8b7dc0d679fa594251c4d477c304b2bf5bddff52e97fb9516c8608`。
- `neoforge/build/libs/gt6modern-neoforge-0.0.1-dev-sources.jar`：33,042,386 bytes，SHA-256 `7a081ffff4d83a0f0f4baf401d8ce00a5f1ecc10bd9e67c98b959ca4e7e323a5`。

[F/G 原生证据](B04-CATALOG-ITEM-LIFECYCLE-STAGE-2026-10-08.md#完整原生捕获与逐-id-比较)在加入 Chest **之前**完成，两轮各 555 项、551 通过，均保留四项正常地形/跨进程重启前置失败，整体 exit 1。既有未变的世界功能可继承该范围证据；本轮未重跑 native。Chest 尚未接入世界，F/G 不能计作 Chest 原生、真实多人、世界保存/卸载或客户端视觉验收。

## Documentation updated

新增本报告；`LEGACY_MAPPING.md`、`DECISIONS.md`、`PARITY_MATRIX.md` 未修改整包状态。

## Risks / TODO

- 本阶段仍需独立代码审核；四项原生 required 失败未豁免。
- Chest 世界宿主、注册、获取/配方、呈现与原生/多人验收未完成；其余储存族、电线、catalog fluid、USB/HDD 和剩余 sensor 仍在完整 B04 范围内。
- B01 #380 独立、未合入；未来组合后须正式再生相关 manifest。B10 资产独占范围未改动。

## Next task

B04 当前功能阶段的 draft PR 与独立审核；后续世界接线须按已有共享窗口协调。本报告不开始新的实现阶段，不表示 B04 COMPLETE_ON_MAIN。
