# B01 世界资源与勘探开采：候选验收记录

## 恢复检查点说明（2026-10-08 09:06 UTC）

下文保留的是工作区丢失前完整候选的历史验收记录，不是当前分支不完整恢复树的测试结果。当前仅恢复了 canonical material bindings、Cutter parity fixture 和本文；其余候选文件仍在恢复，尚未对恢复后的完整候选重新验收。本报告中的“当前”“最终”“恢复后”均指此前记录时的候选，不表示此 WIP 提交通过测试或 B01 整包完成。原报告 Git blob 为 `fcac93a3938dcec859a880449756616ecd47675e`；以下历史正文未修改。

状态：实现与验收中，不是整包完成声明。固定基线 Minecraft 1.21.1、NeoForge 21.1.230、Java 21；旧版来源 `3703e40308c8c030763fd6297dea8b210d2a77b1`。当前 B01 分支为 `agent/dot/b01-world-resources`。本文只记录有实际输出支持的结果；代码候选提交后补充精确 head；实现阶段的证据不会伪装成最终 head 重跑。

## 已实现的行为

- 基岩钻把世界绝对 Y 转为相对本维度最低建造高度的 Y，再交给旧版五格净空判定。核心仍拒绝 `< 5`；主世界最低高度为 -64 时，控制器 -59 合格，-60 不合格。下界与末地同样按各自最低高度计算。能量、流体、抽取和不可破坏地板合同保持原样。
- 未初始化的基岩矿地板视为无效样本，不再解引用空载荷。世界生成切换大矿/小矿地板时同步缓存 BlockEntity 的实际方块状态，再初始化最终获胜材料。
- 加入基岩钻控制器、钻头和钛致密墙的自有端点配方。控制器和钻头采用旧版 `Loader_MultiTileEntities.java:1283,1178`；墙采用第 1161 行 Welder：4 钛致密板、selector 10、512 tick、64 LU/tick，selector 不消耗。Diamond/ Diamantine 是真实替代关系，不接受任意 gem 容器。
- 探矿器采用用户明确选择的现代配方：铁锤头加普通木柄（Minecraft stick），无序组装；保留 256 耐久、质量 0 和每次使用 10 损耗。锤头制造仍由 B02 提供，不增设廉价替代输入。
- 探矿器模型复用已登记的 CC0 木柄及金属锤头纹理；按旧版柄、柄覆盖层、头、头覆盖层顺序叠放。固定铁色 `C8C8C8`，普通木柄采用 Wood 的 `643200`，这是现代固定配方的视觉选择。
- 泉的视觉从保存的流体身份派生为方块状态；不另存一份可漂移的流体身份。七种已支持流体各用实际 backing 加旧版 spring overlay，未知映射拒绝，未初始化保留明确的 bedrock 诊断状态。无 BlockItem、无 loot、无 FluidHandler 的原合同不变。

## 当前证据

| 项目 | 实际结果 | 限定 |
| --- | --- | --- |
| 地板缓存状态回归 | 原实现 7 例中 1 个语义失败；修复后 focused 87 例通过 | 原始数据生成首次资源缺失另行标记，不混入语义红绿 |
| 主世界/下界自然基岩抽取 | seed `602214076000`，真实自然地板、保存、实际 chunk unload/reload、新 BE、正确材料、精确资源消耗、无重复产出通过 | 主世界控制器 `(1188,-59,1029)` powellite；下界 `(1204,5,1204)` nether_quartz |
| 自然矿石与地表标记 | 同 seed 正常地形的 G02/G04 unload/reload 和一次性正确取得通过 | 非 flat fixture 代替自然生成 |
| 修复阶段 test/build | 3,037 Java 测试，0 失败；53 Python 测试通过 | 在后续配方/视觉变更之前，不能当作最终组合树结果 |
| 配方 codec | 6 例通过 | 真正解码和材料区分，不只检查字符串 |
| 配方原生运行 | 完整 523 例，517 通过，仅 6 个正常地形/跨进程重启前置红；4 个新取得测试均通过 | 包含真实探矿器输出槽点击与重复点击、真实 circuit tag、两种钻头 gem、墙 selector/功率/材料负例 |
| 主世界固定种子 | 169 chunks，A/B exact digest 相等，通过 | chunks 64..76；此轮在泉视觉状态变更前 |
| 末地固定种子 | 169 chunks，A/B exact digest 相等，通过 | `end_large_veins`，中央岛 chunks -6..6；这是明确记录的新窗口，不冒称历史 D122 的未留存数值窗口 |
| 下界固定种子 | 每轮自身不变量通过；A/B exact digest 比较失败 | basalt_deltas 中 quartz 相差 8、small niter 相差 1、red clay 相差 6。保留失败，正在检查相邻 chunk 装饰顺序 |
| 视觉数据生成 | 完成；探矿器及泉模型/状态已生成 | 不是实际客户端截图或烘焙/显示验收 |
| 泉与配方 focused 测试及泉原生生命周期 | 通过；原生完整 524 例、518 通过，仅原 6 个环境前置红 | 新泉实际服务端身份/状态生命周期测试通过：8 个目录定义的初始化、重载、陈旧属性修正、未知保存流体拒绝和同一 BE 保留 |

最早两轮修复阶段原生运行还分别出现未修改的手摇柄/冶炼炉时序测试失败；配方轮未复现。不得删除旧失败或把它们改标为通过。

## 整包验收状态与剩余条件

1. 小矿掉落选择器及平台实际输出已实现，focused 测试与原生 Silk Touch/Fortune/四宿主/物品身份 sweep 通过。五个普通 gem 的 vanilla 提供方已进入 CatalogMaterialBindings 的 canonical 共享记录，局部生产映射已移除；focused 共享提供方、原有别名和消费者测试通过。
2. 下界稳定性：已定位到 vanilla basalt/blackstone 跨 chunk 装饰与 exact-netherrack GT6 放置互相影响的顺序路径；受控 forward/reverse FEATURES 实验已保存两份世界；独立解码准确复现各自报告，发现 5,901 个 GT6↔basalt/blackstone 位置互换，其中 4,526 个距 chunk 边界 0 或 1 格。此实验证明顺序相关路径，不是原 15 个差异块的直接归因（原 A 世界未保留）。临时诊断代码已恢复移除。Owner 于 2026-10-07 22:33 UTC 明确选择受控顺序验收。替代模式现采用 features-halo1-xz-v1，配置摘要包含该版本，准备时间计入性能；三维度全新 A/B 均已通过 exact digest、数量桶和总数零差异；原始失败仍保留。不得据此宣称正常游戏任意加载顺序无关。
3. 较早组合树全量测试为 core 1,576/0失败、NeoForge 1,153/2失败、migration 325/3失败、localization 3/0失败；五项失败均为新增配方计数、progression 报告或视觉 census 的派生锁。共享窗口已在 main 的 8a2adaa0 生效；五项派生锁已按真实生成结果更新。后续组合发现 Cutter 独立期望描述器缺少普通 diamond gem 的 vanilla 身份，与已补齐的 canonical provider 不一致；仅新增明确 diamond/gem → minecraft:diamond 的独立期望，保留全部来源、数量、流体、余料和产出断言。最终 test/build 已成功：core 1,579、NeoForge 1,157、migration 325、localization 3，共 3,064 例，0 失败/错误/跳过；53 Python 例通过。最终数据生成 written=0、removed=0，生成目录 47,336 个文件前后字节相同。较早 native 526 例中 520 通过；新增掉落 sweep/身份测试通过，五项正常地形前置和未修改的 solar/roof 用例失败，restart 用例该轮通过。这些历史失败未被删改或隐去；最终原生 A/B 各 526 例、520 通过，只有五项正常地形和一项真实重启前置未满足；逐 ID 比较通过，无新增、变化或缺失失败。随后以最终源码创建全新 seed 602214076000 正常世界，五项自然地形测试均通过；准备树产物后 save-all flush、完整退出服务端，启动新 JVM 读取同一世界，真实重启验证通过。独立 PR 审查仍待进行。
4. 当前客户端视觉门仍未执行。云执行器拒绝 Xvfb 的 Unix socket；没有绕过该限制，也没有用 JSON 检查冒充截图。探矿器、泉及其他 B01 既有视觉仍须实际客户端检查。
5. 既有 progression checker 对 universal 配方忽略 item outputs；墙输入缺钛致密板的不可达 verdict 仍真实，但不能把该聚合图宣称为完整墙产出建模。墙的实际输出另由原生运行证明；不在本次 count-only 同步里扩大 B11 图算法。
6. B02 的高级零件制造提供方仍未闭合。B01 已实现自身端点配方；完整生存制造链属于明确的后续集成依赖，不能增设无来源捷径。

同包剩余自有资源、掉落、持久化与视觉工作继续按正式计划处理。阶段 PR、测试通过或领取记录都不等于 `COMPLETE_ON_MAIN`；仍需完整候选审查、授权合并与当前主线验收。

## 已批准顺序下的三维度复验

三维度均采用 seed `602214076000` 和 `generation_schedule=features-halo1-xz-v1`。每维度两份全新世界，exact digest 相同、total_delta=0、maximum_bucket_delta=0、forbidden_tracked_ore_blocks=0。Bash/PowerShell 完整驱动契约测试通过（云工作区官方 SHA-256 校验的 PowerShell 7.6.6）。

| 维度 / chunks | 配置 SHA-256 | 两轮相同的确定性摘要 |
| --- | --- | --- |
| 主世界 64..76 | `1bf22557ca228eb36ce9ea5e2a21e823b2c92762507ff9336b3da6778f403cba` | `24e0198fc619181e68d7d93fdae3e4bdaad1ba5414d652383540b8e6fa461f2f` |
| 下界 64..76 | `2970be997cec34cbf401ff8a3104032d66d63f72f20617931938d5d0013444c0` | `97d57094fcbdfb1ef38b62e98ec4db1c540abdef95fa76455f3706c06dd6a256` |
| 末地 -6..6 | `5609615372c0ca2bfeb170be880cc67f1512b32687372f0b2ee2988e37d1e27d` | `196071055720f04d58081394049f591ed74265397bac6c3333cf592891f92978` |

三组报告的准备开销均进入 generation_elapsed_ms，halo 最大样本进入 maximum_chunk_elapsed_ms；没有省略准备阶段或放宽性能限制。最慢的第一轮主世界生成加扫描约 27.6 秒。这些结果只验证已声明的审计顺序，不撤销前述生产探索顺序相关性，也不替代客户端视觉门。


## 最终组合源码自动化复验（2026-10-08 UTC）

以下是恢复后当前候选源码的实际结果；候选尚未提交，不冒称最终 Git head、独立审查或当前 main 的整包验收。

| 检查 | 实际结果 |
| --- | --- |
| Gradle 9.2.1 `test build`，Java 21 | 退出 0，BUILD SUCCESSFUL；3,064 Java 测试，0 失败、错误或跳过（core 1,579，NeoForge 1,157，migration 325，localization 3） |
| `python3 -m unittest discover -s qa/tests -p 'test_*.py'` | 53 例通过 |
| `:neoforge:runData` | 退出 0；written=0、removed=0；生成目录全部 47,336 个文件前后字节相同 |
| `qa/gametest_gate.py run` A/B 与 compare | 各 526 例，520 通过；相同六项特殊运行环境前置；compare 通过，无意外失败或缺失 ID |
| 最终源码、全新正常世界 | G02 自然矿物标记一次性取得、G04 自然层矿生存开采、主世界/下界自然基岩抽取、G06 树叶/地面木棍五项均通过 |
| 同一正常世界、两个独立服务端进程 | G06_RESTART_PREPARED 后保存并正常退出；新进程 G06_RESTART_VERIFIED 通过，保留 resin、maple sap、berry 身份及防重复取得断言；两进程均正常退出 |
| 三维度固定顺序审计及 Bash/PowerShell 驱动 | 复用前述仍适用于未改变的生产/审计源码的通过证据；未新增一轮同样审计 |

正常世界的最终结果仍为主世界 `(1188,-59,1029)` 的 powellite 和下界 `(1204,5,1204)` 的 nether_quartz，均验证真实卸载/重载及精确资源消耗。最终 JAR SHA-256 为 `c87c687ef8528993d8c86b115ab8f31e9f720c16fb9c28645807c8024d6f4629`。

此前 solar/roof 失败在最终 A/B 中均未复现，不能据此删除或宣称已修复。只读检查发现一个有源码依据的候选路径：邻居改变后缓存立即重新读取异步更新的 skylight，而后可保留到 600 tick 周期刷新；加速 GameTest 不等待正常 tick 间隔。历史日志未记录当时缓存/光照值，尚不能证明该路径就是该次失败的原因。未在 B01 改动 solar 生产代码或弱化断言。

实际客户端视觉门仍受已记录的执行环境限制而未运行；高级部件制造的 B02 依赖、独立审查及合并/main 复验仍未闭合。以上自动化结果不构成 B01 COMPLETE_ON_MAIN。
