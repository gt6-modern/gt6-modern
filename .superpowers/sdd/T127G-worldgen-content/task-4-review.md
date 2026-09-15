# Task 4 验证报告 — T127G W-A2/W-A3 材料批 + 24 条余额矿脉迁移 + deepslate lang 修复

审查者：verifier（三重核对，基线 6d2e3e1 → 2d260cb，审查包 1,499 文件 / +32,645−228）。
方法：审查包全量阅读 + 独立抽查（legacy `Loader_Worldgen.java`/`MT.java` 原文、T120 material-catalog normalizedDefinition、生成 lang/coverage 产物实测计数、audit JSON 求和复算）。未重跑 scanner/datagen/gradle（报告证据链完整，符合 verifier 边界；个别数字标注 ⚠️）。

## A. 规格合规性

### 简报 7 项

| # | 需求 | 结论 | 依据 |
|---|---|---|---|
| 1 | 材料批（T120 身份逐字、最小集、组分/热量/工厂链标签、无组分 SIMPLE） | ✅ | `LargeVeinMaterials` 71 条（实测 values() 计数=71），全部为 24 条矿脉四角色并集 + Th；身份/组分/颜色/热量对 T120 catalog 逐字（见特别核 2）；无 ORE_PROCESSING，符合 D081/D087 先例 |
| 2 | 矿脉迁移 24 条 + Y 重划依据（浅序保持+深板岩界，参照 D088） | ✅ | 31/31 主世界类全迁；24 条 Y/权重/密度/尺寸/四角色对 legacy L888–L916 逐字独立核对（见特别核 3）；Y 规则落 D089 + WORLDGEN_MODEL 全表 |
| 3 | vanilla 同矿种移除-替换 | ✅ | diamond 4 / lapis 2 / redstone 2 特征移除（modifier JSON 与测试锁定）；emerald 有意保留并记录理由（绿柱石族 ≠ 原版绿宝石矿种），测试断言无 emerald 移除 modifier |
| 4 | deepslate lang 全量补齐 + localization QA 门禁 | ✅ | 实测 en=zh=5,739 键、键集相等、deepslate ore 键=88 族全覆盖（含 Task 1/3 遗留 coal/lignite/oil_shale/bauxite/ilmenite）；coverage canonical=translated=5,739、missing/extra=0 |
| 5 | W-A3 防重复记账（bauxite 只计一次） | ✅ | PARITY_MATRIX 31/41 注记「bauxite counted once, in W-A1」；LEGACY_MAPPING bauxite 留在 D088 行、新行只列 24 条；实测 4+3+24=31，31+9+1=41 自洽 |
| 6 | 测试五类 | ✅ | 材料单测（71+抽查锁）、矿脉 31 行逐行参数+四角色锁定表+48×48 全选、scanner 两跑 digest 一致（证据型）、lang QA 双绿、生成器 extraTags 发射+拒绝断言 |
| 7 | 文档更新（D0xx 续号 + WORLDGEN_MODEL） | ✅ | D089 新增；LEGACY_MAPPING/PARITY_MATRIX/LOCALIZATION/WORLDGEN_MODEL 四处更新，数字与产物实测一致（唯一例外见 B-Important-2 是代码注释而非决策文档） |

边界：core 新文件无 MC/NeoForge import（仅 java.util + core 类型）✅；构建全绿为报告声明（未复跑，证据链在报告 Validation 节）。

### 七项特别核

1. **reviewed-batch schema `extraTags` 扩展** ✅
   - schema 定义：`MaterialDef` 新增可选 `extraTags` 字段，解析 `material.has("extraTags") ? … : Set.of()`（ReviewedContentGenerator.java L5133–5135 区域）——**旧批次无该字段零影响**（默认空集，校验 `containsAll(∅)` 平凡通过）。
   - 生成器处理：白名单 `ALLOWED_EXTRA_TAGS = {ORE_FORMS, ORE_PROCESSING}`，且与必选金属三联不相交（`Collections.disjoint` 校验）；发射时 `Stream.concat(tags, extraTags).sorted()` 确定性输出。
   - 测试锁定：发射断言 `GeneratedBulkMaterials.java` 中 `MaterialTags.ORE_FORMS` 恰出现 7 次（7 金属锁）；拒绝路径测试（MOLTEN 作为 extraTag → "Invalid extra tags"）。**缺口**：disjoint 分支（extraTags 与 tags 重复）无专门测试（B-Minor-2）。
   - batch-001 JSON diff 实测 7 条 `extraTags: ["ORE_FORMS"]`（Ir/Pb/Mo/Nd/Ni/Pd/Ag），与生成产物一一对应。
2. **材料身份抽查（8/71，含钍与 rutile）** ✅ 全部逐字吻合
   - Apatite（MT L1298）：Ca5/PO4₃/Cl1、RGBA 120,180,250,255、无 heat→1000/3000、MORTAR ✅
   - Rutile（MT L1086，ChemistryMaterials）：Ti1/O2、heat(Ti.melting+100, Ti.boiling)=2041/3560、110,80,120 ✅（ORE_FORMS 新增有 L911 依据注释）
   - Thorium（MT L480 actinide 原文核验）：Th 90/142、2115/5061、色 0,30,0、METAL+INGOT_FORMS，家庭内唯一 ELEMENT ✅
   - Galena（L3717）：Pb3/Ag3/S2、100,60,100、oredustdcmp→DECOMPOSABLE ✅
   - Barite（L3722）：Ba1/S1/O4、heat(1853) 单参→1853/3706 ✅
   - Peridot（L1435）：SiO2₂/Fe1/Mg2、alpha 127 ✅
   - Pyrolusite（L1090）：Mn1/O2、808/2334、MAGNETIC_PASSIVE ✅
   - Stibnite（L3712）：Sb2/S3、heat(823)→823/1646 ✅
   - 抽查经 T120 catalog `normalizedDefinition`（1497 identities 实测在档）与 legacy `MT.java` 行号双重比对。
3. **Y 重划规则化（g(minY) 阶梯 + ×1.6 宽度）** ✅ 规则应用 24/24 一致
   - 独立复算全部 24 条：g 阶梯 + ceil(1.6×带宽) + 顶 96 封顶与代码/测试/WORLDGEN_MODEL 三方一致（如 apatite [40,60]→[-8,24)、quartz [40,80]→[-8,56)、tetrahedrite [70,120]→[24,96)（104 触顶封 96）、diamond [5,20]→[-60,-36)、monazite [20,40]→[-40,-8)、manganese [20,30]→[-40,-24)）。
   - legacy 原文 Y 值独立核对：L888–L916 全部 24 条 MinY/MaxY/Weight/Density/Size 与迁移注释**逐字一致**（audit JSON `numbers` 字段同时交叉验证）。
   - 九条 [10,40] 共带 [-48,0)：asbestos/sapphire/sapphire2/garnet/pitchblende/peridot/titanium/nickel/redstone 恰为 9 条，legacy 确实同带重叠 →「共带保持」论证成立；iron 保留 [-32,16) 为 T103 既有锚点，先验不一致**有据**（两处差异均在 D089 显式披露）。g() 阶梯本身是归纳裁量，已按简报要求落盘 D089 供后续引用/修订。
4. **scanner 数字** ⚠️（证据采信，未独立复算）
   - 52,822 矿块 / 两跑 digest `f4121483…` 一致 / 25 落点 13 身份 / vanilla 煤/金属/宝石/原始矿块全零：来自报告与 D089 evidence 节，本沙箱无法经济复跑专服；门禁代码路径已核（`VANILLA_OVERWORLD_GEM_ORES` 6 方块硬零 + `replacement_contains_vanilla_overworld_gem_ore` violation + 测试断言），13 身份列表与 31 目录、低权重未命中（5–30 权重）的性质自洽（与 D088 gold-0/T103 先例同性质，且纯目录测试证明 31 条全可选）。
   - digest 基线变更 2119f4ac→f4121483 已作为 D089(f) intentional difference 诚实披露；配置 digest 2e6f3b0f 不变的声明与 D088 记录衔接一致。
5. **lang 5,203→5,739** ✅
   - 实测 en=zh=5,739、键集逐键相等；差值算术自洽：+536 = 新 deepslate 块键 84（88−4 旧手写）+ 新 material-form 条目 452（231→683，且 452=71 新材料×6 形态+Th ingot/nugget 2+7 金属×3+rutile×3 复算吻合）。
   - deepslate 覆盖：88 族全有 en/zh 键（含 Task 1/3 遗留五族）；抽查值正确（Deepslate Thorium Ore/深层钍矿石、Deepslate Lignite Ore/深层褐煤矿石、深层红石矿石）。stone 变体键亦 88 族（第 89 个 `form_ore` 为既有 catalog 模板键，基线 6d2e3e1 已存在，非本批问题）。
   - coverage zh_cn.json：canonical=translated=5,739，missing/extra 均空（实测）。
6. **W-A3 防重复记账** ✅ — 见简报项 5；audit JSON 实测 41 largeVeins（31 Overworld + 10 其余含 adamantium/naquadah/trinium 等），batch 标注 W-A1/W-A2/W-A3/DONE-T103 清晰无重复。
7. **MT.P/MT.p 大小写碰撞修复** ⚠️（前提证实，修复本身不可仓内验证）
   - 碰撞前提在 legacy 原文证实：`MT.p = Proton`（MT.java L534）与 `MT.P = phosphor`（L571）确实共存，CONVENTIONS §8.1 场景真实。
   - 「脚本已改 ordinal 字典」的 pwsh 脚本为会话内临时产物，**未入库**（qa/ 仅有 run-worldgen-audit.sh；实现者自评改进建议里自己也提议「正式落盘 run-worldgen-audit.ps1」）。修复正确性方向无误，但无可复核载体——建议随账本记 Minor 并推动脚本落盘。

## B. 代码质量分级

- **Important-1（报告事实数字失真）**：task-4-report.md「Behavior preserved」节声明「总权重池 615→1,535」。实测（audit JSON 31 条 Overworld 权重求和 + legacy 原文交叉验证）：批前 7 条池 = 160+80+80+5+170+120+80 = **695**，本批 +940，批后 = **1,635**。615/1,535 两个数字均错且差值不一致（无一致的可排除子集解释）。该数字用于后续富集度/频率调平参考，会误导下游 → 按 WORKFLOW 规则 9 同类标准定级 Important。仅出现在报告，未污染 D089/PARITY_MATRIX/WORLDGEN_MODEL（已核）。
- **Important-2（代码注释事实数字失真）**：`core/.../worldgen/audit/WorldgenAuditPolicy.java` L52 注释「the vein batches now derive **87** families」——实际派生 **88** 族 × 2 = 176 块（同文件测试 `WorldgenAuditPolicyTest` 断言 176；Gt6Blocks 门禁 176；D089 记 88 families）。87 与 176/2 自相矛盾，会误导后续维护者。
- **Minor-1（注释不准确）**：`tools/migration/.../ReviewedContentGenerator.java` `ALLOWED_EXTRA_TAGS` javadoc 写「worldgen veins placing Ag/Pb/Nd/**Th**/Pd/Ir/Mo/Ni as ore blocks」——Th（钍）**未**经 extraTags 授予（本批刻意入手写 family，batch-001 无钍，报告偏离节有说明），列表应为 7 金属去 Th。
- **Minor-2（测试缺口）**：extraTags 校验的 disjoint 分支（extraTags 与必选 tags 相交即拒绝）无专门测试；现有拒绝测试只覆盖白名单分支。建议补一条（如 extraTags 含 "METAL"）。
- **Minor-3 / ⚠️**：pwsh 审计脚本（含 ordinal 字典修复）未入库，不可复核（见 A-特别核 7）；建议控制者采纳实现者自己的建议将其落盘 qa/。
- 正面：core 边界干净；派生式 `GT6_REPLACEMENT_ORES`（消灭手写清单漂移）与派生式 deepslate 命名（消灭手写 bootstrap）是本批最好的两处工程决策；测试从「id 列表」升级为「31 行逐行参数+四角色」锁定强度显著提升；batch-001 schema 扩展向后兼容实现正确且有发射计数锁。

无 Critical。

## C. 文档核对（文档数字 ↔ 产物实测）

| 文档 | 数字 | 实测 | 结论 |
|---|---|---|---|
| D089 | 71 identities / 88 families / 176 blocks | 71 / 88 / 176（注册表与测试门禁复算） | ✅ |
| D089 evidence | lang 5,739 双语、15,413 文件树、5,735 declarations、2,731 self-drop、683 form items | 5,739=5,739 键集相等；生成树文件数实测 15,413；其余与测试断言一致（declarations 5,204→5,735=+531=452 form items+79 deepslate BlockItems 复算吻合） | ✅ |
| D089 | digest f4121483…、52,822 块、25/13 窗口 | 未复算（专服两跑），证据链完整 | ⚠️ 采信 |
| PARITY_MATRIX | 31 of 41、bauxite 计一次、9 异维度+1 custom | 4+3+24=31；41-31=10（9 异维度+1 custom 模板）自洽 | ✅ |
| LEGACY_MAPPING 新行 | L888–L916 24 条、四矿种 vanilla 特征枚举 | legacy 原文逐行核对一致；1.21.1 特征名 4/2/2 与 modifier JSON 一致 | ✅ |
| WORLDGEN_MODEL 新表 | 24 条 Y 重划全表 | 与代码/测试逐行一致（A-特别核 3） | ✅ |
| LOCALIZATION 新节 | 5,739、deepslate 补齐、78 新材料术语 | 5,739 实测；术语表 diff 计数 78 条（7 金属+钍+64 族名 ≈ 71+7，与「78 newly visible materials」口径=71 family+7 bulk 吻合） | ✅ |
| 实现者报告 | 「总权重池 615→1,535」 | 实际 **695→1,635** | ❌ Important-1 |
| WorldgenAuditPolicy 注释 | 「87 families」 | 实际 88 | ❌ Important-2 |

## 结论

整体质量高：24 条矿脉迁移与 71 材料身份经独立逐字核对全部成立，schema 扩展管线向后兼容且有锁定，lang/coverage/记账数字全部实测吻合。**发现 2 项 Important（均为数字失真类，修复成本极低）+ 3 项 Minor + 2 项 ⚠️（scanner 数字与 pwsh 脚本不可本仓复算）**。建议进入一轮定向 fixer：改正报告权重池数字（695→1,635）与 WorldgenAuditPolicy.java:52 的 87→88；Minor 可延后进账本由终审甄别。
