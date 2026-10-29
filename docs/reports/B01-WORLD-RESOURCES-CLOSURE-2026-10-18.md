# B01 world resources closure — 2026-10-18

## Task

B01 — 世界资源与勘探开采，继续 #380 已合成果的整包收口；本轮内部阶段补齐取得端点的真实消费者验收，不新增交付包。历史映射为 P12-G03 基岩钻/探矿与 B01 端点配方。

实施分支 `agent/dot/b01-world-resources-closure`，认领与恢复基线为 `e09112988e7cc8a321130df5a5fc85b36f5d8c85`，基线 tree `cb167ef22f806c835b07816dd3070553cafec05c`。本报告保留首轮定向原生验收及其对应候选；审查后的加强测试及完整下游 fixture 修正已于 r8 分段重新通过，官方最终组合提交全量 CI 与整包主线收口仍待完成。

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

### PR #462 首次审查修正与 r6 历史记录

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

### r8 六 fixture 兼容修正与完整定向回归（2026-10-19）

- 旧远端 `891e691ce7d2f3e0e9a34b95ece8e7c389a43ee1` 的官方 CI `39139200565` / job `117709936145` 实际运行 NeoForge 2446 tests，失败两项：`MachineAttachmentHostTest.connectionBlockingCoverGatesEnergyEvenWhenBasicProcessingIsPresent`（line189）与 `MachineAttachmentPlatformTest.connectionBlockingCoverGatesEnergyOnEveryEarlyReturnFamily`（line150）。这是实际 fixture 断言失败，保留原日志，不记为基础设施失败。Codex P1 同时指出其他 native fixture 使用禁面。
- 全 caller 审计覆盖 `nativeEnergyHandler` 与 level `NATIVE_PACKET_ENERGY`，确认六文件窄窗口；#468 合入 `6e95d091e94aa6e101389eacb65ea7edd229e4c4` 后实施。正确生产 guard、null probe、能量预算、原生 timeout、消费和覆板 negative 断言不变。
- `B04PumpCoverWorldGameTests` 三处 Mixer20351 改实际 level DOWN capability；包含两个 `mixerNeighborPolicy` 派生用例。`B04CatalogItemPipeGameTests` 与共享 `B04BasicProcessingProgressSensorGameTests.supplyCanner` 改 Canner20161 实际 rear capability。`B04ItemPipelineAcquisitionGameTests.charge` 显式区分 Welder20333 UP 与 Bender20123 rear；所有 lookup 显式 nonnull。
- 两个 unit 覆板 fixture 在 Crusher20021 的 source rear 安装/检查 shutter；Platform 仅改变 20021 的侧面，保留其他 family 和 `gated >= 2`，并新增 basic baseline nonnull，防止被静默 skip。Pinned `Loader_MultiTileEntities.java` 的 20021/20123/20161 行1300/1357/1379 均为 `SBIT_B`；20333 行1492 为 `SBIT_U`，20351 行1504 为 `SBIT_D`，与当前 catalog 一致。
- 冻结实际执行提交 `6e827cb040d313b4d42cbb7c5343cba80fbe0f86`，tree `06aa08efd44fe5d112cf97df1af39784ede7b5a8`。scoped compile 与完整 Host/Platform 两 unit 类 **16/16 PASS**（5+11）；XML 保存。最低可用 RAM 3,423,703,040 bytes。
- native-r8 首进程完成 **22 PASS** 后，可用 RAM 2,119,094,272 bytes 跌破 2 GiB guard，正常保存/停止 exit0。制造链已开始但观察未完成，记 incomplete；当时 unload/ABC 尚未运行。所有原始日志/世界保留，不把资源停止算断言失败。
- 同源、相同 2560 MiB server / 1 GiB Gradle / 单worker、原 timeout/断言的新进程 native-r8-tail 补齐制造链与 physical-unload **2/2 PASS**，正常退出0。与前22项合计 **24/24**，含原15项、新增四 Mixer、item-pipe Canner、两 progress Canner、实际 Welder/Bender制造消费链及共享 helper 的物理 unload。
- 独立 JVM A/B/C 共用全新持久世界，**3/3 PASS**，各自保存/停止 exit0。保留每阶段原始 region 与只读 NBT 解码：同 run `9ff90034-7706-435b-bf42-8f6a695c8cca`，三个不同 PROCESS/PROCESS_START，阶段依次 `A_PREPARED`、`B_COMPLETED`、`C_VERIFIED_NO_REPLAY`。B/C 使用原方块与磁盘状态，未重建 fixture/注入 NBT；仅观察官方 marker chunk，不强制加载生命周期目标。
- 总计 **16/16 unit + 27/27 targeted native**。所有结果绑定冻结源码/树/命令、前后精确 test metadata、官方 lime marker 与 JVM 身份。证据 `/workspace/shared/b01-validation-20261019`；外部驱动 `run-b01-fixtures-r8.py` / tail 与 ABC wrapper；此前 r1–r7 原样保留。无全量 native aggregate 通过声明。
- 验证终态后，干净整合已合 B03 main `2786350f1cbbbbf9d77d585ee947f5c945e14184`，组合提交 `ed441a3f2f8031a6e0407b38ef30a35d62b75390` / tree `9082d7b1a57a513c4870109e0b3b61b0cc72bf27`，无冲突、B01与六 fixture 源码未改变；之后仅更新本报告。最终组合提交由新 head 官方 CI 验证，不能把上面的 pre-integration native 结果冒称最终组合全量通过。发布后请求 code/security 复审。

## Documentation updated

新增本报告。`LEGACY_MAPPING.md`、`DECISIONS.md`、`PARITY_MATRIX.md` 未修改；本轮测试落实既有语义，未新增玩法决定。历史报告原样保留。

## Risks / TODO

- 本轮三个新增消费者测试及原七项已通过；仍须完成适用的当前候选/主线资源、掉落、持久化、固定 seed/config/声明生成顺序三维度验收、必要全量检查、独立审查及合并。
- B02 首链提供方 #461 已进入本分支；实际石硬锤 → 六铁锭支付 400 磨损制作铁锤头 → B01 探矿器的 selector/普通菜单取得及实际使用联调由依赖本 PR 的 #467 负责。保留来源冲突处理，不复制其尚未合入的 selector hunks。
- 致密钛板已有 forming 配方定义；定义存在不等于已验证完整生存制造/消费链。钨钢部件、钛致密机壳、技术部件和最低 circuit6 同样须逐项核对实际提供方，不等待 B02 整包关闭、不新增廉价旁路。
- 本阶段不声明 B01 COMPLETE_ON_MAIN，不解锁 B11。

## Next task

继续同一 B01 的运行验收和 B02 提供方集成；不启动其他交付包。

### 当前 main ordinary9 原始证据恢复（2026-10-19）

- #462 最终提交 `7afc024210950437a12a2ba3c15cc10b10ee239c` 的官方 CI142（run `39202591788`）成功；下载并解析 artifact `12165560067` 的 1,025 份原始 XML：4,984 tests，0 failure/error/skip。ZIP SHA256 `974d6b8b41c1a4b19f04447493f1161a50b1eacfdd687ce97d6d58db1dc06a4e` 与 GitHub digest 一致。同提交 code/security 审核完成且无未解决问题；#462 已合入 `d1186113e15c15fa20da722b2c19f03cb1f0339d`，生产 guard、六 fixture 与报告逐 blob 等于受审候选。
- 本次 ordinary 验收使用后续已合 selector 的干净 main `76cde87338d3d37027844e8b35b8b88fdf05aa87`，tree `b05ef5980f53c2aa6f6931c45e0093953217e57e`，pinned legacy `3703e40308c8c030763fd6297dea8b210d2a77b1`。没有新增或修改产品/测试。配置为现有 `ordinary` profile、seed `602214076000`、正常 noise 地形与 `doFireTick=true`；原测试 timeout 和所有断言不变。
- r9 与 cached retry 均在测试前被 2 GiB 可用内存守卫停止，零测试；r10 实际启动第一项自然主世界基岩钻，观察未完成即资源停止，准确记录为 1 started/incomplete、0 completed、8 NOTRUN。其未及时刷新摘要导致的早期“零 started”误报已另存 correction receipt。r11 因外部驱动把已正确为 stone 的 anchor 幂等 no-op 当作失败，零测试。各轮均保存/正常退出，原始日志未覆盖，不作为产品断言失败。
- r10 同会话 RSS 采样确认辅助 Gradle daemon/launcher 开销。随后直接执行官方 `runAcceptanceServer` 已生成并实际使用的 server 子进程 argv：同 JDK21、DevLaunch、98 项 classpath、VM/program args、modFolders 和原 runtime/server 工作目录；启动前逐哈希核对 71,891 个编译/资源/参数输入。只移除 Gradle 父进程，server `Xmx2560m` 与 2 GiB RAM/disk 守卫保持。r12 只在外部驱动增加 anchor 实际 block predicate 的幂等确认与 started 状态即时存盘；原 y120、测试 metadata/marker 坐标不变。保存区块只读解码确认被中断钻机能量/润滑剂/输出均空、天然地板未替换，可按原测试重入。
- r12 A 进程 **8/8 PASS**：主世界/下界自然基岩钻生命周期、天然树叶/木棍、两项既有 fire/storage 检查、G04 自然矿石卸载后生存开采、G02 天然地表材料标记卸载后拾取/破坏、树产品真实重启准备。保存/停止 exit0 后，B 新进程同世界 **1/1 PASS**：实际树产品重启验证。日志实际值 `bagResin=1`、`mapleCup=250`、`blueberry=2`、`repeatNoDuplicate=true`。
- 合计 **9/9 PASS**。A/B server PID 分别 112/2397；A 保存后与 B 启动前 `level.dat` SHA256 同为 `696b5f018de7e2ff5b80e0e79bbd15f572e8e39ea9939a5a287d19399459edf4`。所有 case 都有精确前后结构 metadata、原生 lime 标记与唯一初始化观察回执。A/B 最低可用内存分别 2,615,648,256 / 2,479,804,416 bytes；均正常保存并退出0，末采样无本会话 Java，外层 wrapper exit0。最终源码树保持干净。
- 原始证据位于 `/workspace/shared/b01-validation-20261019/ordinary-prepare-r12`、`ordinary-verify-r12` 和保留世界 `ordinary-runtime-r9`；逐文件摘要与进程/同世界绑定见 `ordinary-r12-receipt.json`。外部 driver `run-b01-ordinary-r12-prepared.py` SHA256 `dd398cc2c4cd2d9d7872a5f861721007d2c9a9af311e0f2e4496b744bec3783a`。旧 r9–r11 与 correction receipt 同时保留。
- 证据适用性只读核对：恢复的 `885571c` 对当前候选，core/NeoForge worldgen、自然基岩 fixture、BedrockDrillRuntime 与 QA 共 231 文件字节相同；旧三维审计结果按原 source/config/顺序保持历史归属。当前可用备份仅含历史 summary，引用的旧 ordinary/audit raw 未恢复；本次重新建立的是 ordinary9 raw，不冒称重跑完整三维 exact audit。最终包验收待高级供材闭合后再评估适用缺口，不因 main SHA 变化机械重跑整世界。
- B02 高级部件实际制造供材仍开放；本节不声明完整生存制造链或 B01 `COMPLETE_ON_MAIN`，不解锁 B11。手动客户端视觉既有豁免和独立 MP01 边界不变。

### 2026-10-27 advanced manufacturing continuation (candidate)

B00 remains complete. B01 resumed under #501; actual code is preserved in draft
#511 rather than treating its former proposal as implementation. The stage adds
seven machine-output families, paid source crafting and native connected
manufacturing/natural-bedrock/restart fixtures. Official datagen twice produced
exactly five new recipes and zero second-run output delta; provider2/2 and
native-lens3/3 focused checks passed. Native execution and full final gates are
still pending; no endpoint acquisition or restart PASS is claimed from compilation.

Actual implementation exposed two precise prerequisites, registered separately
in #512: RedstoneAlloy crystalline plate/tiny-plate form availability and two
native processing map aliases. They are not replaced with cheap ingredients or
test runtime overrides. See [the current stage report](B02-ADVANCED-MANUFACTURING-2026-10-27.md).
Supplied refined materials/machines/tools/energy remain explicit fixtures, not
whole-B01 survival closure; the genuine upstream providers remain open.

## B01 iron hand-tool dependency checkpoint — 2026-10-27

Scope #514 permits the seven source hand-tool recipes needed by advanced emitter
crafting, without broad B02 resumption. Candidate implementation and exact
method-level acceptance are recorded in
[the hand-tool report](B02-HAND-TOOL-SUPPLY-2026-10-27.md). This checkpoint has not
passed generation/tests/native/review/CI; supplied raw inputs and placed fixtures
are not natural acquisition or full B01 survival closure. The dependent #511
advanced-manufacturing stage retains its own evidence and merge gates.


### B01 hand-tool prerequisite update — 2026-10-27 17:06 UTC

The seven source recipes passed official double-generation with zero second-run
delta and focused source/provider checks; #511 has since merged. #516 registers
the exact three Iron/Wood audit contracts, and #517 registers the source-padded
file-head transaction correction. Loader_Tools304's leading blank column and
non-mirror contract are preserved rather than changed to evade the real native
failure. The initial hosted audit failure and native TAKE failure remain in the
[stage report](B02-HAND-TOOL-SUPPLY-2026-10-27.md), together with concrete
method reachability and current pending native/restart/final CI/review gates.
No complete natural-resource or full B01 survival closure is claimed.


### B01 Redstone Alloy consumer prerequisite — 2026-10-27

Scope #518 merged3605c2e66a8cc355897f56b5e9d0ae58f7455c0a registers only the
existing crystallisation-crucible map alias and focused source/runtime tests.
Classification: TRANSLATE_MODEL for catalog-to-canonical map identity;
KEEP_LOGIC for unchanged Loader_Recipes_Other685/689 and
Loader_Recipes_Handlers644/637 recipes. Existing forms and publication are reused.
Candidate acceptance is one paid72000-tick boule process across independent JVMs,
then actual cutters yielding32tiny gem plates and4tiny dust residues. Gas,
molten alloy/seed, machines and energy are supplied boundaries, not acquisition.
[The stage report](B02-REDSTONE-CRYSTAL-SUPPLY-2026-10-27.md) tracks concrete methods and pending gates.
This checkpoint is not a native/full-CI pass or complete B01 survival closure;
B00 remains complete and broad B05/B07 cryo-tower work is outside this scope.


## 2026-10-29 收尾证据核对（不是整包完成声明）

### 正式边界与最小下一阶段

当前 main 为 `d97958026861da403eb59e520d707845d59cede1`。正式计划 B01 的
DoD 是自然发现/开采/正确材料、固定 seed/config/顺序零差异，以及存取档、
掉落和适用自动化资源/呈现；高级零件制造依赖 B02。B05 化工、B07 低温塔
及 B11 全生存可达性不能递归变成 B01 的新实现范围。
因此本次只追加后续证据、核对其适用性，不修改产品，不宣称 B01 完成。
气体、精炼材料、机器和能量仍是明确供应接口，不称自然取得。

### 已合阶段的后续事实

- [#511 最终回执](https://github.com/gt6-modern/gt6-modern/pull/511#issuecomment-6447213852)：
  head `2c5e36bd4e9836f6da1d229a47e4543d7b81a321`，CI40532539453，5153 项零失败/错误/跳过。
  真实制造、1 控制器/9 钻头/35 墙的付费放置、天然基岩开采和重启准备已通过。
  独立重启原始观察器仍为 FAILED observation timeout；另存的精确方法 metadata、
  vanilla lime、不同进程 UUID、相同 checkpoint 与实际保存产物证明 native 断言完成。
  不能把观察器结果改成 PASS。该回执取代上文当时的 lifecycle pending，不抹掉失败。
- [#515 最终回执](https://github.com/gt6-modern/gt6-modern/pull/515#issuecomment-6449045507)：
  head `d80011d51f84a061285e315440b92e457d0517d6`，CI40547916501，5161 项零失败/错误/跳过。
  正常 furnace/工具制造与重启准备通过；独立 verify 原始观察器为 INTERRUPTED，
  另存世界证据证明真实 callback、精确方法/lime/进程身份、32 铁锭、1 空发射器及工具损耗。
  这不是重新运行，也不是将原始观察器改记 PASS。
- [#519 维护者决定](https://github.com/gt6-modern/gt6-modern/pull/519#issuecomment-6485674743)：
  head `329e47823128d29c4b57e7d9963608949e730646` 的普通复审干净，CI194/40579006263
  5164 项零失败/错误/跳过。2026-10-29 接受已有验证并豁免剩余长时 native 门，
  已合入上述 main。中断后外部 545680 HU 与存档 542688 HU 相差 2992，续验曾被拒绝；
  仍不是 native PASS，不再重跑此项，也不扩大豁免到其他测试。

### 本工作区实际完成的验证

- 已 fetch main、核对唯一工作树与开放 PR；仅 #520 开放，未触碰其共享入口。
- 已恢复固定 legacy submodule `3703e40308c8c030763fd6297dea8b210d2a77b1`；
  工作区未带入旧 world/raw logs。本次依据远端回执，不声称重新读取旧 MCA/NBT。
- 当前三份 #511 native fixture SHA256 逐一等于最终回执：advanced manufacturing
  `20212e0fe9be45dff92d54d416e80f1b3f5b20130af174605874e5705621e4c2`；natural drill
  `f79233d6ea0dab75387acc03b8783d6b7bf92952b24c38f35908ddb4ded0148f`；drill lifecycle
  `b288e6180090ee5884cfb3288225fbfa506df57e65d95482423a724e9aab1be3`。
- #515 head 至当前 main 的 ToolCraftingTransaction、手工具 supply/lifecycle 三文件无差异。
  #519 head 至 main 全树无文件差异。上述是源码适用性证据，不是新 native 运行。
- ordinary9 基线 `76cde87338d3d37027844e8b35b8b88fdf05aa87` 至当前 main 的
  core material、NeoForge worldgen、worldgen data 与 biome modifier 路径无差异；
  QA 目录存在四个其他改动，不宣称整个 QA/调用图都相同或整个旧验收自动适用。
- 本次未运行 Gradle/native/datagen；这是两文件文档候选，既有 CI 结果按原 head 归属。

### 尚待收口

独立核对 B01 完整验收矩阵与当前组合变更的对应关系，尤其共享运行时变化是否
影响旧自然资源、保存/卸载或资源呈现证据；明确必要的补验后才申请整包状态转换。
没有发现需要在本阶段新增低温塔的 B01 条款。现有 EU→CU cooler 分派存在于
EnergyConverterBlockEntity；17111 低温塔消费者缺口属于 B07，氦氖上游属 B05/B07，
此次不实现或声称其可达。不重复 #511/#515/#519 已交付功能。

本阶段无生产类变化、无新增测试可达性或结构克隆；LEGACY_MAPPING、DECISIONS、
PARITY_MATRIX 不变。B01 保持 ACTIVE，B11 不解锁。下一阶段为上述 B01 收尾判定，
之后按用户顺序推进 B02；新产品范围先登记并审查合入。

### 2026-10-29 当前组合验收矩阵与共享变更核查

对照 ordinary9 基线 `76cde87338d3d37027844e8b35b8b88fdf05aa87` 与
`d97958026861da403eb59e520d707845d59cede1`，本次只读结果如下；没有启动新 native。

| 正式 B01 条款 | 已有证据与当前适用性 | 收尾处理 |
| --- | --- | --- |
| 三维度资源发现、固定种子/配置/顺序零差异 | 2026-10-08 验收报告记录三维度 exact digest、total/max delta=0；2026-10-19 ordinary9 报告记录后续适用性核对。当前 worldgen/data/biome modifier 无差异 | 保留原候选归属；未发现生成规则变化要求重跑三世界 |
| 正确材料、自然开采、掉落 | ordinary9 的主世界/下界基岩、G02/G04 自然取得及树产品证据；当前相关生产源码未变 | 沿用明确记录的历史结果，不声称本环境重跑 |
| 存取档、区块卸载、无重复 | ordinary9 与 #511 的实际卸载/独立重启回执；#511 verify 原始观察失败与另存 native 成功证明分开 | 保留观察失败；#519 豁免不扩大到此处 |
| 探矿器和钻机端点消费者 | #462 的 24+3 定向结果；#511 实际制造→付费放置→天然基岩；#515 工具消费者 | B02 供材阶段已合；供应精炼原料/机器/能量界面保持显式 |
| 自动化资源/呈现 | B01VisualResourcesTest 验证探矿器、泉及资源；后续 FormOreHostModelsTest 覆盖实际 vanilla 纹理、柱形顶面及提交模型与 provider 输出一致 | 当前普通 CI 必须覆盖现有测试；不能只把旧视觉证据套到修复后的模型 |
| 手动客户端/真实多人 | B01 手动客户端视觉既有豁免；多人独立 MP01 | 不增加门槛，不伪称 PASS |
| 全包状态 | 当前仅文档候选，普通复审及当前 CI 尚待 | 保持 ACTIVE，不解锁 B11 |

源码核查的可复现边界：在 core/neoforge 的 `src/main/java` 中选择路径含
`worldgen`、`BedrockDrill`、`Prospector`、`SurfaceRock`、`OreBlock`、`Spring`
或 `LayerStone`，排除 `/gametest/`，共 210 个生产文件；逐 Git blob 比较无变化。
这是一组明确的领域文件，不声称覆盖全部传递依赖。额外读取共享变更：

- MachineBlockEntity、BedrockDrillRuntime、B01NaturalBedrockLifecycleGameTests、
  B01WorldResourceAcquisitionGameTests 未变；B01 endpoint recipes/provider 未变。
- Gt6Blocks 增加 terminal-resolution/family 注册过滤；解码前后机器目录，
  17999/18103/18026/20332 四整行逐字一致，均为 MIGRATED，所属原有 family
  未被改为不注册。新 SteamTurbine/CustomGearbox 专用分派不匹配这些 B01 行。
- Gt6BlockEntities/Gt6MachineCapabilities 新增涡轮/齿轮箱类型与 capability，
  没有替换 B01 的通用机器/多方块端口。MachineBlock 的新遮挡分支仅 crossing/portal。
- BasicProcessingConfig 只新增 laserengraver、rollingmill、crystallisationcrucible
  三个 map alias；FormingRecipeBootstrap 添加高级制造域，已有 B01 域保留。
  #511 实际制造后的共享 machine/registration 差异只剩 ToolCraftingTransaction；
  该变更已有 #515 后续实机/重启回执，当前字节不变。
- FormOreHostCatalog/Provider 的 basalt 顶面/侧面修复确实影响矿石呈现。
  现有测试 `providerOutputEqualsTheCommittedModels`、
  `everyReferencedHostTextureExistsInTheVanillaResourcePack`、
  `columnHostsCarryTheirEndTextureOnVerticalFaces` 精确覆盖该变化，不新造重复测试。

结论：本次核查没有证实新的 B01 产品缺陷，不申请产品写入扩围。
最小剩余交付为文档候选的独立复审和当前普通 CI，以及主线程对上述矩阵的
整包状态裁定。CI 查询 `gh run list --branch agent/dot/b01-closure-evidence-20261029`
被 api.github.com 返回 Forbidden；没有 dispatch、没有新 run URL，已交主线程处理。
这不是测试失败，也不是 CI PASS。已有 #519 的 CI194 仍仅归属其原提交。


### B01 结项裁定与主线状态转换

**裁定：按正式 B01 范围，现有实现、已合阶段验收及明确豁免覆盖全部功能 DoD；
本轮没有剩余产品实现缺口。** 上表逐项给出最终证据及适用性，不把天然氦氖、
化学精炼或完整机器/供能取得当成 B01 新缺陷。其职责分别归 B05 化工、B07
专用多方块、B02 制造、B03 动力；全部内容天然可达的组合门归 B11。
B01 仍须如实披露测试供应界面，不能把本结项裁定宣传为完整生存工业链完成。

当前状态由 ACTIVE 改为 **DELIVERED_PR（#521 结项候选）**，因为已无在写产品，
剩余工作是最终文档提交的独立复审、普通 CI 和合入后的主线一致性确认。
不是继续无限制收集证据。当前 CI 应运行仓库现有完整检查；本轮没有依据要求
重跑已有效的自然世界/固定顺序审计，也不允许重启 #519 已豁免的长时运行。

这三个门通过后，主线程可将唯一 B01 当前行转为 **COMPLETE_ON_MAIN**，填写
实际合并 SHA、最终 CI run 和独立审查回执，释放本次两文件窗口；无需追加产品 PR。
不在这些事实发生前预填 SHA、伪称 CI 成功或提前写 COMPLETE_ON_MAIN。
此为准备好的明确状态转换条件，不要求用户再次批准已授权的 B01 收尾。
B11 仍因其他交付包未完成而不解锁。

本节冻结 #521 的最终文档范围：CLAIMS 与本报告，产品不变。
早先 api.github.com 的 Forbidden 只描述该 CLI 查询；主线程已找到可用 CI
执行入口，该执行阻塞已解除。最终 CI/复审由主线程对冻结提交各启动一次。
下一工作转为独立 B02 范围登记，不再把 B02 产品或规划混入本 PR。
