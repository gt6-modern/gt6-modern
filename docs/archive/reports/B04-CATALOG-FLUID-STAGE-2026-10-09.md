# B04 catalog fluid pipes and retained fluid-family validation

## Task

B04 — 储存运输与自动控制：catalog 流体管道真实运行、Bronze 双向互通及既有 E07 流体族复验。关联历史 T083、T127D、P12-E07。此为包内候选阶段，不是 B04 整包完成或授权合并。

固定 legacy：`3703e40308c8c030763fd6297dea8b210d2a77b1`。本地基础 `034dc787c57359a5e0438d03c74a578c9419b874` 上保留既有组合 WIP；运行证据以该次源码快照为准，不能只用本地 HEAD 表示 WIP 内容。

## Changed

- 新增 `CatalogFluidPipeRuntime`：直接消费完整目录 1/4/9 通道及 long 容量，最大每通道 24,000,000,000 mB；复用 core `SingleFluidTank` 与 `FluidPipeFlow`，NeoForge 拥有完整 `FluidStack` components、分面 capability、版本化保存与世界端点事务。
- catalog block/BE/capability 入口只合入 fluid 增量，保留已存在 item、EU/LU、LoadedSignalView 与实体接触接线；未用旧文件整体覆盖。
- 每游戏时间最多流动一次；按通道记录接收面并阻止即时回流。邻居/本体只从已加载 chunk 与现存 BE 取端点，不创建区块票。
- long 计划按 int capability 切片执行。压力资格只在计划阶段判断，后续切片重验 live room、身份、源门与生命周期，避免第一片改变压力后错误截断同一合法计划。
- 炼药锅优先于普通流量分配，复用 `FluidTapCauldronPlan` 与 `FluidTapBlock.transferToCauldron`；334/667/1000 mB 对应 1/2/3 水位。容量不足 334 的管不连锅，带 components 的水不被吞入无身份存储的原版锅。
- `ComponentFluidPipeTank.TransferSession` 在实际 drain 时重检源权限；目的方模拟期间关源门时不扣源，执行期间短收时无条件精确恢复余量，rollback 不受刚关闭的源门阻挡。
- `FluidPipeTransferController` 只修改管道目标的通道选择：完整身份匹配优先、空通道后备，用所选槽的存量/容量做原有压力计算。Bronze 900 mB 容量、450 mB/t 边限及 core 两阶段公式未改。
- 普通真实金属 drum 端点、拆除排放、stale capability、真实物理 chunk 卸载/重建均有新原生测试。旧 Bronze 的完整组件/schema 修复已单独验证并发布；本阶段继续回归而不宣称其为新工作。

## Legacy references

- `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:74–145`：long 容量、多 tank、逐通道 received-side 保存。
- 同文件 `:216–217, :345–429`：capacity/2 带宽、锅优先、334/667/1000 水位费用、matching fillable tank、接收面抑制、管优先均压与剩余过压第二轮。
- 同文件 `:432–444, :463–508`：拆除时向相邻端点排放再处理余量、同流体槽优先、真实 handler/锅连接门。
- `gregtech/loaders/b/Loader_MultiTileEntities.java` 的流体管材质/尺寸/通道登记；现代既有 `CompleteTransportCatalog` 为唯一目录提供方。
- E07 的既有来源与完整 88 容器 + 4 泵定义仍由 `docs/reports/P12-E07_COMPLETE_REPORT_2026-09-08.md` 定位；本次没有重写这些族，也没有把其旧运行日志当当前复验。

## Behavior preserved

完整流体组件与 long 存量守恒；simulate 不改存量/接收面；原有 Bronze 900/450 规则；纯 core 压力模型；分面 cover 权限；相邻普通容器的真实 capability；带宽、输入面抑制、锅优先以及拆除先排放。1/4/9 通道严格保存，未来/损坏 schema 在提交前拒绝；失效旧 BE/capability 不因新 BE 载入而恢复能力。

## Intentional differences

沿用 D039 的固定方向顺序、D119 的不支持介质在入口拒绝策略与 D159 三运输 lane 并存，不统一 Bronze/catalog 类。现代 schema 不承诺读取原始 1.7.10 世界。

原版炼药锅只接收完整身份等于默认 `minecraft:water` 的水；带自定义 components 的水保持在管内，避免将身份数据转换为只有水位的方块。该明确边界不通过丢弃 components 实现“兼容”。

## Validation

- 最新候选 javac 使用已安装 JDK 21 绝对路径，退出 0。默认 PATH 未提供 javac 的初次启动 127 是环境命令错误，未计入行为 RED。
- 初次 focused：32 项中 30 PASS、2 FAIL。其中 Controller 期待搬 450、实际 0 是真实产品 RED；另一个 fixture 错把 1025 cover controller 当裸面全局闸门。修正为 NORTH 实装 Shutter 后重跑 6 项，只余 Controller 450/0 真实 RED，未改 cover-only 生产语义。
- 完整 native RED：588 项，582 PASS、6 FAIL，报告 complete、311.501 秒、退出 1。失败为 4 个既有 normal-terrain/跨进程环境前提、正向 Bronze→catalog tank0 缺陷，以及反向测试错误 oracle。其余新增 5 个 fluid native PASS。
- 反向 oracle 更正依据既有 `FluidPipeFlow`：source 900、target 100，share=500，第一轮搬 400，source 剩 500 高于 capacity/2=450，第二轮再搬 50，因此实际应 source 450/target 550；不是修改生产以迎合结果。既有 `FluidPipeFlowTest.nearlyBalancedPipeReceivesOnlyAvailablePressureAndSpace` 同样锁定第二轮规则。
- 窄修后 focused GREEN：core 112、NeoForge 215，合计 327/327 PASS，0 failure/error/skip；两任务实际执行。包括新 matching-before-empty 测试：source 600、target matching 100，原空槽不变，完整 beta 身份以 350/350 结束，再次调用搬 0。
- 本次 native RED 的 28 个既有 E07/泵/装卸/10061 原生测试类，逐实际 ID 映射 71/71 PASS；包含真实物理中间区块卸载恢复，不是照搬旧“50/50”计数。
- 统一 native GREEN 首轮：游戏 Java 在 112.393 秒以 137 退出；无 Java OOM/hs_err/hprof，当前环境不暴露 cgroup OOM 计数，原因未证实。正式报告 invalid、无 COMPLETE/results.xml，不计为通过或行为 RED。
- 同源恢复：全量源码 sha256 校验一致；只把 Gradle 堆由 3 GiB 降至 1 GiB、worker 由 2 降至 1，游戏保持 4 GiB，其他域暂停本地 JVM 新任务。正式 native 报告 complete，309.101 秒，593 项中 588 PASS / 5 FAIL，退出 1。新增 catalog fluid 7/7、LU 5/5、上述既有流体域 71/71 全部 PASS。
- 正式逐 ID compare：修复两个 fluid 失败、增加五个通过 LU 测试，missing ID=0、required 改变=0、既有失败消息改变=0；唯一 unexpected 为 SolarPanelGameTests.frontReceiverConsumesAndRoofNeighbourImmediatelyBlocksThenRestores（拆掉屋顶后 stored 仍 16），另四项是原有环境前提。整体比较未绿，Solar 原因交能源模块定位。重跑前后源码快照全部一致。

首轮运行使用游戏堆 4 GiB、Gradle 3 GiB、两 worker；成功完成的同源重跑使用游戏 4 GiB、Gradle 1 GiB、单 worker，均无 parallel/configuration cache。native 使用正式 `qa/gametest_gate.py run --timeout 900 --report-dir ...`，保持所有 required 标志与原始失败，不添加 allowlist。

## Documentation updated

本报告。`LEGACY_MAPPING.md` / `DECISIONS.md` / `PARITY_MATRIX.md` 的包级聚合由 B04 owner 统一追加，未由本 worker 覆盖其他域内容。

## Risks / TODO

- 流体阶段 native 全绿，但整体组合仍有一个新 Solar 屋顶恢复失败；不将它归入既有基线或宣布整轮 GREEN。全包 `test` / `build` / 生成和客户端组合门由 B04 owner 后续统一验证。
- 4 个 normal-terrain/真实进程重启前提不能由 flat 同进程候选“豁免通过”。
- 新 head 仍需独立 PR 审查；阶段发布不等于整包完成，本工作不合并 PR。

## Next task

B04 owner 继续本包统一候选验收与审查；不开始下一交付包。
