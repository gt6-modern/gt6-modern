# Task 5 报告 — W-C 基岩矿批（GEN_FLOOR 34 条中的 Overworld 部分）

## 状态回传

- **状态：DONE_WITH_CONCERNS**（疑虑 3 条，见自评第 3 段）
- **提交：** `f026179`（269 files, +6,214/−50；不含会话本地 `.superpowers/`；控制者工作区在途的 CONVENTIONS.md「立即 push」修订未纳入本提交）`
- **一行统计：** 迁移 33/34 GEN_FLOOR 条（HEX 条件 1 条按边界延后）；材料增量 12；scanner 新 digest `bcd81405868af972324c3ac37e3e47f8746c05700ca51f2e6c6b0a0ceed77f43`（两跑逐字节一致，53,021 GT6 矿石方块，+199）。

## 切片核实（简报需求 1/2 前置）

以 `migration/generated/worldgen-audit.json` 的 `bedrockOres` 数组机器计数核实简报口径：

- `dims` 含 `GEN_FLOOR` 的条目共 **35** = 33 条无条件（L725–L757）+ `ore.bedrock.hexorium`（L772，`MD.HEX.mLoaded` 条件）+ custom-slot 模板（L775，`MT.NULL`）。勘察口径「GEN_FLOOR 34」当为 33 无条件 + HEX 条件；模板行不是站点。
- 其余 13 条（L758–L770）`dims` 仅 `GEN_NETHER`/`GEN_MARS`/`GEN_PLANETS`/`GEN_EREBUS`/`GEN_BETWEENLANDS`，无 Overworld 可达性 → 按简报边界延后。
- `GEN_FLOOR` 本身是 29 个列表的伪 token（`CS.java` L966），其成员含 `GEN_NETHER` 与 13 个 mod 维度列表——本批 placement scope 全部限定 Overworld，Nether/mod 隶属延后（D090）。
- **本批切片 = 33 条无条件 GEN_FLOOR。**

## Legacy 机制核实（简报需求 1）

`WorldgenOresBedrock` 与大矿脉是**不同调度族**：

- 每**区块**独立掷 `rnd(mProbability)==0`（L141-142），无权重竞争、无 3 区块网格、无 biome 过滤（biome 只影响指示花不生成于荒漠群系）；同区块多个定义可同时命中（`CAN_GENERATE_BEDROCK_ORE` 闩只挡随后的流体泉，不挡兄弟基岩矿）。
- `generateVein`（L181-230）固定形 deposit：区块中心 Y0 须已有基岩（L183-185 门）；地板 6×6（5..11）掷 1/6 大基岩矿 + 2/6 小基岩矿 + 1 个强制中心大矿（L187-194）；其上 1..6 层按 tD1/tD2 带宽（L198-199）铺「muffin」矿团（1/6 普通矿 + 2/6 小矿，Overworld 用深板岩填带 L196）；再向水面方向 5-7 条小矿蠕虫（4 向随机游走、1/3 跳过、出界终止，L213-225）。
- 与普通矿脉参数差异：仅 `probability`（1/N 每区块）+ primary 材料 + 指示花（FlowersA/B + 4 bit meta）；概率量级 128000（钻石）→ 2000（bauxite 等）。
- 1.21.1 表达：per-chunk Feature + 核心 1/N 掷骰模型；Y=0 基岩地板语义映射到 `minBuildHeight`（-64，1.21.1 基岩实际所在），**不机械平移 legacy Y**（简报需求 4）。

## Changed

**core**
- `material/BedrockOreMaterials.java`（新）：12 个缺失 primary（ferberite/wolframite/stolzite/huebnerite/arsenopyrite/`MT.V2O5`→vanadium_pentoxide/`MT.Fe2O3`→hematite/sphalerite/smithsonite/`MT.Niter`→niter/cassiterite/chalcopyrite），T120 锁定（成分/颜色/热学逐字，含三个可求值 heat 表达式：hematite `2*1811/3`→1207/2414、cassiterite `3*505/2`→757/1514、niter `607`→607/1214）。
- `worldgen/BedrockOreDefinition.java`（新）：probability/primary/indicatorRocks/语义化 `IndicatorFlower(palette A|B, meta 0-15)`/placement scope。
- `worldgen/BedrockOreCatalog.java`（新）：**保序**（legacy 注册序=掷骰序）+ per-chunk 掷骰循环。
- `worldgen/BedrockOrePlacementPlanner.java`（新）：逐掷复刻 deposit 形状，`BlockKind` 四枚举（FLOOR_LARGE/FLOOR_SMALL/ORE/SMALL_ORE）保留全部 legacy 方块种类语义。
- `worldgen/OverworldBedrockOres.java`（新）：`gt6modern:overworld_bedrock_ores` 33 条，概率/primary/花对逐字；L743 重名条目（symbol `ore.bedrock.stibnite`、primary Arsenopyrite）保留 legacy primary、以 `bedrock/arsenopyrite` 区分 id。
- `StarterMaterials` 注册 12 新材料（121 总数）。

**neoforge**
- `worldgen/Gt6BedrockOreFeature.java` + `Gt6BedrockOreFeatureConfiguration.java` + `Gt6BedrockOreCatalogs.java`（新）：per-chunk 种子（world seed/dimension/catalog/chunk 坐标混合哈希）、legacy requires-bedrock 门（区块中心 minBuildHeight）、只放置 `ORE` muffin 位（深板岩宿主，经现有 `OreBlockResolver`）。
- `Gt6Worldgen` 注册 `bedrock_ore` feature；JSON：configured/placed feature + `underground_ores` 步 biome modifier（**不移除任何原版特征**——原版无基岩层生态位）。
- 涟漪：`StarterMaterialTextureCatalog`（121 profiles，METALLIC 占位族）、`StarterTranslations`（12 个 zh_cn 材料名）、`Gt6Blocks`（200 门禁）；migration-tools 账本再生（lang keys 5,739→5,823）。

**qa**
- `run-worldgen-audit.ps1` 修复潜在死锁：原同步等 gradle 返回，但审计服写完 summary 不自停（task 3/4 是手动 rcon 停服绕过的，脚本本身从未端到端跑通）——改为异步轮询 summary + RCON `stop`（对齐 bash 版）后收 gradle 退出码。

## Legacy references

- `gregapi/worldgen/WorldgenOresBedrock.java`（全文逐行：L58 闩、L61-83 构造、L141-142 掷骰、L147-177 指示物、L181-230 generateVein）
- `gregtech/loaders/b/Loader_Worldgen.java` L725-L775（33 条迁移 + 13+HEX+模板延后）
- `gregapi/data/CS.java` L966（GEN_FLOOR 29 列表）
- `MT.java` L3727/L3726/L3731/L3728/L3715/L1065/L1094/L3711/L3757/L1293/L3701/L3714（12 材料，逐条注释于 `BedrockOreMaterials`）
- `OreDictMaterial.java` L906-913（heat() 语义）、L248（默认热学）

## Behavior preserved

- 33 条概率/primary/指示花对逐字；legacy 注册顺序（=运行时掷骰序）保序。
- 每 chunk 独立 1/N、多定义可同 chunk 命中、requires-bedrock 门、6×6 地板 + 强制中心块、tD1/tD2 muffin 带与掷骰比（1/6+2/6）、蠕虫 4 向游走/1/3 跳过/出界终止——全部在纯 core 逐掷复刻并有断言。
- 12 材料成分/颜色/热学（含整数除法求值的 heat 表达式）逐字。

## Intentional differences（详见 D090）

1. 锚定：legacy Y=0 → 现代 `minBuildHeight`(-64)（保语义不保数字，简报需求 4）。
2. 地板不可开采基岩矿方块、小矿族、指示花/岩石**延后**（机器域方块/抽取器语义、小矿模型、植物表面不存在）；当前只生成可开采的 muffin ORE 位 → deposit 比 legacy 小，直到延后族落地。
3. legacy 会先把 muffin 体积替换为深板岩再撒矿；现代依赖该深度天然深板岩宿主，不强制换石。
4. HEX 条件、custom-slot 模板、13 条纯异维度、GEN_FLOOR Nether 隶属延后（W-C 余额/PHASE_13）。
5. per-chunk 种子为现代构造（稳定混合哈希）；保持的不变量是固定种子确定性，不是 RNG 序列相等。
6. 12 新材料 METALLIC 占位族 + 自掉落（D081/D087/D083 政策）。

## Validation

- `gradle test build` 全绿（最终态复跑）。
- runData 三跑：第二/三次生成树逐字节一致（15,641 文件树 SHA-256 `6e6b095590b5aea1209731b0620b6213b9ccaf33730babfb7cc88f11efbe53a7`）。
- `generateReviewedContent` → `verifyReviewedContent` 两次独立调用（CONVENTIONS §4.7），账本再生后 verify 通过。
- scanner 两跑（`qa/run-worldgen-audit.ps1` 修复后首次端到端）：seed 602,214,076,000、chunks 64–76、单线程 lane；两跑 digest 完全一致 `bcd81405…`；configuration digest `2e6f3b0f…` 不变；53,021 GT6 矿石方块（52,822 → **+199**，与 169 chunk × Σ1/N≈0.005 → ~0.85 期望命中数一致，即固定种子下恰好一个 deposit 落窗）；bucket/vein-row 全等；原版矿石/噪声矿脉粗金属 0。
- 新测试：`BedrockOreMaterialsTest`（12 材料逐字锁）、`OverworldBedrockOresTest`（33 条序/参数/花对锁、Overworld-only、零掷全中/最大值全不中、200 万 chunk 固定种子全命中扫描、重复 id 拒绝、脚本化掷骰的 planner 形状断言与确定性）；neoforge 侧 `Gt6WorldgenTest`/`StarterWorldgenResourcesTest` 增 bedrock 断言；计数锁全面更新（200/2755/755/5819/5823/121/121）。

## Documentation updated

- `docs/DECISIONS.md`：**D090**（新增，含 scanner 证据与 qa 脚本修复记录）。
- `docs/LEGACY_MAPPING.md`：`WorldgenOresBedrock` 行（新增）。
- `docs/PARITY_MATRIX.md`：Worldgen/ore veins 行更新（200 方块）+ 新增 Worldgen/bedrock ores 行。
- `docs/topics/WORLDGEN_MODEL.md`：新增「T127G task 5 W-C bedrock-ore slice」节。
- `docs/COORDINATION/CLAIMS.md`：W-C 行进度注记。
- 主动未改：`HANDOFF.md`（仅控制者/收口批次更新）。

## WORKFLOW 自评四段（强制）

### 1. 合规清单（简报需求逐条）

1. ✅ 机制核实：audit JSON 机器切片（35 GEN_FLOOR = 33 无条件 + HEX + 模板；勘察「34」应为 33+HEX）+ `WorldgenOresBedrock` 全文逐行；适配层单独设计（新 Feature 族），core 语义沿 T100 边界（无 MC import）。
2. ✅ 材料核对：21/33 条目用已有材料（gold/copper 在 Starter，其余在 LargeVein/Chemistry/Coal；fix round 1 勘误：原误写 22/34）；12 缺失按 Task 4 模式 T120 逐字补齐；无仲裁留痕项（无后续域大票材料）。
3. ✅ 迁移：core catalog + neoforge 适配 + scanner 两跑 + 新 digest `bcd81405…` 记录（52,822→53,021，+199）。
4. ✅ 基岩语义：锚定 `minBuildHeight`、深板岩宿主规则在 D090 与 WORLDGEN_MODEL 明确记录，未机械平移 legacy Y。
5. ✅ 测试：catalog 锁定 + scanner 两跑 + runData 三跑零 diff + 全计数锁更新。
6. ✅ 文档：DECISIONS(D090)/LEGACY_MAPPING/PARITY_MATRIX/WORLDGEN_MODEL。
7. ✅ CLAIMS.md 状态注记更新。
8. ⚠️ 边界「完成后 push」：按分派指令**不 push**（控制者统一 push）。

### 2. 偏离与原因

- 简报口径「GEN_FLOOR 34 条」实测为 33 无条件 + 1 HEX 条件（+1 模板行非站点）；本批做 33，HEX 按简报边界条款延后——以 audit JSON 与 legacy 原文为准，非擅自缩切片。
- 顺手修复 `qa/run-worldgen-audit.ps1` 死锁（超出简报字面但为需求 3「scanner 两跑」的必要前提；task 3/4 均靠手动停服绕过、脚本从未端到端跑通）。修复已记入 D091 证据段（原 D090，控制者合并 c613c66 因撞号重编）。
- 「不可开采基岩矿方块 + 指示花」依赖机器域方块（recce 已注明复杂度中、属机器域）：本批以 `BlockKind` 语义建模但不放置（D091 deferral）——deposit 目前只有 muffin 可采部分。

### Fix round 1 勘误（2026-08-23，审查后）

- **Important-1 勘误**：原报告「+199 ≈ 恰好一个 deposit 落窗」的归因**错误**——verifier 对 task-4/task-5 两次 `counts.csv` 的逐块差分证明是**两个** deposit（bauxite 1/2000 +103、powellite 1/14000 +96，均在 −64..−32 带且基线为 0）；观察 2 与 Poisson(0.85) 相容。D091 证据段已改为「two winning deposits」并注明系审查轮更正。风险点 1 的「~1 个 deposit」表述同此更正（窗口证据实际比原报告声称的更强）。
- **Important-2 修复**：`BedrockOrePlacementPlanner` 向上蠕虫 trail 原以绝对 Y 7 起步（legacy L216 的字面读法，仅在其 Y=0 地板下成立），与 floorY 锚定的地板/muffin 之间留下 64 格断裂——现改为 `floorY + 7` 起步、直连 muffin 顶，并新增测试断言（首块恰在 floorY+7、全部 trail 块落在 [floorY+7, seaLevel)、legacy 绝对带 0..7 内无块）。当前适配器过滤 SMALL_ORE 故无行为影响；缺陷属前瞻性（小矿族落地批次会直接消费坐标），已消除。D091 证据段已附修正说明。
- **Minor-1 勘误**：自评合规清单第 2 条「22/34 已存在」计数失真——正确为 **21** 条目用已有材料（D091 原文「21 primaries already exist」是对的）。
- **Minor-2/3 顺手修**（控制者裁量空间内）：D091(c) 补「宿主非 stone/deepslate 时 resolver 返回空 → 静默跳过」的具体条件（含 103/96 vs ~140 期望的相容性注记）；D091(d) 补 requires-bedrock 门收窄注记（现只认 `minecraft:bedrock`，legacy L185 尚接受兄弟 oreBedrock/oreSmallBedrock——地板族落地时须扩门）。

### 3. 已知风险点（最可能被挑战）

1. **scanner 窗口 deposit 命中数少**（fix round 1 勘误：实为 **2** 个 deposit——bauxite +103 / powellite +96，见下勘误段；原「~1 个」归因错误）：33 条中 1/2000 级条目在 169 chunk 窗口内的期望命中数本就 ~0.85；纯 core 200 万 chunk 扫描已证全部可选，但「两跑窗口证据」对基岩矿族的覆盖强度仍弱于大矿脉族——verifier 可能要求扩大窗口（成本：每次 run ~20 分钟生成）。
2. **spelunking 语义差异 (c)**：不强制把 muffin 体积替换为深板岩，依赖天然宿主；若生成顺序上该深度有非替换方块（如深层岩浆 pockets），legacy 会强换而现代会静默跳过（resolver 返回空）——行为差异已披露但未实测极端地形。
3. **Feature 步序与 vanilla bedrock 顺序**：bedrock_ore 挂 `underground_ores` 步，requires-bedrock 门以区块中心 `minBuildHeight` 为准；若 vanilla 基岩在该步尚未就位（bedrock 通常在 noise 前期生成，应在），门会 false——scanner 证明至少该种子下正常，但跨种子/跨地形稳健性未单独验证。

### 4. 改进建议（对流程/规范）

- 简报数字口径（34/13/48）与 audit JSON 实测（33 无条件+HEX+模板）有 1-2 条漂移——建议控制者写简报前用 audit JSON 现场复核计数（勘察报告的「47 固定=46 无条件+1 HEX」同样有此漂移：模板行也被计入了）。
- `run-worldgen-audit.ps1` 从未端到端跑通即落盘（task 4 报告明示只做了「parser 语法检查 + 用既有 summary 验证比较逻辑」）——建议 WORKFLOW 增加「落盘 qa 脚本必须附一次端到端真实运行证据」的规则；本批已补上（首跑即暴露死锁）。
- 基岩矿族建议后续批补一个「扩窗专项审计」（如 20×20 chunk 或降低概率的 debug 配置）以获得多 deposit 覆盖证据。
