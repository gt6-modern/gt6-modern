# Task 10 Review — W-G/H 树木植物原木 + 河流沼泽海洋装饰（verifier 独立复核）

- Verifier: 独立验证者（未参与实现）
- 分支: `agent/dsh-glm/t127g-w-gh`（696b21b 认领 + 717d48a 实现），diff base `origin/main`
- 日期: 2026-08-24
- **结论: APPROVED_WITH_FOLLOWUPS**（无 must-fix；2 项 should-fix follow-up + 若干 note）

## A. 规格合规性（简报逐条）

| 简报需求 | 独立核实 | 结果 |
|---|---|---|
| 22 条 Overworld 注册（树 9/原木 4/植物 3/水域 6），无 Nether/TC 花 | Loader_Worldgen.java L576-581/L603-606/L607-615/L630-633 实读：注册名与 (amount, probability) 参数逐字吻合（log.dry 1,8 / rotten 1,3 / mossy 1,8 / frozen 1,8；rubber 1,5 … rainbowood 1,4 … bluespruce 1,32；sticks 2,2；glowtus 16,2；bush 1,4）；OverworldTrees.java 枚举逐项对应 | ✅ |
| 旧源逐文件实读 | 抽查 WorldgenTreeHazel.java（canGenerate BIOMES_HAZEL + grow meta 4）、BlockTreeSaplingAB L208-227（hazel 定高 4、dy 层积滤环）、BlockTreeSaplingCD L72-92（bluespruce i²+j²<k²*0.2 圆锥 + podzol 裙 i²+j²≤30）——与现代 TreeShapePlanner/测试逐一对应（hazel 定高 4、dy4 方形/dy3 r2 |ij|<4/dy1 r3 |ij|<9、cinnamon min6 rollSpan5 = legacy aY+6+nextInt(av-5)；bluespruce 96 格裙测试断言） | ✅（抽查通过；全 9 树未逐格复核，见裁定 d） |
| BushesGT.MAP 实读 | CS.java L1581-1590：clean-install 默认仅 `put(ST.make(Items.string...))` 一条（其余 override 在 mod 加载器里）——报告声明正确 | ✅ |
| core 零 net.minecraft/neoforged | `grep -rn "net\.minecraft\|net\.neoforged" core/src/main/java` 零命中 | ✅ |
| gradle test build 全绿（直连 gradle.bat） | 独立复跑 `BUILD SUCCESSFUL in 42s`（含全部 count-lock 测试：2,960 self-drops / 6,130 item states / 6,141 lang keys / 34 decor 块） | ✅ |
| 审计两跑 digest 一致 + 差分闭合 | 见下节 C，逐位复现 | ✅ |
| datagen 双跑零写 | 生成产物在 diff 内、verify 门禁在 build 内通过；实现者报告 written: 0（未独立重跑 runData，构建 verify 门禁佐证） | ✅（间接） |
| 五文档更新 | DECISIONS D097（唯一编号，D096→D097 连续）、LEGACY_MAPPING +2 行、PARITY_MATRIX +1 行、WORLDGEN_MODEL task 10 节、CLAIMS DONE 717d48a | ✅ |
| en+zh 本地化 | en_us.json 实测 6,141 keys（= 锁测试值） | ✅ |
| 分支纪律 | 696b21b（认领）+717d48a 均在分支；6440397→696b21b 仅 CLAIMS.md 单文件（豁免合规）；85b520b @main 仅 CLAIMS.md 单文件（豁免合规，AGENTS 0fbb6c7 规则之后）；未开 PR、未动 Task 11 | ✅ |

## B. 发现清单

### Critical
无。

### Important
无。

### Minor / Follow-up

1. **[should-fix, follow-up] 审计窗口群系覆盖缺口（实现者已披露）**：固定窗口（seed 602214076000, chunks 64-76, 169 区块）实测只含 river/forest/plains/savanna 群系——我的独立复跑 28 个新增桶全部落在这些群系，sea_water/swamp.dirtywater/peat/黑砂/深海塔/丛林与山地树种/glowtus/frozen 原木在窗口内 **0 放置**，digest 对它们只证明「缺席确定性」。**裁定：不阻塞合并**——本批 digest 门禁语义（两跑逐位一致 + 差分精确闭合）已满足，且缺席是窗口属性而非代码缺陷；但这是持续扩大的证据缺口（水域/植被批天然残缺），应开 follow-up：qa 脚本支持第二多群系窗口（海洋/沼泽/丛林/雪原各若干区块）并补跑一次 digest 基线，供后续批引用。采编实现者同条建议。
2. **[note] 表面岩石 digest 变化未量化归因**：surface-rocks digest `3c424165…`（我复跑两跑一致，与报告相同）、计数 57；基线值无档可引（task-9 只记结论未归档）。机制归因（装饰占据表面 → sky-ray 接触面移动）可信，但建议 follow-up 归档各任务 surface-rocks digest 基线，避免下批再次「无档可对」。
3. **[note] 树形无逐格 golden 对拍**：九树形状 ~300 行手工移植，测试为结构锁（最小高度/计数/不变式）而非逐格对拍。**裁定：可接受**——legacy 1.7.10 无法在现代沙箱直接运行对拍；本 verifier 抽查 hazel/bluespruce/cinnamon 三树逐环核对 legacy 原文，形状语义一致（见 A 表）。逐格复核留给终审或后续 GameTest 验收门。
4. **[note] D097(i)/(j) 顺序标注字母跳号**（i 与 j 出现顺序颠倒）与 pylon/black_sand/turf 在 local_modifications 的 id 序与 legacy 注册序不同——差异已在 D097 如实记录且三者群系门互斥，接受。

## C. 文档核对（强制节）——实测数字证据

| 声称 | 实测 | 结果 |
|---|---|---|
| 审计 digest `970d9167d8f82cd5660cd2b99ba6c5a0ce185d70e2d71d4fb6fad2c2bd37afe3`（两跑逐位一致） | 独立复跑 qa/run-worldgen-audit.ps1（pwsh, seed 602214076000, chunks 64-76, gt6_replacement）：两跑摘要均为 `970d9167d8f82cd5660cd2b99ba6c5a0ce185d70e2d71d4fb6fad2c2bd37afe3`，"两次逐块摘要完全一致：是" | ✅ 复现 |
| 差分 +103,819 / −0 = 459,961 | 用我复跑的 replacement-a/counts.csv 对归档 task9-fix-counts-a.csv 逐桶计算：28 个桶全为新增、Σ+ = 103,819、Σ− = 0、新总量 459,961 = 基线 356,142 + 103,819；与实现者 task10-counts-diff.csv 的 28 行 delta 逐行数值相同 | ✅ 复现 |
| 矿石 352,806 / 泉体 3,336 逐位不变 | summary.zh_CN.md：352806 / 3336；基线桶中矿石/泉桶 delta 全 0 | ✅ |
| 装饰组成 riverwater 103,093 / sticks 263 / bush 61 / maple_log 10 / maple_leaves 297 等 | 逐桶求和：riverwater 86,935+7,014+5,444+3,667+33+… = 103,093；sticks 25+3+6+169+31+1+28 = 263；bush 5+51+5 = 61；maple_log 1+5+4 = 10；maple_leaves 210+87 = 297 | ✅ |
| 表面岩石 digest `3c424165…` 两跑一致 | 复跑 summary：`3c4241652f7e…65b`，57 块，两次一致 | ✅（基线无档，见 note 2） |
| 简报「16 砂变体」勘误 → 3 变体 | **裁定：批准 D097(a)**。BlockSands.java L34-L36 实读：构造器 `super(..., 3, ...)` 选项数 3，仅 3 个 LH.add（Black/Basaltic/Granitic Black Sand）——简报文字错误，源码权威。OverworldBlackSand.SAND_VARIANTS 3 项 + 勘误锁测试正确 | ✅ 勘误成立 |
| 基线复用（task-9 fix 归档 CSV 而非开工重跑） | **裁定：接受**。6440397→696b21b diff 仅 CLAIMS.md 1 文件（零代码改动），分支基与 task-9 合并后 main 代码状态一致；且矿石/泉体 352,806/3,336 逐位一致独立佐证基线有效性。流程偏离已如实披露；建议下批简报把「开工基线重跑」改为硬性前置脚本步骤 | ✅ |
| 34 tracked 装饰块 / 31 decor + 3 water LiquidBlock / 9+9+9 configured/placed/modifier / 17 biome tags | diff 文件树实测：configured 9 / placed 9 / modifier 9（水域+植被 6 组 + black_sand/deep_ocean_pylon/turf 3）/ tags 17；count-lock 测试在 build 中通过（31+3） | ✅ |
| modifier 步位与 id 序（ocean<river<swamp @lakes；black_sand<deep_ocean_pylons<turf @local_modifications；ground_log<gt6_tree<surface_plant @vegetal） | 逐 JSON 实读 step 与文件名字典序：全部吻合 | ✅ |
| lang keys 6,141 | en_us.json 实测 6,141（python json len） | ✅ |
| D097 编号唯一 | grep 唯一，D096→D097 连续 | ✅ |
| BushesGT.MAP 默认 string | CS.java L1590 实读（见 A 表） | ✅ |

## 结论

**APPROVED_WITH_FOLLOWUPS**。全部关键数字独立复现（digest 逐位、差分闭合精确、文档计数实测吻合）；四项披露疑虑裁定：(a) 审计窗口缺口 = follow-up 不阻塞；(b) 3 砂勘误批准；(c) 基线复用接受；(d) 树形结构锁可接受。建议控制者按 CONVENTIONS §6 流程开 PR 并合并，Follow-up 账本记 F-1（多群系第二审计窗口）与 F-2（surface-rocks digest 基线归档）。
