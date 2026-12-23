# B04 catalog 物品管线生命周期阶段验证

日期：2026-10-08 UTC。Minecraft 1.21.1、NeoForge 21.1.230、Java 21、Gradle 9.2.1。

## Task

B04 — 储存运输与自动控制：catalog item pipe 无隐式区块保活、真实卸载与恢复、过滤/断连/拆除守恒的功能阶段。

本报告绑定 20:53 UTC 完成验证的冻结候选。`test build` 成功，两轮完整原生 GameTest 各 555 项、551 通过；仍有四项正常地形/跨进程重启前置失败。阶段验证不表示 B04 整包完成。

## Changed

本阶段五个源码文件均位于 `neoforge/src/main/java/org/gt6modern/neoforge/transport/`：

- `CatalogItemPipeRuntime.java`：从已加载区块取得管线和端点；普通/陷阱胸箱、双胸箱伙伴及堆肥桶采用有界端点处理，避免观察产生新的区块加载。
- `CatalogTransportBlock.java`：几何刷新从已加载区块及现存 BE 读取；初次放置先确保本位置 BE 存在，保留邻居重新通知。
- `CatalogTransportBlockEntity.java`：信号读取采用已加载区块视图，保留内建 GT6 覆板与宿主信号合同。
- `B04CatalogItemPipeGameTests.java`：将普通 hopper→catalog→chest 用例的 EAST 连接断言提前至第一根管放置后、第二根管放置前；最终 oracle 使用权威世界 BlockState。
- `B04CatalogItemPipeLifecycleGameTests.java`：新增真实远区块卸载/新 BE 恢复，以及过滤/断连/重连/拆除一次性掉落两条原生测试。

### 一行 oracle 修正的源码依据

E 轮新增的初放断言读取 `nodeA.getBlockState()`，出现 EAST=false；已保存世界的同一位置实际 EAST=true。核对 Minecraft 1.21.1/NeoForge 21.1.230 的运行源码：

1. `net.minecraft.world.level.chunk.LevelChunk.setBlockState` 第 283 行调用 `onPlace`；其内部连接刷新已修改世界 palette。
2. 外层调用继续执行，在第 299 行把原传入 BlockState 写回现有 BE 的缓存。
3. `net.minecraft.world.level.block.entity.BlockEntity.getBlockState` 第 208–209 行直接返回该缓存字段。

因此最终候选只把该处读取改为 `helper.getBlockState(pipeA)`。没有移动断言到第二根管之后，没有改变期望值、required、tick 超时或生产行为。E→F 的 2,062 个 Java 文件中只有这一行变化；F/G 的全部 Java 源身份相同。

对应 API 源码内容 SHA-256：`LevelChunk.java` 为 `7fe6a0f8b6e46375c0a7dc387550e4ed101c33e1e42d63fe4ed48c6164b99a61`；`BlockEntity.java` 为 `913d46bfe34c525ab11bafe996f7569390b3b76a712b8290fb0b53bd526a087c`。

## Legacy references

固定 `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`，相对 `src/main/java/`：

- `gregapi/tileentity/connectors/MultiTileEntityPipeItem.java`：`onServerTickPre`、`insertItemStackIntoTileEntity`、`sendItemStack`、`pipeCapacityCheck`、`canEmitItemsTo`。
- `gregapi/tileentity/connectors/TileEntityBase09Connector.java`：`connect` 的双方连接批准、覆板限制及邻居通知。

## Behavior preserved

- 服务端真实 tick 搬运、加权路径、共享瓶颈预算、完整 ItemStack 组件身份与守恒；core 承载纯运输状态/预算，NeoForge 承载世界、capability、几何与生命周期。D159 三条运输 lane 保持独立。
- 真实远区块卸载用例要求旧 BE 已移除、旧 capability 拒绝取出/插入，卸载窗口内图保持缺席且区块不自发恢复。重新显式加载后，必须出现两个新 BE，并重建恰好两节点的连通组件。
- 卸载前后精确保留 alpha 7 + beta 11 = 18 及接收方向；随后新增真实胸箱输出，两个管内最终为空，胸箱精确保有两种命名组件和总数 18。
- 过滤用例证明拒收不损失、拆除过滤后交付；断连时保留货物、重放中间管后新 BE 恢复搬运；拆除带货源管后 gamma 7 只掉落一次，重复移除不得再次产出，原胸箱 alpha 5 + beta 6 = 11 保持。

## Intentional differences

本次没有新增玩法差异。沿用现代版本化状态和已接受的端点合同。无隐式加载保证的范围是本阶段处理的 vanilla 与内建 GT6 宿主；不宣称任意外部模组 callback 都满足该保证。

## Validation

### JVM 测试与构建

以既有环境封装执行等价命令：

`./gradlew --no-daemon --no-configuration-cache --no-parallel --max-workers=2 '-Dorg.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8' test build --console=plain`

结果 `BUILD SUCCESSFUL in 6m 3s`，exit 0；56 个 actionable task 中 8 executed、48 up-to-date。XML 合计 776 suites、3,134 项，failure/error/skipped 均为 0：

| 模块 | 项数 | 本轮执行口径 |
| --- | ---: | --- |
| neoforge | 1,190 | 实际重新执行 |
| core | 1,616 | UP-TO-DATE |
| migration-tools | 325 | UP-TO-DATE |
| localization-tools | 3 | UP-TO-DATE |

3,134 是本候选可用 XML 总数，不是本轮重新执行数。架构、语言与 UI gate 通过；语言门验证 3 个 catalog、30,355 条翻译。QA gate 自测 `python3 -m unittest discover -s qa/tests -p test_gametest_gate.py` 为 53/53 通过。

此前 20:21 的 test/build 会话只留下中途日志，没有终态结果且无法恢复句柄，保留为中断证据，不计为通过。上表仅来自新的终态成功执行。

### 完整原生捕获与逐 ID 比较

使用既有 `qa/gametest_gate.py run --timeout 600 --report-dir <fresh-dir>`，游戏 JVM 4 GiB；Gradle 3 GiB、2 workers，关闭 parallel/configuration cache。没有修改 GameTest required 或各用例 tick 超时。

| 捕获 | 完成时间 UTC | 总数 | 通过 | required 失败 | 时长 |
| --- | --- | ---: | ---: | ---: | ---: |
| F | 20:47:39 | 555 | 551 | 4 | 325.878 秒 |
| G | 20:53:26 | 555 | 551 | 4 | 325.687 秒 |

两轮均保留 `discovered.tsv`、`results.xml`、`COMPLETE`、完整控制台和 `summary.json`；`status=complete`、`errors=[]`、`timed_out=false`，整体退出码均为 **1**。全部注册 ID 恰好出现一次，原生整轮摘要与 XML 一致。

- F 对 E：唯一转绿为 `ordinaryhopperfeedscatalognetworkandchest`。
- F 对 D：新增通过 `realchunkunloadrebuildscatalogcomponentandpreservesstacks`、`filterdisconnectandremovalconservecatalogitems`。
- G 对 F 完全一致；G 对 E/D 的比较也通过。
- 所有比较均无新增/变更失败、缺失 ID 或 required 变化；只按既有工具规则去除随机结构原点。

六项 catalog 重点用例 F/G 均通过：

1. `ordinaryhopperfeedscatalognetworkandchest`
2. `weightednormalbranchbeatsrestrictivepipe`
3. `cataloghopperinputsareconsumedbyrealcanner`
4. `sameticksourcessharebottleneckdespitecompatibilityreset`
5. `realchunkunloadrebuildscatalogcomponentandpreservesstacks`
6. `filterdisconnectandremovalconservecatalogitems`

四个保留失败均为当前运行明确拒绝 flat/same-JVM fixture 的环境前置失败，其中矿物/石层场景按现行计划归 B01，树木/枝条与其重启场景归 B06；不能在本阶段豁免：

| ID | 未满足条件 |
| --- | --- |
| `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce` | 正常地形石层 |
| `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` | 正常地形自然矿物生命周期 |
| `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks` | 正常地形树木与枝条 |
| `verifytreeproductsafteractualserverrestart` | 实际跨进程服务器重启 |

四项仍使整体非零退出；本报告没有把它们当允许失败清单，也没有重跑其正常世界或真实重启场景。

### 冻结源码与产物身份

运行时本地 HEAD 为 `034dc787c57359a5e0438d03c74a578c9419b874`，实际候选为该基线叠加已说明的 B04 工作树。summary 中的 git_revision 不能单独证明干净基线或后续提交已接受相同验证。

五个本阶段待发布源码的 SHA-256：

- `B04CatalogItemPipeGameTests.java`：`4133b00506b78cf13002534d26eb3617ce7aa4da6d00ef5993aa435e9a751b62`
- `CatalogItemPipeRuntime.java`：`bbaf93ed0a6cdb593b790cf9c0770c7369e31fa0867e9d4a3c8fa81429b7840c`
- `CatalogTransportBlock.java`：`05fde57b7ac6b9befb9f41ffebf2328eb499dd138910106eddca13a0374b4d91`
- `CatalogTransportBlockEntity.java`：`a6759a6bcb3e1e91659ce1282cb0f32df173fd72202f93d92255108d1dfaf1d6`
- `B04CatalogItemPipeLifecycleGameTests.java`：`691dfb9175cd6f7d399a174cf7d0de027b23072c639cf18055d5bd5606b30601`

最终构建产物：

- `neoforge/build/libs/gt6modern-neoforge-0.0.1-dev.jar`：`f65b08e5a145236f9dfb9e9174baf74f8fe31c6c342d8ad18423f56b6a1d45a2`
- `neoforge/build/libs/gt6modern-neoforge-0.0.1-dev-sources.jar`：`21bbbef6f99c58f675bb490be1b19a49e27fb40e263301e3fbfd2e80860747dd`

未混入后续 Chest 储存实现候选。F/G 运行源码与本节身份一致。

## Documentation updated

新增本阶段报告。未修改 `LEGACY_MAPPING.md`、`DECISIONS.md` 或 `PARITY_MATRIX.md` 的整包完成状态；没有新增玩法裁决。

## Risks / TODO

- 新增两条 lifecycle 用例证明上述具体链路，不代替整个 B04、所有储存族、任意外部端点、正常世界/跨进程重启、完整客户端或多人验收。
- no-ticket/lifecycle 候选仍需持久化提交及独立审核；本次没有合并，不能宣称 COMPLETE_ON_MAIN。
- 后续任何源码改动需按影响范围重新绑定验证；本报告不自动适用于新的 Chest 候选或组合分支。

## Next task

B04 计划中的普通物品储存/Chest 阶段及本阶段发布审核。本文不实施下一阶段。
