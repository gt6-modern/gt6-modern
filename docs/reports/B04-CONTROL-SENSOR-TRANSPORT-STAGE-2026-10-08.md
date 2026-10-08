# B04 控制传感与物品运输阶段组合验证

日期：2026-10-08 UTC。

## Task

B04 储存运输与自动控制的功能阶段：#344 六面红石、item1005 机器开关、类型化容器与世界传感器、TPS Post 生命周期，以及 catalog item pipe 首批真实运输链。

本报告记录 **2026-10-08 20:09 UTC 完成并冻结的候选**。完整 JVM 测试与 build 通过；两轮完整原生 GameTest 均为 553 项、549 通过，保留四个正常地形/真实重启前置失败。结果不适用于随后修改的工作树，也不表示 B04 整包完成。

## Changed

- 覆板查询边界修正物理面方向，接通 catalog transport 强输出；item1005 接入普通加工机器、电池箱和能量转换器，保留三者不同的停止边界及 item1025 的 cover-only 语义。
- 传感器按目录类型选择物品数、stack 数、mB/桶/千桶，以及时钟、服务器人数、TPS 来源；TPS 使用真实 server Post 阶段提交。
- catalog item pipe 接通普通 hopper/chest 与真实加工端点，并验证加权路由和同 tick 共享瓶颈预算。这里只覆盖下文列出的首批四项原生运输用例。
- TPS 卸载修复位于 `MachineBlockEntity.sensorPostStillValid`：通过 `getChunkNow` 取得已加载区块，再从该区块的 BlockEntity map 核对实例，避免有效性检查通过可加载查询反复保活区块。修复提交为 `23dcc923bb6e00f2f696ac2f818d7c173c490474`；原真实卸载测试的 600 tick 限制与断言未变。
- 正式生成器补齐新增两条机器开关翻译所影响的三个统计派生文件，见下文生成门修复。

详细功能语义见 [#344 阶段记录](B04-344-VALIDATION-2026-10-08.md)、[item1005 阶段记录](B04-1005-VALIDATION-2026-10-08.md)及[容器传感器阶段记录](B04-SENSOR-CONTAINER-STAGE-2026-10-08.md)。这些早期报告中待执行的组合 test/build 与 TPS 卸载复验，由本报告提供后续结果；其余未完范围仍保留。

## Legacy references

固定来源：`GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`，以下相对 `src/main/java/`：

- `gregapi/cover/covers/CoverRedstoneEmitter.java`、`CoverControllerRedstone.java`、`AbstractCoverAttachmentController.java`、`CoverControllerCovers.java`；`gregapi/tileentity/base/TileEntityBase06Covers.java`。
- `gregapi/tileentity/energy/TileEntityBase10EnergyBatBox.java`、`TileEntityBase10EnergyConverter.java`；`gregapi/tileentity/machines/MultiTileEntityBasicMachine.java`。
- `gregtech/tileentity/sensors/MultiTileEntityItemometer.java`、`MultiTileEntityStackometer.java`、`MultiTileEntityFluidometer.java`、`MultiTileEntityBucketometer.java`、`MultiTileEntityKiloBucketometer.java`、`MultiTileEntityChronometer.java`、`MultiTileEntityTPSmeter.java`、`MultiTileEntityPlayerCounter.java`；`gregapi/tileentity/machines/MultiTileEntitySensorTE.java`。
- `gregapi/tileentity/connectors/MultiTileEntityPipeItem.java`。

## Behavior preserved

服务端权威、物理面红石、1005/1025 分工、机器独立停止语义、传感器来源与单位、TPS 20 tick 节奏，以及物品运输预算和守恒断言均保留。core 承载测量/控制/预算语义；NeoForge 负责真实宿主、capability、邻居及生命周期接线。没有通过减少 required 项、过滤失败或放宽超时使测试转绿。

## Intentional differences

本次组合验证没有新增玩法差异。沿用现代版本化保存及 NeoForge 容器容量合同；例如原生胸箱 Itemometer 的 maximum 使用底层容器实际暴露的 `27 × 99 = 2673`，不是硬编码 64。旧版存档格式兼容不在本阶段承诺内。

## Validation

环境：Azul Java 21.0.12.1+1、Gradle 9.2.1、NeoForge 21.1.230；Gradle 3 GiB、2 workers，关闭 parallel/configuration cache；完整原生游戏 JVM 使用 4 GiB。

### 完整 JVM 测试与构建

`./gradlew test` 成功，耗时 9 分 23 秒。四个模块的 test task **均实际执行**，合计 776 个 suite、3,134 项，failure/error/skipped 全为 0：

| 模块 | 测试数 |
| --- | ---: |
| core | 1,616 |
| neoforge | 1,190 |
| migration-tools | 325 |
| localization-tools | 3 |

最终 `./gradlew build` 成功，耗时 1 分 3 秒；56 个 actionable task 中 20 执行、36 up-to-date。其中四个模块 test 均 **UP-TO-DATE**，复用上述结果，不计作第二次实跑。架构、完整迁移生成物、语言及 UI 提取门均通过；语言门验证 3 个 catalog、30,355 条翻译。

### 完整原生捕获与逐 ID 比较

均使用既有 `qa/gametest_gate.py run` 入口。C 指恢复后的完整捕获，D 为同一冻结源码的确认轮。

| 捕获 | 完成时间 UTC | 总数 | 通过 | required 失败 | 时长 |
| --- | --- | ---: | ---: | ---: | ---: |
| C | 2026-10-08 19:47:27 | 553 | 549 | 4 | 322.143 秒 |
| D | 2026-10-08 20:08:03 | 553 | 549 | 4 | 328.095 秒 |

两轮均保留 `discovered.tsv`、`results.xml`、`COMPLETE`、完整控制台及 `summary.json`，验证为 `status=complete`、`errors=[]`、`timed_out=false`，整体进程退出码均为 **1**。全部注册 ID 被恰好记录一次，原生整轮摘要与 XML 一致。

- C 相对修复前完整 B：唯一转绿项为 `tpsmeterrealchunkunloadstopsoldpostcommits`；没有新增/变更失败、缺失 ID 或 required 变化。
- D 相对 C：逐 ID 及失败消息比较完全一致。比较只按既有 gate 去除随机结构原点，保留实际断言内容。
- TPS Post/替换/真实卸载 3 项、世界传感器 4 项、容器传感器 9 项、1005 10 项、catalog 运输 4 项、#344 8 项，共 **38 项重点用例两轮全部通过**。

catalog 四项为 `ordinaryhopperfeedscatalognetworkandchest`、`weightednormalbranchbeatsrestrictivepipe`、`cataloghopperinputsareconsumedbyrealcanner`、`sameticksourcessharebottleneckdespitecompatibilityreset`。它们不代表后续新增的真实卸载、断连、过滤和掉落用例已经验收。

四个仍失败的前置条件：

| 原生 ID | 未满足条件 |
| --- | --- |
| `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce` | 正常地形石层，拒绝 flat fixture |
| `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` | 正常地形自然矿物生命周期，拒绝 flat fixture |
| `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks` | 正常地形树木与枝条 |
| `verifytreeproductsafteractualserverrestart` | 实际跨进程服务器重启，拒绝同 JVM 准备/验证 |

这些失败仍使整轮保持非零退出，不能作为允许失败清单，也不能称为原生全绿。本轮没有重跑其所需的正常世界或真实重启场景。

最早启动的原 C 只有 discovery，没有结果 XML、COMPLETE 或完整 summary，属于中断捕获，不计入成功轮次。原证据保留，恢复 C 使用新报告目录；没有由日志片段推断通过。

### 生成门修复

首次完整 build 在 `:migration-tools:verifyReviewedContent` 失败：新增 `machine_controller.on/off` 两个翻译键后，语言统计派生物仍使用 15,174。通过独立副本运行正式 `:migration-tools:generateReviewedContent`，核对全部输出，确认精确只有：

- `migration/generated/community-translation-reconciliation.json`：`canonicalZhValuesAvailable` 15,174 → 15,176。
- `migration/generated/localization-qa.json`：en_us/zh_cn 的 keyCount、canonicalKeyCount，以及 en_ud 的 canonicalKeyCount 同步增加 2。
- `migration/generated/reviewed-content-manifest.json`：仅 `payloadDigest` 从 `d748361a37de9ae1eb6cb024de558c82ae16be796a0222c193560603c7ed044a` 更新为 `3bd11096ff376d2caed3f983139c8bbeed23ba80490358e6a2015df59194dd24`。

按 CLAIMS 提交 `242d5e928666439109872469ce827b0e0496680d` 登记的窄窗口应用这三个正式输出，合计 7 行增删；未手改 JSON、修改生成算法或忽略验证门。随后完整 build 验证通过。

上述摘要匹配本报告的独立 B04 输入。与 B01 #380 组合时必须基于实际组合输入重新运行正式生成器，不得用任一分支整文件覆盖另一方的 batch、配方或派生成果。本次不改变 B11/Phase12 完成状态。

### 冻结候选与产物身份

运行时本地 HEAD 为 `034dc787c57359a5e0438d03c74a578c9419b874`，实际候选为该基线叠加 B04 工作树修改。原生 summary 的 `git_revision` 不能单独证明干净基线或后续远端 head 的运行结果。

- `core/src` 与 `neoforge/src` 共 1,931 个 Java 文件，以相对路径排序的 SHA-256 清单，在 C 前、D 前及最终 build 后逐文件一致。清单自身 SHA-256：`dde71b64e45fbf03ea2be4afa4e2b9efcba9be30fb36dc2419cd074b2198a045`。
- 冻结 `MachineBlockEntity.java` SHA-256：`78873344e8a7791caad385a10a735eb852d3f20919eb1c557458b7c1d5049e07`。
- 冻结 `B04TpsPostTickGameTests.java` SHA-256：`5cefc565f93693c9d3bbbe9804c9a4c07744548a1dad3a6ba75e73bbe2c60f78`。
- `gt6modern-neoforge-0.0.1-dev.jar`：37,046,099 字节；SHA-256 `652df9a2b714a93068d04a2b47383958734cbab3d4b67e130ecef870f6c4e53a`。该产物在首次 assemble 生成，由最终成功 build 复用并冻结。

## Documentation updated

新增本组合报告，衔接三份早期阶段记录。CLAIMS 登记三个语言统计派生文件的窄窗口；本阶段未修改 `LEGACY_MAPPING.md`、`DECISIONS.md` 或 `PARITY_MATRIX.md` 的全局完成结论。

## Risks / TODO

- B04 尚未完整交付：后续 catalog 生命周期新候选、储存族、其他运输媒体、USB/HDD 与控制端点等仍按本包计划推进。
- 四项正常地形/真实重启前置失败仍需对应环境验收；本轮也未提供新的客户端视觉、双真人、完整获取链或跨进程保存重启证据。
- 本报告只绑定上述冻结源码和 JAR。后续源码变化、独立审查、合并及 main 验证分别需要新的证据，不能沿用本报告宣告完成。

## Next task

继续同一 B04 包的 catalog 运输生命周期候选及剩余端到端验收；不启动下一交付包，不据本报告合并或关闭整包。
