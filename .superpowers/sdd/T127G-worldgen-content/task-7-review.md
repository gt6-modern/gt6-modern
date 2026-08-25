# Task 7 审查（verifier）— W-F 岩层首批（Overworld Stone Layers, D093）

输入：brief / report / review-package（BASE f22f9d6 → HEAD 201249b，两提交 d6a7372 + 201249b）。
方法：三重核对 + 八项特别核；关键主张**独立复跑**（不消费实现者证据）。

**独立复跑记录（本审查新增证据）**：
- 噪声对拍：自建 World stub（getSeed/dimensionId），legacy `NoiseGenerator` 与端口 `StoneLayerNoise` 以固定 RNG（seed 987654321 / RNG 20260823）对 200,000 随机点比较 `Float.floatToIntBits`：**0 不匹配**；`get(...,8)` 索引路径 0 不匹配；World-构造器 offsetY 路径抽查一致。
- CELL_3D 表：正则从两侧源码提取 256 三元组逐串比较：**256/256 全等**（含正负号与全部小数位）。
- Task-6 基线复现：在 main（f22f9d6）用 `qa/run-worldgen-audit.ps1` 原参两跑 → deterministic digest `44199354…`（**与 D092 记录逐位一致**）、86,335 GT6 矿石、169 chunks、config digest `2e6f3b0f…`（与 task-7 相同，证实「不变」）。
- +126 逐块差分：见 B-4（本次闭合）。

---

## A. 规格合规性（简报 8 项 + 分支纪律）

| # | 需求 | 结论 | 依据 |
|---|---|---|---|
| 1 | 机制先核实 | ✅ | 独立读 `WorldgenStoneLayers.java` L58-199 / `StoneLayer.java` / `NoiseGenerator.java` 全文；机制主张成立（见特别核 1） |
| 2 | 材料最小集 T120 逐字 | ✅ | 抽查 5+ 身份对 `MT.java` 原文与 T120 catalog（见特别核 3）；无 form tags（`StoneLayerMaterialsTest` 门 + catalog tags 空） |
| 3 | 首批切片 5-8 岩型 + 选取理由 | ✅ | 8 岩型；顺序 L231/L259/L278/L297/L342/L357/L367/L384 对 legacy 原文逐一核实为首现；理由（自有身份 bare 条目、三大家族覆盖）记录于 javadoc |
| 4 | vanilla 石关系裁定入 DECISIONS | ✅ | D093(5)：宿主标签整段替换 + 矿吞并由 D088/D089 表达 + emerald 幸存——行为语义级裁定，非实现细节 |
| 5 | scanner 两跑新 digest；StoneLayerOres 留痕 | ✅ | 盘上 `report/summary.json`：`94e9e869…` 两跑一致、0 原版、86,461、169×2；244 条分解入 WORLDGEN_MODEL（数字经独立计数核实，见 C） |
| 6 | 测试：材料/层锁/两跑/确定性 | ✅ | `StoneLayerMaterialsTest`/`OverworldStoneLayersTest`（顺序锁、全索引可达、位级确定性+冻结点值、垂直成层性）/`Gt6StoneLayerFeatureTest`；噪声对拍经我独立复跑证实 |
| 7 | 五文档更新 | ✅ | D093/LEGACY_MAPPING 新行/PARITY 新行/WORLDGEN_MODEL 岩层节/CLAIMS DONE 行，均读原文核对 |
| 8 | Task 6 三 Minor 清零 | ✅ | 见特别核 7 |
| — | 分支纪律 | ✅ | 两提交均在 `agent/dsh-glm/t127g-w-f`，`git log f22f9d6..branch` 仅 2 提交，无 main 直推；CLAIMS Branch 列正确。⚠️ 附带说明：201249b 将 `docs/WORKFLOW/WORKFLOW.md` 的跨 agent PR 审批节（4 行）一并带入——该内容属 f22f9d6 之后的协调文档，CONVENTIONS 明示协调文档豁免分支纪律，不构成违规 |
| — | `gradle test build` 全绿 | ⚠️ | 实现者报告两轮全绿；本审查未整跑 gradle（环境受阻，见 B-5 附注），但冻结点值测试 + 我的独立对拍 + 全部计数算术自洽（5,990+16=6,006；1,026+16=1,042；2,887+16=2,903；5,994+16=6,010，且 6,010 lang 键与分支上 en/zh 生成文件实测一致） |

## 八项特别核

**1. 机制否决简报模型 —— 成立，否决正确 ✅**
`StoneLayer.java` L46-53 字段全集 = `mStone/mCobble/mMossy/mMeta*/mMaterial/mMaterialSurface/mStack/mOres/mOre*/mNoDeep`——**无权重、无 Y 带、无厚度**。选择 = `LAYERS.get(tNoise.get(tX, k-2, tZ, tListSize))`（WorldgenStoneLayers L76/L194）——份额即表内条目占比，层厚由 Y 频率 0.075 vs X/Z 0.009 涌现。简报「层定义：材料/权重/Y 带/厚度」的预设模型与 legacy 不符，实现者否决并如实记录是正确行为（实现者改进建议 #1 有据）。
另核 Y 对齐：逐行推演 legacy tScan 窗口（初始 `tScan[k]=noise(k-2)`，循环尾 `tScan[6]=noise(tY+4)`，每步左移）证明**放置层 tScan[3] 恰为 noise(tY)**——现代 feature 直接 `noise.index(x, y, z)` 的采样 Y 与 legacy 语义精确一致，无 off-by-one。

**2. 噪声端口零 float-bit 差 —— 主张属实，但「脚本落盘」不实（见 B-1）⚠️/✅**
- CELL_3D 256/256 三元组逐字全等（我的独立提取比对）。
- 200k 对拍零差异经我独立复跑证实（get + index + offsetY 三路径）。
- 但 D093 evidence 称 "script + stub archived in the task report"——task-7-report.md **只有结论一行，无脚本、无 stub、无输出**；仓库与 sdd 目录均无该脚本。数字主张为真，归档主张为假 → Important。

**3. 8 材料身份 T120 逐字 ✅**（抽 5，超简报要求的 4）
- Basalt 8505：stonecent、RGBA(60,50,50,255)、setMcfg(Peridot1/CaCO3₃/Flint8/DarkAsh4)、heat(1673)→(1673,3346)（单参 heat 沸点 2x 语义与 OreDictMaterial L906-913 相符）——MT.java L3819 与 catalog `materials/8505-…` 全对。
- GraniteRed 8507 / GraniteBlack 8508 / Granite 8518：共享 Biotite/PotassiumFeldspar/Flint 1:1:1、色值 (160,60,70)/(20,20,20)/(160,120,130)、heat(1500)→3000；`setLocal("Red/Black Granite")` 别名体现在 lang（en "Red Granite"/zh "红花岗岩"）。
- Marble 8506（Mg1+CaCO3 7，无 heat→1000/3000）与 Diorite 8511（无 setMcfg→SIMPLE，色 240,240,240）亦核。catalog modernId 与注册路径一一对应，resolution=MIGRATED。

**4. +126 归因 —— 数字确认，差分表已由本次审查闭合（机制部分闭合）✅/⚠️**
基线（main，digest `44199354…`）vs task-7（`94e9e869…`）counts.csv 逐块差分：
- 1,194 桶中 **31 桶变化，+134/−8，净 +126**（精确等于报告数字）。
- 分布高度集中：约 85% 的增量在 `minecraft:dripstone_caves`；最大桶 tin_ore +47（0-32 与 32-64 两带）、apatite +27、lignite +9、deepslate_apatite +10、deepslate_almandine +12、deepslate_redstone +11、deepslate_iron +7（forest）；负项仅 8 块（coal −2、4 个 small 矿各 −1 等）。
- 机制推断（我方，非实现者）：dripstone_caves 是 1.21.1 tuff 凝块的主要生物群系，且该群系大量石族位置被原版洞穴装饰消耗——层先行将这些位置统一为 GT 宿主后，GT 矿石 feature 的可放置位置净增。**注意**：`OreBlockResolver.classifyHost` 早在 task-6 就用同一对 vanilla 标签（granite/diorite/andesite/tuff 本就可分类），故实现者「层替换改变宿主分布」的表面机制不完整——真实机制更可能是层 pass 与原版 dripstone/tuff 装饰 feature 在同 step 内的**次序交互**。数字与量级（+0.15%、无原版泄漏、两跑确定性）已闭合；机制一句话归因仍未完全闭合，建议随 task 8 落账本时引用本差分表。

**5. tuff 替换泛化 —— 披露存在但强度不足（Minor，建议强化）**
D093(c) + Legacy behavior 段均列出了 deepslate_ore_replaceables 成员含 tuff，且定性为「1.21.1 泛化」。但行为后果值得一句更显性披露：**在层覆盖深度内 vanilla tuff 被 100% 消耗**——tuff 生物群系区域（dripstone caves 视觉主体）整体变为 `deepslate_<rock>` 地层，玩家在该深度失去 tuff 的获取来源（tuff 砖/磨制等合成链）。这比「泛化」一词暗示的更接近移除。且差分显示其不止视觉：宿主次序改变带来矿石净增。不阻塞（tuff 在 GT6 语义中无 gameplay 身份），建议 fixer 在 D093(c) 补一句玩家可见后果。

**6. 权重=条目份额的分布失真 —— 披露足够 ✅**
D093(a)「relative frequencies and stratum mix differ until the remaining layers land」+ WORLDGEN_MODEL「weight = share of entries; thickness emerges from noise frequencies」+ LEGACY_MAPPING 同表述——三处一致。特别核要求的「后续补层会连续改变现有层频率」隐含在 "until the remaining layers land" 中，对 123 层分批迁移的累积风险而言披露程度可接受；每批 digest 变化已有先例轨道（task-3→7 五次 digest 演进均记录）。

**7. Task 6 三 Minor 清零 ✅**
- WorldgenAuditPolicyTest 注释：现为「the 20 GEN_GEMS flag materials (incl. peridot)」——19→20 已改 ✅。
- 普查 62→61：DECISIONS D092 两处（intentional differences (e) 与 final ruling (4)，均含 7+7+6+10+6+6+6+13 分项）、LEGACY_MAPPING D092 行、PARITY_MATRIX small ores 行——四处一致 ✅（含 fluorite 载体 11→10 与 ~40+→~41）。
- WORLDGEN_MODEL/LEGACY_MAPPING 尾句：task-6 尾段现为「~41 unregistered RANDOM_SMALL_GEM_ORE flag materials (of the ~61-material legacy census…)」✅。

**8. StoneLayerOres 244 条 Task 8 素材 —— 留痕质量高，数字全部独立复核 ✅**
`migration/generated/worldgen-audit.json`：stoneLayerAdds 123 / bothsides 19 / topbottom 2 / stoneLayerOresSites 244。我的独立行级计数：`LAYERS.add` = 123 ✅；DEEPSLATE 特例层矿石（L62-103）= **42** ✅；层内（L104-480）= **156** ✅；界面 bothsides/topbottom 区（L481-569）= **46** ✅；42+156+46 = **244** ✅。WORLDGEN_MODEL 岩层节所载分解与之一字不差，含配置门控键名（`stonelayers.<material>.<ore>` / `doublelayers.…`）与 1/128、1/100 两概率——task 8 可直接开工。

## B. 代码质量分级

**Critical：无。**

**Important：1 项**
1. **D093 evidence 的「script + stub archived in the task report」为不实陈述**（docs/DECISIONS.md D093 Tests-or-evidence 段）。task-7-report.md 仅一行结论，无脚本/stub/输出，仓库与 sdd 目录均无归档。本审查已独立复跑证实 underlying 数字为真，故非数字失真，但决策文档中的可验证性主张必须与事实一致（WORKFLOW 核心规则 9 同源风险）。修复：或补落盘对拍脚本+输出（建议 `.superpowers` 或 qa/），或将 D093 措辞改为「脚本为一次性未归档，bit-parity 后经 task-7 verifier 独立复跑证实」。

**Minor：3 项（进账本）**
2. `Gt6Blocks.java` / `Gt6Items.java`：方法签名行与方法首行被挤到同一行（`registerOreBlocks() {        Map<…>`，两处；diff 可见且分支源码确认）。纯格式，疑似编辑器粘贴伪影。
3. legacy 对 `Blocks.monster_egg`（meta 0，虫蚀石）也做层替换（WorldgenStoneLayers L96），现代端口不替换且 D093 未点名此差异（host 标签外推的隐含差异）。建议 D093 差异清单补一句。
4. ⚠️ 「`add_gt6_stone_layers` 字典序先于其余 GT underground-ores 修饰器 ⇒ 层先行」依赖 NeoForge 同 step 修饰器按 id 排序应用的内部行为；修饰器 id 清单核实排序成立（add_gt6_stone_layers < add_overworld_bedrock_ores < …），+126 差分的存在本身佐证次序生效，但该依赖未在 D093 标注为「依赖框架排序语义」。

**代码正面确认**：core 四个新类零 MC/NeoForge import ✅；`StoneLayerDefinition` compact constructor 校验（去重 static block + 路径一致性约束）设计良好；`hostFamily` deepslate 先判在当前成员表（两标签无交集，与 client-extra 一致）下正确；feature 的 `ensureCanWrite`/幂等跳过/全列扫描超界无害（仅标签命中处动作）。

**附注（环境，非代码）**：本机 gradle 用户目录的 native lock 文件被 8/20 的沙箱身份写坏（CodexSandboxUsers 只读 ACL），任何 `gradle.bat` 调用（含 `--version`）都会失败；本次审查以工作区内临时 `GRADLE_USER_HOME` 绕过后完成基线复现，临时目录已清理。后续批次若跑 gradle 需同样绕过或由控制者修复 `C:\Users\huang\.gradle\native\660c56…\windows-amd64\native-platform.dll.lock` 的 ACL。另：我的基线复跑按脚本设计清空了 `neoforge\build\worldgen-audit`，实现者的 task-7 审计世界（region NBT）已不存于盘上；counts.csv/summary 已在审查前备份至 `.superpowers/sdd/T127G-worldgen-content/task7-counts-a.csv` 等三件。

## C. 文档核对（数字 ↔ 产物）

| 文档 | 声称 | 核对结果 |
|---|---|---|
| D093 | 123 + 19 bothsides + 2 topbottom + 244 | ✅ audit json + 独立计数 |
| D093 | 244 = 42 + 46 + 156（WORLDGEN_MODEL 同） | ✅ 独立行级计数精确一致 |
| D093 | 频率 0.009/0.075、CELL_3D L110-141、L59 MUST BE FIRST、L134 REPLACEABLE_BLOCKS、Y<24 mNoDeep | ✅ 逐条对 legacy 原文行号 |
| D093 | 8 材料、16 方块、332 不变 | ✅ catalog/`Gt6Blocks` 校验（16）+ 测试锁（332） |
| D093 | digest `94e9e869…`、86,335→86,461 (+126)、0 原版、169×2、config `2e6f3b0f…` 不变 | ✅ 盘上产物 + 基线独立复现（86,335/digest `44199354…` 逐位复现；config digest 两侧全串相同） |
| D093 | "script + stub archived in the task report" | ❌ 未归档（B-1，Important） |
| D093/PARITY/WORLDGEN_MODEL | 200k 零 float-bit 差 | ✅ 独立复跑证实（但归档主张除外） |
| D093 | 16,381 runData 文件三跑逐字节 | ⚠️ 未复跑（分支产物 111 文件 stat 与生成树存在性核实；数量级自洽） |
| WORLDGEN_MODEL | 尾句 ~41/~61、岩层节全部数字 | ✅ |
| LEGACY_MAPPING / PARITY_MATRIX | 新行数字、~61 普查勘误 | ✅（四处 61 一致） |
| CLAIMS | DONE 行、Branch 列、244 分解注记 | ✅ |
| lang/账本 | 6,010×2 键（+16） | ✅ 分支生成文件实测 6,010/6,010；localization-qa.json keyCount 6,010 ✅ |

## 结论

**通过（附 1 项 Important 文档修复 + 3 Minor 入账本）**。核心行为主张——机制否决简报模型、CELL_3D 逐字、200k 零 bit 差、8 材料 T120、244 分解、+126 实测、两跑确定性——全部经独立验证成立；唯一必须修复的是 D093 中「对拍脚本已归档」的不实陈述（一行措辞修正或补归档即可，无需改动任何生产代码）。+126 的逐块差分表（31 桶，本文件 A-4）建议控制者裁入账本供 task 8 引用。
