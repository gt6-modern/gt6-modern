# B04 储存运输与自动控制：实施计划（2026-10-08 UTC）

日期：2026-10-08 UTC。代码核查基线：`034dc787c57359a5e0438d03c74a578c9419b874`（仅认领文档，运行代码同 `f350810f`）。固定 legacy：`3703e40308c8c030763fd6297dea8b210d2a77b1`。本计划细化现行 B04 范围，不增加交付包或改变其他包职责。本次为静态审计，没有把旧验收冒充当前重跑。

## 1. 交付责任与边界

领取现行计划中的完整 B04：物品/流体储存、管道/电线、泵、tap/funnel/nozzle、覆板、sensor/computer/portal、控制型 placeable；每个实际族同时负责获取/配方、交互/界面/模型/文本、版本化保存、服务端权限与守恒验收。阶段修复不是整包完成。

不重新实施 B00 恢复，不合并 D159 保留的三条运输 lane，不重修已关闭 #340，不进入 B01 世界生成/钻机、B03 轴齿轮和动力算法、B07 公共多方块、B08 核物理或 B09 地牢内容。普通储存类型即使被地牢使用仍按 B04 管理，地牢摆放/loot/钥匙剧情属于 B09。模板注册和共同 ID/提供方问题按 B00 共享合同协调，不能在领域内另造别名表。

## 2. 完整端到端矩阵

| 交付面 | 已有可继承实现 | 已证实缺口 | 当前必须验证/闭合 | 归属 |
|---|---|---|---|---|
| 图与生命周期 | TransportGraph、TransportLevelGraph、Gt6TransportNetworks；局部邻域与chunk索引；拓扑不另存 | 图本身不执行所有媒体搬运 | 放置/拆除/转向/区块卸载与新BE重建，跨维度隔离；保留增量更新 | 运输与物品储存模块 |
| Brass item lane | 独立库存、加权路由、普通容器capability、侧配置；已存在真实搬运 | 不把catalog未实现误说成Brass缺失 | simulate→execute、残量、路由环/堵塞、预算、多人/断连、拆毁掉落 | 运输与物品储存模块 |
| Bronze fluid lane | 900mB存储、450mB/t边流、实际压力/事务搬运、蒸汽机正面规则 | 不把catalog未实现误说成Bronze缺失 | 完整FluidStack组件、方向、守恒/rollback、卸载恢复和拆毁 | 流体模块维护现有流体lane；公共图归运输与物品储存模块 |
| catalog item/fluid lane | 全目录约束、reserve/accepts、材质proof、分面与连接几何 | 限额层不是资源移动；当前无普通机器/容器端到端搬运闭环 | 在保留三lane前提下补真实端点桥接、预算/事务/过滤、普通容器连接；不复制Brass/Bronze整类 | 运输与物品储存模块网络，流体模块提供流体端点合同 |
| EU wires/cables | core导通/损耗和tick计数；目录与世界壳 | catalog未接机器NATIVE_PACKET_ENERGY；BE缺实际转发和过载后果 | sink实际接收量、每段损耗、拒收不扣、环/分支、超压/超流burn counter和绝缘危险按源码落地 | 运输与物品储存模块 |
| RU/轴接口 | core原生RU约束和目录 | catalog桥接未证明；完整轴/齿轮在B03 | 仅保留B04传输接口，不代做B03轴/齿轮；真实提供方联调另记 | 运输与物品储存模块/B03边界 |
| redstone wire | runtime signal字段、弱输出 | 未见邻居采样/网络传播；catalog缺强输出 | 六面源/消费者、传播/更新、卸载归零；#344只补cover强输出委托，网络信号另验 | 运输与物品储存模块；#344窄方法暂由控制与集成模块 |
| laser/logistics wire | 目录/类型/连接壳 | LASER_WIRE没有energyFamily，transferEnergy拒绝；logistics仅资格不等于真实路由 | 源码的LU无损转发；logistics与实际controller/extender/储存共同闭合，禁止空capability宣告完成 | 运输与物品储存模块与传感与数据控制模块 |
| 普通物品储存 | storage_item目录、通用machine壳 | 当前MachineBlockEntity无storage_item runtime，rawItemHandler没有真实储存；44目录行还含未展开注册模板，不能当变体总数 | Chest/Locker/Drawer/MassStorage/Bookshelf/BottleCrate/Hopper/Queue/Filter/Inserter等逐源闭合容量、GUI、物品身份、获得和掉落；材料循环登记需共享生成窄窗口 | 运输与物品储存模块 |
| 长距物品10060 | 目录/资产引用 | E07明确未交付item pipeline，当前未见独立运行时/路由 | 独立实现物品端点/路由/占用失效/停止/卸载守恒，不能把fluid10061验收借来 | 运输与物品储存模块 |
| 88流体储存+4泵 | #204完整E07族；40 Cell、各桶/小容器、流体管10061；专用runtime、portable、饮品/雨水、长容量；#374补专用drum nozzle | 尚无证据需要整域重写 | 对当前组合树复验；历史50 GameTest/客户端为旧候选证据。四种长距管段的真实获取/loot/创造栏入口待跟踪，未定性缺陷 | 流体模块 |
| tap/funnel/nozzle | 显式宿主、exclusive session、restoreExactly、材料/气液策略 | 具体缺口应由当前回归定位，不批量重构 | 普通容器与专有host边界、错误面/满槽/堆叠拒绝、组件身份、rollback、密封、工具磨损 | 流体模块 |
| 覆板资源权限 | PolicyGatedItem/Fluid、SideAttachmentComponent、安装配置拆除、保存/同步、宿主资格 | #344查询面与物理面相反；item1005机器开停未接 | 六物理面弱/强消费者、缓存失效/邻居更新；1025仅控制cover，手动stop保留；实际源族选择正确 | 控制与集成模块 |
| sensor测量 | 8模式core、mode/setpoint持久化、机器tick/邻居通知 | 21类全构造无类型SensorRuntime，先fluid后items；单位/stack/weight错，非容器缺测量 | 类型选择、实际来源、双朝向/工具面板/平均/hex/显示同步，逐类源法则；不要把类名当行为 | 传感与数据控制模块 |
| USB/HDD switches | 两个computer目录与资产 | 无专属runtime、库存/data/tier/selector和配方consumer闭环 | USB16物理槽；HDD1盘16数据区；读写/清除/复制、tier、邻机cable通知与真实选配方；不造扫描器consume兼容 | 传感与数据控制模块后续 |
| portal | D149/D151 pairing、激活、item/fluid/native relay、next-tick redstone+20tick debounce、生命周期清理 | 不预设重写 | 跨维度重载/断链/替换、cover gating、完整资源身份与无重复；保留已裁定模拟差异 | 传感与数据控制模块回归优先 |
| 控制型placeable/extender | 目录/模型；若干专属类型已有 | 尚不能将目录证明为实际控制链 | 逐loader登记确定自有控制类，按用途验证filter/selector/extender/bridge真实端点，和storage/logistics共验 | 传感与数据控制模块/运输与物品储存模块同一包协调 |
| 自有配方与呈现 | 已有原图/模型/翻译及生成设施 | 导入资产不代表实际界面/显示；生存获取未逐族闭合 | 本包真实材料/零件提供方、菜单/状态/本地化、资源reload、客户端观察；不更改他人共享provider | 各域提供增量，控制与集成模块整合 |

### 必须保留的源码/文档差异

D142 已落地（PR #686）：`EnergyConductionResult`/`EnergyConductor` 不再携带 `overloaded` 或 `transferredPackets`，段级传导只按普通段损处理；legacy 的 overload 语义仅体现为 `ElectricWireState` 的 burn counter（16 上限、512 distinct-tick 衰减、phase 2），由 `ElectricWireStateTest` 覆盖（`sixteenBurnsAndStaysDue`、`decayEvery512DistinctAdvancesAtPhase2`）。B04 仍须在真实电线闭环中按源行为处理；不得把本段当作“已完成全部电线语义”。

## 3. 技术模块和文件写入边界

### 控制与集成

负责 core/attachment、neoforge/attachment、item1005机器开停及公共机器壳的必要接入。item1025继续只控制cover，不覆写已有手动stop。当前#344修复仅涉及SideAttachmentInteractions与CatalogTransportBlock.getDirectSignal的强输出委托；后续运输变更须保留该增量。

MachineBlockEntity/CatalogTransportBlockEntity目前只通知直接邻居，Brass/Bronze还通知邻居的邻居。这不是已经判定的缺陷。验收须覆盖“cover→实体导电块→第二格灯”的强输出安装/拆除/刷新；只有真实失败才调整通知边界。

### 运输与物品储存

负责core/transport、neoforge/transport、物品储存与10060长距物品管线的运行和自有测试。三条lane保持独立。Brass、Bronze的已验收普通capability接入、侧配置、蒸汽机正面规则、注册ID、几何不能因补catalog而改变。导线实际消费所需的core/energy窄改动应登记，不接管B03发电/转换/轴齿轮算法。capability注册优先在已有Gt6TransportCapabilities增加本域端点，避免无必要扩大Gt6MachineCapabilities修改。

### 流体储存与装卸

负责CatalogFluidStorage及各专用容器、Barrel、FluidTap/Funnel/Nozzle、LongDistanceFluidPipeline、RotationalPump和现有Bronze流体lane。首先复核当前树既有E07实现，按证实缺口修复。普通容器适配、完整FluidStack组件、exclusive session、restoreExactly与long容量不能通过统一基类改写而丢失。

### 传感与数据控制

负责core/machine/sensor、SensorRuntime及类型化采样、自有测试；后续USB/HDD、portal与控制型placeable。物品/流体/世界来源采样可先实现；公共机器壳接入串行整合。USB/HDD按独立的完整功能阶段推进，不能作为sensor补丁附带壳实现。

### 共享文件

公共入口同时只允许一个明确登记的写入者：MachineBlock/MachineBlockEntity/CoveredEnergyBlockEntity、Gt6Blocks/Gt6Items/Gt6BlockEntities/Gt6MachineCapabilities、Gt6Client/Gt6Menus及必要的数据生成/语言入口。各模块提交精确调用点和增量，禁止整份旧文件覆盖。

当前认领仍以CLAIMS为准。B01的Gt6DataGenerators、StarterBlockStateProvider、StarterItemModelProvider、CatalogMaterialBindings、reviewed universal/progression派生与Cutter fixture窄窗口保持不变；B10的MachineBlockAssetsProvider、相应模型/纹理/测试/provenance及#375/#378/#379保持独占。需要这些入口时先协调并登记，不建立第二套公共生成机制。聚合账本沿用B00的显式授权与交接边界。

## 4. 分阶段实现和验证

1. **覆板方向与真实机器控制**：#344按legacy宿主L405–415，在红石查询边界只转换一次物理面；六面弱/强真实消费者、安装拆除和重载验证。随后独立闭合1005机器开停，保留1025、手动stop、#340信号源资格。
2. **类型正确的传感器**：先闭合物品/stack/流体单位和当前可用来源；随后是重量、光照/时钟/温度/TPS/玩家数、面板/平均/显示/持久化。实际提供方缺失的能源/核测量单列依赖。
3. **储存和运输端到端链**：先继承现有Brass/Bronze/E07行为，再补catalog搬运、普通物品储存、10060和电线/红石/LU/物流真实消费。图、端点、事务和控制在同一链上验收。
4. **数据与控制端点**：USB/HDD、selector、邻机配方数据消费、logistics/extender/bridge；portal优先重验已有D149/D151合同，只有实际差异才改。
5. **本包组合候选**：获取/制造→储存→装卸/运输→过滤/控制→实际消费，自有UI、模型、文本、版本化保存、服务端权限及多人行为一起验。

每阶段采用能直接揭示该缺口的最小回归。修复应证明原实现失败与修复后通过；新增功能验证实际新行为。不要求每个已正确的族重复制造RED，也不把编译/环境失败当行为RED。复用仍适用的source与测试证据，受改动影响的路径重跑。

必要检查：focused core/adapter测试；真实NeoForge消费者与服务器交互；拒绝/simulate无副作用、精确rollback、组件身份、失效缓存、正常/断开/卸载路径。出现新增生成资源时使用正式生成器重复运行，第二次written/removed为0，检查受影响产物，不直接手写生成lang或跳过生成。

本包候选需运行`./gradlew test`、`./gradlew build`、适用完整GameTest及逐ID比较，记录实际commit/构建产物和执行/缓存/skip口径。`qa/gametest_gate.py`按README捕获和比较完整summary，历史失败条数不能充当本轮通过标准。保留环境前置红的准确分类，不弱化required或allowlist。

实际验收包含：普通容器与专有端点、六面、持续多tick、分支/环路/拒收、保存与新BE恢复、真实chunk卸载/恢复、专服重启、两玩家/关闭UI/断连、拆毁和掉落。UI/状态/模型/en_us/zh_cn/资源重载需实际客户端观察；B01的视觉安排不自动改变B04门槛。

阶段PR不等于整包完成。本轮交付代码候选与独立审查材料；合并及合并后main组合验收属于后续经授权的交接步骤，本计划不自动执行这些动作。

## 5. 传感器来源合同与依赖

- 当前SensorRuntime无entry参数，MachineBlockEntity给全部SENSOR同一runtime，measure先fluid再items。必须按目录legacyClass选择语义，不能让Itemometer在双capability目标上读流体。
- Itemometer读取访问侧可见槽sum(count)，Stackometer为非空stack数，max分别为可见容量与槽数。Weightometer四类使用真实材料重量与源单位，不能把count当质量；未知身份不得编造质量。
- Fluidometer为mB；Bucketometer除1000；KiloBucketometer除1,000,000。Gibbl/KiloGibbl读取压力而非流体存量。
- Luminometer为目标位置亮度，max15；Chronometer为((worldTime+6000)%24000)*60/1000，max1440；TPSmeter按20tick窗口，单位为百分之一TPS，max2000；PlayerCounter为服务器当前/最大人数；Thermometer优先温度接口，否则位置环境温度，无最大来源时max0。
- MultiTileEntitySensorTE:119–160定义server-post采样、环形平均、当前max与显示/比较模式；比较模式显示setpoint，不能统一显示raw value。L204–245定义hex、平均窗口、工具与reset；MultiTileEntitySensor:63–96定义保存与双朝向。现代表示保持版本化、客户端显示与服务端权威。
- Geiger读取reactor上一周期中子sum/棒最大值；Tachometer读取轴/齿轮上一周期传输；Electrometer读取电线统计；Laserometer读取激光统计。电线统计依赖本包真实路由，轴/齿轮依赖B03，核来源依赖B08。没有实际提供方时保持明确待集成，不能以合成值或恒0宣告完成。
- 多方块目标解引用只复用B07现有part路由。外部模组测量兼容保持B14（原 B12）边界。
- USB Switch为16个物理USB槽；HDD Switch为1个盘、16个数据区。来源为TileEntityBase08DataSwitch和两个子类，要求tier、copy/clear、selector模式、相邻USB-cable通知及真实机器选配方；不把消耗USB的scanner当普通读取者。

## 6. 证据与完成边界
- [现行B04范围/解锁/DoD](https://github.com/gt6-modern/gt6-modern/blob/034dc787c57359a5e0438d03c74a578c9419b874/docs/plans/PROJECT-DELIVERY-2026-10-03.md)
- [认领与当前锁](https://github.com/gt6-modern/gt6-modern/blob/034dc787c57359a5e0438d03c74a578c9419b874/docs/coordination/CLAIMS.md)
- [运输层约束与真实lane区别](https://github.com/gt6-modern/gt6-modern/blob/034dc787c57359a5e0438d03c74a578c9419b874/docs/architecture/TRANSPORT_GRAPH.md)
- [#344源级方向审查](https://github.com/gt6-modern/gt6-modern/issues/344#issuecomment-5917979089)
- [#340关闭及真实红石线证据](https://github.com/gt6-modern/gt6-modern/issues/340#issuecomment-6001050380)
- [#374最终已合并接口证据](https://github.com/gt6-modern/gt6-modern/pull/374)：3,036 Java、53 Python、双515 native且各4个flat环境前置红、47,288生成文件零变化。当前代码至认领base无运行变化，但本轮未重跑。
- [E07旧完整报告](https://github.com/gt6-modern/gt6-modern/blob/034dc787c57359a5e0438d03c74a578c9419b874/docs/archive/reports/P12-E07_COMPLETE_REPORT_2026-09-08.md)：88+4、50 native、旧1615 fresh Java、6向客户端；#204已合并，只证明报告明确的旧候选。
- [#302 sensor恢复](https://github.com/gt6-modern/gt6-modern/pull/302)、[#272 portal中继](https://github.com/gt6-modern/gt6-modern/pull/272)、[#346预算宿主](https://github.com/gt6-modern/gt6-modern/pull/346)、[#301区块运输回归](https://github.com/gt6-modern/gt6-modern/pull/301)均已合并。预算直接API/null-level测试不是整网实际搬运测试。
- legacy源码统一引用 `https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/` 下相对路径；现代路径统一锚定本文件基线，实施后替换为实际候选证据。


所有历史运行结果仅证明其标明的候选和环境，本轮静态审计不构成新的运行验收。完整包关闭要求自有行为、获取/消费、呈现、保存和适用生命周期有证据，明确依赖被真实集成或有已接受的范围决定，并完成后续独立审查、授权合并及main验证。若B03/B08等真实提供方尚缺，则保留精确集成待项，不宣布COMPLETE_ON_MAIN。
