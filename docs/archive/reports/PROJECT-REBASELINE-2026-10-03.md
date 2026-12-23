# GT6 Modern 完成情况核对与任务重划：审计快照

> 2026-10-03 发布说明：Owner 已批准将方案写入仓库执行。当前认领与验收以 [正式交付计划](../../plans/PROJECT-DELIVERY-2026-10-03.md) 和 [CLAIMS 当前看板](../../coordination/CLAIMS.md#current-delivery-board) 为准。本文保留核对时的基线、建议和完整历史映射；数字不自动代表后续 main。

> 2026-10-13（UTC+8）并行规则更新：Owner 已取消全仓 ACTIVE 实现包数量硬上限；本文 §8.1 的三包建议仅保留为历史，不再约束认领。现行依赖、owner、精确写入范围和共享文件冲突约束以正式交付计划与 CLAIMS 为准。

核对日期：2026-10-02 22:04 UTC（2026-10-03 06:04 UTC+8）。
仓库：[gt6-modern/gt6-modern](https://github.com/gt6-modern/gt6-modern)。
现代基线：`241aecc6d05ded784e83f284af6685cfa7e27ed8`，即合并 [#360](https://github.com/gt6-modern/gt6-modern/pull/360) 后的 main；核对结束时主分支仍在此提交。
上一主线提交：`9a3ca00cad686bdfc341036b621cbc9e74383629`，即合并 [#341](https://github.com/gt6-modern/gt6-modern/pull/341) 后。
旧版行为基准：`3703e40308c8c030763fd6297dea8b210d2a77b1`。
审计阶段产出完整重划提案；本次发布将其作为审计快照入库，未修改代码、Issue、标签或 PR 状态。

## 1. 结论和建议决定

**建议把原 40 个 Phase 12 包重组为 12 个本体交付包 B00–B11，另列 B12 可选兼容、B13 1.0 发布。190 条历史认领记录全部映射归档，39 个开放 Issue 全部登记处置；不再把一条 Issue、一组文件、几十个账本 key 当成独立项目任务。**

最先要做的是恢复可信主线。最新合并保留了 G08 新内容，但也使先前已经合入的其他交付从当前树消失。若继续沿用“已合并 PR 数”或 CLAIMS 的 DONE，会把回退后的能力当作已完成。

这次核对得到三个不同口径：

| 口径 | 可以确认的现状 | 如何使用 |
| --- | --- | --- |
| 既有成果 | 材料、形态、流体、目录/生成工具和多项真实玩法已有大量实现 | 继承已有实现与仍适用的证据，任务重划不清零 |
| 内容账本 | 29,119 条中 5,465 已终态，23,654 待关闭 | 衡量审计闭合；不等于游戏完成率 |
| 项目交付 | 老表写 7/40 完成，但状态过时且已有主线回退 | 不能作为当前已验收包数；按新包的实际行为重新收口 |

旧表的 7/40 算术上是 17.5%，不是文档写的 15%；即使修正算术，也仍然不是玩法完成率。现有证据不足以给出可信的“整个游戏已完成 X%”或剩余人周。给一个百分比会掩盖机器壳、资产导入、真实可玩、同版本验收之间的区别。

建议确认的是以下具体安排：

1. B00 先恢复被覆盖的主线交付、修正基础合同并建立可运行的测试基线。
2. 采用本报告的 12 个本体包与唯一职责分配，历史小分片只作包内检查点。
3. 每个功能包负责自己的实现、配方/获取途径、界面、文本、保存与针对性验收。
4. 搁置项、已接受的并存设计、缺少实际需求的重构不进入必须完成的队列。
5. 以 B11/T129 作为本体完成门；B13 承担 1.0 长期加固。B12 仅按选定的外部模组范围交付。

这是一项替代旧“40 包、允许 32–50 包”规则的提案。采纳后应同步计划入口，不能让新旧两套规则同时生效。

## 2. 主线回退：必须先计入剩余工作

对比 [上一主线与当前 main](https://github.com/gt6-modern/gt6-modern/compare/9a3ca00cad686bdfc341036b621cbc9e74383629...241aecc6d05ded784e83f284af6685cfa7e27ed8)，结合 core 和 neoforge 完整子树及关键文件核对：

| 交付 | 合并前 | 当前树 | 对进度的影响 |
| --- | --- | --- | --- |
| [#359](https://github.com/gt6-modern/gt6-modern/pull/359) 机器注册循环展开 | 1,390 个目录定义 | 1,354 个，少 36 个 | battery_box 60→42；crystal_charger 22→4。目录“完整”声明需撤回到修复完成 |
| [#341](https://github.com/gt6-modern/gt6-modern/pull/341) E06 平台端点 | 有 BatteryBox、EnergyConverter、PassiveBattery 专用 Block/BE 和分派 | 8 个相关平台类缺失，Gt6Blocks 不再分派到它们 | core 的电池/转换数学仍在，真实平台接线回退 |
| [#335](https://github.com/gt6-modern/gt6-modern/pull/335) form 统一词汇 | 有 CatalogFormVocabulary 及回归测试 | 类和测试均缺失，selector 回到直接查询 formPath | 不能将 [#312](https://github.com/gt6-modern/gt6-modern/issues/312) 视为已修；恢复还须处理旧修复未闭合的往返/匹配 |
| [#331](https://github.com/gt6-modern/gt6-modern/pull/331) 机器覆板 | 有 PolicyGatedItemHandler/FluidHandler 等接线 | 两个资源策略包装类缺失，机器相关文件回到较早实现 | 资源级筛选、权限和机器宿主须恢复核对 |
| [#339](https://github.com/gt6-modern/gt6-modern/pull/339) GameTest 红名单 | 有已知失败 TSV | 当前 docs 树不存在该 TSV | 验收证据和实际比较入口须重建，不能只说“继承红” |
| [#347](https://github.com/gt6-modern/gt6-modern/pull/347) 生成材料分层 | 生成类平铺，生成器同步 | 回到 material.generated 路径 | 不应再把整理计为当前已保留 |
| [#356](https://github.com/gt6-modern/gt6-modern/pull/356) / [#358](https://github.com/gt6-modern/gt6-modern/pull/358) 有限包迁移 | 多方块结构下沉、部分 GameTest 搬包 | 回到原位置 | 这是迁移回退；不能把每个旧路径消失都说成“功能/测试删除” |

确认缺失的 E06 平台类为：BatteryBoxBlock、BatteryBoxBlockEntity、BatteryItemEnergy、EnergyConverterBlock、EnergyConverterBlockEntity、LegacyVoltages、PassiveBatteryBlock、PassiveBatteryBlockEntity。

**恢复方式应逐项对账并保留新 G08 内容。不要把整个 main 直接重置到上一提交，也不要把旧 PR 整包无审查重新覆盖。** 旧 PR 自身的未完成点也要保留：例如 [#335](https://github.com/gt6-modern/gt6-modern/pull/335) 并没有闭合实际双向转换，旧 [#334](https://github.com/gt6-modern/gt6-modern/pull/334) 的“全部 universal chance=0 都转必出”不能作为正确恢复目标。

并非所有近期交付都消失：当前 [Gt6Client](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java) 仍包含 Cell/Mold/Juicer 模型安装器，[#336](https://github.com/gt6-modern/gt6-modern/pull/336) 的接线成果不能重复实施。当前 G08 的蜂域、箭、落块、掉落与地牢新增实现也应保留。

GitHub compare 文件列表有 300 条返回上限，本报告没有把返回的 300 当成完整差异数量；上面的结论使用子树清单和关键文件进一步核对。

## 3. 已经有什么、还缺什么

### 3.1 可继承的基础与实际代码

| 领域 | 当前可核对成果 | 不能由此推导的结论 |
| --- | --- | --- |
| 迁移基础 | 旧计划保留 T120–T126、T127A–D 共 11 个基础任务完成记录；确定性清单、reviewed 生成管线、翻译与目录工具已建立 | 不代表 T127E–T129 的运行时和最终验收已完成 |
| 材料/形态 | 1,497 材料身份、160 别名解析、382 factory profiles；452 form 定义、326 active forms、78,682 合法材料/形态变体 | 目录条目不等于每种物品都已能在生存中获取并使用 |
| 独立内容/流体 | 1,397 独立物品、111 独立方块；681 owned 流体、152 固定容器、453 别名候选 | 身份、容器定义不等于所有流体反应和加工端点已全覆盖 |
| 能量/运输/覆板 | 1,096 transport 定义、83 attachment 定义；已有 native 网络、具名管道及多种真实容器 | E06 接线回退、轴/齿轮及机器控制等缺口仍存在 |
| 基础机器/加工 | 247 basic_processing 共享消费者；工具/自动工具、成型、热加工、木材、矿石处理和规则实现已有 | 族级 GUI、侧面策略、实际供能、所有生命周期尚不能用目录数证明 |
| 世界/生物 | 矿脉、岩层、泉、基岩钻/探矿、三维度资源、九树种等已有代码及历史证据；G08 增加蜂和探索内容 | 旧 worldgen 账本仍大量未闭合；最新组合版本未重新实机验收 |
| Reviewed 数据 | 25 批；4 基础、259 流体、83 generalized、1,073 universal，共 1,419 reviewed 配方条目；另有 45 handler rules、120 fuel entries、8 ore profiles | 不同层级不能直接相加成完整玩法覆盖率；动态规则和燃料必须有实际消费者 |
| 资产/客户端 | H02 已导入 13,853 资产，机器/世界纹理与部分 GUI 已有；Juicer 事件接线当前存在 | 文件导入不等于模型实际使用；H02 presentation 完成声明已撤回，仍须真实客户端证据 |

当前全链条的主要剩余面：

- **基础合同与主线恢复**：36 个目录定义、E06 平台端点、机器覆板、词汇适配及验收基线。
- **完整动力和控制**：燃料图的真实消费者、各能源族和方向/损耗/超载、52 个轴与 13 个齿轮箱、机器侧红石/传感控制。
- **多方块与核**：结构引擎存在，但当前 MultiblockMachineStructures 只显式映射焦炉 17000、基岩钻 17999，不能代表全工业结构。49 个核域目录变体仍缺完整物理。
- **全配方和生存可达性**：已经迁移的配方必须有原料、机器、能源及输出消费；不能用 static JSON 数量代替整条链。
- **生物/探索最终范围**：当前 G08 报告仍包含地牢代表性替代和省略，例如房间中的泵/排水/网络、spawner、Library 部分内容；需要补齐或按既有政策明确接受差异。报告引用的 D166 在当前 DECISIONS 中未找到，不将其当作已记录批准。
- **呈现与退出门**：完整模型接线、状态/流体显示、玩家界面和文本、真实客户端、存档/区块/多人、最终账本与发布。

### 3.2 内容账本的精确口径

来源：[migration/generated/semantic-coverage-summary.json](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/migration/generated/semantic-coverage-summary.json)。这是当前提交中的已跟踪产物，本次未重新运行生成器。

| 类别 | 清单总数 | 已终态 | 部分迁移 | 未审核 |
| --- | --- | --- | --- | --- |
| 材料 | 1497 | 1497 | 0 | 0 |
| 形态/前缀 | 452 | 452 | 0 | 0 |
| 配方来源 | 3169 | 483 | 1608 | 1078 |
| 机器来源 | 255 | 255 | 0 | 0 |
| 流体别名来源 | 453 | 453 | 0 | 0 |
| 覆板来源 | 78 | 78 | 0 | 0 |
| 世界生成 | 346 | 9 | 0 | 337 |
| 独立物品来源 | 1123 | 0 | 1123 | 0 |
| 独立方块来源 | 167 | 0 | 167 | 0 |
| 多 Tile 注册 | 1354 | 1354 | 0 | 0 |
| 实体来源 | 4 | 0 | 0 | 4 |
| 能量/运输来源 | 82 | 82 | 0 | 0 |
| 资产来源 | 20139 | 802 | 0 | 19337 |
| 合计 | 29119 | 5465 | 2898 | 20756 |

已终态 5,465 = MIGRATED 4,244 + MODERN_REPLACEMENT 701 + PHASE_13_COMPAT 513 + INTENTIONAL_DROP 7；pending 23,654 = 部分迁移 2,898 + 未审核 20,756。账本终态率约 18.77%，生成器的 basis points 值是 1876。

这些是**来源/证据条目**：例如机器身份终态不能证明反应堆运行，世界主体已实现却尚未回填所有来源，也不能算“世界内容几乎没做”。资产和配方的条数高度不均等，不能用平均权重估算开发工期。

### 3.3 可达性报告能证明什么

来源：[当前 progression-report.json](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/migration/generated/progression-report.json)。

当前报告计 1,465 项 = 1,420 静态配方（含 starter）+ 45 handler rules。其中 1,420 纳入静态图，4 可达、1,416 未达；45 规则未展开；另报 5 dead ends、42 cycles。

但其假设是**只从四种矿石起步、没有初始流体**，且明写不建模机器取得、供能、多方块形成。它是模型诊断，不是“实机 1,416 条配方全部坏了”的证据。旧文档中的 55、155 等口径已滞后。

B11 要把模型输入与实际世界获取、动态规则及机器链对齐，并用新生存存档验证；各功能包负责自己的真实获取/消费样例，不能把所有问题留到 B11 才发现。

## 4. 为什么当前分片会互相拖累

1. **按代码层而非玩法分包**：机器归 E、配方归 F、生成归 G、界面/资源归 H，任何一个完整玩法都需要在几条队列之间交接。
2. **真实端点被拆离验收**：E05/E06/F06 实际是一条燃料→供能链；F02/E03/E04/F04 是资源→零件/工具→加工链。
3. **同一根因不断开小 Issue/切片**：#283/#348 与 #312/#362/#363/#365/#366，或 #288/#315/#351，管理数增加却没有增加独立可交付能力。
4. **共享文件多人全量改写**：Gt6Blocks、生成器、语言/资源清单、聚合账本等反复重叠；堆叠分支带入旧副本会覆盖其他已合并成果。
5. **DONE 与当前 main 脱节**：历史 CLAIMS 多处仍写 PR OPEN、未合并，而这些 PR 已关闭或合并；“关闭但未合并”也不等于相应代码必定不存在，可能由后续载体带入。
6. **把纯维护建议升级成必做功能**：双模型、双目录、三条管道实现不天然要求统一；必须先确认各自合同和真实缺口。

解决方向是合并交付责任，并保留少数明确共享接口，不追求消灭一切依赖。

## 5. 新的交付清单：12 本体 + 可选兼容 + 发布

下表的“依赖”指需要先固定的输入/接口，**不一律要求整个前包先完成**。否则基础加工需要能量、能源设备又需要加工零件，会被计划人为制造成等待环。B11 与 B13 的最终门才要求前置交付整体通过。

| ID | 交付包 | 继承状态 | 范围 | 前置接口/结果 | 完成验收 |
| --- | --- | --- | --- | --- | --- |
| B00 | 恢复主线和统一基础契约 | 恢复优先 | 恢复被删交付；目录/词汇/提供方/配方转换契约；可靠测试基线 | 无 | 确认旧已交付行为仍在当前树，生成器与产物一致，已知红逐 ID 可追踪；不强行合并所有模型。 |
| B01 | 世界资源与勘探开采 | 主体存在，待收口 | 三维度矿物、岩层、泉、水域、地表岩石/粘土、基岩抽取和探矿 | B00 | 新世界能找到、开采并取得正确材料；固定种子、存取档、掉落及当前视觉通过。 |
| B02 | 基础工业与工具制造 | 主体存在，待组合验收 | 基础加工、矿石处理、手工/自动加工、成型合金木材、装配维修；流体装卸端口归 B04，动力曲柄归 B03 | B00；B01 资源输入约定、B03 供能接口 | 从可获得资源制造零件/工具并真实加工；自有机族的菜单、状态、保存、侧面规则同包完成。 |
| B03 | 完整动力与储能 | 平台交付回退，且全域未完 | 燃料→热/蒸汽→动力；曲柄、电池、转换器、激光、轴/齿轮、MU/QU 等自有余项，排除核与大型多方块 | B00；B02 零件/配方接口、B04 流体端口契约 | 持续供能、收发方向、损耗/超载、带电物品和各档位闭合；燃料数据由实际机器消费。 |
| B04 | 储存运输与自动控制 | 主体存在，端点/控制有缺口 | 物品/流体储存、管道/电线、泵、tap/funnel/nozzle、覆板、sensor/computer/portal 及控制型 placeable | B00；与 B03 共用已固定的能量/流体端口契约 | 完整装卸/过滤/控制链可用，普通容器可连接，六面红石正确，断连/卸载/多人无复制丢失。 |
| B05 | 化学和流体加工 | 部分实现 | 单方块化学处理链及共享化学 map 数据；排除 B06 生物来源和 B07 专用多方块 map | B02、B03、B04 | 配方从实际取得的材料/流体运行；用量、selector、chance、副产物、重载均有真实消费者。 |
| B06 | 树木农业食物与蜂类 | 主体存在，待闭环验收 | 植物取得/生长/采收，Food/Crops/Potions，蜂巢、育蜂和分析机器 | B00；加工用 B02、B04 接口 | 自然获取→生长/养殖→加工→食用/药水/产物的闭环；状态、实体和界面一起完成。 |
| B07 | 多方块工业 | 框架已有，结构族未全实现 | 公共形成/part 路由、各工业结构、专属配方、大型储存/热机/能源结构 | B02、B03、B04；共享化学输入用 B05 | 逐结构形成、运行、拆坏、修复、卸载与恢复；只有焦炉和钻机不能代表全族。 |
| B08 | 核反应堆 | 目录壳，核心物理未交付 | 49 个目录变体对应的核心、燃料/增殖/衰减棒，中子、热、冷却和蒸汽 | B03、B04 已固定的流体/热契约 | 保持分阶段物理和燃耗/产物；异常工况及存档恢复通过，不能用通用发电壳替代。 |
| B09 | 实体战利品与地牢 | 最新主体已合入，省略项待裁定 | 材料/药水箭、落块、mob drops、loot/袋/箱、钥匙/硬币堆及 DungeonGT | B01、B02；房间机器用 B03/B04/B07 | 自有房间和掉落/锁交互可玩；代表性替代有明确接受决定或补齐真实行为。 |
| B10 | 公共材质呈现与文本 | 资产多已导入，运行呈现未闭合 | 现存材料/形态/流体/通用方块的实际模型接线、共通文本及呈现设施 | B00 的注册和资源契约 | 已有资产真实被消费，原有内容不再未声明占位；en/zh、资源重载、各视觉族实机证据齐全。 |
| B11 | 本体集成和 Phase 12 完成 | 依赖未闭合 | 全生存可达性、跨域回归、账本终态与 T129 验收 | B00–B10 全部交付 | 全部自有内容可获得/可消费，合法差异明确；同一候选 JAR 的自动化和实机全门通过。 |
| B12 | 可选模组兼容 | 后置可选 | T130–T133：配方查看器、信息查看、储存网络与外国维度兼容 | B11；仅所选兼容列入发布 | 可选边界隔离，模组存在/缺失两种环境都通过；不会反向扩大本体任务分母。 |
| B13 | 1.0 发布加固 | 后置必过 | T140–T145 的长期存档/多人/大工厂性能、差异核对和可复现发布 | B11；若启用 B12，再验所选集 | 无已知严重复制/丢失，版本化存档、长时压测与发布证据通过。 |

B00–B11 共 12 个本体管理单位，工作量不相等。它们是对现有成果的接续包，不是 12 个从零重做的项目。B08 工作明显重于一个文档或目录修复，不能再机械按“每包同一周”排期。

### 5.1 唯一职责与共享入口

| 边界 | 唯一职责 |
| --- | --- |
| 基础 ID、form 词汇、目录/运行时提供方、配方适配、公共生成合同 | B00 维护；各包提供实际消费用例，不各自加别名表 |
| 资源生成、探矿、开采、基岩钻玩法 | B01；公共多方块形成/part API 由 B07 维护，钻机不再重复立项 |
| 加工、成型、修理的工具机器 | B02 |
| 手摇曲柄、轴/齿轮、单方块供能/储能/转换 | B03；管线通用传输由 B04，核由 B08，大型工业结构由 B07 |
| tap/funnel/nozzle、储存、泵、管道、电线、cover 和机器控制端口 | B04；这些内容从旧 E04/E07 中按用途一次分出 |
| 共享化学 map 与单方块化学处理 | B05；Food/Crops/Potions 来源与生物加工归 B06；专属于大型结构的 map 归 B07 |
| 蜂的繁育、产出、蜂箱/分析、界面和自然取得 | B06；不拆成实体包、机器包、配方包三次交接 |
| 公共多方块形成、part 路由及工业结构 | B07；B08 只复用合适部分，不能假设核物理已由结构框架提供 |
| 核核心、棒、中子/热/蒸汽/燃耗 | B08 |
| 地牢、箭、落块、战利品、锁/钥匙/硬币等探索交互 | B09；房间中复用机器 ID，不复制机器实现 |
| 既有通用材料/形态/流体呈现、共通文本设施 | B10；新增机器/世界/生物自己的界面、纹理和文本由所属包交付 |
| 全局汇总生成与最终完成声明 | B11 集成者唯一写聚合账本；各包提交来源证据 |
| 三种管道运行时与两种配方模型 | 允许已有有界共存。只有具体消费需要才收敛实现 |

Gt6Blocks、Gt6Items、Gt6Client、公共生成器等文件不是新的“工作包”。执行中应指定同一时段的整合写入者；其他包交付明确的注册/消费增量，避免反复提交整份旧文件。不为并行方便新增注册框架或空壳抽象。

### 5.2 包的完成标准

每个功能包达到 COMPLETE_ON_MAIN 必须同时满足：

- 固定本包行为/机族/来源清单，范围内每项有现存实现或已明确批准的差异，不能以目录壳顶替。
- 输入能取得，设备能运行，输出有正确数量、概率及消费途径；保存、区块、多人等适用不变量有证据。
- 本包玩家界面、文本、模型/状态和声音与功能同时完成；已有有效证据可复用，变化的范围补验。
- 按仓库要求完成本包验收、test/build、适用 GameTest、生成与独立审查，并进入当前 main。
- 测试结果记录提交、环境与用例身份。存在本包未解决失败时不得标整包完成；已知非本包失败要逐项说明。
- 本包声明与 PARITY、来源账本、Issue 剩余项一致。

允许同一包内部有少量可审查的功能阶段 PR。阶段 PR 必须提供实际可用的变化和针对性证据，不以“一个文件、一个测试、一个 key”拆 PR。最后有整包收口记录；不要求把数周工作压成一个无法审查的巨大 PR。

## 6. 原 40 个能力包逐项迁移

“当前判断”是代码/目录及已有报告的静态核对，主体保留不表示本次重跑通过。旧 COMPLETE 字样不直接继承为新包完成。

| 旧包 | 旧职责 | 当前判断 | 新归属 | 继承与剩余边界 |
| --- | --- | --- | --- | --- |
| P12-E01 | 机器身份目录 | 回退 | B00 | 当前 1,354 行；#359 曾补到 1,390 行，最新合并又减少 36 行。先恢复身份、生成器及资源，并保持旧存档 ID。 |
| P12-E02 | 通用机器契约 | 部分且有回退 | B00、B04；各功能包继承验收 | 库存、tank、事务和保存已有基础；#331 的 PolicyGated 包装等被移除。基础修复归 B00，控制/运输端点归 B04，族级生命周期随功能交付。 |
| P12-E03 | 基础加工消费者 | 主体保留 | B02 | 247 行 basic_processing 共享消费者已有记录与代码；完整菜单、侧面约束、真实能源及全族生命周期仍须验收。 |
| P12-E04 | 手工和自动工具机器 | 主体保留 | B02 主体；流体装卸端口 B04；动力曲柄 B03 | 204 tool_machine、10 autotool 的目录与专用实现可继承。按用途一次分配：加工/修理归 B02，tap/funnel/nozzle 归 B04，手摇供能归 B03；不再由多个包重复做同一端口。 |
| P12-E05 | 热与蒸汽生产 | 部分 | B03 | 燃烧箱、锅炉、蒸汽机起步链已有；完整燃料、机型、损耗、排放和持续供能仍待闭合。 |
| P12-E06 | 储能与能量转换 | 平台接线回退且范围未完 | B03、B08 | #341 的电池箱、转换器、被动电池专用平台类在当前树缺失；齿轮/轴、MU/QU、流体输入转换仍有范围缺口。核反应堆单归 B08。 |
| P12-E07 | 流体储存输送 | 主体保留 | B04 | 88 个储存身份、既有泵及远距流体管的专用实现和历史验收可继承；当前组合版本、交互/界面和端点关系仍待复验。 |
| P12-E08 | 传感控制传送门 | 部分 | B04 | sensor、portal 及中继已有；computer/placeable/机器侧控制余项、真实红石取侧与信号源资格待闭合。 |
| P12-E09 | 多方块 | 部分 | B07 | 已有形成、part 绑定、builder wand 等基础；当前结构映射只显式返回焦炉 17000 和基岩钻 17999，不能称全部多方块完成。 |
| P12-E10 | 机器退出门 | 未闭合 | 各功能包；B11 汇总 | 菜单、持久化、区块、多人和守恒改为每个功能包完成条件；B11 只做跨系统集成验收。 |
| P12-F01 | 配方模型和生成管线 | 基础保留 | B00 | reviewed batch、provenance 和模型/适配基础已有；词汇与概率边界回退须先处理。 |
| P12-F02 | 矿石处理 | 部分 | B02 | 8 个 reviewed ore profiles 和已迁移链可继承；副产物/形态提供方、全基础内容可获得性不可由已有条数推导。 |
| P12-F03 | 化学和流体配方 | 部分 | B05、B07 | 单方块化学及共享 map 数据归 B05，多方块专属 map/实际消费归 B07；Food/Crops/Potions 来源归 B06，避免重复归属。 |
| P12-F04 | 成型合金木材 | 主体保留 | B02 | 已有 forming/thermal/wood/vanilla 规则和报告；与工具机器合成一个从资源到零件的验收闭环。 |
| P12-F05 | 食物作物药水 | 主体保留但整包待复核 | B06 | #206 closed 且未 merged 不能直接算主线交付；当前树确有 Food/Crop/Potion 规则及 GameTest，须按现存消费者复用，不能判定为全无或全完。 |
| P12-F06 | 燃料图 | 数据与固体消费保留 | B03 | 25 批 manifest 中已有 120 fuel entries；D162 明确 RecipeMap 燃料消费者尚属于机器缺口。数据域终态不等于完整发电链完成。 |
| P12-F07 | 手工装配维修转换 | 部分 | B02 | 45 条 reviewed Handler rules 已有；完整工具取得、装配维修和转换链仍待收口。 |
| P12-F08 | 动态规则和监听 | 规则底座保留 | B00；B02/B05/B06/B07 消费 | 共享解析/重载契约仅 B00 维护，各领域新增规则由对应功能包一次交付；不再把每个 listener/call site 独立认领。 |
| P12-F09 | 生存可达性 | 未闭合 | B11；各功能包提供实际链 | 现有报告只建模 1,420 条静态配方，45 条 Handler 规则未展开，能源和机器取得不在模型内。需扩展模型并用真实新存档链验证。 |
| P12-G01 | 世界生成审计框架 | 基础保留 | B01 | 已有确定性/分布审计框架，作为世界资源交付的持续验收。 |
| P12-G02 | 主世界矿脉 | 主体保留 | B01 | 矿脉、宿主与历史自然生成/开采证据可继承；核对当前资源、配置与真实掉落，不重复逐材料立项。 |
| P12-G03 | 基岩矿和抽取 | 部分 | B01 | 基岩矿、指示物、钻机和探矿已有；剩余掉落形态、配置/条件范围及完整生存链仍待确认。基岩钻的已实现玩法由 B01 验收，公共多方块引擎归 B07。 |
| P12-G04 | 岩层与转换矿 | 主体保留 | B01 | 123 层/相关 5,160 carrier 的历史交付可继承；已有源码和报告不能替代当前组合版本回归。 |
| P12-G05 | 泉和水域环境 | 部分 | B01 | 泉、水域、黑沙/泥炭等已有；按自有世界范围收口。#364 shelved 不自动重新列入必做。 |
| P12-G06 | 树木植物获取 | 主体保留 | B06；地表岩石/粘土坑归 B01 | 九树种、莓果、Glowtus 等及历史报告可继承；生长、采集、保存、食物/材料加工形成同包闭环。 |
| P12-G07 | Nether 和 End | 基础保留 | B01 | 自有维度内资源仍属本体；外国模组维度仅进入 B12。 |
| P12-G08 | 蜂实体战利品地牢 | 新增主体已合入但未全验 | B06 蜂域；B09 其余 | 当前 #360 加入蜂收口、箭/落块、loot、DungeonGT 房间等；地牢仍记录代表性替代/省略，且主线合并带来其他域回退。 |
| P12-G09 | 世界全域退出门 | 未闭合 | B01/B06/B09；B11 汇总 | 自然生成、可获得性和性能随各域交付；跨三维度最终回归归 B11。 |
| P12-H01 | 资源结构覆盖 | 守卫基础存在 | B00、B10 | 持续检查注册与模型/语言覆盖；当前 #367 说明数量覆盖不能证明资源路径和显示正确。 |
| P12-H02 | 材料和通用呈现 | 资产已导入，呈现未闭合 | B10 | 13,853 资产及 provenance 已合入；PARITY 明确撤回 presentation 完成声明，仍缺模型/客户端消费闭环。 |
| P12-H03 | 机器运输模型和 GUI | 部分 | B02/B03/B04/B05/B07/B08；B10 公共设施 | 静态贴图、状态通道、部分 GUI 已有；各族自己的状态/菜单/声音与行为同包验收，不能把 PNG 导入等同运行效果。 |
| P12-H04 | 世界与实体视觉 | 部分 | B01/B06/B09 | 视觉、声音和真实截图随世界/生物/探索的实际功能交付。 |
| P12-H05 | 全部玩家文本 | 部分 | B10 存量共通文本；各新增功能包 | 现有 en_us/zh_cn 与术语修复保留；新增文本随同一 PR，最终全量扫漏归 B11。 |
| P12-H06 | 真实客户端证据 | 部分 | B10 存量；每个功能包增量 | 按视觉族取证，资源重载和实机显示是完成条件，不再独立排一轮 screenshot 任务。 |
| P12-H07 | 呈现退出门 | 未闭合 | B11 | 汇总各包图形、语言、provenance 证据；不等待最后才修族内界面。 |
| P12-R01 | 语义账本基础设施 | 基础保留，回退需核对 | B00 | 确定性清单/门禁已有；最新差异修改多份指纹与测试，恢复时核对源字节与 Git blob 口径。 |
| P12-R02 | 集成交付和裁定 | 部分 | 每个功能包；B11 汇总 | 证据随功能包提交，聚合物由唯一集成写入者生成；不把纯审计另拆项目任务。 |
| P12-R03 | 全清单终态 | 未闭合 | B11 | 当前 pending 23,654 条。批量关闭须有消费者/资产/合理裁定证据，不能为过门改标签。 |
| P12-X01 | 自动化出口 | 未闭合 | B11 | 同一候选提交执行全量构建、GameTest、生成、专服、保存/区块/多人和性能基线。 |
| P12-X02 | 最终实机出口 | 未闭合 | B11 | 记录实测 JAR、commit、账本摘要、截图和回滚点；本体完成唯一声明门。 |

## 7. 39 个开放 Issue 全量处置

本次取得全部 39 个开放 Issue 的正文及 85 条评论，按后续处置和现存代码核对。下表是建议的规划处置，**没有替用户关闭、改标签或发送评论**。没有单独的 Issue 负责人队列；每条的实作归入指定包，重复讨论保留链接。

| Issue | 主题 | 本次判断 | 归属 | 具体处理/验收 |
| --- | --- | --- | --- | --- |
| [#369](https://github.com/gt6-modern/gt6-modern/issues/369) | 命名规则落点 | 执行清单；从属 #367 | B10；B00 配合词汇注释 | 采用已定的 AGENTS.md Asset rules + 3 处短注释，不新写 DECISIONS。#365/#366 的错误前提先更正；构建检查并入本包，是否新增检查按实际缺口决定。 |
| [#368](https://github.com/gt6-modern/gt6-modern/issues/368) | 命名约定母讨论 | 合并管理，不另开任务 | B10 | 后续评论已用 #369 收窄原来的三层建议，不能照最初正文再加一层决策文件。 |
| [#367](https://github.com/gt6-modern/gt6-modern/issues/367) | plateGem 资源路径 | 当前树确认的缺陷 | B10（早期处理） | 生成器和 32086.json 都含 plateGem；同步改运行资源路径、引用和 provenance 源→目标映射。非法 ResourceLocation 与操作系统无关；不改 legacy 语义符号。 |
| [#366](https://github.com/gt6-modern/gt6-modern/issues/366) | 14 个 form 缺 7 个 | 当前证据推翻前提 | B00 核实并更正记录 | 正确解析得 452 个 FORM；14 个 starter form 归一后全存在。父提交使用同一 TSV blob。不能据此声称接线必崩，也不能直接删保护；启动入口与守卫职责仍要按实际合同验证。 |
| [#365](https://github.com/gt6-modern/gt6-modern/issues/365) | dust_small 别名目标缺失 | 当前证据推翻前提 | B00 核实并更正记录 | FORM 行确有 dust_small/dustSmall，971 个材料的变体支持 dust_small。不能改成 dust_pure/dust_refined。该条与真正的双向词汇转换问题分开裁定。 |
| [#364](https://github.com/gt6-modern/gt6-modern/issues/364) | 地表水不与岩浆反应 | shelved | 不进入本轮必做 | 保留已知差异索引；不因重划自动加 water tag 或更改流体交互。 |
| [#363](https://github.com/gt6-modern/gt6-modern/issues/363) | selector 构造与匹配不同词汇 | 恢复后须闭合的兼容缺口 | B00 | #335 的统一词汇类现已被删。恢复时用 tiny_dust/小粉完整验证构造→matches→JSON→真实物品双向适配；不能只恢复旧的半归一实现。 |
| [#362](https://github.com/gt6-modern/gt6-modern/issues/362) | 启动校验和匹配母讨论 | 讨论入口，工作与子项去重 | B00 | 匹配归 #363；#365/#366 的目录缺失论断不成立。恢复统一词汇后验证实际启动调用，准确说明校验范围；文档与生产行为一致。 |
| [#353](https://github.com/gt6-modern/gt6-modern/issues/353) | 核堆范围过大 | 明确的本体功能缺口 | B08 | 49 是目录行/变体，不是 49 个独立任务或唯一数值 ID；实现中子、热、蒸汽、棒转化和分阶段 tick，不能以发 EU 的壳替代。 |
| [#351](https://github.com/gt6-modern/gt6-modern/issues/351) | 运输三路合一前提 | 接受共存；仅未来替换时启用 | B04 | 与 #288/#315 共用一份清单。普通容器 capability、蒸汽机正面特例、强红石、Brass 侧配置、几何/definition 未等价前保持现状。 |
| [#350](https://github.com/gt6-modern/gt6-modern/issues/350) | 轴被误归为齿轮箱 | 目录缺陷 + 待实现玩法 | B00 目录；B03 行为 | 61 行为 48 非木轴 + 13 齿轮箱，另有 4 木轴，共 52 轴。修扫描器 aClass 状态污染；分类修正不能改变已有现代注册 ID。齿轮交互、转速/带宽和过载在 B03 完成。 |
| [#348](https://github.com/gt6-modern/gt6-modern/issues/348) | 材料身份/形态提供方 | 具体跨目录合同待闭合 | B00 | MnO2 对 pyrolusite，不是 manganese；CaCO3 对 calcite，osmium 对 osmium_elemental。另 5 项可能由原版物品提供，按真实消费者验证，不能强求三套表相等。 |
| [#344](https://github.com/gt6-modern/gt6-modern/issues/344) | 红石查询取侧相反 | 有源码支持的行为缺陷 | B04 | 只在 Minecraft 查询方向→cover 物理面转换一次。实测六面消费者，机器及管道弱/强输出和拆除，不能全局反转 AttachmentDirections。 |
| [#340](https://github.com/gt6-modern/gt6-modern/issues/340) | 机器不被红石线识别为源 | 信号源资格缺口 | B04 | 与 #344 一起交付，但分别验收。按能力契约选择 isSignalSource 表达；不被旧断言迫使添加不必要的 blockstate，也不通过删测试掩盖问题。 |
| [#330](https://github.com/gt6-modern/gt6-modern/issues/330) | GT6 岩石与原版同名 | shelved | 不进入本轮必做 | 遵守已定不改名、不改配方。讨论里的“1.7.10 原版已有三种岩石”已被后续纠正，不沿用错误历史依据。 |
| [#325](https://github.com/gt6-modern/gt6-modern/issues/325) | GameTest 崩溃/已知红/门禁 | 首要验证基础缺口，交付有回退 | B00；B11 最终清零 | #339 的 TSV 当前缺失。恢复可靠汇总，采用运行器唯一用例 ID，逐项比较失败集。格式测试不等于实际比较；历史 12–14 红不能充作本次结果，CI 运行方式需在执行方案明确。 |
| [#316](https://github.com/gt6-modern/gt6-modern/issues/316) | material/generated 循环 | 已合入整理被回退；非已证运行 bug | B00 | #347 曾同步搬生成类与生成器，当前回到旧包。按 D157 核对恢复并验证再生成，不扩大为新模块或全体值对象搬迁。 |
| [#315](https://github.com/gt6-modern/gt6-modern/issues/315) | Brass/Bronze 克隆 | 已裁定不执行合一 | B04 边界记录 | 与 #288/#351 去重；CatalogTransportBlock 并非可直接替换的父类，不为了约 144 相似行另开重构任务。 |
| [#313](https://github.com/gt6-modern/gt6-modern/issues/313) | Juicer 模型没接线 | 原接线问题当前已有实现；呈现余项另验 | B02；B10 公共设施 | Gt6Client 当前保留 Cell/Mold/Juicer 安装器。核对事件回归后收窄原 Issue；液体模型数据及物品渲染 pass 的实际显示随 B02 验收，不能再做一次同样接线。 |
| [#312](https://github.com/gt6-modern/gt6-modern/issues/312) | form 词汇分叉 | 仍需整体修复；旧修复回退 | B00 | 保留既有 ID 和小粉 1/4、微粉 1/9 物质量；覆盖真实物品→解析→匹配→还原及特殊提供方。目录有目标形态，不以错误统计扩大缺口。 |
| [#300](https://github.com/gt6-modern/gt6-modern/issues/300) | 低优先级审查总表 | 索引/维护，不整包照搬 | B00 文档基线；确认后的子项归各功能包 | 关联已修项目去重；优先修明确过期文档。动态加载、blockstate、parent 链未追完不能删资产；不按旧统计批量收窄 public 类型。 |
| [#299](https://github.com/gt6-modern/gt6-modern/issues/299) | 食物位置参数 | 可选可读性债务 | B06（维护相关条目时） | 未证实 134 条食物数据有具体错误，不整批改 builder；若动，保证值、效果和标志不变。 |
| [#297](https://github.com/gt6-modern/gt6-modern/issues/297) | 标量解析重复 | 可选维护债务 | B00（触及生成器时） | 两解析器合法输入和错误上下文不同；保留拒绝语义，不新增通用 Java 表达式引擎。目录真实漏项优先。 |
| [#295](https://github.com/gt6-modern/gt6-modern/issues/295) | GameTest 混居 main | 源集维护，不能替代执行可靠性 | B00（恢复核对）；其余条件排期 | #358 的包搬迁又被回退，不能把移动路径算成测试全部删除。先 #325，再比较发现的完整 ID、生产 JAR 与访问边界；旧 181/585 不作为现状。 |
| [#294](https://github.com/gt6-modern/gt6-modern/issues/294) | 无 MC import 类迁 core | 有限分层维护 | B07 公共结构；B00 恢复核对 | #356 移动的 MultiblockMachineStructures 现回到平台包，功能类仍存在。其余候选按职责判断，不按 43/44 类清单整体搬迁。 |
| [#293](https://github.com/gt6-modern/gt6-modern/issues/293) | 过滤/持久化样板重复 | 可选维护债务 | B00 注册入口；各功能包自有保存代码 | 可提取确实相同的私有筛选 helper；不同 BE 的字段、默认值、加载次序不统一成框架。 |
| [#292](https://github.com/gt6-modern/gt6-modern/issues/292) | 岩层审计枚举 | 可选元数据维护 | B01 | 不同 DEFERRED 原因不强并；保持生成器、账本、来源 ID 与序列化语义。 |
| [#291](https://github.com/gt6-modern/gt6-modern/issues/291) | formed packed 无版本 | 标题推断过度；回归证据须继承 | B07；B00 核对 #352 | 已有 v1/formed_v1，合法 mode 31 位可表示。保留旧布局、固定数值/缺字段测试；没有证据不加新迁移框架。 |
| [#290](https://github.com/gt6-modern/gt6-modern/issues/290) | schema 处理不统一 | 可选演进约定 | B03/B04/B07 各自 schema owner | 已有 schema==1 校验；出现真实 v2 时才实现迁移。不把未用同一框架认定为存档损坏。 |
| [#289](https://github.com/gt6-modern/gt6-modern/issues/289) | beginTick 责任分散 | 已有 reset；保留宿主回归 | B04；B00 核对 #346 | 当前 serverTick 已调 beginTick；恢复相关测试并检查实际网络顺序。没有证据不把所有重置搬到 server Post。 |
| [#288](https://github.com/gt6-modern/gt6-modern/issues/288) | 运输多路并存 | D159 已接受共存 | B04 边界记录 | 与 #315/#351 同一议题。只有具体需求要求替换时再验等价，不列作必须完成的统一实现。 |
| [#287](https://github.com/gt6-modern/gt6-modern/issues/287) | 配方 key 拼接 | 维护收敛，已有改动回退 | B00 | 核对 #345 并复用 MaterialFormKeys；字面格式不变，不能把键工厂集中当成 #312 双向转换完成。 |
| [#284](https://github.com/gt6-modern/gt6-modern/issues/284) | 注册表不能冻结 | 可选结构债务 | B00（仅真实发布边界需要时） | 现有去重与不可变读取不能忽略；未发现运行期错误追加，不新增全局冻结状态机。 |
| [#283](https://github.com/gt6-modern/gt6-modern/issues/283) | 多材料目录无交叉校验 | 母问题，具体条目与 #348 去重 | B00 | 方向性约束与实际提供方比强制集合相等更准确；#349 ore/gem 两项不能代表全部材料桥已完成。 |
| [#280](https://github.com/gt6-modern/gt6-modern/issues/280) | 地表指示物重复 | 可选局部重构 | B01 | 普通 Block 与 BaseEntityBlock 不是同类状态模型；只抽取确认相同的无状态辅助，不统一整套掉落/交互。 |
| [#279](https://github.com/gt6-modern/gt6-modern/issues/279) | SHA-256 散落 | 可选维护；输入契约须保留 | B00 | 原始字节、Git blob、编码文本、规范化文本不能混同；D160 既有边界与 #361 字节修正恢复核对，不因相同算法全部合并。 |
| [#278](https://github.com/gt6-modern/gt6-modern/issues/278) | 便携容器四重实现 | 可选维护，非已证复制漏洞 | B04 | 容量、过滤、组件和堆叠各有语义；只有确实等价的委托可合并，保持 simulate、副本隔离和重新取得 handler 后状态。 |
| [#277](https://github.com/gt6-modern/gt6-modern/issues/277) | 两套配方模型 | 保留边界；不用强制统一 | B00 | 核对 #343 的合同/测试。legacy 0=默认必出只在适配边界转换；原生 universal 0 仍可代表不产出。没有测量证据不声称索引/TPS 已改善。 |
| [#190](https://github.com/gt6-modern/gt6-modern/issues/190) | version 与字段命名 | 可选报告口径维护 | B11（生成器变更归 B00） | reviewed 100 与完整 78,682 范围不同；如改名同步消费者，不全量替换所有 version/schemaVersion。 |

### 7.1 需要先更正的目录实测结论

[#365](https://github.com/gt6-modern/gt6-modern/issues/365) / [#366](https://github.com/gt6-modern/gt6-modern/issues/366) 及 [#362](https://github.com/gt6-modern/gt6-modern/issues/362) 后续评论声称 1,106 个 FORM、dust_small 不存在、14 个 form 缺 7 个。该结论在本次基线上不能复现：

- 当前 TSV blob 为 `5ff3fb6287f298b25df3ff6641d1b41e64f96922`；上一主线提交使用**同一个 blob**。
- 按 [CompleteContentCatalog](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/core/src/main/java/org/gt6modern/core/content/CompleteContentCatalog.java) 的格式：首列是行类型，后 12 列各自 Base64 URL 解码；只有首列精确为 FORM 的行计入形态。
- 得到 452 个 FORM，dust_small 与 dust_tiny 都存在；分别有 971、970 个材料的 VARIANTS 包含它们。
- [StarterMaterialForms](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/core/src/main/java/org/gt6modern/core/form/StarterMaterialForms.java) 的 14 个 form 经过 small_dust→dust_small、tiny_dust→dust_tiny 后全部存在。

| 注册表 form | 对应目录 form | 目录中存在 |
| --- | --- | --- |
| ore | ore | 是 |
| crushed | crushed | 是 |
| crushed_tiny | crushed_tiny | 是 |
| crushed_purified | crushed_purified | 是 |
| crushed_purified_tiny | crushed_purified_tiny | 是 |
| crushed_centrifuged | crushed_centrifuged | 是 |
| crushed_centrifuged_tiny | crushed_centrifuged_tiny | 是 |
| dust | dust | 是 |
| dust_div72 | dust_div72 | 是 |
| small_dust | dust_small | 是 |
| tiny_dust | dust_tiny | 是 |
| gem | gem | 是 |
| ingot | ingot | 是 |
| nugget | nugget | 是 |

可复核的最小解析方式（在同一提交的仓库根目录执行；本次已按等价字段规则核对）：

```python
import base64
from pathlib import Path

def decode(value):
    if value == "-":
        return ""
    return base64.urlsafe_b64decode(value + "=" * (-len(value) % 4)).decode()

path = Path("core/src/main/resources/org/gt6modern/core/content/generated/form-item-block-catalog.tsv")
rows = [line.split("\t") for line in path.read_text().splitlines()]
forms = {decode(row[1]) for row in rows if row[0] == "FORM"}
print(len(forms), "dust_small" in forms, "dust_tiny" in forms)
# 452 True True
```

不能据此说“所有词汇问题都没有”：真实物品的反向适配、selector 的匹配、特殊提供方、启动调用都是另一层合同。应修这些消费路径，同时更正错误统计，不从错误统计推导删除守卫或换成别的粉尘形态。

### 7.2 Issue 中需要保留的决定

- [#330](https://github.com/gt6-modern/gt6-modern/issues/330)、[#364](https://github.com/gt6-modern/gt6-modern/issues/364) 带 shelved，保持排除于执行待办。
- [#288](https://github.com/gt6-modern/gt6-modern/issues/288)、[#315](https://github.com/gt6-modern/gt6-modern/issues/315)、[#351](https://github.com/gt6-modern/gt6-modern/issues/351) 共用 D159 的运输并存边界；不是三个必做合并任务。
- [#368](https://github.com/gt6-modern/gt6-modern/issues/368) 已由 [#369](https://github.com/gt6-modern/gt6-modern/issues/369) 收窄为 AGENTS.md + 对应注释，不另写 DECISIONS。
- [#367](https://github.com/gt6-modern/gt6-modern/issues/367) 的非法资源 ID 已在当前生成器和 JSON 中确认。依据 [NeoForge 1.21–1.21.1 Resource Locations 官方文档](https://docs.neoforged.net/docs/1.21.1/misc/resourcelocation/)，小写约束是逻辑 ID 规则；不能描述成只在 Linux 才无效。运行资源可改 snake_case，legacy 原始路径作为 provenance 保留。
- 纯可读性、去重、字段命名与分层候选在相关功能维护时处理；没有真实缺口不扩为新的必做包。

## 8. 执行顺序和防止再次碎片化

### 8.1 接下来先交付什么

**第一优先 B00**：以当前提交和上一主线为基线，逐项恢复已合并交付、核对生成器/产物、保留 G08 新内容；把 #312/#363 的消费合同及 #325 的可靠汇总一起收口。恢复核对可以引用既有 PR，不能把历史提交已通过的测试当成当前合并结果已通过。

B10 的 #367 资源 ID 修复是明确的小范围缺陷，可以在共享文件冲突排除后早期推进。它是 B10 的检查点，不再新增项目包。

B00 固定公共接口后，按实际依赖推进 B01/B02/B03/B04/B06/B10。输入物品 ID、能源收发、流体端口和持久化版本先对齐，包内真实消费者随后闭合。B05、B07、B08、B09 使用这些稳定契约继续；B11 汇总全部本体结果，B13 完成发布加固。B12 在 B11 后按所选兼容范围实施。

建议恢复阶段同时最多 **3 个实现包**处于 ACTIVE，以共享写入范围和可审查吞吐为准；审查、测试角色不另算任务包。这是对旧 3/5/10 并行规定的替代建议，并不撤销已存在的历史授权，也不在本次开启执行任务。

### 8.2 分支和合并约束

- 一个包一个明确负责人、一个最终验收边界。各个包内的检查点不新增 CLAIMS 主任务行。
- 依赖用固定接口/已合并提交表达；需要堆叠 PR 时写明依赖并审查最终合并差异。
- 新 main 合并前后，对本次影响的已交付能力和关键生成产物核对保留情况；检测的是实际会回退的内容，不新增全仓通用校验工程。
- 聚合 ledger/summary/triage 由单一集成者在最终组合树重生成；功能包提交其来源和 resolution 增量。
- 状态至少区分：历史证据、当前实现存在、当前候选验收通过、已合入整包完成。PR closed、merged、Ready 与完整交付不得互相替代。

### 8.3 计划采纳后的文档替换清单

| 文件 | 应改内容 |
| --- | --- |
| docs/PORTING_PLAN.md | 保留总目标、T129 与 1.0 门；将 Phase 12 新认领入口指向 B00–B11；调整与旧任务粒度矛盾的规则 |
| docs/PLANS/PHASE12-capability-packages.md | 将旧 40 包/32–50 规则归档，写入本报告的新包、职责、依赖和验收 |
| docs/COORDINATION/CLAIMS.md | 190 历史记录保留；按附录映射；仅为新包保留当前主状态和唯一负责人 |
| HANDOFF.md | 改为实际 main 提交、当前已知阻塞和下一包，不继续转述早已关闭/合并的 PR 为 OPEN |
| docs/PARITY_MATRIX.md | 区分 identity、runtime、presentation、current-head evidence；反映 E06/词汇/覆板回退及未交付核域 |
| docs/DECISIONS.md | 保留已有差异，修正 MnO2 对应等事实错误；核实 G08 未落档的差异。不为 #369 命名约定另设条目 |
| AGENTS.md Asset rules | 采用 #369 已定落点，避免引用 #365/#366 的错误统计作依据 |
| Issue 正文/评论 | 后续执行时按第 7 节更正或收窄范围，已实现且验证的原诉求才关闭；shelved 保留 |

### 8.4 以后怎样回答“还剩多少”

每次进度更新只报告：

1. B00–B11 哪些达到整包完成，哪些仍在途；B12 选择了哪些兼容，B13 哪些发布门未过。
2. 每包本次完成的实际行为和未过验收项，使用固定机族/来源分母。
3. 当前提交的 ledger pending 及分类变化，注明它是证据账本。
4. 当前提交的构建/GameTest/实机结果与具体阻塞，不按历史 PR 数、文件数或声明 DONE 计进度。

不沿用旧 8–12 周估计。等 B00 恢复、各包行为范围固定后，用实际完成周期和人员/测试容量估算剩余时间；本次证据不足以承诺日期。

## 9. 历史 190 条认领记录的完整去向

来源：[当前 CLAIMS](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/COORDINATION/CLAIMS.md)。190 是按现存任务表提取的**认领记录数**，不是去重后的独立项目数；旧计划所述 133 是历史快照。重复认领、接班和审查修复共用同一新包。

下表只迁移责任，不为每条历史状态重新背书。多归属的旧横跨记录按第 5.1 节明确用途拆给既定包；不保留联合写入同一行为。已完成成果归档继承，未完成内容只在新包排一次。

| 记录 | 原认领名称 | 接续归属 |
| --- | --- | --- |
| 1（L15） | P12-E07 完整流体储存与输送 | B04 |
| 2（L16） | P12-E04 完整手工与自动工具机器 | B02；流体端口 B04；动力曲柄 B03 |
| 3（L17） | P12-F08 完整动态配方与监听规则 | B00 公共规则；B02/B05/B06/B07 各自消费 |
| 4（L18） | P12-F04 完整成型合金热加工木材 | B02 |
| 5（L19） | P12-F05 完整食物作物药水 | B06 |
| 6（L20） | P12-G02 完整Overworld矿脉勘探开采 | B01 |
| 7（L21） | P12-G04 完整岩层与转换矿 | B01 |
| 8（L22） | P12-G06 完整树木植物地表获取 | B06 生物；B01 地表岩石/粘土 |
| 9（L23） | P12-H02 完整材料形态资源呈现 | B10 |
| 10（L24） | Issue #187 世界生成审计双实现契约 | B01 |
| 11（L30） | P12-E08 S3b portal 红石/比较器中继（关闭 D149 延后项） | B04 |
| 12（L36） | P12-H02 B3 census fail-closed 一致性守卫 | B10 |
| 13（L42） | P12-G03 S4 基岩矿抽取机（Bedrock Mining Drill）+ 基岩矿床 1-in-4 指示石 lane + D139/探矿者验收加严 | B01（复用 B07 公共结构） |
| 14（L48） | P12-E02 S2 机器成为 cover 宿主 + handler 资源级谓词 + 能量策略顺序 + 附件持久化 + 视觉态接线 | B00 恢复；B04 端点行为 |
| 15（L55） | P12-E06 能量存储与转换族（battery/converter/charger/gear/laser/nuclear） | B03；核域 B08 |
| 16（L57） | P12-F06 燃料、锅炉、发电机和能量转换配方/燃料图 | B03 |
| 17（L63） | Issue #309 无 legacy-reference 子模块时 :migration-tools:test 真实失败 11 个（P0） | B00 |
| 18（L64） | Issue #324 剩余验收：真实 codec 正反例 + 小矿掉落服务端实证 | B01 |
| 19（L65） | Issue #311 两套配方模型 chance==0 语义相反（必出 vs 永不产出） | B00（保留原生与 legacy 概率边界） |
| 20（L67） | Issue #312 注册表 form 词汇（small_dust/tiny_dust）与目录 TSV 词汇（dust_small/dust_tiny）分叉，别名表覆盖不全致配方静默丢弃 | B00 |
| 21（L69） | Issue #313 ToolJuicerModels 从未接线，32722 方块无自定义烘焙模型（JUnit 直调 install 掩盖缺口） | B02（使用 B10 公共呈现设施） |
| 22（L71） | Issue #317 PorcelainCupFluidPolicy 两处名单判定恒 false（双基准分叉）；禁止单点统一 registryName | B04 |
| 23（L73） | Issue #319 census 守卫按裸文件名匹配可被同名副本蒙混——改按模型解析的目标路径校验 + 同名歧义 fail-closed | B10 |
| 24（L75） | Issue #325 GameTest 全服存量红 + ToolAutomaticLifecycleGameTests:89 NPE 崩运行 + 无基线无门禁 | B00 |
| 25（L93） | P12-E02 S12 处理 `[review][M13] #295`：把 22 个不在 `neoforge/gametest/` 包路径下的 holder 类收拢（206 → 206 全在包内），并以「命名空间过滤跑 runGameTest 前后失败集与用例数一致」取证 | B00（恢复核对；源集整理可选） |
| 26（L99） | P12-E02 S11 处理 `[review][M12] #294`：按**角色**（不是按「无 MC import」）分类 neoforge main 源集中 44 个平台无关类，仅对**被证明可下沉**者做移动，并记录边界 | B07（公共结构；恢复由 B00 统筹） |
| 27（L105） | P12-E02 S10 处理 `[review][H3] #279`：先按**输入契约**（原始字节 / Git blob / 字符串 / 规范化文本）分类全部 42 处 SHA-256 站点，仅对**被证明同契约**的组成组提取具名 helper，且**摘要值必须逐字节不变**；契约不同不得合并 | B00（仅真实输入契约问题） |
| 28（L111） | P12-E02 S9 处理 `[review][M9] #291`：钉住 `MultiblockFormedState` 的位布局（现无任何断言锁定位移）+ 锁定 `formed_v1`/`v1` 两条 codec 语义一致 + 测量并记录 `mode` 31 位溢出行为 | B07 |
| 29（L117） | P12-E02 S8 处理 `[review][M6] #288` + `#315`（复核建议两者一起规划）：先量化 `CatalogTransportBlock` 与 `BrassItemPipeBlock`/`BronzeFluidPipeBlock` 的真实 delta，安全才做最小收敛，不安全则记录有意并存 | B04（保持 D159 共存） |
| 30（L123） | P12-E02 S7 处理 `[review][M1] #283`：先验证再固化方向性不变量（registry ⊆ MaterialCatalog / 符号往返 / 形态归属自洽），记录三套材料数据的权威边界 | B00 |
| 31（L129） | P12-E02 S6 处理 `[review][M14] #316`：消除 `material` → `material.generated` 这条边（向下边只 1 处：StarterMaterials:6/119），加架构守卫，并同步生成器 | B00 |
| 32（L135） | P12-E02 S5 处理 `[review][M7] #289`：把「宿主每 tick 调用 beginTick」从口头约定变成可证伪回归 + 补调用方契约 javadoc | B04 |
| 33（L141） | P12-E02 S4 处理 `[review][M5] #287`：`MaterialFormKeys` 补逆向操作（isFormPath/formPathOf）+ 5 个生产站点去手工 `form_` 字面量 + grep 型守卫 | B00 |
| 34（L147） | P12-E02 S3 处理 `[review][H1] #277`：chance basis-points 常量归一（UniversalProcessingRecipe 5 处裸 10_000 → 单一权威常量）、双模型边界显式化、索引决策可证伪 | B00 |
| 35（L153） | P12-E05 真实燃烧箱与锅炉供汽检查点 | B03 |
| 36（L154） | P12-F07 无歧义材料拆包检查点 | B02 |
| 37（L155） | Issue #189 / Survival M1 重启验证契约 | B11 |
| 38（L161） | P12-E09 S6 builder wand 多方块修补工具 | B07 |
| 39（L174） | Issue #175 满仓生产仍须处理当 tick 输出 | B02 |
| 40（L175） | Issue #177 附件二参方向策略 | B04 |
| 41（L176） | Issue #179 默认配方解码流体注册表复用 | B00 |
| 42（L182） | GOV-PARALLEL-2 双实现者试点治理 | 归档：由新计划统一并行规则 |
| 43（L183） | T127E-BRONZE-DRUM-32102-RUNTIME-FIRST-SLICE 青铜鼓首个真实盖式喷嘴宿主 | B04 |
| 44（L184） | T127E-HAND-CRANK-32111-PLAYER-RU-SLICE 手摇曲柄玩家驱动 RU | B03 |
| 45（L185） | T127E-METAL-DRUMS-32064-32716-RUNTIME-SLICE Invar/Stainless Steel 金属鼓运行时 | B04 |
| 46（L186） | T127E-THERMOS-CAN-32737-PORTABLE-FLUID-SLICE 铝制保温罐便携流体运行时 | B04 |
| 47（L187） | T127E-MEASURING-POT 四种量杯可调单槽流体容器 | B04 |
| 48（L188） | T127H-A-SPECIALIZED-COVER-ASSET-LOCK 五种专用覆板资产锁定 | B04 |
| 49（L189） | T127E-CRUSHER-KU-P4 一阶 Crusher 并行四路 + KU push→pull 完成门 | B02 |
| 50（L190） | T127D-ITEM-PIPE-SIDES Brass item pipe 六面输入/输出四态 | B04 |
| 51（L191） | T127G-W-A 大矿脉主世界批（31/41，余额 9 异维度待裁定） | B01 |
| 52（L192） | T127G-W-F2a 原版粘土矿坑 | B01 |
| 53（L193） | T127G-W-F2b 主世界彩色粘土矿坑（brown/yellow/blue/white） | B01 |
| 54（L194） | T127G-W-C 基岩矿批（47 固定：GEN_FLOOR 34 + 纯异维度 13） | B01 |
| 55（L195） | T127G-W-B 小矿石批 | B01 |
| 56（L196） | T127G-W-F 岩层首批 | B01 |
| 57（L197） | T127G-W-F1 主世界地表岩石 | B01 |
| 58（L198） | T127G-W-F2 StoneLayerOres 赋矿批（Task 8，D095） | B01 |
| 59（L199） | T127G-W-F3 岩层余额 + W-E 泉（Task 9） | B01 |
| 60（L200） | T127G-W-G/H 树木植物原木 + 河流沼泽海洋装饰（Task 10） | B06 树木植物；B01 水域地表 |
| 61（L201） | T127G-W-CLOSEOUT 条件门控矿 + 延后项收口裁定（Task 11） | B01 |
| 62（L202） | T127G-W-I1 下界小矿石宿主批（Niter/Efrine/Cinnabar） | B01 |
| 63（L203） | T127G-W-I2 下界基岩矿批（纯 Nether 6 + GEN_FLOOR 33 隶属） | B01 |
| 64（L204） | T127G-W-I3a 下界红粘土+石英散布+熔岩泉（nether.clay.red / nether.netherquartz / nether.fluid.lava） | B01 |
| 65（L205） | T127G-W-I3b 下界地表岩石批 + NetherCrystals 裁定 | B01 |
| 66（L206） | T127G-W-END End 维度批（小矿 End 隶属 9 + 大矿脉 End 隶属 5 + endstone 载体） | B01 |
| 67（L207） | T127G-W-J/W-K GT6 自有维度 center.* 裁定 + DungeonGT 结构裁定/迁移 | B09（center 既有裁定保留） |
| 68（L208） | T127G-W-E1-FLUID-SPRING-TE 主世界七泉+下界熔岩泉无限再生实体 | B01 |
| 69（L209） | T127G-W-I3c-NETHER-CRYSTALS 十二族晶体矿+唯一邻居生长 | B01 |
| 70（L210） | T127G-W-I3c-CATALOG-COUNT-HOTFIX 晶体形态目录 fresh-suite 计数修复 | B01 |
| 71（L211） | T127D-ITEM-PIPE-PLACEMENT-RECONNECT 既有邻居放置回连 GameTest 收口 | B04 |
| 72（L212） | T127G-W-G1-GLOWTUS-LIGHT-ASSETS Glowtus 十六色资源+满亮度收口 | B06 |
| 73（L213） | T127G-W-F4-RANDOM-SMALL-GEMS 岩层边界随机小宝石 | B01 |
| 74（L214） | T127G-W-E2-SPRING-GRASS-INDICATORS 七种主世界泉水地表指示草 | B01 |
| 75（L215） | T127E-ELECTRIC-SOLAR-PANELS 10050/10051 电力太阳能板 | B03 |
| 76（L216） | T127H-B-POSTLOCK-VISUAL-FAMILIES 覆板与新增世界生成族真实视觉收口 | B04 覆板；B01 世界；B06 生物 |
| 77（L217） | T127E-ROTATIONAL-PUMP-16001-16004 四档 RU 旋转泵 | B04 |
| 78（L218） | T127E-FLUID-TAPS-32080-32728-32732 六种流体龙头 | B04 |
| 79（L219） | T127E-FLUID-FUNNELS-32081-32723-32727 六种流体漏斗 | B04 |
| 80（L220） | T127E-FLUID-NOZZLES-32079-32746-32750 六种流体喷嘴 | B04 |
| 81（L221） | T127E-FLUID-CAP-NOZZLES-32058-32062-32082 六种流体盖式喷嘴 | B04 |
| 82（L222） | T127E-BAROMETER-GAS-CYLINDERS-32055-32057-32078 四种气压计气瓶 | B04 |
| 83（L223） | T127E-PORCELAIN-CUP-32739 瓷杯流体容器 | B04 |
| 84（L224） | T127E-CERAMIC-JUG-32740 陶壶流体容器 | B04 |
| 85（L225） | T127G-W-H1-LIGHT-PYLON-ORE-EMBEDDING 浅色深海棱柱石塔软锰矿嵌入 | B01 |
| 86（L226） | T127G-W-D3-NODEEP-SUBSTITUTION-READY-SLICE 硫/褐煤 mNoDeep 材料就绪切片 | B01 |
| 87（L227） | T127G-t1 基线 LF 回归防护（tools/migration 两测试 fresh-clone stale 收口） | B00 |
| 88（L228） | T127G-Minor-Closeout 已合并 PR（#6-#9）遗留小修（DECISIONS 排序/Nether javadoc 失真/死断言/顺序锁核实） | B01（历史裁定/文档继承） |
| 89（L229） | T127G-W-B/W-C/W-F 等其余批次 | B01 |
| 90（L230） | T127G-issue-#38 全量 FluidType 客户端纹理/tint 缺失 NPE（680+ 流体渲染即崩，含 REI/JEI） | B10 |
| 91（L231） | P12-H02-ASSET-VISUAL-FAMILIES 视觉族资产整合（H02） | B10 |
| 92（L232） | P12-H02-C1-THIRD 石质族形态资产第三子批 | B10 |
| 93（L233） | P12-F03/H03 化学域配方+机器纹理载体（原 #258 线） | B05 化学；B07 专属大型机器；呈现随所属域 |
| 94（L234） | P12-G08/E09/E08-S3/G03 蜂域+多方块+传送门基座+探矿者载体（#268 线） | B06 蜂；B07 结构；B04 传送门；B01 探矿 |
| 95（L235） | P12-G08/E09/E08-S3/G03 Codex 审查修复轮（PR #268 追加） | 同上一行；审查修复并入各所属包 |
| 96（L236） | P12-H02 纯资产载体重建（原 ten-h02-complete 20,170 文件 PR #205 收敛线） | B10 |
| 97（L237） | P12-E08-S3b 传送门红石/比较器中继（D149 闭合，D151 记录） | B04 |
| 98（L238） | P12-E05 前置 build 修复：unit-test worker 堆提升（#271 线） | B00 |
| 99（L239） | T127G-issue-#39 九个世界流体方块缺 blockstate/model 生成器（missing model 告警） | B01 |
| 100（L240） | T127H-ASSET-COVERAGE 全注册表 blockstate/model/lang 覆盖核查与缺口清单 | B10 |
| 101（L241） | T127H-TERMS material.* zh 术语积压清理（首批 214/1354） | B10 |
| 102（L242） | T127H-TERMS-B2 material zh_cn 术语第二批 300 条（1140→840） | B10 |
| 103（L243） | T127H-TERMS-B3 material zh_cn 术语第三批 300 条（840→540） | B10 |
| 104（L244） | T127H-TERMS-B4 material zh_cn 术语第四批 300 条（540→240） | B10 |
| 105（L245） | T128-LEDGER-PREP 25k+ UNREVIEWED 候选机判分类预处理（t128-triage.json 双清单+守卫） | B11（生成契约由 B00 维护） |
| 106（L246） | T127H-TERMS-B5 material zh_cn 术语终批 226 条（240→0+14 白名单，术语线收官） | B10 |
| 107（L247） | T127H-VISUAL 视觉族截图验证产线（8 族/795 方块 manifest+完整性测试） | B10 存量；增量随功能包 |
| 108（L248） | T128-CANDIDATE-REVIEW-1 机判 380 条 CANDIDATE_ 规则审计 + MODERN_REPLACEMENT 241 首批转正 | B11 |
| 109（L249） | T128-CANDIDATE-REVIEW-2 PHASE_13_COMPAT 128 条审计转正（第二批） | B11 |
| 110（L250） | T128-CANDIDATE-REVIEW-3 机判收尾批（MIGRATED 6 + INTENTIONAL_DROP 5）+ 机判线总结 | B11 |
| 111（L251） | T128-WORLDGEN-ADJ-1 worldgen 裁定补充批（198 行=155 注册+43 类） | B01 |
| 112（L252） | T128-WORLDGEN-ADJ-2 captain 裁定执行（russelite 勘误 + PFAA×4 + D125 coltan/D126 蜂窝） | B01 资源；B06 蜂 |
| 113（L253） | T127G-CW1-WATERLOGGED-FAMILY issue #61 含水方块族统一处理 | B01 |
| 114（L254） | T127G-MC-BEDROCK-FLOOR 基岩矿不可开采地板行为 | B01 |
| 115（L255） | T127G-MC-BEDROCK-FLOWERS 基岩矿指示花 | B01 |
| 116（L256） | T127G-MC-STONE-INDICATOR-ROCKS 岩层 1/128 指示石 | B01 |
| 117（L257） | T127G-MC-TREE-GROWTH 九种树生长交互 | B06 |
| 118（L258） | T127G-MC-BUSH-BERRY 灌木成熟与浆果采摘 | B06 |
| 119（L259） | T127G-MC-SMALL-ORE-ALT-HOSTS 小矿 gravel/sand/netherrack/endstone 宿主变体 | B01 |
| 120（L260） | T127G-MC-CUSTOM-WORLDGEN-SLOTS 默认零槽自定义 worldgen 模板 | B01 |
| 121（L261） | T127G-MAT-RANDOM-GEM-FLUORITES 萤石族随机小宝石材料就绪批 | B01 |
| 122（L262） | T127G-MAT-STONE-SITES 七种岩层站点材料就绪批 | B01 |
| 123（L263） | T127G-MAT-RANDOM-GEM-SPINEL-BALAS Spinel + Balas Ruby | B01 |
| 124（L264） | T127G-MAT-RANDOM-GEM-JASPER-WARM Red/Ocean/Rainforest Jasper | B01 |
| 125（L265） | T127G-MAT-RANDOM-GEM-JASPER-COLORS Blue/Green/Yellow Jasper | B01 |
| 126（L266） | T127G-MAT-RANDOM-GEM-TIGER-EYE-A Tiger/Cat/Dragon Eye | B01 |
| 127（L267） | T127G-MAT-RANDOM-GEM-TIGER-EYE-B Hawk/Black Eye + Tiger Iron | B01 |
| 128（L268） | T127G-MAT-RANDOM-GEM-AVENTURINE-A Brown/Yellow/Green Aventurine | B01 |
| 129（L269） | T127G-MAT-RANDOM-GEM-AVENTURINE-B Black/Blue/Red Aventurine | B01 |
| 130（L270） | T127G-MAT-RANDOM-GEM-AMAZONITE-OPAL Amazonite + Opal | B01 |
| 131（L271） | T127G-MAT-RANDOM-GEM-ONYX-JADE Red/Black Onyx + Jade | B01 |
| 132（L272） | T127G-MAT-KNO3-NODEEP Potassium Nitrate mNoDeep | B01 |
| 133（L273） | T127G-SL-REM-VANILLA-L107-207 Vanilla Stone 剩余岩层/内联矿清单 | B01 |
| 134（L274） | T127G-SL-REM-BASALTIC-L209-253 Basaltic/Komatiite/Kimberlite/Basalt 剩余岩层 | B01 |
| 135（L275） | T127G-SL-REM-ANDESITE-L254-267 Andesite 剩余岩层 | B01 |
| 136（L276） | T127G-SL-REM-CHALKY-L270-295 Talc/Chalk/Marble 剩余岩层 | B01 |
| 137（L277） | T127G-SL-REM-LIMESTONE-L297-336 Dolomite/Limestone 剩余岩层 | B01 |
| 138（L278） | T127G-SL-REM-GRANITES-L339-382 GraniteBlack/Red/Granite 剩余岩层 | B01 |
| 139（L279） | T127G-SL-REM-DIORITE-L384-403 Diorite 剩余岩层 | B01 |
| 140（L280） | T127G-SL-REM-SCHISTS-L406-434 Gneiss/Pink/Gray/Green/Blue Schist 剩余岩层 | B01 |
| 141（L281） | T127G-SL-REM-OTHER-L437-475 Shale/Slate/Quartzite 剩余岩层 | B01 |
| 142（L282） | T127G-SL-REM-INTERFACES-L481-571 StoneLayer 转换矿接口剩余 | B01 |
| 143（L283） | T128-RCP-SRC-POTIONS `Loader_Recipes_Potions.java` 352 行域 | B06 |
| 144（L284） | T128-RCP-SRC-FOOD `Loader_Recipes_Food.java` 304 行域 | B06 |
| 145（L285） | T128-RCP-SRC-CROPS `Loader_Recipes_Crops.java` 133 未审行域 | B06 |
| 146（L286） | T128-RCP-SRC-FUELS `Loader_Fuels.java` 108 未审行域 | B03 |
| 147（L287） | T128-RCP-SRC-TEMPORARY `Loader_Recipes_Temporary.java` 90 行域 | B02 主责自有 14 项归属；纯外部 B12 |
| 148（L288） | T128-RCP-SRC-MULTITILE `Loader_MultiTileEntities.java` 77 内联配方行域 | B02 主责装配配方；按产出交给对应机器包验收 |
| 149（L289） | T128-RCP-SRC-OREDICT `Loader_Recipes_OreDict.java` 74 未审行域 | B00 公共 listener；规则随 B02/B05/B06/B07 |
| 150（L290） | T128-RCP-SRC-WOODS `Loader_Recipes_Woods.java` 71 未审行域 | B02 |
| 151（L291） | T128-RCP-SRC-HANDLERS `Loader_Recipes_Handlers.java` 64 行域 | B02（B00 维护动态载体） |
| 152（L292） | T128-RCP-SRC-FOREIGN `Loader_Recipes_Foreign.java` 58 行域 | B12 主责外部；含自有内容者回归本体所属包 |
| 153（L293） | T128-RCP-RM-MAPS-FORMING `RM.java` map identity 分片 | B02 |
| 154（L294） | T128-RCP-HINTS-TREES `Loader_Recipes_Hints.java` tree/display 分片 | B06 |
| 155（L295） | T128-RCP-RM-MAPS-SPECIAL `RM.java` map identity 分片 | B05 单方块；B07 多方块专用 map |
| 156（L296） | T128-RCP-TOOLS-CRAFT-B `Loader_Tools.java` craft 分片 B | B02 |
| 157（L297） | T128-RCP-RM-MAPS-THERMAL `RM.java` map identity 分片 | B02 |
| 158（L298） | T128-RCP-TOOLS-CRAFT-A `Loader_Tools.java` craft 分片 A | B02 |
| 159（L299） | T128-RCP-HINTS-BASE `Loader_Recipes_Hints.java` base/display 分片 | B10 共通说明；实际玩法随所属包 |
| 160（L300） | T128-RCP-RM-MAPS-TOWERS `RM.java` map identity 分片 | B07 |
| 161（L301） | T128-RCP-RM-MAPS-UTILITY `RM.java` map identity 分片 | B02 |
| 162（L302） | T128-RCP-ITEMITER-IC2-CANS `Loader_ItemIterator.java` IC2 cans 分片 | B12 |
| 163（L303） | T128-ASSET-COVER-ITEMS cover item 资产闭合 | B04 |
| 164（L304） | T128-ASSET-COVER-BLOCKS cover block 资产闭合 | B04 |
| 165（L305） | T128-ASSET-MATERIAL-BASE material base 资产闭合 | B10 |
| 166（L306） | T128-ASSET-MATERIAL-PROCESSED processed form 资产闭合 | B10 |
| 167（L307） | T128-ASSET-MATERIAL-CRUSHED-TINY crushedTiny 资产闭合 | B10 |
| 168（L308） | T128-ASSET-ORE-MASKS ore mask 资产闭合 | B01 |
| 169（L309） | T128-ASSET-MACHINE-CRUSHER crusher 资产闭合 | B02 |
| 170（L310） | T128-ASSET-MACHINE-STEAM-ENGINE kinetic steam 资产闭合 | B03 |
| 171（L311） | T128-ASSET-COLORED-CLAY colored clay 资产闭合 | B01 |
| 172（L312） | T128-ASSET-GLOWTUS Glowtus 资产闭合 | B06 |
| 173（L313） | T128-ASSET-FLUID-RENDER-A shared sprite/tint 分片 A | B10 |
| 174（L314） | T128-ASSET-FLUID-RENDER-B shared sprite/tint 分片 B | B10 |
| 175（L315） | T128-ASSET-FLUID-RENDER-C shared sprite/tint 分片 C | B10 |
| 176（L316） | T128-ASSET-FLUID-RENDER-D shared sprite/tint 分片 D | B10 |
| 177（L317） | T128-ASSET-FLUID-RENDER-E shared sprite/tint 分片 E | B10 |
| 178（L318） | T128-ASSET-FLUID-RENDER-F shared sprite/tint 分片 F | B10 |
| 179（L319） | T128-ASSET-FLUID-RENDER-G shared sprite/tint 分片 G | B10 |
| 180（L320） | T128-ASSET-FLUID-RENDER-H shared sprite/tint 分片 H | B10 |
| 181（L321） | T128-ASSET-FLUID-RENDER-I shared sprite/tint 分片 I | B10 |
| 182（L322） | T128-ASSET-FLUID-RENDER-J shared sprite/tint 分片 J | B10 |
| 183（L323） | GOV-PHASE12-CAPABILITY-REBASELINE Phase 12 有限能力包重划分 | 归档：本提案替代旧重基线规则 |
| 184（L324） | GOV-AGENTS-AUTO-STOP-SKILL 强制每任务自动调用 Stop That Shit 技能 | 归档：保留现有范围控制要求 |
| 185（L325） | P12-E03 basic_processing 全族真实消费者 | B02 |
| 186（L326） | P12-F02 矿石处理完整链 | B02 |
| 187（L374） | ISSUE-310 恢复 core.catalog.TsvCatalogLoader（dash 语义 + 记忆化 loadDefault） | B00 |
| 188（L380） | Issue #354 machine-catalog 生成器 V[i]-loop 塌缩修复（battery 10081-89/10091-99 + crystal charger 10131-39/10141-49 共 36 身份） | B00（恢复缺失 36 身份） |
| 189（L381） | P12-G08 S1 缺口审计（蜂巢/实体、战利品、DungeonGT 与剩余 GT6 自有 gameplay） | B06 蜂域；B09 实体/掉落/地牢 |
| 190（L382） | Issue #355 legacy 台账 CRLF 指纹审计（影响面逐点确认 + 修复方向决策备忘录） | B00（不混同工作区字节与 Git blob） |

## 10. 核对范围与证据入口

本次实际完成：读取计划/决策/交接/对等矩阵、当前与上一主线的相关源树和生成摘要、近期 PR 合并记录、39 开放 Issue 正文及 85 评论；核对关键类存在/缺失、注册分派、目录行数、452 个 form 及 14 项映射；形成 40 旧包、190 历史记录、39 Issue 的完整去向。

本次未在完整仓库环境运行 Gradle、JUnit、GameTest、服务端或客户端。因此“实现存在”和“过去某 PR 报告通过”均不标成本次运行验证。当前 head 的 GitHub checks/Actions 查询未发现对应运行；现有 CI 仅手动 build，不能替代 GameTest 验收。

主要仓库来源：

- [总计划](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/PORTING_PLAN.md)；[旧 40 包计划](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/PLANS/PHASE12-capability-packages.md)；[历史认领](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/COORDINATION/CLAIMS.md)。
- [决定记录](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/DECISIONS.md)；[对等矩阵](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/PARITY_MATRIX.md)；[交接](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/HANDOFF.md)；[仓库要求](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/AGENTS.md)。
- [材料摘要](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/migration/generated/material-catalog-summary.json)；[形态摘要](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/migration/generated/form-item-block-summary.json)；[流体摘要](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/migration/generated/fluid-catalog-summary.json)；[机器摘要](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/migration/generated/machine-catalog-summary.json)。
- [运输/覆板摘要](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/migration/generated/energy-transport-cover-catalog-summary.json)；[reviewed manifest](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/migration/generated/reviewed-content-manifest.json)；[语义账本摘要](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/migration/generated/semantic-coverage-summary.json)。
- [形态 TSV](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/core/src/main/resources/org/gt6modern/core/content/generated/form-item-block-catalog.tsv)；[RecipeItemSelector](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/core/src/main/java/org/gt6modern/core/recipe/RecipeItemSelector.java)；[注册分派](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Blocks.java)。
- [当前多方块结构映射](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/neoforge/src/main/java/org/gt6modern/neoforge/machine/MultiblockMachineStructures.java)；[可达性检查器](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/tools/migration/src/main/java/org/gt6modern/tools/migration/ProgressionReachabilityChecker.java)。
- [多方块缺口报告](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/reports/P12-E09-GAP-PLAN.md)；[化学缺口报告](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/reports/P12-F03-GAP-PLAN.md)；[G08 收口范围报告](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/reports/PR-BODY-P12-G08-S8.md)。
- Issue 逐条原文链接见第 7 节；恢复证据的 PR 与父子提交见第 2 节。

下一执行任务：**B00 — 恢复主线和统一基础契约**。按正式计划和 CLAIMS 当前看板领取；本次文档发布未开始功能实现。
