# Task 9 审查报告 — W-F3 岩层余额 18 层 + W-E 泉 7 条（verifier 三重核对）

审查对象：分支 `agent/dsh-glm/t127g-w-f3`，merge-base `04defb5` → HEAD `b7bd3d4`（`2bc2899` 实现 + `b7bd3d4` 探针移除）。
输入：task-9-brief.md / task-9-report.md / task-9-review-package.txt + 差分产物（task9-baseline-{summary,counts-a}、task9-{summary,counts-a,counts-diff}）。
独立复算工具：对 counts-diff.csv / 两个 summary.json / baseline counts 做了逐桶与逐族 PowerShell 复算；legacy 原文抽查（Loader_Worldgen.java L231-L403/L775-L804、WorldgenFluidSpring.java 全文、MT.java L3720/L3721/L3744/L3745/L1380）。

---

## A. 规格合规性

### 简报 5 项

| # | 需求 | 结论 | 依据 |
|---|---|---|---|
| 1 | 岩层余额切片（10-20 层、选取理由、首现序对照、site 随层迁 + 缺材料留痕） | ✅（附 Important-2） | 18 条 + 71 site 逐字核对 legacy L237-L403 全部吻合（chance 除数/Y 带/生物群系/顺序，含 4 处反转 HBM 门 L362-364/L402 的正确解读）；6 条缺材料 site 留痕（L239/L262/L286/L380/L381/L402 逐一在 legacy 原文确认）。但「全迁」完备性主张存在一个反例（见 B Important-2：L299）。 |
| 2 | 泉 7 条 core 定义 + neoforge 放置 feature，TE 按 D091 先例延后留痕；流体身份走 T127C | ✅（附 Important-1） | 7 条注册值与 L782-L788 逐字核对：概率 400×4/200/100/200、载荷 6000×4/3000/500/1000、指示 2/2/2/2/1/3 全对；**唯 lava 指示类型 legacy=1、现代=0**（见 B Important-1）。TE 延后记 D096(d)；身份 4 油 modern liquid_*、gas_natural_gas、watergeothermal、lava=vanilla 与 T127C 先例一致。 |
| 3 | 基线 scanner 先行 + 两跑新 digest + 逐桶差分闭合（无「量级吻合」主张） | ✅ | 基线 fb1a205 实测 `95f28bbf…`/231,121/169 chunks 存档核对；新 digest `e3bd4f89a735118d…` 与 summary 一致；差分 +120,106/−12,906/748 桶**独立复算精确复现**（见特别核 6）。两跑逐位一致的 combined evidence 未随档（⚠️-1）。 |
| 4 | 测试（层/泉定义锁定 + 确定性 + 差分闭合表） | ✅ | OverworldStoneLayersTest（26 序锁/71 计数锁/逐字值锁/generateIndicators=T/全索引可达/冻结噪声点）、OverworldFluidSpringsTest（7 条序值锁）、SelectorTest interior 内联表 2 新测试——测试语义抽查合格；`gradle test build` 报告三轮全绿（未复跑，符合 verifier 边界）。 |
| 5 | LEGACY_MAPPING / PARITY_MATRIX / DECISIONS(D096) / WORLDGEN_MODEL / CLAIMS 更新 | ✅ | 五文档 diff 均在审查包内；数字核对见 C（lava 指示值错误已渗入 D096/LEGACY_MAPPING，见 Important-1）。 |

分支纪律：代码全在分支、逐 commit push；一次误推 main 已回滚（见特别核 7）。构建按 CONVENTIONS（runData 两跑 written:0 报告有据）。合并前 fetch 确认无新 PR 动 worldgen 子树——实现者报告有做；本 verifier 会话 fetch 被沙箱拒绝（见 ⚠️-2）。

### 七项特别核

**1. −12,906 损失归因（逐桶分析）— 归因成立，且可再精化。**
对 task9-counts-diff.csv 全部 748 变化桶独立复算：
- 负侧桶合计 **−12,906**、正侧 **+120,106**、闭合 231,121→338,321 ✅（沿用中断前已完成的复算结论）。
- 实现者点名的四个「损失」按**族级净值**复核：small_redstone −3,307/对应增益 +3,348 → **净 +41**；hematite −1,257/+1,169 → 净 −88；lead −1,177/+1,160 → 净 −17。三者本质是**近乎纯再分布**（损失≈增益），即「份额再分布/次序交互」归因对它们成立且是主导项；报告把它们列在「已赋矿方块退出可替换宿主」名下略有归因过重——宿主退出机制产生的应是**净**损失，量级见下。
- 真正的净损失族：lapis（−2,389/+1,058 → 净 −1,331，占基线 3,592 的 37%）、zircon（净 −605，几乎无增益）、sodalite/lazurite/borax（净 −0.1-0.12k）——与「granite_black 三界面与 marble 对的宽窗/界面命中随份额再分布移动」一致（这些族的产出依赖层界面位置，26 条重排使界面带整体搬家）。
- **数量级解析复核（宿主稀释）**：本批新增矿石块（ore-only 增益）≈116,770；169 chunks × 16×16 × ~150 有效高度 ≈ 6.5M 石族体积，占用率 ≈1.8%。宿主退出机制预测的小矿族净损失量级 ~2-4%：与 hematite 4.17%、lead 3.83% 吻合；redstone 6.97%（深板岩带浓度更高，略超）、lapis 66.5% **远超**该机制可解释范围——确证 lapis 主因是再分布而非宿主退出。结论：**「次序交互 + 份额再分布」归因成立**；宿主退出为次级项（对净值的贡献 ~2-4%）。

**2. 泉互斥探针否决（D096(e)）— 否决依据独立核实成立。**
- 诊断依据：矿床足迹探针 = 在泉足迹内检测 GT6 矿石块。task-8 DEEPSLATE 特殊表（36 site，多 U8/U16，带 0-32/0-48 重映射到 −60..−32/−60..−16）+ 本批内联表（如 limestone_tungsten 的 scheelite/ferberite 等 U64 0-16 → y −60..−48）会在**整个 chunk 的深板岩区**以每块 ~1/8-1/64 概率放置深板岩矿石——与矿床 muffin 足迹（同样是深板岩宿主 GT 矿块 + Y≈floor 行）在同一 Y 区、同一块形态，**机制上确实不可区分**。否决正确。
- 共存率量级：P(泉) = 1−∏(1−pᵢ) ≈ 2.96%（4×1/400 + 1/200 + 1/100 + 1/200）；P(矿床) ≈0.5%（33 条 GEN_FLOOR 概率未逐一复算，量级可信，⚠️ 小注）；乘积 ≈0.015% ✓。次序半（modifier 字典序居 bedrock_ores 与 small_ores 之间 = legacy 注册序「Has to be after Bedrock Ores」L781 注释原文核实）表达恰当；body 覆写镜像 legacy 写序（L75 无条件 setBlock 覆盖）核实一致。

**3. 18 层选取 — 选取理由与首现序核对通过；完备性主张有一个反例（→ Important-2）。**
- 材料就绪度：本批 5 新材料恰为迁移 site 的缺失材料全集之外的增量（stannite/kesterite 仅 marble_primary 需要；tantalite/columbite 仅 granite_red_primary；sapphire 仅 diorite_sapphire）。
- 首现序对照：18 条 legacy 行号（L237/L242/L247/L261/L264/L284/L288/L307/L310/L315/L326/L344/L359/L373/L377/L386/L387/L396）逐一与代码注释/测试锁定核对 ✅；与 Task 7 的 8 条（L231/L259/L278/L297/L342/L357/L367/L384）**零行号重叠、零 id 重叠** ✅。
- 逐字抽查（超出抽 3 要求，全 5 个新材料对 MT.java 原文核对）：Stannite 9214 (155,145,55) Cu2Fe1Sn1S4 ✓、Kesterite 9213 (105,155,105) Cu2Zn1Sn1S4 ✓、Tantalite 9148 (145,80,40) Ta2O5:7+MnO2:1 → tantalum_pentoxide 7+pyrolusite 1 ✓、Columbite 9246 (65,77,14) 同构 ✓、Sapphire 8304 (120,120,160) Al2O3×5 ✓；无 heat() → 默认 1000/3000 ✓；oredustdcmp↔DECOMPOSABLE 标签对应 ✓。
- **完备性反例**：程序化枚举 L110-L475 中 8 族带表条目共 **18** 条；实现者迁移的是其中 **17** 条 + L386（diorite 无表 bare 条目），**漏掉 L299**（Limestone，UB sedimentaryStone 5+8 宿主 → Limestone 回退，携带 `MT.Bone U8 30-60` site，无显式方块目标 = 干净安装存活）。L299 同时满足报告声称的两条选取判据（回退宿主在已注册族 + 表存活），Bone 材料未注册（core 全树无 "bone"）本应按 andesite_igneous_3 先例「条目迁移 + site 留痕」处理，但它既不在 18 条中也不在 6 条留痕清单中，报告与 D096 均零提及。→ Important-2。

**4. 泉 7 条 body-only — 结构核实通过。**
- 7 条 core 定义中 **6 条**有 GT 泉体方块（4 油 + 气 + 地热水 → 6 个 LiquidBlock，无 BlockItem）；第 7 条 **lava 用原版 `minecraft:lava` 方块**——这就是「哪条泉无（GT）方块」的答案：岩浆泉，placeBody 里对 minecraft 命名空间回退 `Blocks.LAVA`（feature 代码核实）。审计因此只跟踪 6 块（GT6_SPRING_FLUID_BODIES 恰 6 项 ✓），lava 泉体不计入 tracked——口径自洽。
- TE 延后留痕：D096(d) + FluidSpringDefinition javadoc（body-only = legacy `mSpringFluid == NF` 配置关形态，对应 L782-786 的 `tInfiniteOil/Gas ? … : NF` 三元、L787-788 无条件流体但 TE 属机器域）✓。
- 556 块/口解析：Σ(i=1..6)(16−2i)² = 196+144+100+64+36+16 = 556 ✓；实测 heavy=556、light=556、gas=2,224=4×556、其余 0，合计 3,336 = 6 口 ✓。
- **6 口 vs 解析期望：量级吻合但报告数字不可复现**。独立计算 P(任一泉) = 1−(1−1/400)⁴(1−1/200)(1−1/100)(1−1/200) ≈ 2.96% → 期望口数 169×0.0296 ≈ **5.0**（等价 1/33.7），非报告的「169/31.9≈5.3」。观测 6 与 5.0 和 5.3 都相容（Poisson 尾部 ~38%），结论不受影响，但 31.9 这一数字未给出推导且复现不出 → Minor-3。
- 组成偏态观察：4 口全是天然气（每族期望 ≈0.84，Poisson P(≥4)≈1%）——单一固定种子下不构成缺陷，留给验收门追踪（Minor-4/观察）。

**5. observed_ore_blocks 语义扩张 — 可接受 Minor，不构成 Important 级文档失真。**
事实链全部核实：scanner 的 `observed_ore_blocks` = 338,321 = 334,985 矿石 + 3,336 泉体（`ALL_TRACKED_ORES` 并入 GT6_SPRING_FLUID_BODIES，字段名未改）；两个审计脚本已把泉体从 `gt6` 计数剔除并单列 `spring_fluid_body_blocks`（ps1/sh diff 核实）。判断为可接受 Minor 的理由：(a) 语义扩张在 D096、报告、WORLDGEN_MODEL 三处如实披露；(b) 权威口径（combined summary 的 `gt6_ore_blocks` 与 `spring_fluid_body_blocks`）已分离，无任何决策文档数字因此错误；(c) 基线可比性未破坏（基线无泉体，diff 闭合用同口径）。建议后续批把字段更名 `observed_tracked_blocks`（进账本）。

**6. digest e3bd4f89 与逐桶闭合 — 独立复算全部通过。**
- digest：task9-summary.json `deterministic_digest` 前缀 `e3bd4f89a735118d…` 与报告/CLAIMS 一致；configuration_digest 不变（2e6f3b0f…，与基线同值）✓。
- 闭合：231,121 + 120,106 − 12,906 = 338,321；334,985 + 3,336 = 338,321 = summary `observed_ore_blocks`；gt6modern block_totals 求和 = 338,321，剔除 6 泉体 id 后 = 334,985 —— **四面独立复算闭合** ✅。748 变化桶 / ±两侧和独立复算一致 ✅。surface_rock digest 不变（fbe375d6… 报告值；基线/新档一致）✓。
- ⚠️-1：SDD 目录未随档两跑 combined summary（`exact_digest_match`），仅单 run summary；脚本硬门不匹配会 throw，报告值可信但「逐位一致」无独立档案证据。

**7. 误推 main 披露 — 本地证据支持零残留；远端不可复核。**
本地 `origin/main` = `eee1e97`（CLAIMS 单文件提交），`git diff 04defb5 origin/main` = **仅 CLAIMS.md ±1 行**，无任何代码/产物残留 ✅，与「数秒内 +04defb5:main 回滚后走纯 CLAIMS 提交」的披露吻合。⚠️-2：本会话 `git fetch` 被沙箱拒绝（ssh pipe Win32 error 5），无法确认远端不超前于本地引用；结论基于本地 ref（最后成功 fetch 时点）。建议控制者合并前自行再 fetch 一次确认。

---

## B. 代码质量分级

**Critical：无。**（core 无 MC/NeoForge import 复核通过；泉 feature 写入用 `ensureCanWrite` 门；无行为性错误发现——两处 Important 均为数据/文档层。）

**Important（建议进修复循环，2 条）：**

1. **【I-1】lava 泉指示类型错误：现代=0，legacy L788=1。**
   依据：`WorldgenFluidSpring.java` L51 构造序 `(name, default, block, meta, probability, indicatorType, fluid)`；L788 `new WorldgenFluidSpring("overworld.fluid.lava", T, Blocks.lava, 0, 200, 1, FL.Lava.make(1000))` → **indicatorType=1**（黄/棕草）。而 `OverworldFluidSprings.java` 的 lava 条目传 `0`，且 `OverworldFluidSpringsTest` 把 0 锁死（`assertFalse(hasIndicator)`）；代码注释本身抄录的 legacy 参数串「(Blocks.lava, 0, 200, 1, Lava 1000)」含 1，与传值 0 自相矛盾。错误已渗入 **D096**（"lava 1/200 (1000 mB, 0)"）与 **LEGACY_MAPPING**（"lava 1/200 1000 0"）。当前零行为影响（指示草整体延后，D096(d)），但未来指示批会按错误数据实现，且「逐字」主张失真——按本工作流「文档事实错误 = Important」定级。
   修复建议：core 传值改 1、测试锁改 1（hasIndicator=true）、D096/LEGACY_MAPPING 两处同步；一处一行改动 + 测试断言。

2. **【I-2】L299（Limestone/UB sedimentary 5+8，Bone U8 30-60 site）静默漏迁，与「全迁」完备性主张矛盾。**
   依据：见特别核 3。报告摘要「凡『回退宿主落在已注册岩族 AND 内联表在干净安装下存活』的 legacy 条目全迁」与 D096 Decision(1) 同口径主张均被 L299 反例证伪；该条目也不在 6 条缺材料留痕清单中（Bone 材料未注册，core 无 "bone"）。影响：limestone 族份额少一条（频率=条目份额机制下属真实分布偏差）+ 完备性审计断言失真。
   修复建议（二选一，控制者裁定）：(a) 补迁 `limestone_sedimentary_5` 条目 + Bone site 留痕注释（与 andesite_igneous_3 同型，layer 27 条，需重跑审计与差分闭合）；(b) 不补迁，但 D096/报告将选取判据改为显式排除（如「site 材料全缺且非反转门的条目延后」）并把 L299/Bone 计入留痕清单——账面诚实化，无代码改动。

**Minor（进账本，不阻塞）：**

- **M-1**「26 条序 = legacy 列表序」表述不准：26 条复合序是「task-7 片 + task-9 片」的拼接排列（如 basalt_hbm L237 在 legacy 列表第 7 位、现代第 9 位），非 legacy 列表序；各片内部保序。噪声索引有序语义，但绝对平价本已延后（D093/D096(a)），实际影响为零。涉及 OverworldStoneLayers javadoc 首句、报告「Behavior preserved」、测试注释。建议措辞改「族内保序的两段拼接」。
- **M-2** `observed_ore_blocks` 字段语义扩张（见特别核 5）；建议后续批改名 `observed_tracked_blocks`。
- **M-3** 泉解析期望「169/31.9≈5.3」不可复现（独立算得 1/33.7≈5.0）；数字仅出现在报告，非决策文档。
- **M-4** 观测组成偏态：4/6 口为天然气（单型期望 ≈0.84，P(≥4)≈1%）；单一固定种子不构成缺陷，建议验收门的「解析期望 + 实测对照」行扩展到**分型对照**。
- **M-5** 泉壁封堵条件近似：legacy `!WD.opq(...)` vs 现代 `!isSolidRender(...)`（opq=opaque cube；solid render 是其 1.21 近亲）；此外 `WD.opq(.., F, T)` 第二/三参语义未逐一核对（⚠️ 小注）。可接受，留痕。

**⚠️（无法完全核实）：**
- ⚠️-1 两跑 digest「逐位一致」缺随档 combined evidence（单 run summary 已档，脚本硬门在）。
- ⚠️-2 远端 main 状态本会话不可 fetch（沙箱 ssh 拒绝）；本地 ref 证实零残留。
- ⚠️-3 P(矿床)≈0.5% 未从 33 条 GEN_FLOOR 概率逐一复算（量级可信，影响仅 0.015% 的展示精度）。
- 测试执行：`gradle test build` 三轮全绿为报告值，未复跑（verifier 角色允许；测试语义经 diff 抽查合格）。

---

## C. 文档核对（数字 ↔ 产物实测）

| 文档 | 核对项 | 结果 |
|---|---|---|
| **DECISIONS D096** | 26 条/18 新条/71 site 逐字/6 留痕（L239/262/286/380/381/402）/5 主材料（9214/9213/9148/9246/8304）/149 材料/358 块/digest 与差分数（引报告） | 全部与代码、legacy 原文、产物一致 ✅；**例外**：lava "1000 mB, 0" 指示值错（I-1）；「every entry whose fallback host…AND whose inline table survives」完备性主张被 L299 反例证伪（I-2） |
| **LEGACY_MAPPING**（泉新行） | 4 油 1/400 载荷 6000 指示 2；气 1/200 3000 1；地热水 1/100 500 3；lava 1/200 1000 **0**；6 LiquidBlock；≈0.015%；次序半表述 | 与 legacy L782-788 核对：除 lava 指示 0（应 1，I-1）外全部正确 ✅ |
| **PARITY_MATRIX**（岩层行扩写 + 泉新行） | 26 entries/71 verbatim/348→358/5 primaries 名单；泉概率组（未列指示值）；≈0.015%；延后清单（6 site 材料名单/TE/指示草/9 异维度/客户端表现） | 全部一致 ✅（指示值未在此文档出现，I-1 不涉及） |
| **WORLDGEN_MODEL** task 9 节 | 8→26、71 site、6 留痕名单（含 alexandrite 反转门）、348→358、7 泉概率/载荷（未列指示）、556 块推断未列、0.015%、GT6_SPRING_FLUID_BODIES 6 块、两 driver 分列 | 全部一致 ✅ |
| **CLAIMS.md** | DONE 2bc2899、~8h、digest `e3bd4f89…`、334,985+3,336、+120,106/−12,906、基线 fb1a205(231,121)、认领 04defb5 | 与分支提交与产物全部一致 ✅（注：行内 DONE 写 2bc2899 而 HEAD 为 b7bd3d4，同一分支两提交，report 已说明；不构成失真） |
| **task-9-report** | 摘要全部数字（同上）+ 逐桶最高桶值（deepslate_salt@forest,0-32 +4,492 等未逐一复算单桶，族级复算 galena +12,515/cassiterite +8,052/stannite +6,649/kesterite +6,208/garnierite +6,045/pentlandite +5,838/salt +5,452/cobaltite +5,132 与报告族值同数量级、排序一致 ✅） | 除 M-3（31.9/5.3）、I-2（全迁主张）、I-1 关联表述外一致 ✅ |
| 测试内数字锁 | 149/358/6/2,929/883/6,099/1,135/6,110/16 | 与 diff 内各测试更新自洽；358=122×2+114 复算 ✅；1,135=1,100+35（5 材料×6 形态+5 深板岩矿块 item）复算 ✅；6,110=6,069+41（6 泵体块键×2 语言+5 材料 zh 消歧——en 侧 5 材料走派生键，数字自洽 ✅） |

---

## 结论

**状态：DONE_WITH_CONCERNS 维持，质量总体扎实，但存在 2 条 Important，建议一轮修复后再 merge：**

1. **I-1**（lava 指示 1→0 错值，core+test+D096+LEGACY_MAPPING 四处）：一行数据 + 断言 + 两文档勘误。
2. **I-2**（L299/Bone 漏迁 vs「全迁」主张）：补迁或账面诚实化，控制者裁定。

5 条 Minor 与 3 条 ⚠️ 进账本（M-1 措辞、M-2 字段名、M-3 期望数字、M-4 分型对照、M-5 封堵近似；⚠️ 两跑档案/远端 fetch/矿床概率）。七项特别核中六项通过（含两项经独立复算强化），一项（18 层完备性）发现反例。误推 main 的披露与本地证据吻合，建议控制者合并前自行 fetch 复核远端。
