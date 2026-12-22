# B04 容器传感器阶段验证（2026-10-08 UTC）

## Task

B04 储存运输与自动控制中的容器传感器完整运行阶段。继承 P12-E08 的模式/保存和邻居通知，修正五种已注册传感器的实际采样类型。本报告不声明 B04 整包完成。

基线为 `034dc787c57359a5e0438d03c74a578c9419b874`；类型化基础提交 [13c50a2](https://github.com/gt6-modern/gt6-modern/commit/13c50a2e07f5e87e47eae1068ae58c46c571f593)，实际接线提交 [93161a9](https://github.com/gt6-modern/gt6-modern/commit/93161a935b555cfe2234e71126e7439b96ae3c55)，最终测试 oracle 修正 [383bb51](https://github.com/gt6-modern/gt6-modern/commit/383bb51ce524bf422d0f86dbef336c00b3dbbbfa)。

## Changed

- 31004 Itemometer按物品数、31005 Stackometer按非空stack数采样，后者maximum为可见槽数。
- 31006 Fluidometer、31007 Bucketometer、31022 KiloBucketometer分别使用mB、总mB/1000、总mB/1,000,000。先求多tank总和再除；用long累加。
- 从真实目录的简单legacyClass名一次确定类型。Itemometer不再优先误读目标的流体capability，流体类型也不读物品handler。
- MachineBlockEntity实际tick使用目录派发；删除旧fluid-first过渡路径。未实现类型明确报告不支持、读数为空，不把伪造的(0,0)用于FULL模式。支持类型的真实空来源仍为(0,0)。
- 保留mode/setpoint保存；测量值不作为存档事实，载入后由下一次实际tick重新测量。
- 两个旧fixture以前用SENSOR.findFirst取得31000 Thermometer，却验证胸箱物品采样/信号。本次仅将fixture固定为31004 Itemometer，原断言保留。

共10个sensor相关路径：2个core语义类型、1个core测试、平台采样器与SensorRuntime、MachineBlockEntity窄接线、1个新适配器测试、1个新GameTest类，以及上述2个旧fixture。未修改机器配方、portal、覆板或动力算法。

## Legacy references

固定 `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`：

- `gregtech/tileentity/sensors/MultiTileEntityItemometer.java`、`MultiTileEntityStackometer.java`：可访问库存、物品数/stack数及maximum。
- 同目录 `MultiTileEntityFluidometer.java`、`MultiTileEntityBucketometer.java`、`MultiTileEntityKiloBucketometer.java`：多tank总和及除数。
- `gregapi/tileentity/machines/MultiTileEntitySensorTE.java`：模式计算与信号改变时的邻居通知；`MultiTileEntitySensor.java`：配置保存及方向。

## Behavior preserved

采样只读，不插入/抽取/填充/排放资源；类别与单位不能互换。真实capability分面仍由现有现代接口决定。模式切换、服务端权威、信号更新及mode/setpoint存档继续沿用现有路径。原生测试使用注册方块、真实Chest/Infinity Drum、生产ticker、灯和新BE重载，不以直接调用SensorState.tick制造测量。

## Intentional differences

未增加平衡修改。Itemometer沿用现代“各暴露槽limit求和”合同。NeoForge 21.1.230的InvWrapper.getSlotLimit直接返回底层Container.getMaxStackSize；Minecraft1.21.1该默认值为99。因此真实胸箱maximum为27×99=2673，并非测试最初假设的27×64。

修正后的oracle独立读取底层Container的槽数与maximum，仍断言27槽、128件和采样不改变源物品。没有把生产limit改成64，也没有删除失败用例。

## Validation

| 门 | 实际结果 |
|---|---|
| Focused JVM | 33/33通过，0 failure/error/skip：core类型/目录8、NeoForge采样11、既有平台14；1分9秒 |
| 原生A | 完整532 IDs，527通过，5失败：4个已有环境前置红，1个上述容量oracle错误；317.618秒；进程保留非零 |
| 原生B | 完整532 IDs，528通过，仅相同4个环境前置红；新增9项全部通过；321.230秒；进程保留非零 |
| B相对A逐ID比较 | 通过：唯一转绿为itemometersumschestcountsagainstslotlimits；无新增/变更失败、无丢ID、无required变化 |
| B相对#344原生基线 | 通过：继承全部523 IDs，新增9项通过；无新增/变更失败或丢ID |

两次原生均使用原样qa/gametest_gate入口，COMPLETE、discovered.tsv、results.xml与whole-run摘要一致。没有改required、排除项或失败白名单。B的9个新例覆盖五类实际读数、真实空来源、灯随物品增减更新、未支持Thermometer、保存后新BE重载/重新测量。

四个仍失败的前置条件：
- `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`：需要正常地形。
- `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`：需要自然矿物与实际卸载场景。
- `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`：需要正常石层世界。
- `verifytreeproductsafteractualserverrestart`：拒绝同JVM准备/验证，需真实服务器重启。

这是继承的环境门，不能宣称完整GameTest全绿。历史正常地形/重启证据不在本轮重跑。

最终原生B冻结的2047个Java源码清单SHA-256：`0647ea064948a7fc2576a66fc4a34d10ec4119762023094c8df49c195989549f`。B于18:03:28 UTC完成；交接后1005于18:04:47修改了3个附件core文件，因此该源码清单只归属本轮冻结候选，不代表之后工作树保持不变。sensor的最终10文件与冻结身份一致。新GameTest文件SHA-256：`d2ee39a073316e99dec6c115625aa11ce371adb48b702e32f40edf5302e1785b`，与已发布383bb51一致。

运行环境：Azul Java21.0.12.1+1、Gradle9.2.1、NeoForge21.1.230；游戏JVM4GiB、Gradle3GiB、2 workers、关闭parallel/configuration cache。测试发生于内容核对的本地组合树；原生summary里的基线Git标识不是后续WIP提交的自动测试证明，以上文件身份用于对齐实际候选。

33项focused计数是在该次完成后读取的XML结果；NeoForge XML已另存，core默认XML随后被下一阶段验证覆盖，不能用当前默认目录冒充本轮原件。33项focused发生在容量oracle修正前；其生产/单元测试输入未变。最后改动仅为新原生测试的capacity期望，已在原生B重新编译并执行。

## Documentation updated

本报告与B04实施计划。CLAIMS已记录sensor派发/fixture的窄写入窗口。本阶段未额外修改全局账本或声明其他包完成。

## Risks / TODO

- 本轮未运行完整`test`/`build`；这些门由后续1005合并后的组合候选统一执行，不能以33项focused代替。
- 未运行实际客户端视觉、双朝向/工具面板/平均/hex完整交互、单独服务器重启或完整多人验收。
- 世界流体fallback、重量/压力、光照/时间/温度/TPS/人数与能源/核来源仍待后续真实实现。Thermometer不支持测试是当前边界检查，不是温度功能的替代品。
- 重量必须区分legacy prefix.mWeight与mAmount；源元数据未闭合时不伪造重量。
- B04其他储存/运输/USB/HDD/控制端点和跨包实际提供方仍按完整矩阵推进。

## Next task

继续同一B04包：1005机器开停与组合验收；并核实下一批可直接使用平台来源的传感器。后续独立审查、合并及main验收需按授权交接执行，不由本报告触发。
