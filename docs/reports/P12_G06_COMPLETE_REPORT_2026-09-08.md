# P12-G06 implementation completion report

### Task

P12-G06 — 完整树木、树产品、植物与地表获取包。实现基线为 `1243eebd`，工作分支 `agent/codex/ten-g06`。最终隔离验证以已验证 E04 工具状态 `b92d9233ad201c30820a961e87fc59424c2def0b`（包含 F08 材料配置 `a4817c79`）叠加本包候选执行；本文中的完成指 Codex 实现、测试与独立审查门完成，不代表已合并或发布。

### Changed

- 保留全部九种树苗、生长形状与自然生成入口，恢复真实橡胶树脂孔、枫树和虹木钻孔，以及三类树洞再生/采收；接通现有 SapBag、现代 Tap 和便携容器。
- 恢复九种叶片的树苗/果实/树枝掉落与衰变，桂皮和普通树皮采收；新增九个物种独立木梁，保留轴向与旧共享木梁 ID。地表木段按源剥皮消失，不生成木梁。
- 灌木保留原 128 刻成长状态机，完成 String 加八种莓果身份、成熟采摘、六向附株形状/父株关联、旧存档默认与物品重放。新掉落保存显式 schema1，同时兼容旧字符串身份。
- 现有地表树枝载体恢复拾取、支持/液体移除、幸运掉落、材种选择和坐标种子形状；自然 WorldGenRegion 写入同一几何状态。现有 Glowtus 完成十六色掉落/物品保存/真实水面放置与源 1/64 方块高模型。
- 注册、BlockEntity、物品状态审计、十一项作物标签、二十九个双语名称及正式资源生成均采用窄接入。G02 的旧四类 SurfaceRock 载体不改动。
- 导入 83 个有精确来源的非标志 CC0 PNG；保持已有十六色 Glowtus 原始资产。正式生成树木/灌木/树洞/采胶袋/树枝模型与贴图；产物由生成器写入，不手改生成 JSON。

### Legacy references

固定源码 `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`，路径以 `legacy-reference/src/main/java/` 为前缀：

- `gregapi/block/tree/BlockBaseSapling.java`、`BlockBaseLeaves.java`；`gregtech/blocks/tree/BlockTreeSaplingAB.java`、`BlockTreeSaplingCD.java`、`BlockTreeLeavesAB.java`、`BlockTreeLeavesCD.java`、`BlockTreeLogA.java`、`BlockTreeLogB.java`、`BlockTreeLogC.java`、`BlockTreeLog1.java`。
- 九种 `gregtech/worldgen/tree/WorldgenTree*`；地表 `WorldgenBushes`、`WorldgenSticks`、`WorldgenGlowtus`、`WorldgenLog*`、`WorldgenRocks`、`WorldgenPit*`。
- `gregapi/tileentity/misc/MultiTileEntityTreeHole.java:46–54`；`gregapi/tileentity/base/TileEntityBase02AdjacentTEBuffer.java:41/146/163–164`；`gregtech/tileentity/plants/MultiTileEntityResinHoleRubber.java`、`MultiTileEntitySapHoleMaple.java`、`MultiTileEntitySapHoleRainbowood.java`、`MultiTileEntityBush.java`；`gregtech/tileentity/tools/MultiTileEntitySapBag.java`、`gregtech/tileentity/placeables/MultiTileEntityStick.java` 的交互与存储实现。
- `gregtech/items/MultiItemFood.java`：树脂 12050、榛子 260、桂皮 280、椰子 290 和八种莓果；`gregapi/data/CS.java` 的 `BushesGT`；`gregapi/data/FL.java:246/251/252`；`gregtech/loaders/a/Loader_Fluids.java:463–464`。
- `Behavior_Tool.java:63` 的工作量缩放、手钻/电钻和斧/锯/刀的实际行为入口。83 张源资产逐路径记录于 `docs/topics/ASSET_PROVENANCE.md`，独立审查已逐字节核对。

### Behavior preserved

- 橡胶、枫树、虹木孔沿用原 600 已加载刻检查、叶阈值与概率：`>60 / 260`、`>250 / 560`、`>250 / 420`。同一实例采收不重置相位；重新构建实例相位从 0 开始，产品 readiness 与精确剩余树液数量持久化。
- 面向、服务器权限、容器数量/容量/流体种类和工具预算先校验，成功后才一次提交方块、物品和流体变化。保持重复点击不复制、部分树液 `100+150=250`、失败无扣费与事务回滚守恒。
- E04 统一工具费用：普通工作量 500/1000 经系数 100 转为 5/10 磨损或 EU；链锯锯切系数 200。0/9 EU 电钻拒绝，10 EU 正确面成功仅扣 10，错误面与重复点击不收费。
- 九物种叶片随机产物、支持扫描与普通/持久叶衰变分离；灌木成熟产物 1–2、仅阶段复位，身份不丢失；附株依赖父株。
- 地表树枝保留 3/16 特殊木材选择、源材种优先级、`1+uniform(0..fortune)` 数量及坐标种子形状。Glowtus 保留十六色、光照 15、源水支撑和失水单份掉落。

### Intentional differences

D140 明确批准：修正源树洞树干扫描的 AND/空气元数据缺陷；九个独立物种木梁替代不具备物种身份的共享输出；现有现代 Tap 的事务式部分采集和单个真实便携容器适配；SapBag 容量预检避免原满容器损失。Glowtus/Bush 用版本化原版 CustomData 表达物品身份，不复制 1.7.10 原始 NBT 布局。

橡胶树液 `fluidrubbertreesap` 在旧 `FL` 中仅命名，`Loader_Fluids` 未创建；保持可选外部查找，不虚构 GT 自有流体。基础安装橡胶树提供树脂。食物消费/加工由 F05 按同一稳定 ID 接入，未复制其实现；外部兼容树木/维度不在本包内新增。

### Validation

全部重型验证由现有验证员在 `192.168.88.9` Docker 执行。以下时间为 2026-09-08 UTC。

- 最终隔离 `test build`：`g06-final-full-r2.log`，49 秒成功，XML 总计 **1477 / failures0 / errors0 / skipped0**。其中 core653 和 localization3 为 UP-TO-DATE，NeoForge593、migration228 本轮实际执行；53 项任务中23执行、30最新。配置缓存已存储。独立读回原始日志/XML确认。
- 全量第一轮真实暴露旧资源断言和 freshness 缺口；精确更新为 480 灌木状态/模型、29 双语键、9 指定木梁、16 源资产哈希锁定的水平睡莲模型及 `rotatable-pillar` 类别，不删测试、不放宽集合。
- 正式 `runData`：首次空缓存 written21436，第二次 written0/removed0；实际相对基线资源增量587路径、15个旧模型移除。粒子修正先资源断言 RED，再正式106模型更新、第二次0写入，资源3项GREEN。
- 独立树产品账本：旧生成物上的4个 count 断言真实RED；正式生成两次221条且摘要一致，G06 独立 **81 MIGRATED_NOW / 1 DEFERRED-MACHINE**；8项受影响方法GREEN。剩余 custom-runtime 条目仍属 G02，不提前记账。正式 visual/reviewed 双生成与 verify 均通过，四份实际派生文件回填。
- 树叶、树洞再生/采收、莓果选择、钻孔/桂皮、采胶袋、地表木段、便携杯、树枝、睡莲与电钻均有对应真实 RED→GREEN。再生加速测试直接调用生产 ticker，不宣称等待了60000自然世界刻。
- 16:23:55 最终植物边界16项GREEN：新实例相位归零2项、Glowtus3方法含全16色 drop/save/replant、五种既有黏土 selected-column 采矿1方法、Bush7、SurfaceRock3。黏土测试是既有真实列写入与玩家掉落，不冒称普通生物群系选择证据。
- 普通地形自然门15:34:31GREEN：未预置的树叶 `(1284,72,1284)`、树枝 `(1292,64,1301)`、treeCells8；执行自然叶普通开采与自然树枝一次拾取、源坐标几何断言。首次几何 RED 揭示 WorldGenRegion 不执行常规 onPlace，原断言未降低。
- 真整服重启：16:14:54 PREPARED，Java105275实际退出16:14:55；同一 r2world 的不同 Java105740 在16:15:26 VERIFIED：采胶袋树脂1、枫汁杯250、蓝莓2、重复采收无复制；16:15:29正常保存停服。该门证明产品内容持久；后续相位新实例契约另以真实 RED→GREEN 验证。
- 新物品状态审计16:54:04真实RED后整类3/3GREEN；Bush schema16:59:23真实 drop/save RED 后17:02:57原完整GameTest GREEN，包含新schema重放、旧string兼容和schema99拒绝且不消耗。
- 独立运行时/资源审查及两次最终窄复审均0Critical/0Important；原电动工具预算 Important 已通过实际0/9/10边界测试关闭。最终 `git diff --check` 无错误。
- 最终自包含代码提交 `2eb6fd152e7deacd4c0b143eaae14257b06829e6` 已整合上述工具/材料依赖与最新 main 文档。其干净 Git archive（无未提交 overlay，仅固定 legacy 链接）完整 `test build` 再次通过：47 秒、1477 项、零失败/错误/跳过；core653 和 localization3 为 FROM-CACHE，NeoForge593 与 migration228 本轮实际执行。53 项任务中43执行、10来自缓存；全部源码校验实际执行、无跳过。此次包含全部15个旧生成模型删除。后续仅补本文的最终证据，不改变生产、测试或生成文件。原始证据：`g06-exact-head-full.log` 与 JUnit XML。

### Documentation updated

已更新 `docs/DECISIONS.md` D140、`docs/LEGACY_MAPPING.md`、`docs/PARITY_MATRIX.md`、`docs/topics/WORLDGEN_MODEL.md`、`docs/topics/ASSET_PROVENANCE.md`，并纳入正式生成的树产品账本、reviewed/localization/visual 派生产物。完整逐轮日志、源矩阵与运行步骤保存在 `.tmp/ten-tasks-20260908/g06-*`；本文为永久完成报告。

### Risks / TODO

没有未关闭的本包实现、测试或独立审查问题。最终依赖接入与精确代码版本验证已完成；PR 等待外部审核，不自行合并。当前结果是服务器、模型/资源与源码验证，不代替用户客户端视觉和操作验收。普通自然门是选定未触碰地形的实际观察，不宣称遍历全部世界种子或兼容模组。

### Next task

停止扩展本包，等待外部 PR 审核。未领取或实现下一能力包。
