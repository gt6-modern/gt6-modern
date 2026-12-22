# GT6 Modern 自动验收环境

## 目标

以后不再要求用户在每一个任务后重复手工摆机器、等待加工、退出世界再进入。`qa/run-acceptance.sh` 会在 Linux Docker 编译环境中完成大部分重复验收，并生成机器可读和中文报告。

统一入口：

```bash
bash qa/run-acceptance.sh
```

默认使用项目自己的 `neoforge/build/acceptance` 隔离目录，不读取或修改日常开发世界。

## 自动执行的层次

| 层次 | 自动检查内容 | 当前实现 |
|---|---|---|
| Core / JUnit | 配方、流体、能量、状态机、不变量 | 自动运行全部测试 |
| NeoForge / JUnit | 注册、NBT、能力、菜单、资源 | 自动运行全部测试 |
| Datagen | 生成资源在重复运行时保持确定性 | `runData` 前后快照检查差异，不要求工作区预先提交 |
| 专用服务器 | 真正加载 NeoForge、模组和配方 | 等待服务器达到 `Done` |
| 真实世界场景 | 放置方块、写入物品、等待 tick、读取 NBT 并断言 | RCON 驱动隔离世界 |
| 保存重启 | 加工中保存、停止进程、重启同一世界、检查最终输出 | Phase 5 已覆盖 |
| 客户端冒烟 | 真实客户端资源重载、模型/纹理图集创建 | Xvfb 无界面运行 |

## Phase 5 当前场景

`qa/scenarios/phase5_powered_chain.sh` 自动验证：

1. 粉碎机在 0 KU 时暂停且不吞输入。
2. 青铜蒸汽机正面向粉碎机背面传递 KU。
3. 铜矿只生成一批 2 个粉碎铜矿。
4. 铁矿加工到中途后保存并关闭服务器。
5. 重启同一世界后进度不倒退，最终只生成一批 2 个铁粉。
6. 能量、物品和进度都来自真实服务器 BlockEntity NBT，而不是测试替身。

## Phase 8 当前场景

`qa/scenarios/phase8_transport.sh` 自动验证：

1. 青铜流体管和黄铜物品管在真实世界中生成双向连接状态。
2. 蒸汽机停机时，后部物理流体接口仍保持管道连接外观。
3. 900 mB 蒸汽穿过三节流体管并进入蒸汽机，实际生成蒸馏水。
4. 五个铁锭经过三节物品管的缓存图路由，只进入箱子一次。
5. 服务器保存重启后，连接图从方块实体重建，物品与流体结果不丢失。
6. 所有断言来自真实方块状态与 BlockEntity NBT。

## Phase 9 当前场景

`qa/scenarios/phase9_redstone_cover.sh` 自动验证：

1. 红石信号发射器覆板只占用所安装的一面，且不扩大全局方块状态组合。
2. 强度 15 的东侧覆板点亮东侧红石灯，但不向西侧错误输出。
3. 覆板的稳定 ID、0–15 信号和强弱输出配置写入版本化 BlockEntity NBT。
4. 服务器保存重启后，动态覆板几何、信号和红石输出保持一致。

`qa/scenarios/phase9_resource_filters.sh` 自动验证：

1. 物品白名单拒绝金锭时，五个金锭完整留在源管道，目标箱子不出现泄漏。
2. 同一个过滤器允许五个铁锭准确进入目标箱子，不重复也不丢失。
3. 流体白名单拒绝 900 mB 蒸馏水时，源管道数量保持不变。
4. 同一个过滤器允许蒸汽进入目标流体管，拒绝的蒸馏水不会混入。
5. 两个过滤目标、白名单模式和覆板 ID 在服务器重启后保持一致。

## 报告位置

每次执行会覆盖上一次临时验收世界，并在以下位置留下最新结果：

- `neoforge/build/acceptance/report/summary.md`
- `neoforge/build/acceptance/report/summary.json`
- `neoforge/build/acceptance/report/gradle-build.log`
- `neoforge/build/acceptance/report/datagen.log`
- `neoforge/build/acceptance/report/server-first.log`
- `neoforge/build/acceptance/report/server-restart.log`
- `neoforge/build/acceptance/report/client.log`

独立图形验收还会输出：

- `neoforge/build/visual-qa/screenshots/05-phase8-pipe-connections.png`
- `neoforge/build/visual-qa/screenshots/06-phase9-redstone-emitter-cover.png`
- `neoforge/build/visual-qa/screenshots/07-phase9-resource-filter-covers.png`
- `neoforge/build/visual-qa/screenshots/08-phase9-controller-shutter-closed.png`
- `neoforge/build/visual-qa/screenshots/09-phase9-controller-shutter-open.png`
- `neoforge/build/visual-qa/screenshots/10-t110-starter-ores.png`
- `neoforge/build/visual-qa/screenshots/11-t110-copper-crushed-tooltip.png`
- `neoforge/build/visual-qa/screenshots/12-t110-iron-dust-tooltip.png`
- `neoforge/build/visual-qa/screenshots/13-t110-gold-ingot-tooltip.png`
- `neoforge/build/visual-qa/screenshots/14-t110-tin-nugget-tooltip.png`
- `neoforge/build/visual-qa/screenshots/15-t110-bronze-dust-tooltip.png`
- `neoforge/build/visual-qa/screenshots/16-t111-machine-facing.png`
- `neoforge/build/visual-qa/screenshots/17-t111-crusher-states.png`
- `neoforge/build/visual-qa/screenshots/18-t111-steam-engine-states.png`
- `neoforge/build/visual-qa/screenshots/19-t112-steam-energy-bands.png`
- `neoforge/build/visual-qa/screenshots/20-t127-bulk-metals-inventory.png`
- `neoforge/build/visual-qa/screenshots/21-t127-aluminium-ingot-tooltip.png`
- `neoforge/build/visual-qa/screenshots/22-t127-zinc-ingot-tooltip.png`
- `neoforge/build/visual-qa/report/t112-energy-band-assertions.txt`
- `neoforge/build/visual-qa/report/t112-color-pixel-assertions.txt`
- `neoforge/build/visual-qa/report/t127-bulk-material-inventory.txt`
- `neoforge/build/visual-qa/report/summary.txt`

截图来自 Xvfb 中真实运行的 1280×720 NeoForge 客户端，连接状态同时由
RCON 读取服务器方块状态断言，不把后期绘制的示意图当作运行证据。

若运行环境能读取隔离服务器日志，可设置 `GT6_VISUAL_SERVER_LOG` 指向该次
运行的 `latest.log`。图形验收会额外拒绝任何进入 GT6 Modern 代码的服务端
异常栈，避免出现“画面检查通过，但服务端交互实际报错”的假阳性。

脚本失败时返回非零退出码，因此以后可以直接接入本地定时任务或 GitHub Actions，但当前不依赖 GitHub Actions。

## Phase 11 / T110 当前图形场景

`qa/run-visual-qa.sh` 还会在真实客户端中：

1. 同时放置铜、铁、金、锡的普通石头与深板岩版本，共八种矿石。
2. 截图确认宿主岩石仍可辨认，GT6 矿石遮罩按材料色显示，且没有缺失纹理。
3. 把 `METALLIC`、`COPPER`、`SHINY` 三套代表性粉碎矿、粉、锭、粒放进玩家快捷栏。
4. 先由服务器读取物品栏并逐项断言九个 `gt6modern:*` 注册 ID。
5. 切换到只显示玩家物品的生存模式物品栏，开启高级提示，分别悬停铜、铁、金、锡、青铜物品截图，使名称和 `gt6modern:*` ID 可由人直接核对。
6. 扫描客户端日志中的缺失模型/纹理错误。

画面是否最终美观仍属于里程碑人工审美检查；模型能否加载、层次是否存在、
颜色是否对应以及八种矿石是否可见，已由自动图形验收覆盖。

## Phase 11 / T111 当前图形场景

T111 不靠命令直接伪造截图中的 `machine_state`。脚本先让真实服务端机器逻辑
得到状态，再断言方块属性和 BlockEntity 数据，最后让已连接的客户端截图：

1. `16-t111-machine-facing.png`：同一排粉碎机分别朝北、东、南、西，画面可核对正面、背面和左右侧纹理；RCON 同时要求四个朝向都处于真实空闲状态。
2. `17-t111-crusher-states.png`：从左到右为空闲、加工中、输出堵塞。加工状态由铁矿输入和真实 KU 启动；堵塞状态由铜矿加工开始后再占用输出槽，自然运行到完成点得到。
3. `18-t111-steam-engine-states.png`：从左到右为停止（深灰）、待机（蓝）、正在提供 KU（绿），三者均由服务器 BlockEntity 状态投影。
4. 报告目录保留 `t111-facing-assertions.txt` 以及三种粉碎机、三种蒸汽机状态的独立 RCON 证据。
5. 客户端仍使用固定的 Optimized FPS 3.1.23 兼容基线，并扫描 GT6 模型、纹理缺失错误。

T111 只完成离散状态和方向地基；32 档储能颜色由下面的 T112 独立验收。

## Phase 11 / T112 当前图形场景

T112 先做动态渲染必要性审计：粉碎机已有真实资源动画，继续使用 JSON 和
`.mcmeta`；固定旧版蒸汽机虽然同步 `mPiston`，但实际启用的边界/贴图渲染
代码并不读取这个相位，因此不凭空制作活塞运动。真正需要动态层的是 32 档
储能颜色；若连同 4 个朝向和 3 个语义状态做成方块状态，会膨胀为 384 个
组合并在能量跨档时触发区块模型更新。

`19-t112-steam-energy-bands.png` 的自动验收方式如下：

1. 同排放置五台朝南的青铜蒸汽机，全部写入停止状态。
2. 唯一变量分别是 0、6,000、12,000、18,000、23,999 KU。
3. RCON 逐台要求 `facing=south,machine_state=stopped`，并读取精确储能值写入
   `t112-energy-band-assertions.txt`。
4. 客户端仅从标准 BlockEntity 更新标签取得 0..31 档位；首次区块标签和
   NeoForge 实时数据包入口都由回归测试覆盖。
5. 固定分辨率截图会自动检查左/中/右三个核心区域分别存在足量的蓝/绿/红
   主导像素，并写入 `t112-color-pixel-assertions.txt`；随后再人工确认青绿和
   黄褐两个中间档。不会再把“脚本状态通过但五台全蓝”的错误结果视为合格。
6. 客户端继续使用 Optimized FPS 3.1.23 基线，并要求没有 GT6 缺失模型、
   缺失纹理、GT6 transformer 调用栈或临时诊断日志。

这个动态层只绘制蒸汽机正面的 6×6 储能核心；外壳、朝向和停止/待机/运行
边框仍由普通资源模型负责，也没有新增自定义网络负载或客户端机器权限。

## Phase 12 / T127 首批材料图形场景

脚本把首批 20 种新金属锭放入真实玩家生存物品栏，而不是把图标后期拼到
截图上：

1. RCON 逐项写入并读取 Aluminium 到 Zinc 的 20 个 `gt6modern:*_ingot`
   注册 ID，完整原始结果写入 `t127-bulk-material-inventory.txt`。
2. `20-t127-bulk-metals-inventory.png` 在鼠标移出背包后显示全部 20 个锭，
   用于检查形状、着色和缺失纹理。
3. 第 21、22 张截图分别悬停批次两端的铝锭与锌锭，高级提示同时展示中文
   名称和稳定注册 ID。
4. 100 个 dust/small_dust/tiny_dust/ingot/nugget 组合由资源测试逐项覆盖；
   截图是代表性图形冒烟测试，不冒充全部 100 个物品的人工审美检查。
5. 客户端仍固定为 Optimized FPS 3.1.23，并要求没有 GT6 缺失模型、纹理或
   GT6 transformer 调用栈。

## Phase 10 世界生成审计

固定种子世界生成使用独立入口：

```bash
bash qa/run-worldgen-audit.sh
```

它会在 `neoforge/build/worldgen-audit` 下创建两份全新主世界，默认使用种子
`602214076000`，主动生成并扫描 X/Z 区块 64–76，共 169 个区块，统计
Y=-64..319 内的原版与 GT6 目标矿石。脚本先生成完整范围，再统一扫描最终
状态，避免后来生成的邻区跨边界改写已读取数据。每份报告包含：

- 按 block ID、32 格 signed-Y 段和 biome 汇总的 JSON/CSV；
- 按坐标和四类载荷排序的 `surface-rocks.json`，含载荷计数与独立 SHA-256；
- 每区块生成/扫描耗时；
- 与扫描顺序无关的精确位置摘要；
- 原版基线或 GT6 替代模式对应的不变量结果；
- 服务器停止后的测试世界文件摘要。

T102 会执行两次原版基线，要求零 GT6 自有矿石，并把原版矿簇重叠边缘的
小范围并行差异作为显式测量值保存。B01 替代审计不使用这个宽容边界：
固定 seed、配置与声明生成顺序下，摘要、数量桶和矿脉身份必须零差异。
`features-halo1-xz-v1` 先以 X 外层、Z 内层递增顺序准备采样窗口外扩一圈的
FEATURES，再请求 FULL 并采样；顺序绑定配置摘要，准备开销计入总耗时；最大 chunk 耗时先按同一
`(chunkX, chunkZ)` 累加 FEATURES 准备与 FULL/扫描，再取最大值，仅 halo
坐标计准备耗时。这是用户批准的受控顺序门，不声称任意实际探索顺序不变，
也不修改生产生成规则。当前接受窗口为主世界/下界 64..76，末地 -6..6，
seed `602214076000`；末地窗口是明确的新接受窗口。

T103 的替代模式命令是：

```bash
GT6_WORLDGEN_AUDIT_MODE=gt6_replacement bash qa/run-worldgen-audit.sh
```

硬门要求六种原版主世界铜/铁/金矿、原版噪声矿脉的 Raw Copper/Raw Iron
Block 全部为零，GT6 矿石和确定性矿脉身份非空，并且两次逐块摘要完全一致。
T127G-W-F1 另要求地表岩石非零，且两次运行的坐标、载荷和独立摘要完全一致；
矿石摘要通过不能替代这条地表岩石证据。W-I2 以后可用
`GT6_WORLDGEN_AUDIT_DIMENSION=minecraft:the_nether` 和
`GT6_WORLDGEN_AUDIT_CATALOG=gt6modern:nether_bedrock_ores` 审计下界；W-I3b
把 `nether_rock_indicator` 归入装饰而不是矿石，Shell/PowerShell 驱动的 48
个装饰 ID 由跨驱动精确集合测试锁定。

End replacement 可仅指定 `GT6_WORLDGEN_AUDIT_DIMENSION=minecraft:the_end`：
Bash/PowerShell 缺省 catalog 为 `gt6modern:end_large_veins`，窗口为 -6..6；
显式 `GT6_WORLDGEN_AUDIT_CATALOG` 仍优先。PR #380 修正后已用 catalog
环境变量确实缺省的两份真实 End 世界验证该入口和同坐标聚合性能门，结果见
[B01 报告](../docs/archive/reports/B01-WORLD-RESOURCES-ACCEPTANCE-2026-10-08.md)。

两个驱动的比较与配置契约另由同一组完整夹具实际执行：

```bash
bash qa/test-worldgen-audit-driver-contract.sh
```

该轻量门覆盖 baseline 的 bucket/block-total 绝对下限与相对 ceil 边界、
replacement 零容差、两轮配置摘要绑定、三维度配置文本/摘要及非法维度。
它只伪造耗时的世界/服务器生成边界，不运行真实大世界采样；需要 Linux 上的
`bash`、`perl`、`pwsh` 和 `sha256sum`，缺少任一工具都会失败而不是跳过。

历史 W-I3b 固定窗口中，Overworld 两次摘要均为 `1e5c265f...`，统计
353,587 个 GT6 矿石、3,336 个泉体、103,819 个装饰和 57 个地表岩石；
禁用下界 rack modifier 不改变任何 Overworld 桶。Nether final 两次摘要均为
`fcd6200c...`，禁用 rack 的两次摘要均为 `b4311cfb...`；两者矿石都为
24,320，装饰从 7,495 增至 8,003，唯一逐方块差异是 508 个
`gt6modern:nether_rock_indicator`。为排除 Minecraft 世界生成调度噪声，
只有这个复现 lane 把 `max.bg.threads` 固定为 1；正常编译仍可使用 Docker 的
16 CPU / 32 GiB。

B01 当前重建候选结果与丢失前历史结果分开记录于
[候选验收报告](../docs/archive/reports/B01-WORLD-RESOURCES-ACCEPTANCE-2026-10-08.md)。
驱动夹具、资源/像素检查不替代三维度真实 A/B、正常世界、跨进程重启及真实
客户端视觉门；X socket 拒绝使本轮客户端门仍阻塞，不能记为通过。

## 如何增加新阶段测试

新增功能时优先按以下顺序处理：

1. 纯逻辑不变量写入 Core JUnit。
2. NBT、能力、菜单等平台边界写入 NeoForge JUnit。
3. 需要真实世界 tick、方向、方块邻接或重启的行为，加入新的 `qa/scenarios/*.sh` 场景。
4. 只把画面审美、动画是否自然、鼠标手感等无法稳定机器判定的内容留给里程碑人工测试。

## 仍需人工测试的内容

自动环境可以覆盖逻辑、服务端状态、保存恢复和客户端资源加载，但以下内容仍建议只在重要里程碑人工检查一次：

- 模型、纹理、动画是否好看或符合视觉预期。
- 鼠标点击、拖拽和界面布局的主观手感。
- 不同显卡/驱动上的真实渲染问题。
- 多个真人同时操作时的体验问题。

这类测试不会再安排在每个小任务后执行。
