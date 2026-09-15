# Task 3 审查报告 — T127G W-A1 大矿脉主世界切片（verifier）

输入：task-3-brief.md / task-3-report.md / task-3-review-package.txt（BASE 0a62cf4 → 6d2e3e1，52 files, +1024/−45）。
独立核查源：`migration/generated/worldgen-audit.json`、legacy `Loader_Worldgen.java` / `WorldgenOresLarge.java` 原文、核心材料注册源码（Starter/GeneratedBulk/Chemistry/CoalFamily）、`neoforge/build/worldgen-audit-task3/report-{a,b}/summary.json`（本地留存的两跑产物）、`docs/DECISIONS.md` D088 全文、`docs/reports/WORLDGEN_T103_REPORT.zh_CN.md`、`qa/run-worldgen-audit.sh`、生成的 lang/en_us.json。

## A. 规格合规性

| # | 简报需求 | 结论 |
|---|---|---|
| 1 | 切片选取（优先材料就绪；缺失仲裁留痕；理由入报告） | ✅（切片数偏离见疑虑 1 裁定；24 条不迁留痕于 D088 Context + 报告仲裁段；audit JSON 逐条参数在案） |
| 2 | 按 T100–T103 模式迁移（catalog → 挂接 → 两跑确定性验证） | ✅ 三定义入既有 `starter_overworld` 目录；scanner 两跑 digest 逐字核实一致（见 C） |
| 3 | Y 重划非机械平移、依据记录 | ✅（裁定见疑虑 2；D088 Decision(2) 逐条依据表 + WORLDGEN_MODEL 表） |
| 4 | vanilla 同矿种移除-替换（T103 模式）；无对应纯新增 | ✅ `remove_vanilla_overworld_coal.json` 移除 ore_coal_upper/lower（同 `underground_ores` 步、T103 同型 biome modifier，StarterWorldgenResourcesTest 断言内容逐字段核对）；审计新增 `replacement_contains_vanilla_overworld_coal_ore` 硬零门禁 + 正反两例测试；lignite/bauxite vanilla 无对应，纯新增正确 |
| 5 | 材料缺失与 oil_shale 归属按 T127F 模式留痕 | ✅ D088 Context 记 24 条仲裁至 W-A2/W-A3；oil_shale 归属维持勘察 §8（岩层批 W-D），报告 Risks 复述 |
| 6 | catalog 单测 + scanner 两跑 + 冒烟按可达性 | ✅ 参数/四角色/选择覆盖三测试核对；两跑产物逐字段复核；图形冒烟如实标注未实机（沿 T127F 先例） |
| 7 | LEGACY_MAPPING / PARITY_MATRIX / DECISIONS + 世界生成行推进 | ✅ 三文档均更新，另加 WORLDGEN_MODEL（数字核对见 C） |
| 边界 | 只迁本切片；core 无 MC/NeoForge import；构建全绿 | ✅ diff 范围全部直接相关；四个 core 文件改动仅引 core/java 类型；测试计数断言与产物一致 |

### 四疑虑独立裁定

**疑虑 1 — 切片 3 条 < 建议 8–12：✅ 3 条确为材料现状上限。**
独立重建现代注册材料全集（38 个身份，与报告口径一致）：Starter 5（iron/copper/gold/tin/bronze）+ GeneratedBulk 20（含 silver/lead/palladium/iridium/neodymium/nickel/molybdenum/titanium 等）+ Chemistry 7（bauxite/ilmenite/rutile/KOH/NaOH/KAlO₂/NaAlO₂）+ CoalFamily 6（coal/coal_coke/lignite/lignite_coke/oil_shale/asphalt）。对 audit JSON 主世界类 27 条（41 总 − 4 条 T103 已迁 − 9 异维度 − 1 custom 模板，独立点算吻合）逐一比对四角色材料：
- 全就绪仅 3 条：lignite（Lignite×3+Coal）、coal（Coal×3+Lignite）、bauxite（OREMATS.Bauxite×3+Ilmenite，D081 落地）。
- 其余 24 条每条至少缺一材料，抽查反例坐实：monazite 有 Nd 但缺 Bastnasite/Monazite；galena 有 Ag/Pb 但缺 OREMATS.Galena；platinum 有 Pd/Ir 但缺 Cooperite/Sperrylite；titanium 有 TiO₂(=rutile)/Ilmenite 但缺 Zircon；**nickel 有 Ni 但缺 OREMATS.Garnierite**/Cobaltite/Pentlandite；tetrahedrite 有 Cu 但缺 Tetrahedrite/Stibnite；其余宝石/OREMATS 条目整组缺失。
结论：实现者的穷尽主张成立，「材料已就绪优先」与「8–12 建议」在现状下必然冲突，按前者执行且披露，是正确的裁量；扩大切片确须先办 W-A2/W-A3 材料批。

**疑虑 2 — Y 重划 [0,96)/[0,48)/[0,64)：✅ 非机械平移，属合理重划。**
legacy 三条 Y 逐字核对（Loader_Worldgen.java L886/L887/L890，结合 WorldgenOresLarge.java L59 构造序 name/default/indicator/MinY/MaxY/Weight/Density/Size/top/bottom/between/spread）：lignite (50,130,160,8,32)、coal (50,80,80,6,32)、bauxite (50,90,80,4,24)——与实现值逐字段一致（权重/密度/尺寸 verbatim）。机械平移（海平面 62→63 一致偏移）应得 [51,131)/[51,81)/[51,91)，实际取值完全不同；三条带 base 全部归 0（深板岩界之上）、顶序保持 legacy 130>90>80 → 96>64>48，且与 T103 cassiterite（legacy [40,90] → [-8,64)）的相对浅序一致（base 0 > −8，coal 顶 48 < cassiterite 64，均保序）。宽度扩张比 1.2–1.6× 与 cassiterite 的 1.44× 同量级、无统一公式——主观性存在但 D055 逐矿脉重划约定本就无公式可引，依据已按简报要求记入 D088 Decision(2)。裁定：合理。附带语义自洽证据：bottom/spread 触底 base−1 生成深板岩尾巴，与实测 48 deepslate lignite / 966 deepslate coal 吻合。legacy 钳制（MinY≥0、MaxY≥MinY+5）不保留改 fail-fast，D088 Legacy behavior 如实记载。

**疑虑 3 — bauxite ORE_FORMS 附带 +4 矿石方块/+4 物品：✅ 结构性必需。**
矿脉 top/bottom/between 角色放置 Bauxite、spread 放置 Ilmenite 的**真实矿石方块**；矿石方块由材料 ORE_FORMS 派生（Gt6Blocks 派生注册，14→18 门禁），无 ORE_FORMS 则矿脉无法落块，只能退回 T103 金属代理——恰是本批要消除的过渡形态。crushed/crushed_tiny 物品是 ORE_FORMS 门控形态目录的既有系统性耦合（D087 同型，coal/lignite 已先例），非本批新造机制，空转物品已在 D088(e) 披露。与 Task 1 疑虑 1 同性质，属「满足验收所严格必需的最小支撑」，可接受。

**疑虑 4 — 权重池 +320 改变既有四矿脉频率（copper 本窗口 0 选中）：✅ 可接受的行为变化，系向 legacy 语义收敛。**
- 先例核对：T103 报告第 74–77 行明载 gold-0（legacy weight 5 稀有，纯目录测试证明可选）——本批 copper-0（weight 80/695 ≈ 11.5%，25 身份 0 选中概率 ≈4.6%，且 scanner 产物证实 tin 46,727→18,460、iron 系 15,432→17,800 同步重排）为同性质窗口效应。
- 语义核对：legacy ORE_OVERWORLD 本就是单池加权唯一选中（D088 Context「单池竞争」），36+ 条同池；T103 的 4 条孤池才是过渡态。加池是恢复 legacy 竞争结构，不是对既有内容的破坏性改写。
- DECISIONS 依据：D088 Decision(1) 明载三条「join the existing starter_overworld catalog」+ Behavior preserved 段「同池竞争（legacy ORE_OVERWORLD 单池加权唯一选中语义）」；PARITY 行同步。**裁定无需独立决策条目**，但见 B-Minor-1 的措辞批注。

**另核对：**
- scanner 数字 vs 产物：**逐字段核实一致**（详情见 C）。
- deepslate lang key 缺失：**报告声明属实**。`en_us.json` 实测：deepslate_copper/gold/iron/tin_ore 四键在（T103 形态），gt6modern deepslate_coal/lignite/oil_shale（Task 1 起）与本批 deepslate_bauxite/ilmenite 均缺——即该缺口确为 Task 1 起的生成器形态而非本批引入；本批保持一致未修。注意：这些深板岩方块自本批起首次自然可获得（可挖出未本地化名称），缺口由「休眠」变「玩家可见」，按实现者建议留终审甄别（记入 B-Minor-3）。

## B. 代码质量

**分级：无 Critical、无 Important；3 项 Minor（进账本，不阻塞）。**

质量正面：`starterVein` 重构为 `legacyVein` 的四同材特例，零重复；provenance 注释带 legacy 行号可复核；审计门禁（vanilla coal 硬零 + 8 新方块跟踪）先行于实跑且测试正反两例齐备；全部计数门禁（18/231/2573/5204/5203）与产物交叉锁定；测试语义抽查（七定义固定种子全选中、四角色分配、ORE_FORMS 期望翻转）均测得其所。

1. **[Minor] 报告风险 2「已由 D088 记录批注」措辞过强**：D088 Decision(1)/Behavior preserved 记录了「加入同池、单池竞争语义」，但无一句明说「既有四矿脉的选择频率因此改变」。事实未失真（语义已覆盖），建议后续批次在同类权重池变更时于 DECISIONS 显式写明频率影响。
2. **[Minor] bauxite 越过 recce 批次标签入切片**：audit JSON 中 bauxite 条目 `batch: "W-A3"`（lignite/coal 为 W-A1），实现者按简报「材料已就绪优先」将其提前迁入。简报为约束源、recce batch 字段为规划元数据，裁量合法且已披露；仅提示控制者：W-A3 批开工时应知 bauxite 矿脉已消化，避免重复记账。
3. **[Minor] 深板岩矿石 lang key 缺口转为玩家可见**（见 A 另核对）：Task 1 既有形态 + 本批一致性维持，实现者已如实披露并建议后续 datagen 批统一补齐——同意延后，留终审甄别；建议账本单列以免遗失。

⚠️ 无（scanner 产物本地留存可查，无需标注不可核实项；`gradle test build` 未由 verifier 重跑，按边界抽查测试语义与产物一致性代替）。

## C. 文档核对（数字 ↔ 产物）

| 声明（文档/报告） | 核对源 | 结果 |
|---|---|---|
| 权重/密度/尺寸 lignite 160/8/32、coal 80/6/32、bauxite 80/4/24 | legacy L886/L887/L890 原文 | ✅ 逐字一致 |
| 四角色 Lignite×3+Coal / Coal×3+Lignite / Bauxite×3+Ilmenite | 同上 | ✅ 顺序（top/bottom/between/spread）与构造序 L59 核对一致 |
| 主世界类 27 条 = 41 总 − 4 (T103) − 9 (异维度) − 1 (custom)；3/27 就绪 | audit JSON 点算 + 材料源码比对 | ✅（A 疑虑 1） |
| 两跑 digest `2119f4ac…`、status=passed | `worldgen-audit-task3/report-{a,b}/summary.json` | ✅ 两跑 deterministic_digest 完全一致且等于声明值，均 passed，invariant_violations 为空 |
| 74,208 GT6 矿块 | report-a block_totals 求和：25682+48+5635+966+5103+514+4237+13563+18460 | ✅ 精确等于 74,208 |
| 25 矿脉身份 bauxite×3/coal×1/iron×6/lignite×10/tin×5 | report-a veins 分组 | ✅ 逐项一致（copper 0 身份 ↔ copper 方块 0，自洽） |
| 分块数 lignite 25,682+48、coal 5,635+966、bauxite 5,103、ilmenite 514、tin 18,460 vs T103 46,727 | block_totals | ✅ 全部一致 |
| vanilla coal/metal/noise-vein 全 0 | block_totals minecraft:* 11 项 | ✅ 全 0（且有 WorldgenAuditPolicy 硬门禁背书） |
| configuration digest 与 T103 相同（2e6f3b0f…） | report-a summary + `qa/run-worldgen-audit.sh` L170–174：config digest 仅哈希运行参数文本（mode/seed/chunks/catalog id/grid spacing），不含目录内容 | ✅ 机制证实，同参数同值合理；deterministic digest 变化仅源于观测内容，声明正确 |
| 矿石方块 14→18、形态物品 225→231、自掉 2573、state 5196→5204（+240 material-form）、lang 5197→5203 | 生成资源与 4 个测试断言交叉核对（18=(4+3+2)×2；lang +6 = 2 方块键 + 4 物品键，en/zh 各 +6；state +8 = 4 方块物品 + 4 crushed 物品） | ✅ 内部闭环 |
| PARITY「7 of 41」（24 W-A2/W-A3 + 9 异维度 + 1 模板） | audit JSON 41 总 + 3 本批 | ✅ 7+24+9+1=41 |
| LEGACY_MAPPING 新行 L886/L887/L890 分类与数值 | diff + legacy 原文 | ✅ |
| D088「WorldgenOresLarge.java L59–L62 构造序与钳制不保留」 | legacy 原文 L59–L66（MinY≥0 / MaxY≥MinY+5 钳制） | ✅ 行号与语义准确 |
| 报告「deepslate lang key 缺失是 Task 1 既有形态（deepslate_coal_ore 同缺）」 | en_us.json 实测 | ✅ 属实（T103 四金属 deepslate 键在，Task 1 起煤系全缺，本批一致） |

**C 结论：未发现事实性数字错误。** D088 / LEGACY_MAPPING / PARITY_MATRIX / WORLDGEN_MODEL / 报告表格的全部可核对数字与产物一致；唯一措辞级问题是 B-Minor-1。

## 总裁定

**PASS（无 Critical / 无 Important；3 Minor 进账本）。** 四项特别裁量疑虑全部裁定为合规：3 条确为材料上限、Y 重划合理且非机械平移、ORE_FORMS 激活结构性必需、权重池变化系 legacy 语义收敛且有 T103 先例与 D088 记录。scanner 数字首次实现产物级逐字段闭环（74,208/25 身份/全 0 门禁均与留存的两跑 summary 一致）。
