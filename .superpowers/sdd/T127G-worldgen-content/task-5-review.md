# Task 5 审查报告 — W-C 基岩矿 Overworld 批（f026179，合并后 D091）

审查者输入：brief + report + review-package（b4be8f8→f026179，269 files）。独立核对源：legacy `WorldgenOresBedrock.java` / `Loader_Worldgen.java` L718-782 / `MT.java` / `OreDictMaterial.java` 原文；`migration/generated/worldgen-audit.json` 机器计数；task-4 与 task-5 scanner `counts.csv` 逐块差分；当前工作区 D091 重编号后的文档与源码。

## A. 规格合规性

### 简报 7 项

| # | 需求 | 结论 | 依据 |
|---|---|---|---|
| 1 | 先核实基岩矿生成机制，机制不同则适配层单独设计 | ✅ | 独立读 `WorldgenOresBedrock.java` 全文证实：与大矿脉不同调度族（每 chunk 独立 `nextInt(mProbability)==0`，L141-142；无权重竞争/无 3-chunk 网格/biome 只影响指示物）。适配层确为单独的新 Feature 族（`Gt6BedrockOreFeature`），core 语义沿 T100 边界（`git grep net.minecraft|net.neoforged -- core/src/main` 零命中，独立验证） |
| 2 | 材料核对（T120 逐字、最小集）或仲裁留痕 | ✅ | 33 条中 21 条用已有材料（LargeVein/Chemistry/Coal/Starter，与 D091「21 primaries already exist」一致），12 缺失按 T120 逐字补齐；抽 4 个对 MT.java 原文逐字核对全部一致（见特别核 3）；无未留痕的后续域大票材料 |
| 3 | 迁移 + scanner 两跑 + 新 digest 记录 | ✅（证据归因有误，见 Important-1） | catalog+feature 双跑 digest `bcd81405…` 逐字节一致、`summary.json` 在仓（`neoforge/build/worldgen-audit/report/summary.json`：exact_digest_match=true, 169 chunks, 53,021 GT6 blocks）；但「+199 = 恰好一个 deposit」的归因错误，实为两个 deposit |
| 4 | 基岩语义：1.21.1 宿主规则明确记录，不得机械平移 legacy Y | ✅ | 锚定 `minBuildHeight`(-64)（legacy Y=0 语义保真不保数字）；深板岩宿主规则记于 D091(c) 与 WORLDGEN_MODEL；未机械平移（muffin 用 floorY+yOffset 相对锚定）——但 trail 段有例外，见 Important-2 |
| 5 | 测试：catalog 锁定 + scanner 两跑 + 确定性 | ✅ | `OverworldBedrockOresTest`（33 条序/参数/花对锁 + 200 万 chunk 扫描 + planner 脚本化断言）、`BedrockOreMaterialsTest` 均在 diff 中实存；scanner 双跑产物在仓 |
| 6 | 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（续号）+ WORLDGEN_MODEL | ✅ | 四文档均有对应新段/新行（审查时 D090→D091，见 C） |
| 7 | CLAIMS.md 状态更新 | ✅ | W-C 行进度注记已更新（含余额清单） |

边界约束：Overworld-only ✅（placement scope 测试锁 Nether 不命中）；core 无 MC/NeoForge import ✅（独立 grep 零命中）；「完成后 push」按分派指令由控制者统一 push——report 已如实披露 ⚠️ 可接受。

### 六项特别核

1. **per-chunk roll 语义** ✅（公式逐字一致）：legacy L141-142 `aRandom.nextInt(mProbability) != 0 → return F`，即 zero-draw 胜出；现代 `BedrockOreCatalog.roll` 对每个 enabled+scope 匹配的定义 `nextInt(probabilityPerChunk)==0` 胜出、按注册序消费同一 RNG、多定义可同 chunk 命中——与 legacy 每个 WorldgenObject 依注册序用同一 `aRandom` 独立掷骰的语义一致；不匹配/禁用定义不消费掷骰也一致。33 条概率参数与 L725-757 逐字核对全对（含 128000 钻石、L743 重名 Arsenopyrite 怪癖、L736/737 gold 双条）。muffin footprint planner（L181 起）**除 trail Y 锚定外逐掷保真**：地板 6×6 `nextInt(6)` case0/1,2、强制中心 `6+nextInt(4)`（X 先 Z 后的消费序一致）、tD1/tD2 带宽 `{5,4,2,1,0,2,5}/{11,12,14,15,16,14,11}` 逐字、muffin 1/6+2/6、trail `5+nextInt(3)` 条、起点 `5+nextInt(6)`、`nextInt(7)` 四向游走、`<=0||>=15` 出界放置并终止、`nextInt(3)!=0` 放置——全部与 legacy 原文一致。例外见 Important-2。
2. **33/34 口径漂移** ✅ 裁定实现者正确：legacy 原文 L725-757 恰为 **33 条无条件 GEN_FLOOR**；L772 HEX 条件条（`MD.HEX.mLoaded` 作为 aDefault 实参传入）；L775 为 custom-slot 模板（`F`，非站点）。audit JSON 机器计数 35 条 GEN_FLOOR = 33+HEX+模板，与实现者报告一致。勘察「34」= 33 无条件 + 1 HEX 的口径漂移，简报数字应以 33 为准——实现者以 audit JSON 为切片权威的处理正确且已留痕。
3. **+12 材料身份** ✅：抽 Wolframite（MT.java L3726: Mg1/WO3 4/O1, RGBA 55,50,35）、Niter（L1293: KNO3 1/NaNO3 1, 255,200,200, heat(607)）、Cassiterite（L3701: Sn1/O2, 220,220,220, `heat(3*Sn.mMeltingPoint/2)`）、Hematite（L1094: Fe2/O3, 145,90,90, `heat(2*Fe.mMeltingPoint/3)`）——成分/颜色/热学逐字一致。热学求值独立验证：`heat(x)` 单参即沸点 2x（OreDictMaterial.java L906-913 原文）；Fe 熔点 1811（MT.java L414）、Sn 505（L439）；整数除法 3622/3=1207、1515/2=757，沸点 2414/1514 全对。
4. **ps1 审计脚本死锁修复** ✅ 合理：diff 证实改为 `Start-ThreadJob` 异步跑 gradle + 轮询 `summary.json`/`failure.txt`（360s 上限）+ finally 中 RCON `stop`（原生 TcpClient 实现，与 bash lane 对齐）后回收 gradle 退出码；修复已记入 D091 证据段。该改动超简报字面但是需求 3「scanner 两跑」的必要前置（task 3/4 均靠手动停服绕过），属 WORKFLOW 允许的「满足验收标准的最小支撑改动」且已披露——判定合理，非越界。
5. **scanner 弱证据** ✅（且证据比报告更好）：core 200 万 chunk 固定种子扫描测试真实存在（`OverworldBedrockOresTest.everyDefinitionIsReachableUnderAFixedSeedSweep`，2,000,000 chunk、断言 33 条全命中，含 1/128,000 钻石），证明全部条目可选。另：我对 task-4/task-5 两次 scanner `counts.csv` 做了逐块差分——**+199 = deepslate_bauxite_ore +103 与 deepslate_powellite_ore +96，两个独立 deposit**（task-4 基线两者在 -64 带均为 0，种子相同、大矿脉特征不变，增量只能来自基岩矿 feature）。窗口实际覆盖了 **2 个** deposit 而非报告所称 1 个，弱证据问题比披露的更轻。⚠️ 未复跑 gradle 测试（沙箱拒绝 gradle wrapper 锁文件访问）；以上以 diff + 在仓产物为证。
6. **深板岩不强制换石差异** ✅ 基本完整 / Minor 补强：D091(c) 明确记录「legacy 先把 muffin 体积替换为深板岩再撒矿；现代依赖天然深板岩宿主不强制换石」；WORLDGEN_MODEL 同口径。但「现代静默跳过的具体条件」（宿主非 stone/deepslate 时 `OreBlockResolver` 返回空 → 该位置无矿）只在 report 风险 2 里说明，D091 正文未点名。legacy 强换 vs 现代静默跳过的行为差已披露，判定披露成立；建议小勘误（见 Minor-3）。

## B. 代码质量分级

- **Important-1（文档事实错误，须修）**：D091 证据段与 task-5-report 均称「53,021（+199）……即固定种子下恰好一个 deposit 落窗 / one deterministic winning deposit」。机器差分证明是 **两个** deposit（bauxite 1/2000 +103、powellite 1/14000 +96，均在 -64..-32 带、均在 task-4 基线为 0）。期望值计算（169×Σ1/N≈0.85）本身无误，观察到 2 与 Poisson(0.85) 相容；错的是「one」这一事实断言。按 WORKFLOW 规则 9（文档数字失真 = Important）。修复：D091 该句一行勘误（「two winning deposits: bauxite +103, powellite +96」）。
- **Important-2（core 语义模型潜在错误，须修或须在延后落地前修）**：`BedrockOrePlacementPlanner`（当前工作区 L106-128）的向上蠕虫 trail 用 **绝对 Y** `for (int y = BAND_MIN.length; y < seaLevel; y++)` 即 Y 7..seaLevel-1；legacy 语义是「muffin 顶（floor+7）到水面」。地板/muffin 块都正确用 floorY 锚定（floorY+yOffset），trail 块却未加 floorY——锚定在 -64 时 trail 应从 -57 起而非 7 起，muffin 顶与 trail 底之间出现 64 格断裂。当前无行为影响（适配器只放置 `ORE` 位，SMALL_ORE 全被过滤），但 planner 被文档定位为「roll-for-roll 完整可审计、为延后族保留语义」，小矿族落地批次会直接消费这些错误坐标，且现有测试只断言 trail 存在 `localZ==5`、不校验 Y，检不出。修复：trail 循环改为 `floorY + BAND_MIN.length` 起步（或统一记录相对 y 再由 feature 加 floorY），并补 Y 断言。
- **Minor-1**：report 自评「材料核对 22/34 已存在」计数失真——实际 21 条目用已有材料（D091 自己的「21 primaries already exist」是对的），report 的分子分母都不对。会话本地文档，不阻塞；随 Important-1 勘误一并修正。
- **Minor-2**：requires-bedrock 门语义收窄未留痕：legacy L185 接受 `oreBedrock`/`oreSmallBedrock`/bedrock（同 chunk 兄弟基岩矿先命中后中心已是 oreBedrock 也放行）；现代门只认 `Blocks.BEDROCK`。因地板族延后未放置，当前行为等价；基岩矿方块落地时需扩展门。建议在 D091(4) 延后清单处补一句注记。
- **Minor-3**：D091(c) 建议补「宿主非 stone/deepslate 时 resolver 返回空 → 静默跳过该位置」的具体条件（现只在 report 风险 2），使 (c) 与「静默跳过 vs legacy 强换」的差异对后续批次自足可查。
- **观察（非发现）**：单 deposit 实测 ORE 块 103/96，低于 840×1/6≈140 的期望——与实现者风险 2 自陈的「非宿主方块静默跳过」一致方向，无需动作；Feature `place` 返回值语义（有 ORE 实际放置才 true）与 legacy（generateVein 成功即 T）略异，仅影响 vanilla 放置统计，可忽略。

分级汇总：无 Critical；Important 2（一文档勘误 + 一 core planner 修复）；Minor 3 进账本。整体实现质量高：机制保真度经原文逐行核对成立，测试锁面广，偏离全部显式披露且理由成立。

## C. 文档核对

- **D091（原 D090）↔ 产物**：33 条目数 ↔ `OverworldBedrockOres` catalog 33 ✅ ↔ audit JSON GEN_FLOOR 无条件 33 ✅ ↔ legacy 原文 L725-757 ✅；12 材料 ✅；ripple 数字 200/2755/755/5819/5823/121/121 与 diff 中各测试断言逐一相符 ✅；scanner digest `bcd81405…`/config digest `2e6f3b0f…`/169 chunks/53,021 与在仓 `summary.json` 相符 ✅。唯一失真即 Important-1 的「one deposit」。
- **重编号抽查（c613c66，D090→D091）**：`git grep D090 -- core neoforge migration qa docs` 仅剩 DECISIONS.md:1176 的 W-F2a clay-pit D090（合法属主，编号冲突由合并提交与 f1d520f 的 numbering rule 处理）；基岩矿相关 D091 引用覆盖 CLAIMS/LEGACY_MAPPING/PARITY_MATRIX(×3)/WORLDGEN_MODEL(×4)/DECISIONS 及全部 core/neoforge 源码与测试注释（含 `BedrockOreMaterials`、`Gt6BedrockOreFeature` 等 23 处）——**无遗漏、无误改** ✅。task-5-review-package（历史 diff）中保留 D090 字样属预期，非缺陷。
- **LEGACY_MAPPING 新行**：行号引用（L141-142/L181-230/L725-757/L772/L775/L758-770）全部对 legacy 原文核实无误 ✅；「12 new primaries, T120-locked」✅。
- **PARITY_MATRIX**：bedrock ores 新行数字（33/12/77 small-ore/35 vanilla-style 余额）与账本口径一致 ✅；ore veins 行 176→200 更新 ✅。
- **WORLDGEN_MODEL**：新节数字与机制描述与原文核对一致 ✅；「the other 21 already existed」与 D091 一致（report 的 22 是笔误，见 Minor-1）。

## 结论

**通过（需修复后合入终态）**：规格合规 A 全绿；B 有 2 条 Important（D091「one deposit」勘误、planner trail Y 锚定修复——后者当前不可观测但属 core 语义模型缺陷，建议进修复循环一并处理，量级均为小改）+ 3 条 Minor 进账本。33/34 口径裁定实现者正确；ps1 越界改动判定合理；scanner 证据经独立差分后比实现者声称的更强（2 deposit 命中而非 1）。
