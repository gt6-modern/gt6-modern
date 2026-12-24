# B01 世界资源与勘探开采：重建候选与历史验收

## 当前重建候选（2026-10-08 UTC）

状态：ACTIVE；本轮自动化复验通过，真实客户端视觉阻塞，尚未独立审查/合并或完成当前 main 验收。
重建基于 main `8a2adaa0`，任务分支 `agent/dot/b01-world-resources`；源码/文档 WIP 的持久化提交由发布者记录。下方历史正文完整保留，不把旧候选的 3,064 Java、526 native 或历史 JAR 摘要当作重建树结果。

### 行为与边界

- D147 的压缩为 crushed 的历史暂缓已由支持的已注册形式取代：先取 canonical `targetCrushing` 和目标倍数，再按旧版 RNG 调用顺序执行 16 次 warmup、Fortune 数量、Silk Touch 权重、legendary/rock 分支及 secondary host。五个普通 gem 提供方统一在 `CatalogMaterialBindings`：lapis→lapis_lazuli、diamond→diamond、emerald→emerald、coal→coal、nether_quartz→quartz（右侧均为 `minecraft` 物品）；无新增别名或本地重复生产映射。
- D148 保持 ToolCompat 探矿语义；用户批准现代铁锤头 + `minecraft:stick` 无序配方，耐久 256、质量 0、每次损耗 10。实际 CC0 图层使用固定 Wood/Iron 色；完整材料工具体系不在此次声明中。
- 基岩钻按本维度最低建造高度转换相对 Y，保留 `<5` 拒绝；未初始化地板无效，生成切换大小地板时同步缓存 BE 的真实 blockstate 后初始化获胜材料。不能据此宣称已证实 #372 的 signed-section/out-of-world 根因。
- 控制器/钻头端点分别来自 pinned `Loader_MultiTileEntities.java` L1283/L1178；钻头仅接受 Diamond/Diamantine 的实际身份。钛致密墙来自 L1161：4 致密钛板、非消耗 selector 10、512 tick、64 LU/tick。B02 继续拥有高级零件和锤头制造；没有廉价旁路或完整生存链完成声明。
- 泉渲染从已有持久化流体身份派生为七种视觉及 uninitialized；blockstate 是可修正的渲染缓存，不新增另一权威保存身份、BlockItem、loot 或 FluidHandler。现代共享 fluid sprite tint backing 是明确接受的呈现适配。

### B02 端点接口

控制器使用现代 tags `gt6modern:circuit6` / `circuit7` / `circuit8`：tier 6 直接包含 `gt6modern:standalone_multi_item_technological_30306`，并嵌套更高 tier tags；tier 7/8 当前没有原生制造提供方，由 B02 对接这些 ID。恢复的通用 ingredient codec 不会自动把旧版字面 `gt:circuit` 映射为这些现代 tags；food 的 `legacy_oredict` 转换是另一路径。丢失前候选的 `gt` 命名不是唯一接口合同，本轮不改运行时命名空间。

### 验收口径

用户选择固定 seed/config/声明生成顺序的 exact 零差异，未要求任意探索顺序无关。`features-halo1-xz-v1` 先按 X 外层/Z 内层递增顺序对采样窗口外扩一圈准备 FEATURES，然后 FULL/最终采样；顺序进入配置 hash，准备时间及最大准备 chunk 纳入性能。seed `602214076000`；主世界/下界 chunks 64..76，末地 -6..6 是新接受窗口。生产生成规则不变。

### 重建树首轮完整证据（PR #380 审查修正前）

最新修正候选身份和复验见下方「PR #380 审查修正」；本节结果保留在对应首轮候选范围。

| 检查 | 已知结果 / 状态 |
| --- | --- |
| 基线重建 | 19,728 源文件与 47,288 生成文件精确恢复；这是基线恢复证据，不是最终 datagen 结果 |
| focused core | 24 例通过 |
| focused NeoForge 早期结果 | 62 例中 61 通过、1 个 fixture 问题；当前完整 NeoForge 1,160 例已全部通过，保留早期结果作为过程证据 |
| spring / pixel / audit focused | 分别 10 / 4 / 9 例通过；不等于实际客户端门 |
| Bash/PowerShell 驱动合同 | 88 项检查通过；不替代真实世界采样 |
| 重建 native flat A/B 与逐 ID compare | 各 527 IDs、521 通过、6 项明确环境前置失败：G02/G04/G06 正常地形、两项自然钻 seed 0 与要求的 seed 不符、G06 同 JVM 无法满足真实重启；原 `qa/gametest_gate.py` 精确逐 ID compare 通过，变化列表全部为空。七项取得、泉生命周期、全 catalog carrier survival/Fortune/Silk sweep 与 solar roof 均双通过；A/B 耗时 324.692s / 306.856s |
| 正常世界 seed `602214076000` | G02/G04 真实卸载重载与开采通过；G06 自然树/木棍通过。两项自然基岩钻首轮在实际地板断言通过后形成失败；仅修正 fixture 就绪等待后，两项在全新世界通过真实卸载/新 BE 重载、精确消耗/产出和无重复断言 |
| 真实跨进程重启 | save-all flush、旧 JVM 正常退出 0、新 JVM 读取同世界并正常退出 0；bagResin=1、mapleCup=250、blueberry=1、repeatNoDuplicate=true，通过 |
| 重建三维度固定顺序 A/B 审计 | 六份真实全新世界通过；每维度 169 scan / 225 preparation chunks；exact 摘要、bucket 与 total 零差异，原有性能门全通过 |
| 重建完整 test/build 首轮 | 3,068 Java：core 1,580 通过，NeoForge 1,159/1,160 通过，migration 325 通过，localization 3 通过；唯一失败为旧 count 锁 expected 1,073 / actual 1,074。旧计数 fixture 修正后见下一行最终结果，首轮失败仍保留 |
| 最终 `test build` | 5分55秒，BUILD SUCCESSFUL；3,068 Java 全通过（core 1,580、NeoForge 1,160、migration 325、localization 3），零 failure/error/skip。NeoForge 全套重跑；其余未变套件保留首轮完整运行的有效证据 |
| Python QA | 53 例通过 |
| repeat datagen | 28 秒，通过；written=0、removed=0；47,310 个生成产物前后 SHA-256 字节一致，无新增/删除（排除 34 个 `.cache` 文件） |
| 实际客户端视觉 | 阻塞：执行器拒绝 X socket；未绕过，也未用 JSON/像素测试替代截图 |

最终源码/测试/资源/配置 manifest SHA-256：`daf3fa7f777e2c7713327985b19ee5a6800e8cf071a0a953858c0f5b79342e45`，验证前后稳定。构建 JAR 为 37,008,486 bytes，SHA-256 `c1a18b0e8938407ddc90432f12063573ad59d8388f7a88e79d84bc2e868513cf`。这是重建候选身份，不冒称 Git HEAD 或 main 验收。完整运行曾有的六项 flat 前置红仍保留，并由对应正常世界/真实重启门补齐。

本轮三维度实际相同摘要（seed/schedule/window 同上）：

- Overworld：`24e0198fc619181e68d7d93fdae3e4bdaad1ba5414d652383540b8e6fa461f2f`
- Nether：`97d57094fcbdfb1ef38b62e98ec4db1c540abdef95fa76455f3706c06dd6a256`
- End：`196071055720f04d58081394049f591ed74265397bac6c3333cf592891f92978`

这些是重建树六份新世界的实测结果，数值与历史一致；测试 fixture 的后续修正不改变对应生产生成/资源源码。自然基岩钻 fixture 就绪等待修正后的复验已通过；首轮失败保留为测试时序问题证据：远端真实 BE 尚未就绪；修正等待实际存在且已观察到 tick 的 BE，形成/天然地板/卸载重载/新身份/精确资源和产出断言均保留。

自然抽取新世界实际 seed 为 `602214076000`：主世界 `(1188,-59,1029)` powellite、下界 `(1204,5,1204)` nether_quartz。日志 marker 的 seed=101 是抽取 RNG 选择种子，并非世界种子。仅 fixture 就绪等待修正后的 runtime manifest 为 `160ce89b6174760f8ec516773463e08f315fda098417501bd063b0ef9f314065`；该轮专门验证两项自然钻，不冒称完整 flat A/B 已重跑。

此次 native A/B 对应 runtime manifest SHA-256 `4fd73973a7232129cb4e7df89a5e2340a88e7e3982657f15c3dbddf744e14c21`；本地重建树无 Git HEAD，不能以发布分支 head 冒称运行提交。

此前 solar/roof 失败保留为未确证根因的历史失败；缓存 skylight/600 tick 刷新只是假说，本轮 A/B 未复现，仍不能宣称已修复或证实根因。未修改 solar 生产规则或削弱断言。progression checker 尚不能以忽略 universal item outputs 的聚合图代表完整墙制造路径；B02 制造依赖、完整候选独立审查、授权合并及当前 main 复验仍开放，B11 不解锁。

## PR #380 审查修正与最终复验（2026-10-08）

- D156 已明确现代 adapter 向 core 五格门传入 `worldY - minBuildHeight`，并引用 D091 的底层锚定决定；core 参数 Javadoc 同步。旧版绝对 `yCoord < 5` 来源和旧 adapter 行为保留为历史；主世界 -59 的高度门通过，-60 仍失败。
- 最大 chunk 耗时现按 `(chunkX, chunkZ)` 累加 FEATURES 准备及 FULL/扫描，再取最大值；仅 halo 坐标保留准备耗时。上文三维度数值来自旧度量，以下 End A/B 是修正后真实重跑的性能证据。
- Bash/PowerShell 在 End replacement 未指定 catalog 时选择 `gt6modern:end_large_veins`，保留显式覆盖。上文使用显式正确 catalog 的 End 结果保留；下面专门验证环境变量确实缺省的入口。

| 检查 | 修正候选实际结果 |
| --- | --- |
| 最终 `test build` | 6分36秒通过；3,070 Java：core 1,580、NeoForge 1,162、migration 325、localization 3，零 failure/error/skip |
| Python QA | 53 例有效通过证据保留；未声称本轮另跑相同 Python suite |
| 生成产物 | 全部 47,310 个当前产物复核仍字节一致；所有 datagen-provider 输入未变，复用此前 repeat-datagen 证据，没有声称再次执行生成 |
| 缺省 catalog 的真实 End A/B | 两份新世界通过；有效 catalog `end_large_veins`，seed `602214076000`、chunks -6..6、`features-halo1-xz-v1`；每份 169 scan + 225 preparation chunks，摘要/桶/总数零差异 |
| 修正后 End 性能 | A/B generation 1549.033 / 1670.949 ms；scan 245.321 / 176.490 ms；同坐标聚合 maximum chunk 156.935 / 272.297 ms；原有上限全部通过 |

End 两轮摘要均为 `196071055720f04d58081394049f591ed74265397bac6c3333cf592891f92978`。
最新 source/test/resource/build 与三个审计脚本 manifest（66,540 文件）为 `07a0a2cd56e795da06bd99ba331e26f0c2d85dcd07438d6f6ff8feeaa1ecde71`，运行前后稳定。最新 JAR 37,008,858 bytes，SHA-256 `4a9284e38a14bbdc330ef49472f895236400256efe75dcf73b89fac4aa2b22cf`。

此次重新运行完整构建门及缺省 End A/B；未改生产生成或钻机行为，因此上文自然抽取、native A/B、正常世界和跨进程重启证据按其未变行为范围保留，未冒称全部另跑。上文旧性能结果不替代修正后性能验证。真实客户端视觉仍阻塞；B02 制造依赖、独立复审、合并及当前 main 验收仍须闭合，B01 不标 COMPLETE_ON_MAIN。

## B01 视觉来源与派生

This B01-owned presentation reuses existing imports from the pinned legacy tree
`3703e40308c8c030763fd6297dea8b210d2a77b1`; no new legacy asset is imported.
The following source/modern pairs were verified byte-identical. They are covered
by `LICENSE.assets` (CC0 1.0), contain no GregTech logo, and retain their existing
provenance entries in [the shared asset ledger](../../assets/ASSET_PROVENANCE.md): its material-family import mapping and S9 batch 5/placeablesets spring entry. This B01 record does not modify that B10-owned ledger.

- `assets/gregtech/textures/items/materialicons/WOOD/stick.png` →
  `textures/item/material_family/wood/stick.png`, SHA-256
  `ee2306110d3da12e5340607760cbefaf8d17b047a84d6202780c735dc74dc85d`.
- `assets/gregtech/textures/items/materialicons/WOOD/stick_OVERLAY.png` →
  `textures/item/material_family/wood/stick_overlay.png`, SHA-256
  `6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510`.
- `assets/gregtech/textures/items/materialicons/METALLIC/toolHeadHammer.png` →
  `textures/item/material_family/metallic/toolheadhammer.png`, SHA-256
  `94da2a0305f36b5bcad45b9662739a3e98884196d335362e29bc56598fe5a2f7`.
- `assets/gregtech/textures/items/materialicons/METALLIC/toolHeadHammer_OVERLAY.png`
  → `textures/item/material_family/metallic/toolheadhammer_overlay.png`, SHA-256
  `6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510`.
- `assets/gregtech/textures/blocks/iconsets/FLUID_SPRING.png` →
  `textures/block/machine/placeablesets/fluid_spring.png`, SHA-256
  `fedf3d54241bd047bcd8e81a87d6271a92df2c7b7799c98c96e20431066458b2`.

`StarterItemModelProvider` and the B01-owned `B01VisualTextures` helper derive
`textures/item/b01/prospector_handle.png` and `prospector_head.png` by multiplying
each source RGB channel by the fixed Wood `643200` / Iron `c8c8c8` channel and
dividing by 255; alpha is preserved. The model orders handle, handle overlay,
head, head overlay, matching `GT_Tool_HardHammer.getIcon/getRGBa`'s material
roles. This standalone modern Prospector uses the approved fixed iron-head and
wood-stick identity, rather than claiming all legacy tool-material variants.

`StarterBlockStateProvider` derives the six
`textures/block/b01/spring_<fluid>.png` backings from the existing project-original
`textures/block/fluid/still.png`, tinted with the corresponding modern catalog
fluid RGB. These are **not** copies of the archived legacy fluid sprites. The
supported names are `liquid_extra_heavy_oil`, `liquid_heavy_oil`,
`liquid_medium_oil`, `liquid_light_oil`, `gas_natural_gas`, and `watergeothermal`.
Lava uses Minecraft's `block/lava_still`. Each initialized spring model layers
that backing with the verified CC0 spring overlay, preserving the fluid/overlay
roles of `MultiTileEntityFluidSpring.getTexture`; the modern shared fluid sprite
is an explicit presentation adaptation. Uninitialized sources retain diagnostic
bedrock. No BlockItem, loot, fluid capability, or shared fluid renderer is added.

Resource and native lifecycle checks are separate from client visual acceptance.
A real-client screenshot remains blocked by the denied Xvfb socket; this entry
does not claim screenshot acceptance or pixel identity to legacy fluid rendering.


## 丢失前候选：原始历史记录（全文保留）

以下含原恢复检查点说明。所有“当前/最终/恢复后”限定为该历史候选；以本文顶部重建树新证据为本轮状态。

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


## PR #380 零基线与泉透明度修复复验（2026-10-10 UTC）

### Task

B01 — 世界资源与勘探开采；修复 [P1：真实 End 原版零矿石基线](https://github.com/gt6-modern/gt6-modern/pull/380#discussion_r4221623462) 与 [P2：六种 GT 流体泉 backing 的 alpha 混合](https://github.com/gt6-modern/gt6-modern/pull/380#discussion_r4221623474)。历史映射为 T102/D056 审计边界及 T127G/D096、W-E1/D106 泉呈现。

本轮基于原 B01 分支 `agent/dot/b01-world-resources` 的 exact head `b3858c36f71c433b4982191aec99958385c582a5`，其 Git root tree 为 `72c6b35bfa7ef97267c35696fa3dcaf11fc47b06`。验证目录为独立恢复树，没有本地 Git HEAD；所有 67,058 个 tracked blobs 和 pinned legacy gitlink 经恢复核对。本文此前全部内容原字节保留，其中旧测试数量、原生 A/B、三维度审计、真实重启和 JAR 摘要仅按各自记录的候选/时间解释，不是本轮重跑结果。本轮不纳入 B04 或后来主线的其他包变更。

### Changed

- `qa/run-worldgen-audit.sh` 与 `.ps1` 只补 `total_relative_delta` 的零分母表示：首轮总数大于 0 时仍为真实 delta / first；两轮都为 0 时输出数值 `0`；首轮 0、次轮正数时输出 JSON `null`，人类摘要为“未定义（首轮总数为 0）”，真实 `total_delta` 保留。
- 两个 driver 仅在 End + `vanilla_baseline` 的每轮新世界启动前创建临时 `pack_format: 48` datapack，用一个 `neoforge:remove_features` 移除 `gt6modern:end_large_veins` 与 `gt6modern:end_small_ores`（`#minecraft:is_end`；`top_layer_modification` / `underground_ores`）。只为该模式的配置文本追加隔离版本、pack format 和 feature 列表，并沿用配置摘要绑定；replacement 与非 End 配置字节不变。PowerShell 的 baseline 只导出空 catalog，replacement 默认及显式覆盖保留。
- `qa/test-worldgen-audit-driver-contract.sh` 恢复真实 End 的空 `counts`、`block_totals`、veins、surface 和零 observed ore 形状，保留非 End 有矿石夹具；补默认/显式 End bounds、数值/null 类型、正分母原公式、Markdown 表示及 16/17 bucket、32/33 block-total 边界。两个 driver 的 A/B fake-Gradle 边界检查 pack 的准确两文件集合、UTF-8 无 BOM/LF 字节、feature/biome/step 范围、其他模式无 pack，并拒绝所有 baseline 维度的非空 catalog。
- `StarterBlockStateProvider.springModel` 仅将六种 GT 初始化泉的 render type 改为 `minecraft:translucent`：`liquid_extra_heavy_oil`、`liquid_heavy_oil`、`liquid_medium_oil`、`liquid_light_oil`、`gas_natural_gas`、`watergeothermal`。六份对应模型 JSON 由正式 `:neoforge:runData` 产生；lava 保持 `minecraft:cutout`，uninitialized 保持 bedrock。
- `B01VisualResourcesTest` 增加三个回归测试，覆盖六模型的 render type、fluid/overlay/particle、两层完整几何、全部面和 cull 方向以及 lava/uninitialized 特例；原四项测试及原 RGB/alpha、prospector、overlay 检查保留。没有改 PNG、公共 fluid provider/renderer、保存身份、core 或生产 worldgen。

### Legacy references

Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1` 的 `src/main/java/gregtech/tileentity/misc/MultiTileEntityFluidSpring.java`：`getTexture`（L150）组合 `BlockTextureFluid.get(mFluid)` 与 `FLUID_SPRING` overlay；`readFromNBT2/writeToNBT2`（L54–65）保存流体身份。本轮没有改保存或产出行为。

零分母属于现代 T102 审计展示；所依据的是现有 baseline 有界噪声与 replacement 零差异合同，不是新玩法假设。core 不变；泉修复仅在 NeoForge 资源生成/模型层。

### Behavior preserved

- `total_relative_delta` 仍只作展示，不参与通过判定。Baseline 每个 block/Y/biome bucket 容差仍是 `max(16, ceil(max(first, second) × 1%))`，每个 block-total 仍是 `max(32, ceil(max(first, second) × 0.5%))`，均比较两轮 key 的并集。零首轮出现正数由这些既有门判定。
- Replacement 的 bucket/block-total 零差异、配置与实际摘要、矿脉身份、surface-rock、性能门均保留。End 缺省 -6..6、replacement 缺省 `end_large_veins` 与显式覆盖不变。
- 六种 GT 流体 backing 原有 alpha=216、RGB tint、overlay、particle、两层及 cull 规则保持；lava/uninitialized 特例保持。无新 BlockItem、loot、FluidHandler、玩法或持久化身份。

### Intentional differences

零分母采用明确展示规则；新建 End vanilla 审计世界通过临时 datapack 隔离已证实污染 baseline 的两种 GT ore features；六种已接受现代半透明 backing 改用正确混合 render type。正常玩法/replacement 世界保留原 features，未禁用 `bumble_hives`，不声称整世界无 GT 内容；没有新玩法差异，不宣称现代共享 fluid sprite 与旧版像素一致。

### Validation

当前受测候选在原 head 上包含 11 个代码/测试/派生资源变化，code-only Git tree 为 `b48bc7e8e14fee690b57ea459f743a3e16761169`。以下验收全部使用环境恢复后的新原始日志/XML/proof；旧环境结果不作为替代。报告追加本身不改变受测代码输入。

| 检查 | 新恢复树的实际结果 |
| --- | --- |
| 正式 `./gradlew :neoforge:runData` 两轮 | 两轮退出 0；首轮只改变授权六份泉模型 JSON，第二轮 written=0、removed=0，无新增差异 |
| 所有 PNG 与非目标资源 | 检查 47,310 个生成路径，只有六模型改变，其余 47,304 个字节不变；全部 16,649 个 tracked PNG 字节不变 |
| `./gradlew :neoforge:test --tests org.gt6modern.neoforge.data.B01VisualResourcesTest` | 19:02 UTC 的 fresh XML：7/7 通过，failure/error/skip 均为 0 |
| `bash qa/test-worldgen-audit-driver-contract.sh` | 最终 r2 patch `650d1ccf4185d247452b9f5b29abb0c87e4eb647973730ac5e0c976f264b1072` 实际退出 0：Bash 52 例 + PowerShell 7.6.6 52 例，共 104 例通过；旧正反例、零分母与边界、pack 与 baseline 空 catalog 断言保留 |
| `./gradlew test` | 成功重跑退出 0，7分58秒；Java 3,073 项，failure/error/skip 均为 0：core 1,580、NeoForge 1,165、migration 325、localization 3。core/localization 使用本次恢复首轮同源码实际运行的成功 XML；migration/NeoForge 在成功重跑实际执行，未复用丢失的 shared XML |
| `./gradlew build` | 退出 0，1分9秒，BUILD SUCCESSFUL；既有 generated/resource verification 随 check/build 保留 |
| `python3 -m unittest discover -s qa/tests -p 'test_*.py'` | 退出 0，53 项通过 |
| 真实 End `vanilla_baseline`，Bash `qa/run-worldgen-audit.sh` | 退出 0；两份新世界各 169 chunks（X/Z -6..6），两轮 observed ore=0、invariants 为空，total_delta=0、JSON 数值 ratio=0，完整汇总及原 timing gates 通过 |
| 真实 End `vanilla_baseline`，PowerShell `qa/run-worldgen-audit.ps1` | 退出 0；另两份新世界与 Bash 使用同 seed/config/bounds，observed ore 均为 0、invariants 为空，total_delta=0、JSON 数值 ratio=0，完整汇总及原 timing gates 通过 |

PowerShell 使用官方 Microsoft release 的临时 7.6.6，下载 SHA-256 为 `ddbc4a2d113bbd46d283cfedcbcd117a70caefd7673f41f2b4e0000badf103bc`；版本与新 dual-contract receipts 均已记录。本轮在 contract 中实际执行 PowerShell，不以静态同形或版本命令代替通过证据。

#### 本轮失败、环境丢失与纠正历史

- P2 最初 test preimage 为 7,223 bytes，而 exact-head 是 7,222 bytes；多余的末尾 LF 在应用前被发现，最初候选未应用。修订只移除这一 LF，并保存旧候选/来源记录，代码语义与 patch 不变。首次组合命令的 fail-fast guard 缺陷导致拒绝后误启动 baseline Gradle preparation，随后立即中断，退出 130，尚未运行 datagen；这不计作测试或生成成功，后续命令修复 fail-fast。
- 首次真实 End baseline-a 被 Java 不变量 `vanilla_baseline_contains_gt6_replacement_ore` 拒绝，driver 退出 1，未到 ratio 汇总或 B 轮。源码确认原 End vanilla mode 只关闭 catalog 的主动生成，FULL chunk 阶段仍注入静态注册的 End large/small ores，既有不变量正确拒绝污染的 baseline。此后在原三个 QA 文件内加入临时目标矿物隔离，不删除/过滤 observed counts、不削弱 invariant、drift、digest、surface 或 timing 门。
- PowerShell 原 baseline 还会导出非空默认 catalog，真实 `WorldgenAuditRequest` 会拒绝这个组合；旧 fake 边界只检查 replacement catalog。最终修正只在 baseline 导出空值，并把所有 baseline 维度的非空 catalog 拒绝加入 contract。
- 18:36 UTC 后旧验证目录所在 shared 工作区整体缺失，18:37 UTC 再确认；源码候选和报告 preimage 保留在独立 scratch。丢失前曾直接观察 3,073 Java、build、53 Python、104 条中间候选 contract 及 Bash 真实 End A/B 通过，但对应原始 proof/XML/log 没有独立保留下来；这些历史观察不能替代新恢复树的最终证据。本段的当前结果按新 scratch receipts 重新建立。
- 恢复后的 JDK 定位失败与 contract 外层回执记录错误均保留并重跑；后者虽然输出 104 条断言通过，但未捕获测试退出码，未计入验收。
- 新恢复树首次全量 test 退出 1：migration 325 项中 17 项因 pinned legacy Git object database 缺失失败。保留失败日志/XML；恢复 `3703e40308c8c030763fd6297dea8b210d2a77b1` 的 exact hash-verified objects 后重跑，未改测试或放松断言。最终成功结果不抹去该次失败。

真实运行分别设置 `GT6_WORLDGEN_AUDIT_MODE=vanilla_baseline`、`GT6_WORLDGEN_AUDIT_DIMENSION=minecraft:the_end`，使用默认 seed `602214076000` 和 X/Z -6..6；Bash 与 PowerShell 各建立独立的新 A/B 世界。四份日志均记录先加载 `file/gt6-audit-end-baseline`，再创建新世界。`pack.mcmeta` SHA-256 为 `34c019fce6c36b69a79d351d80ef760e90dcaecc930eef7a4c9c00f7bb77e3dc`；精确两个 ore feature 的 modifier SHA-256 为 `7d43deed77a71403dc53ca3f2b2095317a888f06c8a28c963ce0295e26c64ccf`。这证明实际服务端启用了隔离，并非只检查 fixture 的文件存在。

四轮配置摘要均为 `ed7498388719ed1b356e797c8f98c89c35e101008d7cd61fdae46b8000105fd0`；确定性摘要均为 `a11b51f181bfa2c6c8897eaac4503ad73c3ab1c59a6a05ec8944e2531ce7e0fd`。原性能门没有放宽：

| 路线/轮次 | generation ms | scan ms | maximum chunk ms |
| --- | ---: | ---: | ---: |
| Bash A | 1629.059 | 130.381 | 323.932 |
| Bash B | 1463.596 | 145.606 | 255.513 |
| PowerShell A | 1294.155 | 150.402 | 229.365 |
| PowerShell B | 1693.026 | 144.188 | 256.489 |

PowerShell 首次启动因非必要遥测请求被拦而未作为通过；设置官方 `POWERSHELL_TELEMETRY_OPTOUT=1` 和 `DOTNET_CLI_TELEMETRY_OPTOUT=1` 后以新进程重跑。成功两轮都有 RCON stop 回执读取超时告警，但服务端日志均完整记录 `Stopping server` → `All dimensions are saved` 并正常退出，审计退出 0；不把回执告警改写成游戏测试失败。

### Documentation updated

仅在本报告 EOF 追加本轮证据，旧正文全部保留。`LEGACY_MAPPING.md`、`DECISIONS.md`、`PARITY_MATRIX.md`、当前 claim/ledger 均不改：两项修复落实既有合同，不新增玩法决定或重新领取 B01。

### Risks / TODO

- 用户已豁免手动客户端视觉验收；因此上文旧“真实客户端视觉仍阻塞”是当时状态。本轮没有运行实际客户端或观察画面；资源/model/alpha 自动化验收已通过，不能据此声称真实客户端效果已被观察。
- B01 保持 ACTIVE，B02 高级部件制造依赖仍按原包边界处理；本轮修复与通过的检查不代表 B01 `COMPLETE_ON_MAIN`，不解锁 B11。
- 独立复审、必要的合并授权与当前 main 验收仍按原流程完成；本轮不合并。发布者须在发布前重读远端 head，若原 B01 head 改变则重新协调 preimage，不覆盖他人更新。

### Next task

完成原 PR #380 本轮修复的独立复审及其仍需闭合的 B01 验收；不启动下一交付包。
