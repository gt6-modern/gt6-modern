# Task 3 报告 — 大矿脉主世界余额迁移 W-A1 批（T127G task 3）

实现者报告；含 AGENTS.md 完成报告八段 + WORKFLOW 自评四段（强制）。

### Task
`T127G — worldgen-content task 3（W-A1 大矿脉主世界切片）`

## 切片选取与理由（简报需求 1）

审计口径（Task 2 勘误后）：大矿脉固定余额 36 = 主世界类 27 + 异维度 9（不含 1 条 custom 模板）。
切片规则按简报执行：**优先四角色材料全部已入现代目录的条目；材料缺失的仲裁留痕不迁**。
对 27 条逐条与现代材料目录（Starter/GeneratedBulk/Chemistry/CoalFamily，共 38 个注册身份）比对后，
恰好 3 条全部就绪：

| 矿脉 | legacy 行 | 四角色（top/bottom/between/spread） | 现代材料 |
|---|---|---|---|
| ore.large.lignite | L886 | Lignite, Lignite, Lignite, Coal | D087 煤系（含矿石方块） |
| ore.large.coal | L887 | Coal, Coal, Coal, Lignite | D087 煤系（含矿石方块） |
| ore.large.bauxite | L890 | OREMATS.Bauxite x3, OREMATS.Ilmenite | D081 化学批（bauxite/ilmenite，材料已注册但无 ORE_FORMS） |

其余 24 条主世界类条目均引用宝石材料（W-A2 批）或 `MT.OREMATS.*` 复合矿物（W-A3 批），
与勘察报告批次划分一致，按 D079/D086 先例整体仲裁延后（见「Intentional differences/仲裁留痕」与 D088 Context）。
**偏离披露：切片为 3 条而非建议的 8–12 条** ——「材料已就绪」优先规则与 8–12 建议冲突时按前者执行；
扩大切片须先做 W-A2/W-A3 材料批（勘察建议「材料批先行」），越权代办会违反 scope discipline。

### Changed

- core
  - `material/ChemistryMaterials.java`：BAUXITE/ILMENITE 增 `ORE_FORMS` 标签（D088，legacy 矿物有矿石方块）+ 公开 `BAUXITE_ID`/`ILMENITE_ID`。
  - `material/CoalFamilyMaterials.java`：公开 `COAL_ID`/`LIGNITE_ID`。
  - `worldgen/StarterOverworldOreVeins.java`：新增 starter/lignite、starter/coal、starter/bauxite 三定义（真实 legacy 四角色，非金属代理），带 L886/L887/L890 逐字 provenance 注释。
  - `worldgen/audit/WorldgenAuditPolicy.java`：新集 `VANILLA_OVERWORLD_COAL_ORES`（coal_ore/deepslate_coal_ore，replacement 模式硬零门禁）+ `GT6_REPLACEMENT_ORES` 增 8 个煤系/bauxite/ilmenite 矿石方块并纳入 digest 跟踪。
- neoforge
  - `registration/Gt6Blocks.java`：矿石方块计数门禁 14→18（派生自材料注册，无手写注册）。
  - 新资源 `neoforge/biome_modifier/remove_vanilla_overworld_coal.json`：移除 `minecraft:ore_coal_upper`/`ore_coal_lower`（1.21.1 实存，已从 client jar 数据核验：upper Y136..top count 30 / lower Y0..192 buried count 20），与 T103 八金属 feature 移除同一 `underground_ores` 步、同批生效。
  - datagen 重跑：4 个新矿石方块全套资源（blockstate/model/item model/loot/c:ores、c:crushed_ores、c:tiny_crushed_ores 标签）+ 4 个新 form 物品（bauxite/ilmenite crushed/crushed_tiny），lang 5197→5203。
- migration：`generateReviewedContent` 重跑（localization-qa / reviewed-content-manifest / community-translation-reconciliation 随 38 材料 × 12 forms 目录派生更新）。
- 测试：`StarterOverworldOreVeinsTest`（7 定义参数锁定 + 四角色分配锁定 + 固定种子 32×32 区域七定义全选中）、`ChemistryMaterialsTest`（ORE_FORMS 期望翻转）、`WorldgenAuditPolicyTest`（新煤门禁正反两例）、`Gt6BlocksTest`（18/2573）、`Gt6ItemsTest`/`StarterRegistrationPlanTest`/`MaterialFormTagResolverTest`（231）、`Gt6ItemStateAuditTest`（5204/240）、`GeneratedStarterResourcesTest`（5203）、`StarterWorldgenResourcesTest`（煤移除 modifier 断言）。

### Legacy references

- `gregtech/loaders/b/Loader_Worldgen.java` L886/L887/L890（三条注册逐字核对：MinY/MaxY/Weight/Density/Size + 四角色）。
- `gregapi/worldgen/WorldgenOresLarge.java` L59–L62（构造序与 Min/Max 钳制语义；钳制不保留——现代范围非法即 fail-fast）。
- `migration/generated/worldgen-audit.json`（27 条主世界类余额逐条比对，机器可读）。
- vanilla 1.21.1 client jar `data/minecraft/worldgen/placed_feature/ore_coal_{upper,lower}.json`（feature 存在性与放置参数核验）。

### Behavior preserved

- 权重/密度/尺寸逐字：lignite 160/8/32、coal 80/6/32、bauxite 80/4/24；与既有 4 矿脉同池竞争（legacy ORE_OVERWORLD 单池加权唯一选中语义）。
- 四角色真实材料分配（top/bottom/between/spread 对应 legacy 构造第 9–12 参），bottom/spread 触底 base−1 语义保留（实跑出现 48 个 deepslate lignite、966 个 deepslate coal 即其证据）。
- 三区块网格、出生点 16 格排斥、biome-agnostic、仅主世界（ORE_OVERWORLD 对应；mod 维度列表成员属 PHASE_13）。
- 深板岩/石头宿主 fail-closed 解析（无 vanilla fallback）。

### Intentional differences（记入 D088）

1. **Y 重划**（浅层带，逐条依据）：
   | 矿脉 | legacy | 现代 | 依据 |
   |---|---|---|---|
   | lignite | [50,130] | [0,96) | legacy 浅层之最且顶入山体（130）；现代保持浅层之最，sea 63 之上仍入丘陵，高于 cassiterite 的 [-8,64) |
   | coal | [50,80] | [0,48) | legacy 顶 80 低于 lignite；现代同序 |
   | bauxite | [50,90] | [0,64) | 介于二者之间，顶序保持 |
   全部 base ≥0（深板岩界之上），非机械平移（1.7.10 海平面 62 与 1.21.1 的 63+深板岩层界差异在 D055 逐矿脉重划约定下处理）。
2. **vanilla 煤移除**：legacy 1.7.10 无法移除 vanilla feature（GT6 与 vanilla 矿共存）；现代沿 D055/D057 GT6-owned 替换政策，原子移除两个 vanilla 煤 feature 防双生成。lignite/bauxite 无 vanilla 对应，纯新增。
3. **指示岩延后**：三条 legacy `aIndicatorRocks=T`，仍按 T103 全量延后。
4. **ORE_FORMS 激活**：bauxite/ilmenite 提前获得矿石方块与 crushed/crushed_tiny 形态（其 reviewed 加工配方仍属后续批）；D081 的「processed-ore only」表述由 D088 更新。
5. 掉落仍为自掉（D087 政策），最终 crushed 掉落/Fortune 语义延后。

**仲裁留痕（24 条不迁）**：apatite/lapis/sapphire/sapphire2/garnet/diamond/beryllium/beryllium2（W-A2，宝石材料目录）；bauxite 外全部 OREMATS 引用条目（W-A3，复合矿物目录）；oil_shale 勘察疑虑 ③ 维持（主世界无专属大矿脉，归属岩层批 W-D）；异维度 9 条维持 W-A-DEFER-DIM。逐条参数已在 audit JSON，无需重复账本。

### Validation

- `:core:test` 全绿；全仓 `gradle test build` 全绿（neoforge 177 tests，含全部更新后计数断言）。
- datagen 两跑：第一跑 written 29，第二跑 `written: 0`（零写入）。
- 生成与验证两次独立 Gradle 调用（generateReviewedContent → test build）。
- **T102 scanner 两跑（pwsh 复刻 qa/run-worldgen-audit.sh 参数：gt6_replacement、seed 602214076000、chunks 64–76×64–76、Y −64..319、32 分桶、structures off、`-Dmax.bg.threads=1` 单线程 lane）**：
  - 两跑 deterministic digest 完全一致：`2119f4acb45ea36d83639a006f23775b9800d5c5f4cd65a81978d5660b92bd14`
  - 两跑 status=passed、74,208 GT6 矿石块、25 矿脉身份（bauxite×3/coal×1/iron×6/lignite×10/tin×5）逐字段一致。
  - 门禁：vanilla coal/metal/noise-vein raw 全 0；新增方块实测 lignite_ore 25,682 + deepslate 48、coal_ore 5,635 + deepslate 966、bauxite_ore 5,103、ilmenite_ore 514。
  - configuration digest 与 T103 相同（`2e6f3b0f…`，同 seed/catalog 参数）；deterministic digest 不同是目录内容变化所致，符合预期。
- 专服/客户端冒烟：审计即 headless 专服实跑（如上）；图形客户端/GameTest 未实机（沙箱限制，沿用 T127F 先例如实标注）。

### Documentation updated

- `docs/DECISIONS.md`：新 D088（含 Y 重划依据表、vanilla 煤移除、ORE_FORMS 激活、仲裁范围）。
- `docs/LEGACY_MAPPING.md`：新 W-A1 切片行（L886/L887/L890 分类）。
- `docs/PARITY_MATRIX.md`：世界生成行 4→7 of 41（24 条 W-A2/W-A3 仲裁、9 条异维度、1 模板）。
- `docs/topics/WORLDGEN_MODEL.md`：新「T127G W-A1 coal-family/bauxite slice」节。

### Risks / TODO

- bauxite/ilmenite 的 crushed/crushed_tiny 物品先于其加工配方落地（空转物品，D088(e) 披露）。
- 本窗口 copper/gold 未被选中（权重池变化后区域选矿重排，与 T103 gold-0 同性质；纯目录测试证明七定义均可在更大确定性区域选中）。富集度留实际游玩调平。
- deepslate coal/lignite/bauxite/ilmenite 方块的 lang key 缺失是 Task 1 起的生成器既有形态（deepslate_coal_ore 同缺），本批保持一致未修——建议后续批次统一补齐（Minor，留终审甄别）。
- oil_shale 矿石方块在纯主世界仍不可自然获得（勘察 §8 结论维持）。

### Next task
Task 4（按简报序列；内容以控制者分派为准）—— 不实现。

---

## WORKFLOW 自评四段（强制）

### 1. 合规清单（简报需求逐条）

| # | 需求 | 状态 |
|---|---|---|
| 1 | 切片选取（优先材料就绪；缺失仲裁留痕；理由入报告） | ✅（3 条全就绪即全部迁入；24 条留痕；切片数偏离 8–12 见偏离段） |
| 2 | 按 T100–T103 模式迁移（catalog→placed feature→确定性验证） | ✅（挂接既有 starter_overworld feature；scanner 两跑 digest 一致） |
| 3 | Y 范围重划非机械平移，依据记录 | ✅（D088 逐条依据表 + WORLDGEN_MODEL 表） |
| 4 | vanilla 同矿种移除-替换 | ✅（coal 两 feature 移除 + 审计硬零门禁；lignite/bauxite 纯新增） |
| 5 | 材料缺失与 oil_shale 归属按 T127F 模式留痕 | ✅（D088 Context + 报告仲裁段） |
| 6 | catalog 单测 + scanner 两跑 + 冒烟按可达性 | ✅（单测锁定；两跑一致；图形冒烟如实标注未实机） |
| 7 | LEGACY_MAPPING/PARITY_MATRIX/DECISIONS + 世界生成行推进 | ✅（另加 WORLDGEN_MODEL） |

### 2. 偏离与原因

- **切片 3 条而非建议 8–12 条**：材料就绪优先规则与建议量冲突；扩切片需代办 W-A2/W-A3 材料批，违反「实现仅限本任务」。
- **bauxite 入切片附带 ORE_FORMS 激活（+4 方块 +4 物品）**：矿脉四角色需要真实矿石方块，属「满足本任务验收所严格必需的最小支撑代码」；副作用（crushed 形态先行）已记 D088(e)。
- scanner 双跑以 pwsh 复刻 bash 脚本参数执行（沙箱无 WSL）；rcon 停服改为强制结束进程，仅影响 world 目录整洁度，不影响 summary/digest 有效性。

### 3. 已知风险点（最可能被挑战处）

1. **Y 重划取值的主观性**：[0,96)/[0,48)/[0,64) 依据「相对浅序保持 + 深板岩界之上」约定，无 legacy 数值公式可引；verifier 可能主张不同取值（如允许负 base 或不同宽度）。
2. **权重池变化的连锁影响**：+320 权重改变既有四矿脉的选择频率（本窗口 copper 0、tin 18460 vs T103 46727），虽是同池竞争的正确语义，但「既有内容分布被本批改变」可能被定性为需决策覆盖（已由 D088 记录批注）。
3. **crushed/crushed_tiny 空转物品**：bauxite/ilmenite 新形态无对应配方/获取链，或被视为超出最小支撑。

### 4. 改进建议（对简报/规范/流程）

- 简报「建议 8–12 条」与「材料就绪优先」在本仓库材料目录现状下必然冲突，建议后续简报直接给「材料就绪即全迁」或预先排材料批，避免实现者现场裁量。
- qa/run-worldgen-audit.sh 是 bash-only；本任务证明了参数可在 Windows pwsh 下复刻，建议提供 run-worldgen-audit.ps1 双平台版本（可由控制者采编为独立小任务）。
- 深板岩矿石 lang key 缺失（Task 1 起）建议在下一 datagen 批次统一勘误。
