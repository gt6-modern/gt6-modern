# Task 2 审查报告(verifier)— 世界生成旧源勘察 + 迁移审计清单

- 审查对象:提交 `88b7408`(基线 2419cea,3 files / 10941 insertions)
- 审查方法:三重核对(简报规格 / 脚本代码 / 文档数字 ↔ legacy 实测 + audit JSON)。全部关键计数由本审查在
  `legacy-reference/src/main/java/gregtech/loaders/b/Loader_Worldgen.java`(931 行)与
  `gregapi/data/CS.java` 上**独立重数**,不采信实现者数字。
- 独立复跑:`generate-worldgen-audit.ps1` 复跑一次,产物 SHA-256
  `527D0B12…B34` 与已提交文件**逐字节一致**,git 工作树无 diff——幂等与确定性主张成立。

## A. 规格合规性

| # | 简报需求 | 结论 | 独立核验依据 |
|---|---|---|---|
| 1 | 产出 1:人类可读勘察报告(每类一节+批次划分) | ✅ | `docs/reports/T127G_RECCE_2026-08-23.zh_CN.md` 173 行,10 类逐节 + W-A1…W-K/PHASE_13 批次表,结构齐备 |
| 2 | 产出 2:machine-readable audit JSON,脚本入 tools/ 且幂等(或手工+注明) | ✅ | JSON 15 个数组 + categoryTotals;脚本确定性纯函数;**本审查复跑 SHA-256 逐字节一致**;报告注明生成与核对方法 |
| 3 | HANDOFF 不动、DECISIONS 不新增 | ✅ | 提交仅 3 件(报告+JSON+脚本),git stat 无其他文件 |
| 边界 1 | 只读 legacy,不写 core/neoforge 生产代码、不注册内容 | ✅ | diff 内无生产代码、无注册 |
| 边界 2 | 每个数字来自实测,报告数字与 JSON 条目数一致 | ⚠️ 大体成立,有例外 | 17 组 categoryTotals 与 JSON 数组长度**全部**一致;但报告行文有三处数字与 JSON/legacy 不符(见 C 表 D1–D3) |
| 边界 3 | 计划数字(77/48/35 等)不符须如实注明 | ✅ | §0 差异表明确:41=40 固定+1 模板、余额 36 非 37、75 固定、47 固定;本审查独立重数全部证实 |
| 疑虑 ②(OREMAT 判定 ±1 漂移) | 已如实入报告 | ✅ | 自评风险 1 披露;本审查抽验 4 条边界条目(L891/L908/L911/L913 均**确含** OREMATS,W-A3 归属当前无错分;W-A2 8 条均无 OREMATS)——漂移仅是未来材料目录风险,披露准确 |
| 疑虑 ③(oil_shale 无主世界矿脉) | 已如实入报告 | ✅ | 独立证实:大矿脉清单(L886–925)无 oil shale;归属 L491 `bothsides(MT.Oilshale, MT.Stone)` 与 L671 `twilight.ore.oilshale` 两处引用逐字命中;报告 §8+Risks 披露 |

### 特别核实项 1:三类计数抽查(全部独立重数,≥10 条)

- **大矿脉**:legacy 实测 `new WorldgenOresLarge(` = **41** 处;L928 为 custom 循环模板(`"ore.large.custom"+i`,默认 F)→ 固定 40;已迁 4 条行号 gold=903 / cassiterite=906 / iron=915 / copper=916 与报告一致;**余额 36 = 27 主世界类 + 9 异维度**,9 条(L917–925)维度 token 逐一核验均无 Overworld 族列表(Mars/Planets/Asteroids/End/Moon/Betweenlands)✅。
- **小矿**:实测 77 站点;L878(gem 模板)、L883(custom 模板)→ 固定 75 ✅。enabled 参数逐条解析:条件门控 **23** 条 = AncientDebris 1 + AA 1 + AE 1 + ARS 2 + HEX 5 + **TC 6** + IHL 6 + Nikolite 1(⚠️ 报告写「TC×7」,见 D3);无条件 52 ✅。
- **基岩矿**:实测 48 站点;L775 custom 模板 → 固定 47 ✅;GEN_FLOOR 固定 **34**(实测 35 含模板)、非 GEN_FLOOR 固定 **13**(L758–770 逐条列出核验,全部纯 Nether/Mars/Planets/Betweenlands 族)✅;HEX 条件恰 1 条(L772 hexorium)✅。
- **vanilla 式矿**:实测 35,全部含 GEN_TWILIGHT、无非暮色条目 ✅。**泉**:实测 16 ✅(细分见 D1)。
- **岩层聚合计数独立重数**:LAYERS.add=123、bothsides=19(L537 确为注释行)、topbottom=2、StoneLayerOres=244——**四项全部吻合** ✅。

### 特别核实项 2:维度归属抽查

- 异维度抽 5 条核 legacy 上下文:`ore.large.adamantium`(L917,仅 ORE_MARS)、`ore.large.octine`(L925,仅 ORE_BETWEENLANDS)、`ore.bedrock.voidquartz`(L758,仅 GEN_NETHER)、`ore.bedrock.naquadah`(L765,仅 GEN_MARS)、`overworld.rocks` 之外的 `nether.rocks`(L619,仅 GEN_NETHER)——均确为非主世界 ✅。
- CS.java 维度表逐字比对:GEN_GEMS(L965,9 成员)、GEN_FLOOR(L966,29 成员)、GEN_ALL(L967,34)、ORE_FLOOR(L998,21)、ORE_ALL(L999,26)与脚本 `$dimExpansion` **逐字一致** ✅;报告「GEN_FLOOR 29 个列表」准确。
- Twilight 区分:35 条 vanilla 矿 JSON 逐条 `batch=PHASE_13_COMPAT`(抽 `twilight.ore.anthracite` L666 核验);GT6 自有维度独立成类:`center.*` 5 条(L646–650,enabledRaw 全 F,默认关闭)标 `W-K-CENTER-DISABLED`,DungeonGT 标 W-J——**GT6 自有维度与纯外国维度的区分符合简报第 10 条要求** ✅。
- 构造器行号抽验:WorldgenOresLarge L59、OresSmall L43、OresBedrock L69、FluidSpring L51 签名行逐行命中 ✅。

### 特别核实项 3:批次建议合理性

- 尺寸:W-A1=2 条(小 PR)、W-A2=8+1、W-A3=17(报告自知「可再拆 2」)、W-C=35、W-D 强制拆 3、其余各 ≤10——均在可审 PR 尺寸,划分自洽 ✅。
- 依赖顺序:W-A1 无依赖(Task 1 完成)→ W-A2 宝石材料 → W-A3 复合矿物目录(与矿石批次联动,报告明确建议材料批先行)→ W-D 依赖石头方块评审——顺序无环、依据明确 ✅。
- 疑虑 ②③ 均已如实披露(见上表)✅。
- ⚠️ 一处口径小瑕:报告 §2 行文称无条件小矿中纯异维度 12 条「延后」,但 JSON 中 smallOres 全部 77 条 `batch=W-B`,未机器区分延后——纯叙述与 JSON 批次字段不一致(M4)。

**A 结论:合规通过。** 核心统计(41/40/36、75/52/23、47/34/13、35、16、123/19/2/244)全部经独立重数证实,JSON 数据层无失真;报告行文存在 1 处 Important 数字失真与数处 Minor(D1–D6)。

## B. 代码质量(generate-worldgen-audit.ps1)

**Critical:无。Important:无。**

- **Minor-1(死代码)**:脚本 L196 `$aggLines` 闭包定义后从未使用(bothsides/topbottom 计数走的是 categoryTotals 内独立表达式)。建议删除或改用。
- **Minor-2(netherDecor 无 batch 字段)**:`$catBatch` 未含 `netherDecor`,该类 3 条在 JSON 中 `batch` 为空;报告却指派 W-I。与其余 14 类「每条含建议批次」的 JSON 契约不一致(简报产出 2 要求「每条含…建议批次」)。
- **Minor-3(Nether 归类口径不一致)**:脚本把不含 overworldLike 的 Nether 条目(racks、nether 蜂巢、Nether 岩浆泉)标 `PHASE_13_COMPAT`,而报告 §10 给 Nether 独立类目并设 W-I 批——同一维度两套口径,终审需统一(与实现者自评风险 3 部分重叠)。
- 正面:纯函数、UTF-8 无 BOM+LF 归一(跨 PS 5.1/7 稳定)、括号不平衡即 throw、categoryOf 覆盖 loader 中全部 46 个 Worldgen 类(本审查逐一比对,无静默丢弃类)、维度展开与 CS.java 逐字一致。脚本质量整体高。

## C. 文档核对(报告统计 ↔ audit JSON/legacy 实测)

| 报告数字 | JSON/实测 | 结论 |
|---|---|---|
| 大矿脉 41 站点/40 固定/1 模板/已迁 4/余额 36(27+9) | 41/40/1/4/36(27+9) | ✅ |
| 小矿 77/75 固定/52 无条件/23 门控 | 77/75/52/23 | ✅(细分 TC×6,见 D3) |
| 基岩 48/47 固定/GEN_FLOOR 34/异维度 13/HEX 1 | 48/47/34/13/1 | ✅(细分见 D2) |
| vanilla 35 全 Twilight | 35/0 非 Twilight | ✅ |
| **泉 16:Overworld 族 8 / 异维度 8;§10「泉 8」;批次表「W-E Overworld 8 条」** | **16:W-E=7 / PHASE_13=9;legacy 逐条实测 Overworld 族 7(L782–788),异维度 9(Atum4+Erebus1+BL1+TW2+Nether1)** | ❌ **D1(Important)** |
| **§3「纯 Nether 7、Mars/Planets/异维度 6、Betweenlands 2」** | 13 = 纯 Nether 6 + Nether/Mars 共享 1(ancientdebris) + Mars 族 4(naquadah/desh/dolamide/adamantine) + Betweenlands 2;报告三分法和为 15≠13 | ❌ D2(Minor,总数与 JSON 正确,仅细分失真) |
| **§2「TC×7」** | TC 门控小矿实为 6 条(perdito/ignis/aer/aqua/terra/ordo);23 总数不受影响(报告细分和为 24) | ❌ D3(Minor) |
| 岩层 123/19/2/244 | 123/19/2/244(独立重数) | ✅ |
| 岩石 11/坑 10/蜂巢 10/树 9/原木 4/植物 8/河沼海 6/下界装饰 3/blob 6/特殊 8 | 11/10/10/9/4/8/6/3/6/8(JSON 数组长度逐一比对) | ✅ |
| §5 细分「Atum 4、Erebus/Betweenlands/Twilight 3、Nether 1」 | Atum 4 ✅;E/BL/TW 实为 4(1+1+2);Nether 1 ✅ | ❌ 并入 D1 |
| 行号引用(L59/L43/L69/L51/L878/L883/L775/L928/L491/L671/L537/L646–650) | 全部命中 | ✅ |
| 「全仓另无 ore worldgen 调用点」 | 全仓 grep 201 处全在 Loader_Worldgen.java | ✅ |
| 「center 5 条默认全 F」 | L646–650 enabledRaw=F | ✅ |

### 发现清单(供 fixer 逐字转发)

- **D1(Important)【task-2 报告 §5/§10/批次表:泉的 Overworld 数失真】** `docs/reports/T127G_RECCE_2026-08-23.zh_CN.md` §5「分布:Overworld 族 8(4 油+气+地热水+岩浆+…)、Atum 4、Erebus/Betweenlands/Twilight 3、Nether 岩浆 1」与 §10「泉 8」与批次划分表「W-E 流体泉 Overworld 8 条」均应为 **7**(Overworld 族 7 条,L782–788);「Erebus/Betweenlands/Twilight 3」应为 **4**(Erebus 1+Betweenlands 1+Twilight 2);异维度合计 **9** 非 8。依据:legacy L778–797 逐条维度实测 + audit JSON(fluidSprings batch=W-E 7 条、PHASE_13_COMPAT 9 条)。JSON 本身正确,只需勘误报告三处文字。
- **D2(Minor)【§3 基岩维度细分不自洽】** 同文件 §3「纯 Nether 7、Mars/Planets/异维度 6、Betweenlands 2」三分法和为 15≠实测 13;实测构成:纯 Nether 6(L758–763)+ Nether/Mars 共享 1(ancientdebris L764)+ Mars 族 4(L765–768)+ Betweenlands 2(L769–770)。总数 13 与 JSON 正确,建议改为四分法或修正数字。
- **D3(Minor)【§2 门控细分 TC 计数】** 同文件 §2「TC×7」应为「TC×6」(perdito/ignis/aer/aqua/terra/ordo);门控总数 23 正确。
- **D4(Minor)【JSON netherDecor 缺 batch 字段】** `migration/generated/worldgen-audit.json` 的 netherDecor 3 条无 `batch`,报告指派 W-I;与其余类别「每条含建议批次」不一致。修复需同步改脚本 `$catBatch` 并重生成(幂等可证)。
- **D5(Minor)【Nether 条目 PHASE_13 标签口径】** racks/nether 蜂巢/Nether 岩浆泉被标 `PHASE_13_COMPAT`,与报告 §10 Nether 独立类目 + W-I 批口径冲突;建议统一(任一方向均可,需在报告注明约定)。
- **D6(Minor)【§2 小矿延后口径与 JSON 不一致】** 报告称纯异维度 12 条「延后」,JSON 中 smallOres 77 条全为 W-B、未机器区分;如需延后请在脚本批次规则体现或改报告措辞。

**总裁定:合规通过,D1 进修复循环(一行勘误级,控制者可直接读 diff 核验);D2–D6 延后入账本(Minor 不进循环)。** 审计 JSON 数据层与脚本经独立复跑+逐条抽验,可作为后续批次地基采信;Task 3+ 简报采纳 36/27/9 固定口径(实现者建议正确)。
