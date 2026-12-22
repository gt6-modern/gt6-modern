# P12-E07 完整流体储存与输送完成报告

## Task

P12-E07 — 完整流体储存与输送。**COMPLETE CANDIDATE / 尚未发布。**
BASE `1243eebd`，分支 `agent/codex/ten-e07`。范围固定为88个fluid_tank注册和4个既有fluid_pump注册，以及必要的4种真实长距流体管段。所有源规则来自固定旧版 `3703e40308c8c030763fd6297dea8b210d2a77b1`。

## Changed

核心新增完整材质储存定义、long容量状态、桶模式/发酵时钟、饮品与六项身体计数状态、长距流体网络。平台接入真实注册、完整流体组件身份、版本化NBT、便携物品、附件事务、自动流动、饮用与工具/爆炸效果、雨水和取源、真实区块生命周期。共享注册文件只含本域增量。

| 族 | 完整注册分母 | 当前内部证据与剩余项 |
|---|---|---|
| Cell | 32600–32639，40个 | 全族容量/材质proof/热限、物品64堆叠与放置守恒、顶部附件、形状和同步已GREEN；真实客户端已验证6种代表材质、empty/water1/1000/Cu1、同一客户端BE动态更新、plunger磨损、发光/普通、F3+T reload及物品/放置模型；filled Cu1手持后真实Shift放置与服务端molten_copper1也已单独取证 |
| 木桶 | 32733/32752/32753/32754/32714/32109/32019/32008/32010/32009/32016/32734/32017/32018，14个 | 完整定义、附件、模式和便携共用实现已GREEN |
| 塑料桶 | 32715，1个 | 完整定义及桶生命周期已GREEN；拒绝不可承受的魔法发酵产物 |
| 金属桶 | 32102/32064/32716/32070/32020/32093/32022/32023/32090/32742/32087/32717/32718/32083/32063/32024/32719/32021/32066/32067，20个 | 含旧3鼓回归和Infinity100亿mB真实便携全生命周期GREEN；其余使用完整源定义，不是仅3鼓升级 |
| 物流桶 | 32072，1个 | 100万mB、过滤身份及模式拒绝规则已GREEN |
| 管线端点 | 10061，1个 | 4实段、完整路由与真实物理卸载恢复11项GREEN；审查修复已完成24项unit与4项endpoint GameTest，root GPT-6定向复审0C/0I；正式六向资源及真实客户端north/south/west/east/up/down观察均已完成 |
| 量杯 | 32738/32743/32744/32077，4个 | 源材质policy、限量、完整身份与附件rollback、便携放置GREEN |
| 气瓶 | 32055/32056/32057/32078，4个 | 源气体/热限与身份、限量、便携放置GREEN |
| 杯/壶/保温罐 | 32739/32740/32737，3个 | 各合法入口、真实饮用、雨水/取源/炼药锅及存量守恒GREEN |
| 泵 | 16001–16004，4个 | 复用既有泵；4档真实有限水源泵送接新端点组合GREEN，不重写已验证泵 |

上述前9行合计88，泵另4。全域规则定义与代表性实际生命周期测试分开表述；并不宣称92个ID分别都有一条独立GameTest。

饮品正式生成保留345个源登记：280条运行时投影、65条缺失外部身份的兼容分类。六计数机制为E07唯一实现，F05消费共享接口而不复制。新增17个本域翻译键，正式生成的en_us/zh_cn仅提取对应增量。

必要的共享流体纠错不新增流体：681个身份保持不变，258条每材料单位量修正、423条不变；184个自动熔融、48个染料、12个显式熔融工厂、14个显式登记。257条1000→144，唯blaze9000→1296；逐流体其它字段零变化，152个固定容器和别名数组完全相同。已有储罐的绝对mB、容量和存档schema不重缩放。四条既有化学配方的13个量字段和两条汞洗模板为必要下游；正式双生成/verify、24项回归、窄Tap边界及内部pin `bbc1f53a...` full1529均已闭合。

## Legacy references

- `gregtech/loaders/b/Loader_MultiTileEntities.java`：完整88+4登记；Cell约1780–1809、容器2094–2104、桶2136–2171。材质逐ID矩阵由对应定义/全族测试锁定。32070实际为MT.Desh，不是Steel。
- `gregtech/tileentity/tanks/MultiTileEntityCell.java`：41–43分层材质/液体；51–53三盒；70–72形状；原64堆叠与忽略玩家碰撞放置语义。
- `gregapi/tileentity/tank/TileEntityBase08Barrel.java` 与 `TileEntityBase08FluidContainer.java`：储存proof、附件、portable、工具work、自动流动、密封/发酵、250mB饮用与效果。
- `gregtech/tileentity/tanks/MultiTileEntityJug.java`、`MultiTileEntityCup.java`、`MultiTileEntityThermos.java`、`MultiTileEntityMeasuringPot.java`、`MultiTileEntityBarometerGasCylinder.java`：各容器入口、降雨、有限/无限取源、量限制与存储属性。
- `gregtech/tileentity/tanks/MultiTileEntityLongDistancePipelineFluid.java` 及其继承链：目标背面、方向/停止、材料管段、热限、路由与占用失效。只实现fluid，不实现item pipeline。
- `gregtech/loaders/a/Loader_Fluids.java` 的345个DrinksGT登记、`gregapi/data/CS.java:1504` 的DrinksGT表和 `gregapi/item/multiitem/food/FoodStatDrink.java`：饮用元数据；`gregapi/player/EntityFoodTracker.java`：六计数、衰减、效果和绝对过量伤害；UT真实药水构造第四参数映射ambient，外部效果不伪造替代。
- `gregapi/data/CS.java:129`、`FL.java:1074–1085`、`OreDictMaterial.java:1249–1273/1307–1310`：L=144、默认熔融L/蒸气8L/等离子L²与按注册量的单位转换；普通液体/气体1000及显式504/100保持。
- `gregtech/loaders/c/Loader_Recipes_Chem.java:156/179–181`、`Loader_Recipes_Ores.java:423–424/465/469`：四条化学材料量、汞U/U9、先ceil(perUnit/72)再乘副产物数量。字面FL.make的1mB不改。
- `gregapi/render/BlockTextureDefault.java:174–199`、`BlockTextureFluid.java:76/107–136`：材质GLOWING与流体自身最小亮度不是同一规则；8张Cell图为已核CC0、非logo固定源资源。

## Behavior preserved

服务端拥有全部状态变更权；模拟不变更实际存量。long核心保留Infinity100亿mB并以int有界调用桥接NeoForge，状态带完整流体身份而非仅注册ID。版本化恢复先验证再提交，旧portable schema仍可读；非法模式/身份不清空live状态。多物品堆叠拒绝流体变更，放置/掉落和余下物品分别守恒。

桶附件开启后保持原子性；密封禁止填入，工具先校验共享typed state与work换算，再提交世界动作和磨损。发酵使用F08真实配方索引，不以虚构MAX流量查找；时钟、比例、零产出消耗和中途新BE恢复已验证。普通饮用须先精确支付250mB；中断/不足不应用效果，牛奶清除后再应用饮品自身效果。爆炸饮品使用真实世界爆炸和明确伤害类型，过量伤害通过盔甲/Resistance控制验证。

管线仅发现已加载世界区域，原地拆除、转向、停止、环、卸载、真实新区块/新BE恢复均验证。发现因区块不可访问而截断时，仅重新检查该扫描的未可访问边界；恢复后按需重扫，不强制加载、不每tick全图重建。路线/占用不写入存档。

## Intentional differences

沿用既有D119入口拒绝策略：容器不能承受的气体/酸/魔法/热属性在入口原子拒绝，不改成腐蚀、泄漏或破坏世界。该差异不是本包新增。

沿用D072的vanilla water显式别名投影，不注册虚构owned water。Growthcraft灌溉、IC2作物、Thaumcraft坩埚及缺失外部饮品/药水保留兼容边界，不用vanilla farmland或其它效果冒充。现代版本化存档不承诺直接读取1.7.10世界。

L=144恢复属于旧移植错误更正，**不是新平衡或有意归一化**；D133没有为该纠错虚构新差异。

## Validation

所有Gradle/真实专服验证由独立两位validator在192.168.88.9 Docker执行；本机只做读取、窄编辑、JSON差集和diff空白检查。以下组有重叠，不相加成虚假的独立测试总数。

| UTC / 证据 | 实际结果 |
|---|---|
| 15:35:53 drink正式生成/verify | 2→0、catalog/generator/parser共4 GREEN；345登记完整分类 |
| 17:04:08 `e07-zero-physical-boundaries.log` | 发酵base/zero/midreload3 GREEN、泵4 GREEN；当时物理管线恢复未GREEN |
| 17:18:33 `e07-tools-effects-green.log` | 15 GREEN：12小容器工具/反馈、真实爆炸、饮用6、桶工具3、过量2 |
| 17:17–17:18 正式runData | 整个验证lane写20952→0；不是E07独占文件数 |
| 17:25:08 current122独立unit | 37中30 GREEN/7真正RED；不回放旧未测试Cell/Mode快照 |
| 17:38:51 `e07-adjustable-green.log` | 5 GREEN：全部4量杯/4气瓶真实便携生命周期2+工具回归3 |
| 17:45:02 identity/sync | 19 GREEN：policy、完整组件身份、旧schema、rollback、Cell同步/形状、便携/附件 |
| 18:49:01 `e07-physical-frontier-green.log` | 11/11 GREEN，真实物理卸载/恢复在原断言下闭合，34秒 |
| 每材料单位源量 | 真源RED后正式两个独立JVM同digest、verify、generator2 GREEN；目录驱动汞副产物18/2 GREEN |
| 四化学/汞洗 | 17:51:18三方法真实RED先于候选；固定776独立lane正式双生成/verify及Chem7+Ore17共24 GREEN，精确两正式产物已回填 |
| 流体单位定向独审 | 0C/0I：亲比681身份/258量/152固定容器、正式TSV、Chem13量与Hg顺序及24项XML；窄Tap与内部pin `bbc1f53a...` full1529已固定通过，但不替代E07整包独审 |
| Cell mesh/binding/lighting | 原mesh3 GREEN；修正事件构造夹具后Lighting2/Binding2真正断言RED，对应生产修复后原7+Sync1回归GREEN；实际客户端证据另行记录，不以单元测试替代 |
| 20:08–20:13 Cell真实客户端 | 6种注册Cell、SS empty/water1/1000/Cu1、同一客户端BE的0→1→1000→0→Cu1、真实plunger磨损1、普通/3种GLOWING、F3+T资源重载和4种管段模型均有实际观察；客户端/服务端正常保存退出 |
| 2026-09-09 filled Cu1单门 | 真实客户端手持filled SS Cell截图后实际Shift放置；服务端`(10,70,0)`精确读取machine32611、`gt6modern:molten_copper`、amount1。r2客户端/服务端均正常保存退出；r1菜单误触不计行为失败 |
| 完整147-path源码审查 | 初审0 Critical / 5 Important；五项均有真实回归，root GPT-6亲读最终增量、加强RED/GREEN与NF XML后关闭为0C/0I；仍不替代整包验收 |
| 2026-09-09 五项Important定向回归 | 固定完整239源包上core pipeline15与NF目标9均GREEN；endpoint工具初轮2/4 RED→4/4 GREEN，GPT-6追加query-before-inspect与同向wrench后再次2/4 RED→4/4 GREEN。Cell碰撞2/2及filled Cu1真实客户端门亦GREEN；随后正式runData及10061六向真实客户端门均完成。 |
| 2026-09-09 最终生成与整包门 | 正式源生成第二轮diff0，四项verify GREEN；正式runData第二轮`removed 0 / written 0`且tracked diff0。最终fresh XML为1615/1615 GREEN（core716、NeoForge654、migration-tools245，0 fail/error/skip），回填唯一reviewed manifest payloadDigest后普通增量`test build` EXIT0 / BUILD SUCCESSFUL 32s；独立visual-families derivation check亦EXIT0。 |
| 2026-09-09 本域GameTest与真实客户端 | 最终25类、50/50 required GameTests GREEN。10061正式资源scoped missing=0；真实客户端north/south/west/east/up front及悬空down front均清楚，另有down back证据，客户端/服务端均正常保存退出。root已亲看并认可六向门。 |

最终冻结源码的完整测试、构建、本域GameTest、正式源/平台生成稳定性、真实客户端和独立定向审查均已闭合。剩余工作仅为root的最终候选核对与PR发布；本报告不代表已提交、推送、合并或发布。

## Documentation updated

已更新 `docs/DECISIONS.md` 的D080必要勘误、`docs/topics/FLUID_CATALOG.md` 的D072/D080源单位说明、`docs/topics/ASSET_PROVENANCE.md` 的8张Cell固定资源，以及本报告。

`docs/LEGACY_MAPPING.md` 已增加完整源身份映射组，`docs/PARITY_MATRIX.md` 已增加P12-E07完成行。候选精确相对路径清单与依赖见任务目录 `e07-final-candidate-manifest.md`。

## Risks / TODO

1. Cell真实客户端门已完成：6代表材质、empty/water1/1000/Cu1层、同一客户端BE实时填排、真实plunger、item/placed、GLOWING、F3+T reload，以及filled Cu1手持后真实Shift放置与服务端内容均有证据。
2. 流体纠错的4chem/两Hg正式派生与24回归、窄Tap边界及内部pin `bbc1f53a...` full1529均已GREEN，定向独审0C/0I；E07仅消费该固定结果，不重复修改或验证。
3. 源码审查的5项Important中，4种管段物性、33桶物性、Cell碰撞放置、10061工具/持久提示及六向实际呈现均已在冻结候选闭合。最终整包依赖F08已测试profile/index、E04已测试tool state与Tap两文件，以及H02旧稳定 `CompleteMaterialAppearance` 单class；不依赖其新增Surface/Face行为。

工作流四项自评：

1. 合规：完整88+4未缩小；真实RED先于对应实现；唯一helper仅独占管线域并已归还；没有本机重型测试、commit/push/merge。整包与client最终门均已通过。
2. 偏离及更正：早期塑料发酵与rainbow容器夹具不合法，其失败撤销为实现授权；更正合法夹具、恢复空接线后获得真实RED再实现。编译错误和Gradle0但GameTest未启动均未记GREEN。早期独立Cell/Mode快照未单独运行，后续明确使用当前组合候选证据。
3. 最易受审查挑战处：多层透明Cell实际呈现与同步；每材料单位纠错的精确消费者差集；long/NBT/附件事务的跨模块组合。均保留明确的实际验证门，不用自评替代审查。
4. 流程改进：冻结快照应携带精确依赖与已测试版本，避免旧快照回退hot；对前置夹具、行为失败、编译/启动阻断分别归类；重要异步结果须同步owner，避免已经完成的队列证据未进入主报告。

## Next task

由root依计划决定下一任务与PR发布；本owner不开始其它能力包，也不自行提交、推送或合并。
