# Task 6 审查报告 — W-B 小矿石批（Overworld 无条件子集）

- 审查对象：`c84acfe`（BASE `ad812ec`，审查包 540 files, +15,192/−76）
- 审查者独立核验手段：legacy 原文逐行读（Loader_Worldgen/WorldgenOresSmall/WD/Loader_Ores/MT.java）、audit JSON 机器计数、task4/task6 两代 scanner counts.csv 逐桶差分、T120 material-catalog 逐 id 比对、git/origin 状态核对。
- ⚠️ 范围声明：task5 的 scanner counts.csv 已被 task6 两跑覆盖（磁盘仅存 task3/task4/task6），task5 基线 53,021 只能取自报告数字——但已用「task4 实测 52,822 + task5 勘误两 deposit（bauxite+103 / powellite+96，恰在 task6 counts 中原样复现）= 53,021」闭环交叉验证，数字自洽。

## A. 规格合规性

### 简报 7 项

1. **机制核实 ✅**。`WorldgenOresSmall.java` L59-63 逐字核对：`for (i=0, j=max(1, mAmount/2 + rnd(1+mAmount)/2); i<j; i++) WD.setSmallOre(x+rnd(16), minY+rnd(max(1,maxY−minY)), z+rnd(16))` —— Java 实参求值序保证 x→y→z 抽取序；每 chunk 每定义必生成（无概率门）、无权重/网格/指示物，第三调度族定性成立。core `SmallOreCatalog.plan` 逐掷复刻（先 count 后逐块 x→y→z，height=max(1, maxY−minY)），全零/全最大脚本断言与公式一致。core 零 MC/NeoForge import。
2. **材料核对 ✅（方法修正成立）**。7 个新 primary 全部对 MT.java 逐字核实：Amber L1439（255,180,0,127；heat(473)→473/946，单参重载 2× 沸点语义属实）、Craponite L1442（255,170,185,127；无 heat→默认）、Eudialyte L1513（155,96,114,255；Zircon18/MnO2 3/Na15/Ca6/Cl2/SiO2 75/O12 —— MnO2→pyrolusite 正确）、Malachite L3755（5,95,5,255；Cu2/CO3 4/H2/O2）、Pollucite L3738（240,210,210,255；Al2O3 5/Cs 2/SiO2 12/H2O 6/O1）、Pyrite L1237（255,230,80,255；Fe1/S2 + MAGNETIC_PASSIVE 带入）、Sulfur L404（S 16/16、388/717、234,234,0 逐字）。所有组件 id（alumina/caesium/carbon_trioxide/silicon_dioxide/water/zircon/sodium/calcium/chlorine/…）逐一在 T120 material-catalog.json 的 `modernId` 中命中，无漂移。
3. **迁移 + scanner 两跑 ✅**。实测 `worldgen-audit/report/replacement-{a,b}`：两跑 digest 均为 `2f63cc27…`、configuration digest `2e6f3b0f…` 不变、status passed、GT6 方块总数 84,768、counts.csv A/B 逐行全等、vanilla 矿石/噪声粗金属全 0。密度语义对照**部分失真**（见 B-2/B-3）。
4. **与基岩矿 trail 同族裁定 ✅ 且已落地**。判据成立：legacy 基岩矿 muffin 散点/trail 调用的正是 `WD.setSmallOre`（L761-778 亲读确认 stone→oreSmall、gravel/sand/netherrack/endstone 变体、bedrock+deny-list 拒置），方块族同源（Loader_Ores.java L69 亲读确认 oreSmall 硬度/抗性 1.00F/1.00F + Drops_SmallOre）。现代侧 `Gt6BedrockOreFeature` SMALL_ORE 位改走 `resolveSmall`，LEGACY_MAPPING D091 行同步更新——衔接是代码+文档双落地。
5. **测试 ✅（偏离正当）**。以 per-definition 全零计数锁（149 = Σmax(1,amount/2)，我独立复算 37 条 amount 序列确认）+ 全最大锁（Σamount = 294）+ 64-chunk 确定性替代 200 万 chunk 扫描：小矿无概率门，全零锁确是最强「每条目参与」证明，简报该项本为「如涉新语义」条件项。
6. **文档四件套 + CLAIMS ✅**（数字勘误见 B/C）。D092 无撞号（D091 为前一末条；编号 fetch 确认流程已执行）。
7. **立即 push ✅**。`origin/main` HEAD = `c84acfe`，与审查包一致。

### 五项特别核

1. **legacy 放置机制逐字对照 ✅**。公式/抽取序见上；抽样 8 条 L800(copper 60/120/16)、L814(pyrite 20/40/4)、L821(rocksalt 40/80/6→path rocksalt/primary sylvite，KCl=sylvite 的既有注册 id，D089 先例)、L824(diamond 5/10/2)、L826(craponite 5/250/2)、L832(coal 40/100/36)、L834(pollucite 1/250/1→clamp −60)、L848(sulfur 5/15/8) 全部与 `OverworldSmallOres` 及其测试逐字段吻合；注册序（=legacy 行序）保序由测试锁。
2. **材料身份对 T120 逐字 ✅（抽 5：pollucite/amber/craponite/sulfur/sylvite-rocksalt）**。**caesium/cesium 裁决：不成立（无漂移）**——T120 material-catalog.json 明确锁定 `modernId: "gt6modern:caesium"`（legacy `alkali(550, "Caesium", "Cs", …)`），代码用 `caesium` 正确。**空组件 alloy 裁决：在途问题属实、已修**——`Material.java` 构造器对 alloy 空组件抛 `IllegalArgumentException`（"Alloy materials require components"），若 Amber/Craponite 沿用 `alloy(..., List.of())` 会在类加载时炸；最终代码两处均改 `Material.simple`，修复成立。
3. **+31,747 逐桶差分（本审查新增证据）**：task6 counts.csv 按块 id 分桶实测——small 族合计 **32,128**；非 small GT6 合计 **52,640**；对 task5 基线 53,021（见范围声明交叉验证）非 small **净减 381**；32,128 − 381 = **31,747 精确闭合**，算术与 summary 一致（84,768 − 53,021 = 31,747 ✓）。按材料分桶与 legacy 期望密度吻合：石带条目实置率 ~85-90%（coal 4,071/[27×169≈4,563]≈89%、copper/tin 1,765/2,028≈87%、hematite 2,654/3,042≈87%、scheelite 148/169≈88%、sulfur 959/1,014≈95%）；宽带条目因带内空气跳过而低（pollucite 86/169≈51%、zeolite 67/169≈40%、craponite 98/253.5≈39%）——方向与 host-skip 语义完全一致。**但实现者的量级归因数字是错的**（见 B-1/B-2），且 **−381 的跨 feature 交互未披露**（最可能机制：小矿先占石位，后续大矿脉/基岩 ORE 对 small 块 classifyHost 失败跳过，~1.2% 密度损失；无法从产物完全确证机制，标 ⚠️，数字本身实测）。
4. **掉落占位差异披露 ✅ 完整**。D092 Intentional differences (b) 明示 D008 自掉落占位、legacy crushed/gem 品级选择器（Drops_SmallOre L47-104）与 Fortune 延后至 loot 批、早期产出形态暂时不同；报告疑虑①与之呼应。披露完整、无隐瞒。
5. **同族衔接裁定落地 ✅**。代码（`Gt6BedrockOreFeature` SMALL_ORE→`resolveSmall`）+ D092 决议 + LEGACY_MAPPING D091/D092 双行更新 + WORLDGEN_MODEL 专节，四处一致。

### 三份额外情报裁决

- **a（37 口径）✅ 成立**。本审查对 audit JSON `smallOres` 机器重数：77 总 = 75 固定 + 2 模板；`enabledRaw=T 且 dims 含 GEN_OVERWORLD` 恰为 **37**（L800-835 的 36 条全部首列 GEN_OVERWORLD + L848 sulfur；L836-847 无一条含 GEN_OVERWORLD）。52 无条件 − 37 = 15 纯异维度（coltan/platinum/iridium/sperrylite/cooperite/naquadah/trinium/dolamide/endium/sugilite/ambrosium/zanite/niter/efrine/cinnabar，逐行核实）；实现者 38→37 的修正过程与 audit JSON 最终一致。
- **b（两处代码疑点）**：均裁决如上特别核 2——空组件 alloy 属实已修；caesium id 漂移不成立。
- **c（legacy 机制公式）✅** 与现代 core 逐掷一致（特别核 1）；唯报告对期望密度的表述错误（B-2）。

**A 总结论：规格合规 7/7 通过；五项特别核 4 项全过、1 项（+31,747 归因）数字闭合但实现者自述的构成分解有错；三份额外情报全部裁决完毕。**

## B. 代码质量分级

**Critical：无。**

**Important（4 条，供 fixer 逐字转发）：**

1. **[docs/DECISIONS.md D092 · Tests-or-evidence 段]** 「consistent with the ~155 average planned positions per chunk」数字错误：Σamount(37 条)=294，每 chunk 期望计数和 ≈ 0.75×294 ≈ **220**（E[count] = amount/2 + E[floor(rnd(1+amount)/2)] ≈ 0.75·amount），全零下限为 149（测试自证）。~155 与三者均不符，疑为 149 的误记。同段对 +31,747 的归因「small-ore placements of all 37 definitions plus the now-placed bedrock SMALL_ORE positions」不完整：实测构成 = **+32,128 small 族 − 381 非 small GT6 方块**（52,640 vs task5 53,021）。请在 D092 附勘误或修正句，并补记 −381 跨 feature 交互（小矿占位导致后续矿脉/基岩 ORE 跳过，实测 ~1.2%）。
2. **[task-6-report.md · Legacy 机制核实/Validation 节]** 密度语义数字错误：「期望每 chunk 每定义 amount/2（均匀 [⌈amount/4⌉..amount] 的近似中位）」「coal 36 → ~18 块/chunk」——实际分布为 count ∈ [⌊amount/2⌋, amount]、期望 ≈ **0.75·amount**（coal → ~27/chunk；实测 task6 small_coal 4,071/169 ≈ 24.1/chunk）。同报告「~155 计划位 × 169 ≈ 26k 实置」亦不成立（实际 small 实置 32,128）。「~70-80% 实置率」实测为石带 ~85-90%。简报需求 3 的「密度语义对照」结论方向正确但数值失真。
3. **[提交内代码注释陈旧计数]** 与 38→37 勘误自相矛盾的残留：`SmallOreMaterials.java` javadoc「the **38** Overworld unconditional small-ore registrations … (the other **33** primaries already exist)」应为 37/30；`OverworldSmallOres.java` javadoc「the **38** Overworld unconditional」应为 37；`OverworldSmallOresTest.java` javadoc「the **38** Overworld unconditional」应为 37；`SmallOreMaterialsTest.java` javadoc「the **5** small-ore primaries」应为 7。这些注释正是后续批次查口径的第一落点，必须与 D092 对齐。
4. **[工作区未提交超范围改动 — 流程风险，非 c84acfe 内容]** 工作区存在**未提交、未推送**的 `OverworldSmallOres.java`/`OverworldSmallOresTest.java` 修改：把 catalog 从 37 扩到 **56**（追加 L878 GEN_GEMS 循环的 19 个宝石条目，测试 149→168，javadoc 改称「56 definitions in total」）。该改动：① 超出本批简报「只做 Overworld 无条件小矿（37）」与 D092「GEN_GEMS template stays deferred」的留痕边界；② 若提交将改变共享掷骰流并使已录 digest `2f63cc27…` 失效，需重跑两跑；③ 其中 emerald 与 D089「vanilla emerald 保留」裁定存在交互，jasper/tigereye/aventurine/fluorite 的延后切分也需要材料批依据。**裁定归属控制者**：要么作为新一轮 fix/扩展任务走完整循环（简报+两跑+D092 修订），要么丢弃；不得顺手混入本批修复提交。

**Minor（不阻塞，进账本）：**

- `docs/COORDINATION/CLAIMS.md` W-B 行「Overworld 无条件 **37/38** 条已迁」措辞歧义（38 是余额 23+15，非分母），建议改「37 条已迁，余额 38」。
- PARITY_MATRIX「38 small-ore sites (23 condition-gated + other-dimension) still require migration」——23+15=38 数字成立，但 "23 condition-gated + other-dimension" 混并列举，建议写 "23 condition-gated + 15 other-dimension"。
- 报告自评第 3 段「隐含 ~70-80% 实置率」→ 实测石带 ~85-90%（宽带条目更低）。
- ⚠️ scanner 产物管理：task5 counts.csv 被 task6 覆盖，逐批差分只能依赖报告数字+间接闭环。建议后续批次将上批 counts.csv 归档（如 `worldgen-audit-taskN` 目录惯例，task3/task4 已这么做，task5 漏归档）。

**分级结论：B+（行为与测试面干净，失败模式集中在文档数字与注释口径——本工作流已知最高频模式，且实现者自评已诚实地把 +31,747 归因列为首风险点，本次差分将其坐实并纠正）。**

## C. 文档核对（数字 ↔ 产物实测）

| 文档 | 声明 | 实测 | 判定 |
|---|---|---|---|
| D092 | Overworld 无条件 37 条（L800-835+L848） | audit JSON 机器重数 37；legacy 逐行确认 | ✅ |
| D092 | 7 新材料 + zinc/bismuth extraTags | MT.java 七行逐字 ✓；GeneratedBulkMaterials diff ✓；T120 modernId 全命中 | ✅ |
| D092 | 128 注册材料 | ChemistryMaterialsTest/StarterMaterialsTest 锁 128 | ✅ |
| D092/PARITY/Gt6Blocks | 292 矿石方块 = 109 ORE_FORMS 族×2 + 37 small×2 | 100+7+2=109；109×2+74=292；WorldgenAuditPolicyTest 锁 292 | ✅ |
| D092 | 2,847 自掉落 id / 5,950 状态声明 / 5,954 lang keys / 803 form items | Gt6BlocksTest/Gt6ItemStateAuditTest/GeneratedStarterResourcesTest/Gt6ItemsTest 计数锁逐一对应 | ✅ |
| D092/报告 | digest `2f63cc27…` 两跑一致、config `2e6f3b0f…` 不变、84,768、+31,747 | replacement-a/b summary 逐字段复现；84,768−53,021=31,747 算术闭合 | ✅（但构成分解错误，见 B-1） |
| D092 | 「~155 average planned positions」 | 应为 ~220（期望）/149（全零下限） | ❌ Important-1 |
| D092 | 「plus the now-placed bedrock SMALL_ORE positions」归因 | 实测 +32,128 small − 381 非 small | ❌ 不完整（B-1） |
| 报告 | 「期望 amount/2、coal→~18、~70-80% 实置」 | 期望 ~0.75·amount、coal→~27、石带 85-90% | ❌ Important-2 |
| PARITY_MATRIX | 余额 38 small-ore sites（23+15）、15 bedrock-ore、31/41 大矿脉 | 75−37=38 ✓、47−33+模板=15 ✓、既有口径不变 | ✅ |
| LEGACY_MAPPING | 新增 WorldgenOresSmall/setSmallOre/Drops_SmallOre/oreSmall 行 + D091 行更新 | 与代码改动一一对应 | ✅ |
| WORLDGEN_MODEL | task 6 专节（y−64、clamp −60、37 条、7 材料、trail 衔接） | 与 core/feature 实现一致 | ✅ |
| CLAIMS | Task 6 行 + push | c84acfe == origin/main ✓；「37/38」措辞 Minor | ✅/Minor |
| 代码注释 | 「38…other 33」「the 5 primaries」 | 应为 37/30、7 | ❌ Important-3 |
| 工作区 | （未提交 56 条扩展） | 超范围，B-4 | ⚠️ 控制者裁定 |

## 总评

**PASS_WITH_CONCERNS → 建议进入 1 轮修复循环**：行为、测试、legacy 保真、材料逐字、两跑确定性全部独立复核成立；37 口径与三份额外情报全部裁决闭环。需修复的只有文档/注释数字（Important-1/2/3，均为纯文档勘误，fixer 半小时量级）+ 一项必须由控制者先裁定的未提交超范围改动（Important-4）。掉落占位（疑虑①）披露完整，属既定 D008/D087 政策，建议 loot 批优先；−381 交互建议随 D092 勘误一并记录并在终审复查是否需要 feature 排序说明。
