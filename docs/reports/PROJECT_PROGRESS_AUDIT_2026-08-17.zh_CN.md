# GT6 Modern 总计划与当前进度审计报告

> 快照日期：2026-08-18（已纳入 D055 世界生成方向修正）
>
> 报告用途：交给独立 AI/开发者审核当前实现、测试证据、计划边界和风险。
> 重要说明：本报告是仓库工作区快照，不是发布声明，也不代表已经达到完整 GT6 内容兼容。
> **历史状态提示：** 本文正文冻结在 T103 开始前；T103 当前实现与验收结果请以
> `WORLDGEN_T103_REPORT.zh_CN.md`、`WORLDGEN_QA.md` 和 `PORTING_PLAN.md` 为准。

## 1. 项目目标与固定边界

GT6 Modern 的目标是把 Minecraft 1.7.10 的 GregTech 6 游戏语义迁移到
Minecraft 1.21.1 / NeoForge，而不是机械复制旧源码并修编译错误。

固定技术基线：

| 项目 | 当前基线 |
|---|---|
| Java | 21 |
| Minecraft | 1.21.1 |
| NeoForge 最低兼容版本 | 21.1.230 |
| Gradle Wrapper | 9.2.1 |
| ModDevGradle | 2.0.144 |
| JUnit | 5.12.2 |
| 旧版行为参考 | `GregTech6/gregtech6` |
| 旧版固定提交 | `3703e40308c8c030763fd6297dea8b210d2a77b1` |

架构边界：

- `core` 只允许纯 Java 领域逻辑，不得导入 Minecraft、NeoForge、客户端渲染或可选模组 API。
- `neoforge` 负责注册、方块/物品、BlockEntity、能力、菜单、网络、数据生成、世界生成和渲染。
- `legacy-reference` 只读，用作行为规格，不进入现代源码集。
- 服务端权威；客户端请求不得直接创造资源、完成配方或修改机器状态。
- v0.x 明确不承诺读取或转换 GT6 1.7.10 存档。

## 2. 执行进度摘要

计划中共有 76 个具名任务标题（包括 `T095+`、`T127+`、`T133+` 这类持续批次）。
当前已经完成或按既定窄范围交付 52 个任务节点，执行位置到达 **T102**，下一项是
**T103**。

`52 / 76 ≈ 68%` 只能表示“计划节点推进位置”，**不能解释为 GT6 内容完成度**。
后半程包含大批材料、配方、机器、兼容层和发布验证，工作量远大于许多前置模型任务；
当前 `Broad GT6 feature parity` 仍为 `NOT_STARTED`，因此不应给出一个虚假的整体完成百分比。

当前里程碑判断：

| 里程碑 | 状态 | 审计解释 |
|---|---|---|
| M0 可启动多语言骨架 | 已达到 | T000–T005；GitHub Actions 首次托管运行仍待仓库发布 |
| M1 现代材料与注册 | 已达到（起步子集） | Iron/Copper/Tin/Bronze 及起步形态，不代表完整 GT6 材料表 |
| M2 配方系统 | 已达到（起步子集） | 纯核心匹配、Minecraft 适配、重载和首批 Crusher 配方 |
| M3 首个可玩 Alpha 纵切 | 已达到 | Crusher + Bronze Steam Engine + KU + 保存/菜单/真实服务端路径 |
| M4 传输基础设施 | 已达到首批范围 | Bronze 流体管、Brass 物品管、图生命周期与守恒测试 |
| M5 世界交互 | 进行中 | Covers 首批完成；世界生成到 T102，T103 尚未激活真实矿脉 |
| M6 批量内容 | 未开始 | 生成器和大批材料/配方/机器尚未迁移 |
| M7 广泛对等 | 未开始 | 大部分 GT6 系统仍未进入批量迁移和对等审核 |
| 1.0 | 未开始 | T140–T145 发布门未执行 |

## 3. 全部 Phase 与任务状态

### Phase 0 — 可复现现代基础

状态：**基础完成，托管 CI 证据待补。**

| 任务 | 状态 | 当前结果/边界 |
|---|---|---|
| T000 Modern workspace bootstrap | 完成 | Java 21、MC 1.21.1、NeoForge、Gradle 多模块构建和远程 Docker 构建器 |
| T001 Pin legacy GT6 reference | 完成 | 只读子模块固定到 `3703e403...` |
| T002 Licensing/provenance baseline | 完成 | LGPL/第三方声明与资产来源规则 |
| T003 CI baseline | 部分验证 | `.github/workflows/ci.yml` 已有；等价命令通过，首次 GitHub 托管运行未发生 |
| T004 Core architecture guard | 完成 | `verifyCoreArchitecture` 阻止 `core` 导入 Minecraft/NeoForge |
| T005 Localization baseline | 完成 | `en_us`、`zh_cn`、资源包式第三语言和服务端路径 |

### Phase 1 — GT6 领域模型

状态：**T010–T014 全部完成，但只覆盖起步材料子集。**

- T010：稳定 namespaced ID 与确定性注册表。
- T011：材料属性/标签模型。
- T012：Iron、Copper、Tin 和 3:1 Bronze 起步材料。
- T013：矿石、粉、锭等七种起步形态模型。
- T014：基于精确 U 单位的数量/堆叠算术，无浮点误差。

### Phase 2 — Minecraft 注册与生成资源

状态：**T020–T025 全部完成（起步目录）。**

- T020：统一 DeferredRegister 与命名规划。
- T021：26 个核心批准的材料形态 Item。
- T022：Iron/Copper/Tin 石质宿主矿石 Block/BlockItem；D055 已将它们调整为未来 GT6 自然生成的正式身份，Gold 与深板岩变体留在 T103 补齐。
- T023：通用 Item Tag 替代旧 OreDictionary 边界。
- T024：语言、模型、方块状态、战利品、标签和配方数据生成。
- T025：旧 `GregTech.lang`/社区译文导入管线与许可隔离。

### Phase 3 — 配方引擎

状态：**T030–T034 全部完成（Crusher 起步范围）。**

- 纯核心配方值模型、确定性索引/匹配、Minecraft ItemStack/Tag 适配。
- 自定义数据重载采用事务式替换，失败时不污染上一版本。
- 当前实装三条起步 Crusher 配方，并有生成数据与等价测试。

### Phase 4 — 第一台完整加工机器

状态：**T040–T044 全部完成。**

- 纯核心加工状态机：启动、暂停、进度、输出阻塞、一次性提交和快照恢复。
- Kinetic Crusher Block、BlockEntity、双槽存储、服务端 ticker。
- 真实配方执行、保存/恢复、服务器权威菜单和双查看者状态。
- 防重复重点覆盖输入消费、输出提交和中途保存/重载。

### Phase 5 — 第一段蒸汽动力进程

状态：**T050–T053 全部完成当前范围。**

- 水/蒸汽语义与有界单流体 Tank。
- Bronze Steam Engine：200 L 蒸汽转换 50 KU，并有损耗/冷凝路径。
- GT6 能量词汇保留 Steam/KU/RU/HU/EU 差异，不统一折叠成 FE。
- 首个 KU 能量能力接入 Crusher；后方输入、前方输出和整包语义已有测试。

### Phase 6 — 流体/工艺扩展

状态：**T060–T062 按窄范围完成。**

- 增加蒸馏水及当前所需熔融 Copper/Tin/Bronze。
- Steam Engine 冷凝物拥有带回滚的持久化输出 Tank。
- 实现 3:1:4 熔融 Bronze Mixer 配方模型、JSON/数据生成和重载。
- **边界：** 配方声明 RU，但真实 RU Mixer 机器尚未实现。

### Phase 7 — 持久化、Data Components 与网络加固

状态：**T070–T073 全部完成。**

- 显式相邻版本迁移；未知、跳级、未来版本失败关闭。
- 审计 33 个现有物品，没有为“以后可能使用”注册空 Data Component。
- Engine 控制载荷只发送请求，服务端验证玩家、距离、区块、权限和目标。
- 快速操作、关闭菜单、中断输出、断线和双查看者测试保持物品/流体/能量守恒。

### Phase 8 — 管道与传输网络

状态：**T080–T085 全部完成首批传输类型；其他家族未开始。**

- T080：确定性纯核心图、连通分量、拆分/合并。
- T081：方块实体与区块/世界加载卸载生命周期适配，不持久化临时拓扑。
- T082：中型 Bronze Fluid Pipe。
- T083：900 mB 单 Tank、450 mB/t 每边带宽、同流体、压力均衡、防即时回流和事务提交。
- T084：中型 Brass Item Pipe，一槽、加权路由、每秒一堆移动上限和端点回滚。
- T085：六向真实连接状态、8/16 中心/管臂模型与碰撞形状。
- **未实现：** RU 轴、电力、物流、红石、激光等其他传输家族。

### Phase 9 — Covers / 侧面附件

状态：**T090–T094 完成；T095+ 持续批次未开始。**

- 六面附件纯核心模型、版本化保存和最小客户端视觉投影。
- Redstone Emitter Cover。
- Item Filter / Fluid Filter Cover。
- Cover Controller 与普通/反向 Shutter。
- 资源移动拦截、停止状态、红石值和保存/同步均有测试。
- 使用固定旧版仓库中已核对的非 Logo CC0 贴图；未恢复旧 `IIcon` 渲染架构。
- 其余大量 GT6 Cover 家族仍待后续小批次迁移。

### Phase 10 — 世界生成

状态：**进行中，T100–T102 完成，T103 是当前下一步。**

| 任务 | 状态 | 当前结果/边界 |
|---|---|---|
| T100 Ore-vein semantic model | 完成 | signed Y、权重、密度、尺寸、四材料角色、维度/生物群系范围 |
| T101 Modern worldgen adapter | 完成（D055 修正） | 注册 Feature、稳定区域身份、可调网格、严格宿主替换、当前区块写入和仅 GT6 自有矿石解析；缺失变体失败关闭 |
| T102 Determinism/distribution tests | 完成（D056 边界） | 两次真实 169 区块原版基线、block/Y/biome JSON/CSV、区块耗时、GT6 反向遍历精确确定性和替代模式硬门；真实替代报告等待 T103 内容 |
| T103 Starter GT6 vein set | **下一步** | 补齐 GT6 Gold/深板岩矿石，在同一次启用中加入第一批真实主世界矿脉并关闭八个原版主世界矿点，再连续执行两次真实替代报告 |

T102 后的关键事实：

- `gt6modern:large_ore_vein` Feature 类型已经注册。
- 没有 configured feature、placed feature 或 biome modifier，因此当前不会自然生成任何 GT6 大矿脉。
- 网格间距可在 1–64 区块配置；3×3 只是旧版基线，不是最终平衡结果。
- 铜、铁、金、锡角色只允许解析为 GT6 Modern 自有普通/深板岩矿石；绝不回退为原版矿石。
- 当前已有 GT6 石质宿主 Copper/Iron/Tin；Gold 与所有深板岩变体未注册，解析会失败关闭，T103 必须先补齐再启用。
- 当前尚未关闭任何原版矿点。T103 必须在启用 GT6 矿脉的同一数据变更中移除主世界 `ore_iron_upper`、`ore_iron_middle`、`ore_iron_small`、`ore_gold_extra`、`ore_gold`、`ore_gold_lower`、`ore_copper`、`ore_copper_large`，避免重复生成或资源空档。
- 只替换 `stone_ore_replaceables` / `deepslate_ore_replaceables`，不碰未声明兼容的模组岩石。
- 原版铜/铁/金方块、战利品和配方仍保留，供旧世界、命令或兼容使用，但在替代模式的新主世界区块中不再自然生成。
- Nether Gold Ore 及下界金矿特性不在这次关闭范围内，仍与主世界 Gold 隔离。
- T102 固定种子 `602214076000`，连续生成两份区块 X/Z 64–76 的新世界；每份 169 区块，扫描 Y=-64..319。
- 两次原版基线分别统计 47,499 和 47,489 个目标矿石，总差 10（约 0.0211%），最大 block/Y/biome 桶差 5；精确摘要均保留，不伪称原版逐块完全一致。
- GT6 规划器使用更严格标准：正向/反向区块遍历的摘要、数量桶和矿脉身份必须完全一致。
- `gt6_replacement` 模式发现任意六种原版主世界目标矿石、没有 GT6 矿石或没有矿脉身份都会失败；T103 必须用正式内容真正运行，不能用空世界或模拟数据通过。
- Amulet 本轮未执行，不做编辑器兼容声明；自动统计仍是权威证据。

### Phase 11 — 渲染与 UI 扩展

状态：**未开始。**

- T110 静态材料纹理系统。
- T111 机器朝向/状态视觉。
- T112 只有确有必要时才加入动态渲染。
- T113 在多个真实 UI 证明需求后提取组件库。

当前已有起步机器、管道和 Cover 视觉，但不等于 Phase 11 的通用系统已经完成。

### Phase 12 — 批量内容迁移工具

状态：**未开始。**

- T120 旧内容清单生成器。
- T121 材料迁移生成器。
- T122 形态/物品批量扩展。
- T123 配方迁移生成器。
- T124 翻译键/内容目录生成器。
- T125 社区翻译对账。
- T126 本地化 QA/贡献流程。
- T127+ 分批迁移真实内容。

这是决定“从起步纵切走向大量 GT6 内容”的主要阶段，尚未开始。

### Phase 13 — 可选兼容

状态：**未开始。**

- T130 Recipe Viewer（JEI/EMI 类）集成。
- T131 Jade 类检查信息。
- T132 存储/网络模组集成。
- T133+ 其他可选兼容。

这些依赖不得进入 `core`，必须使用隔离的可选边界。

### Phase 14 — 对等与发布加固

状态：**未开始。**

- T140 自动化对等清单。
- T141 存档/区块折磨测试。
- T142 多人长时间 soak 测试。
- T143 性能分析。
- T144 功能对等评审。
- T145 1.0 发布门。

## 4. 当前可以实际体验的内容

当前已经形成的可玩/可验证纵切包括：

- Iron、Copper、Tin、Bronze 起步材料及 26 个材料形态物品。
- 三条 Kinetic Crusher 起步配方。
- Bronze Steam Engine 向 Kinetic Crusher 提供真实 KU。
- 机器保存/恢复和服务器权威菜单。
- Bronze Fluid Pipe 与 Brass Item Pipe 的真实连接、能力和传输。
- Redstone Emitter、Item/Fluid Filter、Cover Controller、Shutter 五类 Cover。
- 简体中文和英文完整起步目录。
- 真实服务端/客户端 QA 脚本和 Optimized FPS 兼容基线。

当前不能据此宣称的内容：

- 完整 GT6 材料、矿物、配方、机器、能源、管道或 Cover 对等。
- 已有真实 GT6 大矿脉生成。
- 已完成世界生成平衡。
- 已兼容旧 GT6 存档。
- 已完成 JEI/EMI/Jade/AE2 等集成。
- 已达到可发布 1.0 的性能、存档和多人长测要求。

## 5. 已记录的关键设计决定

仓库目前记录 D001–D054。审核时应重点看以下决策链：

- D001/D002：行为迁移，不做机械源码移植；v0.x 不承诺旧存档兼容。
- D004/D011：本地化是架构基础；社区译文保持外部许可边界。
- D017–D021：加工快照、库存事务、Crusher 保存/菜单。
- D022–D029：流体、Steam Engine、GT6 能量家族和 KU/RU 边界。
- D030–D033：版本迁移、Data Component 所有权、服务器权威网络和多人守恒。
- D034/D035：图形 QA 的证据边界和最低 NeoForge/Optimized FPS 基线。
- D036–D041：传输图、区块生命周期、流体/物品管与连接渲染。
- D042–D047：附件持久化、Cover 行为与非 Logo CC0 美术资源。
- D048–D054：signed-Y 矿脉、原版矿物共存、宿主岩石、Raw Metal、Amulet 和稳定区域身份。

审核 AI 不应只看最终行为，也应检查每个 `INTENTIONAL_CHANGE` 是否与这些决策一致。

## 6. 当前验证证据

T101 完成后在远程 Docker 构建环境执行：

```bash
./gradlew test
./gradlew build
```

两条命令均成功，`build` 同时通过 `verifyCoreArchitecture` 和语言目录验证。
T101 新增定向测试 10 个，0 失败，覆盖：

- 负区块坐标区域枚举；
- 相同输入的稳定规划；
- 维度/目录/间距的种子隔离；
- signed Y 与四种材料层；
- 当前区块裁剪；
- 整条矿脉的出生点排除；
- Feature 配置 Codec；
- 现代维度/生物群系 key/tag 适配；
- Feature 注册身份；
- GT6 Copper/Iron/Tin 石质宿主映射、宿主感知查找、Gold/深板岩缺失变体失败关闭与非法宿主拒绝。

静态测试资产快照：78 个 `*Test.java` 文件、249 个 `@Test` 方法标记。
这只是源码清点，不应代替 Gradle 实际运行结果，也未计入所有可能的参数化/集成场景。

其他已有证据：

- NeoForge 21.1.230 最低基线的完整构建。
- Optimized FPS 3.1.23、24 个直接模组文件的哈希固定与真实图形客户端加载。
- 客户端加入隔离服务器，检查朝向、蒸汽输入、Crusher 菜单和管道连接。
- Xvfb/Mesa 图形 QA 与截图/RCON 断言脚本。
- Phase 5/6/8/9 的重复 acceptance 场景脚本。

证据边界：Optimized FPS 图形兼容套件不是在 T102 后再次完整运行；T101/T102
仍没有激活世界生成。本轮新增两次真实固定种子原版世界、分布计数和性能证据，
但真实 GT6 替代世界与 Amulet 图形证据仍属于 T103 激活边界。

## 7. Git/可复现性现状 — 最高优先级风险

当前分支：`main`

当前 `HEAD`：`cf91940 Harden multiplayer machine lifecycle`（T073）

这意味着：**Phase 8、Phase 9、Phase 10 以及部分兼容性/美术跟进仍主要存在于工作区，
没有进入 Git 提交。**

本报告生成前的工作区统计：

- 42 个已跟踪文件有修改；
- `git status --porcelain` 显示 63 个未跟踪路径（其中目录内含多个文件）；
- 本报告已包含在上述未跟踪路径中。

风险：

1. 只审核 `HEAD` 会完全漏掉当前大部分成果。
2. GitHub Actions 只能验证已经推送的提交，不会看到这些本地未提交文件。
3. 未跟踪文件容易在复制、清理或错误打包时丢失。
4. 当前“全量 build 通过”证明工作区可构建，不证明 `cf91940` 单独包含这些功能。

审核 AI 必须以**当前工作区**为输入，第一步运行：

```bash
git status --short
git diff --check
git diff
git ls-files --others --exclude-standard
```

在独立审核和问题修复完成后，建议按 Phase/任务边界拆分审计友好的提交，再推送并取得首次托管 CI 结果。

## 8. 已知缺口与风险排序

### P0 — 审核前必须理解

1. **大量成果未提交。** 这是当前最大可复现性和丢失风险。
2. **T101 只注册适配器，世界生成仍未激活。** 不能用“Feature 已注册”声称矿脉可玩。
3. **计划节点进度不等于内容对等进度。** 批量迁移和发布硬化尚未开始。

### P1 — 下一阶段必须验证

1. T103 正式内容连续两次替代世界是否得到完全相同的 GT6 摘要。
2. 替代模式 Copper/Iron/Gold/Tin 是否按 block ID、signed-Y 和 biome 正确分布，并证明六种原版主世界目标矿石为零。
3. 网格间距 3 只是旧版/校准基线，应在真实 T103 目录下比较后再决定。
4. 真实矿脉加入后每区块生成耗时、候选区域数量和极端配置是否仍无病态行为。
5. 负坐标、大 footprint、跨 Stone/Deepslate 分界时是否无漏区块/重复写入。
6. 若执行 Amulet，只能打开一次性副本并只读检查，哈希前后必须一致；自动统计仍为权威。

### P2 — 进入批量内容前

1. Remaining Covers、其他运输家族和 RU/HU/EU 机器仍缺失。
2. Phase 11 通用视觉/UI 和 Phase 12 批量迁移工具未开始。
3. 现有起步配方/机器平衡仍需真实游玩数据，不应过早扩展成大量内容。
4. 可选兼容层和发布级存档/多人/性能测试完全未开始。

## 9. 建议审核 AI 的检查顺序

### A. 建立真实审计输入

1. 确认审查的是工作区，不只是 `HEAD`。
2. 记录 `git status --short` 和所有未跟踪文件。
3. 验证 `legacy-reference` 固定提交且不进入现代 source set。
4. 检查构建版本与 metadata 的 NeoForge 最低版本一致。

### B. 运行基础门

```bash
./gradlew test --no-daemon --stacktrace
./gradlew build --no-daemon --stacktrace
./gradlew :core:verifyCoreArchitecture --no-daemon
```

检查：测试是否真的执行而非全部被缓存/跳过，是否存在隐藏编译警告、失败报告或未打包资源。

### C. 审核高风险行为

1. Crusher/Engine/管道/端点事务是否在异常、满输出和部分接受时保持资源守恒。
2. BlockEntity 保存迁移是否严格失败关闭，是否可能重复消费或重复输出。
3. 网络载荷是否只携带请求，所有权限和目标状态是否在服务端重建。
4. 传输图是否只处理受影响局部，区块卸载后是否清理瞬态节点。
5. Cover 的私有配置是否不会进入最小客户端视觉同步。
6. 世界生成是否只写当前区块，负坐标候选枚举和可调间距是否无 off-by-one。
7. Copper/Iron/Gold/Tin 是否只放置正确宿主对应的 GT6 自有身份，缺失变体是否可靠失败关闭，且绝不回退到原版方块。

### D. 审核资源、兼容和声明

1. 所有复制的 GT6 非 Logo 资源是否在 `ASSET_PROVENANCE.md` 有固定来源和许可。
2. `en_us`/`zh_cn` key、占位符和 UTF-8 是否严格一致。
3. Optimized FPS 警告是否被正确归因，是否存在被忽略的 GT6 Modern stack frame。
4. `PARITY_MATRIX.md` 的每个 `TESTED` 是否能指向真实测试/脚本，而不是只有文档描述。

## 10. 建议审核 AI 重点回答的问题

1. 当前实现是否存在物品、流体或能量复制/吞失路径？
2. `core` 是否保持纯 Java 边界，是否有平台语义错误地泄漏进去？
3. 版本化 NBT/状态迁移是否覆盖缺失、旧版、跳级和未来版本？
4. 传输网络在放置、拆除、区块卸载/重载和世界重载后是否保持一致？
5. 客户端是否能通过菜单、包或视觉同步修改服务端权威状态？
6. T101 区域候选、footprint 裁剪和密度取样是否在负坐标/跨区块边界正确？
7. 未启用 configured/placed feature 的情况下，Feature 注册是否确实为零世界变化？
8. 当前文档有没有超出测试证据的“完成/兼容/对等”声明？
9. 当前工作区应如何拆分提交，才能让每个 Phase 的代码、资源、测试和文档可独立审核？
10. 在开始 T103 前，是否存在必须先修复的 P0/P1 问题？

## 11. 下一步执行建议

当前计划上的下一项保持为：

**T103 — Starter GT6 vein set**

建议顺序：

1. 先让独立 AI 完成本报告列出的工作区审计，不进入 T103 实现。
2. 修复审核发现的 T000–T102 范围问题。
3. 将未提交成果按任务/Phase 拆分提交，并让 GitHub Actions 得到首次托管通过证据。
4. 开始 T103 时先补齐 GT6 Gold/深板岩方块和处理/资源数据，但不要单独关闭原版矿点。
5. 建立第一批真实目录并用 T102 工具比较网格间距/高度，由项目所有者审阅统计。
6. 在一次原子化数据变更中启用矿脉并移除八个原版主世界 placed feature；连续两份替代世界必须得到完全相同 GT6 摘要、零原版目标矿石和非空 GT6 矿脉证据。

## 12. 审核入口文件

建议按以下顺序阅读：

1. `AGENTS.md`
2. `docs/PORTING_PLAN.md`
3. `docs/DECISIONS.md`
4. `docs/topics/ARCHITECTURE.md`
5. `docs/LEGACY_MAPPING.md`
6. `docs/PARITY_MATRIX.md`
7. `docs/topics/BUILD_VERSIONS.md`
8. `docs/topics/COMPATIBILITY.md`
9. `docs/topics/WORLDGEN_MODEL.md`
10. `docs/topics/WORLDGEN_QA.md`
11. `docs/topics/ASSET_PROVENANCE.md`
12. `.github/workflows/ci.yml`
13. `qa/README.zh_CN.md`

本报告应与上述源码、测试和当前工作区共同审核；任何冲突以任务验收条件、明确决策、
固定旧版源码和实际测试结果为准。
