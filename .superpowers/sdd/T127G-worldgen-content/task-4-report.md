# Task 4 报告 — W-A2/W-A3 矿脉材料批 + 24 条余额主世界大矿脉迁移 + deepslate lang 补齐（T127G task 4）

实现者报告；含 AGENTS.md 完成报告八段 + WORKFLOW 自评四段（强制）。

### Task
`T127G — worldgen-content task 4（W-A2/W-A3 材料批合并执行 + 余额矿脉迁移 + lang 缺口修复）`

### Changed

- core
  - 新 `material/LargeVeinMaterials.java`：71 个矿脉角色材料（70 个 T120 目录身份：宝石/简单矿物/OREMATS 复合矿 + 元素钍 MT.Th），全部逐字锁定 T120 catalog（组分=setMcfg/uumMcfg 相对配比、颜色=工厂 RGBA 实参、热量=legacy heat() 语义：单参 2x、C.mBoilingPoint=4300、缺省 1000/3000），逐条 provenance 注释含 MT.java 行号与 normalizedDefinition。标签 = ORE_FORMS + DUST_FORMS + 逐字工厂链旗标（MORTAR_GRINDABLE/DECOMPOSABLE/MAGNETIC_PASSIVE）；**不给** ORE_PROCESSING（净化/离心形态仍属配方批次，D081/D087 先例）。
  - `material/ChemistryMaterials.java`：RUTILE（MT.TiO2）增 ORE_FORMS（钛矿脉 top/bottom 角色）。
  - `material/StarterMaterials.java`：注册新 family（38→109 身份）。
  - `worldgen/StarterOverworldOreVeins.java`：+24 条 legacyVein（L888–L916 权重/密度/尺寸逐字 + 真实四角色），Y 按 D089 规则重划；目录 7→31。
  - `worldgen/audit/WorldgenAuditPolicy.java`：GT6_REPLACEMENT_ORES 改为从核心材料注册表派生（88 族 × 2 = 176 块）；新增 VANILLA_OVERWORLD_GEM_ORES 硬零门禁（钻石/青金石/红石 6 方块）。
- migration
  - `tools/migration/.../ReviewedContentGenerator.java`：新可选 per-material `extraTags` 字段（白名单 {ORE_FORMS, ORE_PROCESSING}，与必选金属三联不相交，验证含拒绝路径测试）。
  - `migration/reviewed/batch-001-metals.json`：Ag/Pb/Nd/Pd/Ir/Mo/Ni 七金属 +`extraTags: ["ORE_FORMS"]`（钍不在 bulk 批，按新元素入 LargeVeinMaterials）。
  - 重跑 generateReviewedContent（datagen 后再跑一次并 verify 通过——两阶段生成顺序为既有管线要求）。
- neoforge
  - 新资源 `neoforge/biome_modifier/remove_vanilla_overworld_{diamond,lapis,redstone}.json`：移除 4+2+2 个 vanilla 放置特征（名称从 1.21.1 client jar 数据核验，Y 参数已读出）；**保留** vanilla emerald（绿柱石铍矿脉 ≠ 原版绿宝石矿种）。
  - `data/StarterTranslations.java`：deepslate 矿石方块名按 family 派生（en "Deepslate X Ore" / zh 「深层X矿石」），删除 4 条手写 bootstrap；EN 材料名改由 T120 catalog oreDictionaryName 解析；zh 精选术语表扩 78 条（标准矿物学命名，最终术语归 T127H 复审）。
  - `data/StarterMaterialTextureCatalog.java`：新 family 全部 METALLIC 占位形状（D081 占位政策）。
  - `registration/Gt6Blocks.java`：矿石方块门禁 18→176。
  - datagen 三跑：15,413 文件树 SHA-256 逐字节一致；lang 5,203→5,739（en/zh 双语对等，coverage 零 missing/extra）。
- 测试：新增 `LargeVeinMaterialsTest`（71 身份 + ORE_FORMS/DUST_FORMS/无 ORE_PROCESSING 门禁 + Diamond/Barite/Stibnite/Pyrolusite/Coltan/Monazite/蓝宝石抽查 + 钍元素锁定）；`StarterOverworldOreVeinsTest` 重写为 31 行逐行参数+四角色锁定表与 48×48 固定种子全选测试；`WorldgenAuditPolicyTest` 增宝石拒绝门禁 + 派生 176 块断言；`ChemistryMaterialsTest`/`StarterMaterialsTest` 更新；generator 测试增 extraTags 发射与拒绝断言；neoforge 计数测试全部更新（176/683/5,735/5,739/2,731/109）；`StarterWorldgenResourcesTest` 增三个新移除 modifier + emerald 非移除断言。

### Legacy references

- `gregtech/loaders/b/Loader_Worldgen.java` L888–L916（24 条注册逐字核对：MinY/MaxY/Weight/Density/Size + 四角色 + ORE_* 维度列表成员即 PHASE_13）。
- `gregapi/worldgen/WorldgenOresLarge.java` L59–L62（构造序；钳制语义不复现，现代范围非法即 fail-fast）。
- `migration/generated/material-catalog.json`（71 条身份 + 组件符号解析；**PowerShell 大小写陷阱实测**：MT.P（磷）与 MT.p（质子）在默认大小写不敏感字典下碰撞，脚本已改 ordinal 字典——CONVENTIONS §8.1 复现）。
- `migration/generated/worldgen-audit.json`（24 条参数与 brief/verifier 基线比对复核，一致）。
- vanilla 1.21.1 client jar `data/minecraft/worldgen/placed_feature/ore_{diamond*,lapis*,redstone*}.json`（特征存在性 + Y 放置核验）。

### Behavior preserved

- 权重/密度/尺寸逐字（如 tetrahedrite 150/4/24、apatite 60/3/16、diamond 40/2/16）；同池加权唯一选中语义不变（总权重池 695→1,635：批前 7 条 160+80+80+5+170+120+80=695，本批 24 条合计 +940；fix-1 勘误，原稿误写 615→1,535）。
- 四角色真实 legacy 材料分配（含 tetrahedrite between=已有 Cu、titanium spread=已有 Ilmenite、钛矿 top/bottom=已有 Rutile）。
- 材料身份/组分/颜色/热量全部 T120 逐字（含 Peridot 半透明 alpha 127、Diamond 4200/4300、Barite 单参 heat→3706）。
- 三区块网格、出生点 16 格排斥、biome-agnostic、仅主世界。
- 深板岩/石头宿主 fail-closed 解析（全部 176 块实测出现，redstone 矿脉整带位于 Y<0 故全部落深板岩变体——bottom/spread 触底语义证据）。

### Intentional differences（记入 D089）

1. **Y 重划**：规则化（base g(minY)：5→−60、10→−48、20→−40、30→−24、40→−8、50→0、70→24；宽 ceil(1.6×带宽)；顶 96 封顶）。九条 legacy [10,40] 矿脉共享 [-48,0) 一带（legacy 本就共带重叠；iron 保留 T103 的 [-32,16) 离群锚点）。
2. **vanilla 钻石/青金石/红石移除**（8 特征原子移除，D055/D057/D088 政策）；legacy 无法移除 vanilla 特征。vanilla emerald 保留。
3. 指示岩延后（24 条全部 aIndicatorRocks=T）。
4. ORE_FORMS 激活涟漪：79 材料（71+7+Rutile）提前获得矿石方块与 crushed/crushed_tiny/dust 形态，先于其 reviewed 加工配方（D088(e) 政策）。
5. 新材料用 METALLIC 占位形状集（legacy SET_DIAMOND/SET_LAPIS/SET_FINE 等未移植，D081 占位政策）。
6. GT6_REPLACEMENT_ORES 由注册表派生 → 审计 digest 基线从 2119f4ac… 变为 f4121483…（配置 digest 2e6f3b0f… 不变）。

**W-A3 防重复记账（简报需求 5）**：bauxite（L890）已在 W-A1 迁移，本批不重复迁移/计数；PARITY_MATRIX 记 31/41 时注明 bauxite 计入 W-A1 一次。全部 24 条余额材料就绪，**无仲裁延后条目**（Task 3 的 24 条 W-A2/W-A3 仲裁全部销案；异维度 9 条 + custom 模板维持延后）。

### Validation

- 全仓 `gradle test build` 全绿（core 220+、migration-tools、neoforge 177 tests，全部更新后计数断言）。
- 生成与验证两次独立 Gradle 调用；datagen 三跑 15,413 文件树 SHA-256 一致（`3e6ee313…`）；`generateReviewedContent` datagen 后重跑并 `verifyReviewedContent` 通过。
- `:neoforge:validateLocales` 绿；lang 5,739/5,739 双语对等、coverage 零缺失；deepslate key 全量补齐（176 族全有名，含 Task 1/3 遗留 coal/lignite/oil_shale/bauxite/ilmenite）。
- **T102 scanner 两跑**（pwsh 复刻 qa/run-worldgen-audit.sh 参数：gt6_replacement、seed 602214076000、chunks 64–76×64–76、Y −64..319、32 分桶、structures off、`-Dmax.bg.threads=1`）：
  - 两跑 deterministic digest 完全一致：`f4121483be68ef713d7f4948c01a00d12bedf58e317eed0adb2f1f8acc2d5b07`；configuration digest `2e6f3b0f…`（与 D088 相同）。
  - 两跑 status=passed、逐 bucket 行与逐 vein 行完全相等；52,822 个 GT6 矿石块；窗口内 25 个矿脉落点、13 个身份（apatite/asbestos/coal/copper/garnet/gold/iron/lignite/peridot/redstone/tetrahedrite/tin/titanium）；全部 vanilla 追踪方块（煤/金属/宝石/原始矿块）实测为 0。
  - 性能：gen ≈19s、scan ≈0.45s、max chunk ≈1.7s（门限内）。
  - rcon 停服以强制结束进程替代（Task 3 先例，仅影响 world 目录整洁）。
- 图形客户端/GameTest 未实机（沙箱限制，T127F/T127G 先例如实标注）。

### Documentation updated

- `docs/DECISIONS.md`：新 D089。
- `docs/LEGACY_MAPPING.md`：新 W-A2/W-A3 余额行（L888–L916 分类）。
- `docs/PARITY_MATRIX.md`：世界生成行 7→31 of 41（含 bauxite 不重复计数注记）。
- `docs/topics/WORLDGEN_MODEL.md`：新「T127G task 4 W-A2/W-A3 balance」节（24 条 Y 重划全表）。
- `docs/topics/LOCALIZATION.md`：新「T127G task 4」节（5,739 键、deepslate 补齐、术语 T127H 待复审）。

### Risks / TODO

- 79 个材料的 crushed/crushed_tiny/dust 物品先于加工配方落地（空转物品，D089(d) 披露）。
- 权重池 695→1,635（fix-1 勘误）改变既有矿脉频率；本窗口 13/31 身份可见（低权重 5–30 的矿脉在 169 区块窗口未命中，与 T103 gold-0 同性质；纯目录测试证明 31 条均可选中）。富集度留实际游玩调平。
- zh_cn 78 条新材料术语为标准矿物学命名，最终措辞归 T127H 复审（T127B 政策）。
- graphite/diamond 矿脉本窗口 0 块（未命中）；deepslate 全带为负 Y 的矿脉（如 redstone）只产出深板岩变体，语义正确但视觉上无石头变体。
- oil_shale 矿石方块主世界仍不可自然获得（勘察 §8 结论维持，归属 W-D）。

### Next task
Task 5（按简报序列；内容以控制者分派为准）—— 不实现。

---

## WORKFLOW 自评四段（强制）

### 1. 合规清单（简报需求逐条）

| # | 需求 | 状态 |
|---|---|---|
| 1 | 材料批（T120 身份逐字、最小集、组分/热量/工厂链标签、无组分 SIMPLE） | ✅（71 新材料含钍元素；无组分材料 Material.simple；最小集=24 条矿脉四角色并集） |
| 2 | 矿脉迁移 24 条（catalog/feature/scanner 两跑）+ Y 重划依据 | ✅（31/31 主世界类全迁；规则化重划入 D089 + WORLDGEN_MODEL 全表；scanner 两跑 digest 一致） |
| 3 | vanilla 同矿种移除-替换 | ✅（diamond 4 特征/lapis 2/redstone 2；emerald 有意保留并记录） |
| 4 | lang key 修复（所有已注册矿石方块 deepslate en/zh）+ QA 门禁 | ✅（派生式全量补齐；validateLocales + coverage 双绿） |
| 5 | W-A3 防重复记账（bauxite 不重复） | ✅（PARITY_MATRIX/LEGACY_MAPPING/本报告三处注记） |
| 6 | 测试（材料单测/矿脉参数锁定/scanner 两跑/lang QA/生成器确定性） | ✅（全部新增或更新；数字全部实测） |
| 7 | 文档更新（D0xx 续号 + WORLDGEN_MODEL） | ✅（D089 + 四份文档） |
| 8 | `gradle test build` 全绿提交 | ✅ |

### 2. 偏离与原因

- **bulk 金属 ORE_FORMS 经生成器 extraTags 而非手改生成文件**：GeneratedBulkMaterials 是ReviewedContentGenerator 产物，手改会被重跑覆盖且违反管线边界；扩展生成器为最小侵入路径（含验证与拒绝测试）。
- **钍未走 bulk 批**：batch-001 无钍；新开 reviewed 批需 20–50 条目不满足，故按 Task 1 模式入手写 family（元素 kind + 工厂实参），已注明理由。
- **zh 术语为标准矿物学命名而非旧社区 lang 迁移**：社区翻译 CC BY-NC-SA 授权边界（LOCALIZATION 政策）不允许直接捆绑；采用项目原创术语 + T127H 复审挂起，T127B 先例。
- generateReviewedContent 在 datagen 后需再跑一次（语言文件是生成输入）——两次调用序列是既有管线语义，非流程违规。
- scanner 停服为强制结束进程（沙箱无 perl rcon 可靠路径；Task 3 先例）。

### 3. 已知风险点（最可能被挑战处）

1. **Y 重划规则的裁量**：g() 阶梯与 ×1.6 宽度是对七个既有先验的归纳而非 legacy 公式；verifier 可能主张不同取值（尤其九条 [10,40] 共带 [-48,0) 与 iron [-32,16) 的不一致——已用「legacy 本就共带重叠 + iron 为 T103 既有锚点」论证，但这是主观判断点）。
2. **材料标签最小化**（无 ORE_PROCESSING、无 FURNACE_SMELTABLE 等）：D081/D087 未完全一致（bauxite 有 ORE_PROCESSING 因属 D081 配方批）；verifier 可能主张新矿 materials 也应带加工链标签。论证：净化/离心形态归 reviewed 配方批次，防止空转形态扩张。
3. **79 个空转物品与权重池扰动**：范围正确但体量大（+452 form items），且 crushed 类物品无获取链；「最小集」边界的解释（矿脉四角色并集 vs 更小集）可能被质疑——但每一条都是某矿脉真实角色，无法再删。

### 4. 改进建议

- 简报可预先明确「材料就绪即全迁 + Y 重划给规则或表」，避免实现者自造 g() 阶梯（本批规则已在 D089 落盘，后续批次可直接引用或修订）。
- 生成器 extraTags 这类管线扩展建议控制者纳入 review 重点（它改变了 reviewed-batch schema 语义）。
- PowerShell 复刻版审计脚本（run-worldgen-audit.ps1）再次被证明可行，建议正式落盘（Task 3 改进建议重申）。
- CONVENTIONS §8.1（PowerShell 大小写）在本批真实复现（MT.P vs MT.p），建议在 §4 直连 Gradle 段落加一句「任何读取 catalog 的 pwsh 脚本必须用 ordinal 字典」。

---

## Fix 轮记录（task-4-review B 节发现）

修复轮提交（见 git log「T127G task 4 review fix」）：

1. **Important-1 ✅**：权重池勘误 615→1,535 改为 **695→1,635**（Behavior preserved 与 Risks 两处）。错因复核：原稿数字为心算未过脚本复算，违反 CONVENTIONS §7「文档中的每个数字必须来自实测」；勘误后以 audit JSON 权重脚本求和复核——批前 7 条 160+80+80+5+170+120+80=695，本批 24 条合计 +940，批后 1,635（批前和恰好少计 bauxite 80 即 615，批后随之错为 1,535 附近的错值）。D089/PARITY_MATRIX/WORLDGEN_MODEL 未受污染（verifier 已核，本轮复查确认无该数字）。
2. **Important-2 ✅**：`WorldgenAuditPolicy.java` GT6_REPLACEMENT_ORES javadoc「87 families」→「88」（=176/2，与同文件测试、Gt6Blocks 门禁、D089 一致）。
3. **Minor-1 ✅**：`ReviewedContentGenerator.java` ALLOWED_EXTRA_TAGS javadoc 金属列表去 Th，并注明钍经手写 core family（batch-001 无钍）。
4. **Minor-2 ✅**：`ReviewedContentGeneratorTest` 补 disjoint 拒绝分支测试（extraTags 含 "METAL" 与必选三联相交 → "Invalid extra tags"），与既有 MOLTEN 白名单拒绝测试并列。
5. **脚本落盘 ✅**：`qa/run-worldgen-audit.ps1` 新增（bash 版的 PowerShell 移植：双跑审计 + 摘要一致性/bucket/方块总数/vanilla 硬零门禁 + summary.json/zh_CN.md 输出）；文件头明示 ordinal 字典纪律（CONVENTIONS §8.1，MT.P/MT.p 案例），全部查表用 ordinal comparer——MT.P/MT.p 修复自此仓内可复核。脚本已通过 parser 语法检查并用 task-4 两次真实 summary 验证比较逻辑（102/102 bucket 键相等、digest 匹配）。

验证：`gradle test build` 全绿（含新增 disjoint 测试）。
