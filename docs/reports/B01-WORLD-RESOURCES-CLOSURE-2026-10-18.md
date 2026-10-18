# B01 world resources closure — 2026-10-18

## Task

B01 — 世界资源与勘探开采，继续 #380 已合成果的整包收口；本轮内部阶段补齐取得端点的真实消费者验收，不新增交付包。历史映射为 P12-G03 基岩钻/探矿与 B01 端点配方。

实施分支 `agent/dot/b01-world-resources-closure`，认领与恢复基线为 `e09112988e7cc8a321130df5a5fc85b36f5d8c85`，基线 tree `cb167ef22f806c835b07816dd3070553cafec05c`。本报告保留首轮定向原生验收及其对应候选；审查后加强的测试已于 r7 重新运行通过，官方全量 CI 与整包主线收口仍待完成。

## Changed

`B01WorldResourceAcquisitionGameTests.java` 保留原七项测试，新增三项：

- 控制器通过真实工具工作台菜单取得一个 `machine/multiblock_processor/17999`，检查九格输入全部消耗，再次点击空输出不得重复取得。
- 钻头通过同一路径取得一个 `machine/multiblock_part/18103`，检查四颗钻石、两钻头、两齿轮和一个机壳全部消耗，空格再次点击不得重复取得。
- 放置真实 T2 Laser Welder `machine/basic_processing/20332`，使用原生能量端口、正式发布配方和世界 tick；检查拒收 EU、接收 32768 LU、实际选中 B01 墙配方、512 tick / 64 LU/t / 单批工作、四片致密钛板消耗、selector 10 保留、能量恰好耗尽、只输出一个 `machine/multiblock_part/18026`。抽走输出后继续运行，检查不会重复产生墙或能量。

本阶段使用明确的高级零件/致密板端点输入，不将 fixture 输入称为已制造或生存可达。首轮 r5 候选未改生产代码、配方资源及公共注册/生成入口；后续审查修正的精确生产窗口见下文。

## Legacy references

固定 `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`：

- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java:1283`，Bedrock Mining Drill Controller：`PYP/CMC/GIG` 的 Ruby Crystal Processor、Conveyor tier 5、circuit tier 6、钛致密机壳和钨钢齿轮/钻头。
- 同文件 `:1178`，Bedrock Mining Drill Head：`DID/GMG/DID`，Diamond 家族与钨钢部件。
- 同文件 `:1161`，Dense Titanium Wall：`RM.Welder.addRecipe2(F, 64, 512, OP.plateDense.mat(aMat, 4), ST.tag(10), aRegistry.getItem())`。
- 同文件 `:1491`，Laser Welder T2：接受 LU，输入标称 128，Welder map，原生能量输入面为上面。

## Behavior preserved

沿用现有来源配方、真实注册身份、材料组件、消耗数量、非消耗 selector 及能量工作量。core 纯逻辑不变；新增验收属于 NeoForge 菜单、物品/能量端口及真实世界 ticker 适配。没有通过直接手调生产 tick 或临时注入配方替代消费者执行。

## Intentional differences

None。现有人工客户端视觉豁免继续适用；未实际观察客户端画面。真实多人验收按已合计划移交独立 MP01；本轮 GameTest 不冒称真实双客户端证据。

## Validation

- 已验证独立工作树处于登记分支和上述准确基线，固定 legacy 工作树可读。
- `git diff --check`：通过。
- 首轮 r5 冻结文件 SHA-256 `0d3ed16f3e50580b96016ea4ded7eb6d0e9d23cdd52f8eca598744fc213ff60f`；122 行新增补丁 SHA-256 `e0975ec2f291d6efb622b04aa145d1f686efa06d7fecd8ffdf353a654e983984`。
- `:neoforge:compileJava --no-daemon --console=plain --max-workers=1 --no-parallel -Dorg.gradle.jvmargs=-Xmx1g`：使用已验证 JDK21/Gradle9.2.1 与 managed launcher，43 秒退出 0。最低可用 RAM 7,742,521,344 bytes。
- 定向服务器候选使用实际 `runAcceptanceServer`、现有 `qa/rcon.pl` 和原生 `/test run`；实际执行本类十项及既有 UniversalProcessing 三项，未启动全服约 1,400 项测试。
- native-r1：初始 RCON 15 秒 watchdog 在 post-Done 启动工作期间超时，零项测试；服务器随后处理已排队命令，保存所有维度并正常退出 0。保留启动/传输失败，不算产品失败。仅把外部首次就绪往返等待改为 120 秒。
- native-r2：驱动错误使用 class.method ID；实际 NeoForge `GameTestRegistry.turnMethodIntoTestFunction` 对 `@PrefixGameTestTemplate(false)` 采用 method-only 小写 ID。原生命令明确拒绝，不曾运行测试；保存并退出 0。保留选择失败，随后逐项核对 13 个 ID，不改测试源码或 timeout。
- native-r3：实际运行 `prospectornativerecipematchesandassembles` 一项；实时条件 RCON 未捕获结果而触发外部 watchdog，保存/停止退出 0。独立只读解码保存区域证实 `(1023,100,1026)` 为原生 `lime_stained_glass`，下方为 beacon，`(1024,101,1027)` 的结构 metadata 精确匹配该 ID，rotation 为 NONE。因此仅此项是从原生保存标记恢复的真实 PASS；实时捕获失败，剩余十二项 NOT RUN，不能宣称 13/13。
- native-r4：前两项取得完整实时 PASS 回执；第三项控制器原生配方测试取得初始精确 metadata 和实时原生 lime 标记，但最终 metadata 复查遇到 chunk 未加载。共三项观察到 PASS，其中两项完成双重 metadata 绑定，十项 NOT RUN。此轮保留为观察失败，不算产品断言失败。
- native-r5：2026-10-18 11:38:12–11:40:23 UTC，十项 B01 acquisition 与三项 UniversalProcessing 全部 PASS。每项都有精确初始/最终结构 metadata、实际原生 lime 标记坐标以及唯一且预先初始化的 scoreboard 读取回执。新增控制器、钻头菜单消费及实际 Welder 三项全部通过。服务器保存并正常停止，launcher/server 退出 0。
- r5 证据目录 `/workspace/shared/b01-validation-20261018/native-r5` 保存 `summary.json`、`rcon.jsonl`、`server.log`、`java-version.txt`、`source.patch` 和原生世界；summary 绑定上述 base commit/tree、源码/补丁摘要、实际 JVM 身份与启动命令。外部驱动 `/workspace/shared/b01-planning-20261018/run-b01-targeted-r5.py`。
- 所有旧轮次原始日志保留；r3 原始区域、解码脚本、区域摘要另存。vanilla GameTestRunner 完成时会清除 forced chunks；r5 仅为观察重新加载 marker/metadata 所在的有界 chunk，未加载回执按 UNKNOWN 有界重试，独立初始化的 scoreboard 只读取原生 block predicate。测试源码、原生 timeout 和断言在五轮间均未改变。
- 服务端上限 2560 MiB、Gradle 1 GiB、单 worker、不并行；RAM/磁盘 2 GiB 下限。B01 已在 r5 正常退出后释放 JVM lane。JUnit/full test/build 与 datagen 尚无本轮通过声明；全量门可由精确提交的官方 CI 提供。
- 旧 B01 验收报告的计数、世界摘要及 JAR 摘要只属于其已记录候选，不作为本轮结果。

### PR #462 审查修正（尚未重新运行）

- `52e6dce31f7d57b4512e9e6cdae125df072ab150` 的两项 P2 指出首轮只在 +520 tick 观察最终结果、且直接调用 block entity 能量端口。r5 的 13/13 PASS 仍是该旧候选的真实记录，但不足以证明逐 tick 耗能边界及 NeoForge capability 注册/侧面约束。
- 已将 Welder 测试改为通过 level 的 `Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY` 取得上面端口，并要求其他五面不可用。固定 legacy `Loader_MultiTileEntities.java:1491` 与当前 `machine-catalog.json` 的 20332 行均声明 `SBIT_U`；现有 `MachineEnergySides` 的 NORTH 朝向旋转保留 UP。
- 在实际工作 tick 1 和 511 检查精确 progress、剩余 `(512 - progress) × 64` LU、输出为空；下一 tick 512 才允许恰好一个墙和零剩余 LU。继续保留重复输出检查。
- 经 #465 合入 `b6fe6271f8df3d7e416d7ddd30b3bde4f4ccc190` 的 B02-owned 精确交接，仅在 `MachineBlockEntity.nativeEnergyHandler` 的 basicProcessing 分支增加既有 catalog mask/current-facing guard；保留 null probe、前置 cover/portal/steam/drill/multiblock gate 和非 basic-processing 路径。新增 `B02BasicProcessingEnergySideGameTests` 覆盖 247 行 × 四朝向 × 六面、null probe，以及真实 Welder 能量/禁面/覆板。没有改 parser、selector、配方、速率或注册。合并 main `b6fe6271` 后候选 `43d52838ae2849ec6eee0f34f96592a5e586cc6d` 已 scoped compile PASS（28 秒）。native-r6 获得 12 项精确 metadata/原生 lime PASS，包括加强后的实际 Welder；既有 Canner20161 fixture 在被禁止的 NORTH 面直接取能量 handler 后 NPE，导致服务端保存世界后退出。其源定义 `SBIT_B` 在默认 NORTH 朝向实际应使用 SOUTH；保留为实际 fixture 回归，不能记为单纯 RCON 失败。新增两个侧面测试尚未运行，等待协调最小 fixture 修正窗口和重新验收；旧 r5 不能替代新候选验收。旧 head `52e6dce` 的官方 CI run `39124624419` / job `117667044005` 收到 runner shutdown signal（12:02:10）而被取消，XML 上传跳过；已取日志无测试断言失败。保留为基础设施失败，不作为通过或产品失败；修正候选发布后再运行官方 CI。

### native-r7 当前修正候选

- #466 合入后，仅修正既有 Canner 方法的能量 lookup：通过 level capability 在 `machine.facing().getOpposite()` 查询并显式断言非空；保留 32 EU ×16 和全部消费/输出断言。
- 合并准确 main `1db5984e5b78d32acb3074c596b01578ec379009` 后，执行候选 `18135f1c48b6f302180fe0eb8f538fe8de5fd27f`，tree `966c770527dcd753926a62769513644c99e092a8`。scoped compile PASS，最低可用 RAM 5,439,930,368 bytes。
- native-r7 全部 15/15 PASS：十项 B01、三项 UniversalProcessing、两项新侧面测试。实际 level capability 矩阵覆盖 247 basic-processing 行 × 四水平朝向 × 六面及 null probe；真实 Welder 64 LU 输入、五禁面不改能量、覆板拒绝/移除恢复亦通过。
- 每项结果均绑定精确前后结构 metadata 和原生 lime 标记。服务器正常保存/停止并退出 0。原始证据 `/workspace/shared/b01-validation-20261018/native-r7`，包括各源码 SHA256、执行 commit/tree、JVM 身份、命令、RCON/server 日志及世界。r1–r6 历史原样保留；此结果不冒称全量测试或整包完成。
- 本次 native 后仅追加报告，不更改已测试代码；发布时核对远端树与本地一致并记录 commit metadata 差异。官方全量 CI 与最新 head 复审仍待完成。

## Documentation updated

新增本报告。`LEGACY_MAPPING.md`、`DECISIONS.md`、`PARITY_MATRIX.md` 未修改；本轮测试落实既有语义，未新增玩法决定。历史报告原样保留。

## Risks / TODO

- 本轮三个新增消费者测试及原七项已通过；仍须完成适用的当前候选/主线资源、掉落、持久化、固定 seed/config/声明生成顺序三维度验收、必要全量检查、独立审查及合并。
- B02 的真实制造输出集成仍待其提供方交付。首链约定为实际石硬锤 → 六铁锭支付 400 磨损制作铁锤头 → B01 探矿器。此报告写入时该新 B02 提供方未进入本分支，不创建假的制造链。
- 致密钛板已有 forming 配方定义；定义存在不等于已验证完整生存制造/消费链。钨钢部件、钛致密机壳、技术部件和最低 circuit6 同样须逐项核对实际提供方，不等待 B02 整包关闭、不新增廉价旁路。
- 本阶段不声明 B01 COMPLETE_ON_MAIN，不解锁 B11。

## Next task

继续同一 B01 的运行验收和 B02 提供方集成；不启动其他交付包。
