# Task 7 报告 — W-F 岩层系统首批（Overworld Stone Layers, D093）

状态：DONE_WITH_CONCERNS（疑虑见自评 §3）
分支：`agent/dsh-glm/t127g-w-f`（分支纪律首次执行，未直推 main）
提交：`d6a7372`（实现+测试+生成产物）→ `201249b`（文档+CLAIMS，最终提交）

## 摘要

- **切片**：8 岩型 —— basalt / andesite / marble / limestone / granite_black / granite_red / granite / diorite，按 legacy `LAYERS.add` 自有身份条目首现顺序（L231/L259/L278/L297/L342/L357/L367/L384）。
- **材料增量**：8（128→136，T120 逐字，无 form tags）。
- **方块增量**：16（`<rock>` × `deepslate_<rock>`，矿石方块族 332 不变）。
- **scanner 两跑**：digest `94e9e869caa9fe978a47597ddf46ae8316c710cc491b3978e3a7bb9c1a4ce99c`（两跑逐位一致；config digest `2e6f3b0f…` 不变；86,461 GT6 矿石方块 = 86,335 + 126；0 原版目标矿石；169 chunks ×2）。
- **噪声对拍**：legacy `NoiseGenerator` 剥离 MC 依赖后与新端口 200,000 点随机比对，**零 float-bit 差异**（CELL_3D 表为脚本从旧源逐字提取——手抄初稿已检出数字腐蚀并废弃）。
- **岩层生成实证**：解压审计世界 4 个 region chunk 的 NBT palette——12+ 岩型/深板岩变体全部出现，且这些 chunk 内 `minecraft:stone` 零残留（整段替换 = legacy 语义）。

### Task

`T127G — task 7: W-F 岩层首批（Overworld stone layers 本体）`

### Changed

- core 新增：`worldgen/StoneLayerNoise.java`（NoiseGenerator.java L24-142 逐字 KEEP_LOGIC 端口）、`worldgen/StoneLayerDefinition.java`、`worldgen/OverworldStoneLayers.java`（8 层有序目录）、`material/StoneLayerMaterials.java`（8 材料 T120 锁定）。
- core 编辑：`StarterMaterials`（注册批）、`StarterMaterialsTest`/`ChemistryMaterialsTest`（136）、`WorldgenAuditPolicyTest`（Task-6 Minor：注释 19 GEN_GEMS→20）。
- core 新测试：`StoneLayerMaterialsTest`、`OverworldStoneLayersTest`（顺序/身份锁、全索引可达、位级确定性+冻结点值、垂直成层性）。
- neoforge 新增：`worldgen/Gt6StoneLayerFeature.java`（列扫描 + 宿主标签替换 + 深板岩变体分流）、`Gt6Worldgen.STONE_LAYER` 注册、configured/placed/biome-modifier JSON×3（`add_gt6_stone_layers` 排序保证层先行）、`Gt6StoneLayerFeatureTest`（显式 bindTags 的宿主分类测试）。
- neoforge 编辑：`Gt6Blocks`（16 方块+校验+self-drop）、`Gt6Items`（16 BlockItem）、`Gt6ItemStateAudit`（STATELESS_MATERIAL_FORM 1,026→1,042）、`StaticMaterialModelProvider`（着色宿主立方体模型）、`StarterBlockStateProvider`、`StarterTranslations`（en/zh 各 16 键，Red/Black Granite 别名）、`StarterMaterialTextureCatalog`（8 材料占位纹理集，profiles 128→136）、`CatalogBlockTagsProvider`（加入 vanilla 两宿主标签 + mineable/needs_stone_tool）。
- 计数测试更新：`Gt6BlocksTest`（16 层方块、self-drop 2,887→2,903）、`Gt6ItemsTest`、`Gt6ItemStateAuditTest`（6,006）、`GeneratedStarterResourcesTest`（lang 6,010×2）、`StarterMaterialTextureCatalogTest`、`StarterWorldgenResourcesTest`、`Gt6WorldgenTest`。
- 生成产物：`neoforge/src/generated/**`（16,381 文件三次 runData 逐字节一致）；`migration/generated/{reviewed-content-manifest,community-translation-reconciliation,localization-qa}.json`（账本重跑 `2771aff1…`，generate/verify 两次独立调用幂等）。
- 文档：`DECISIONS.md` D093；`LEGACY_MAPPING.md` 岩层行 + 普查 62→61；`PARITY_MATRIX.md` Worldgen/stone layers 行 + 普查勘误；`WORLDGEN_MODEL.md` 岩层节 + 尾句措辞；`CLAIMS.md` 认领行 DONE（待 verifier）。

### Legacy references

`gregtech/worldgen/WorldgenStoneLayers.java` L58-199；`gregapi/worldgen/StoneLayer.java` L114-155（REPLACEABLE_BLOCKS L134、LAYERS L136、bothsides/topbottom L144-155）；`gregtech/worldgen/NoiseGenerator.java` L24-142（CELL_3D L110-141）；`gregtech/loaders/b/Loader_Worldgen.java` L59 + L110-L475（123 层）+ L480-569（19 bothsides + 2 topbottom）；`gregapi/data/MT.java` L3819/L3820/L3821/L3829/L3830/L3831/L3832/L3833；vanilla 1.21.1 client-extra jar 的 `stone_ore_replaceables`（stone/granite/diorite/andesite）与 `deepslate_ore_replaceables`（deepslate/tuff）。

### Behavior preserved

- 选择机制完整保留：Worley 胞元噪声（X/Z 0.009、Y 0.075）→ 有序层表索引；**无逐层权重/Y 带/厚度参数**（份额=表内条目占比，层厚由 Y 频率涌现）——端口与 legacy 位级一致（200k 点零差异）。
- 整段替换：列内全部 vanilla 石族（1.7.10 `Blocks.stone` 含花岗岩/闪长岩/安山岩 metadata 变体）→ GT 岩型；现代以两个 vanilla 宿主标签表达，实证 chunk 内 vanilla stone 零残留。
- 「层先行」次序：legacy "MUST BE FIRST" → 修饰器 id `add_gt6_stone_layers` 字典序先于其余 GT underground-ores 修饰器。
- 层内矿石可生成性：GT 岩石方块重新加入宿主标签，后续 bedrock/small/large 矿脉 feature 照常注入（对应 legacy 层先、矿列后）。
- 8 材料的配比/颜色/热学逐字（heat(1673)→3346、heat(1500)→3000、无 heat→1000/3000；granite 三胞胎共享 Biotite/PotassiumFeldspar/Flint 1:1:1）。

### Intentional differences（D093 全文见 DECISIONS）

8 层切片分布≠legacy 123 条；vanilla 矿吞并由 D088/D089 feature 移除表达（保留的 emerald 幸存）；深板岩宿主→`deepslate_<rock>`（legacy 无 Y<0，Y<24 DEEPSLATE 特例延后）；cobble/mossy 替换延后（缺层卵石族）；StoneLayerOres/界面矿/指示岩石/随机宝石/mNoDeep/逐层配置门控全部 task 8+；~115 条 mod 宿主条目不表示（现代纯净安装中本就塌缩为 vanilla stone 空转）；占位着色模型（legacy 岩石纹理集未移植）。

### Validation

`gradle test build` 全绿（两轮确认）；runData 三跑 SHA 逐字节一致（16,381 文件）；`qa/run-worldgen-audit.ps1` 两跑通过（digest `94e9e869…`、精确一致、0 原版、86,461 GT6 矿石、config digest 不变）；噪声 200k 对拍零差异；账本两调用幂等；region NBT 抽查证实岩层生成与 vanilla stone 清零。

### Documentation updated

`DECISIONS.md`（D093）、`LEGACY_MAPPING.md`（岩层行+普查）、`PARITY_MATRIX.md`（新行+普查）、`docs/topics/WORLDGEN_MODEL.md`（岩层节+尾句+244 条分布统计）、`docs/COORDINATION/CLAIMS.md`。

### Risks / TODO（Task 8 素材）

- **StoneLayerOres 244 条 = 42（DEEPSLATE 特例层）+ 46（bothsides/topbottom 界面）+ 156（层内）**（pinned commit 逐行计数）；含 7/128 指示岩石与 1/100 随机小宝石、`stonelayers.<material>.<ore>` 配置门控。
- komatiite/kimberlite/schist 四类/shale/slate/quartzite 层 + ~115 mod 宿主条目后续批次。
- 岩石 dust/rock-crusher 能力与 cobble 方块族、legacy 岩石纹理集。

### Next task

Task 8（StoneLayerOres 层内/界面赋矿）——未实现。

---

## WORKFLOW 自评四段（强制）

### 1. 合规清单

1. ✅ 机制先核实（WorldgenStoneLayers/StoneLayer/NoiseGenerator/Loader 全文读取后才设计）；2. ✅ 材料最小集 8 条 T120 逐字（flint/biotite/potassium_feldspar 组件引用按 D081 先例延后注册）；3. ✅ 8 岩型切片+选取理由（自有身份 bare 条目×三大家族覆盖）；4. ✅ vanilla 石关系裁定入 D093（行为语义：替换、含 1.7.10 metadata 变体对应物，吞矿由 feature 移除表达）；5. ✅ scanner 两跑新 digest `94e9e869…`；✅ StoneLayerOres 延后留痕（244=42+46+156 已入 WORLDGEN_MODEL/报告）；6. ✅ 测试（材料/层锁/噪声回归/两跑/确定性三跑）；7. ✅ LEGACY_MAPPING/PARITY_MATRIX/DECISIONS(D093)/WORLDGEN_MODEL/CLAIMS 全更新；8. ✅ Task 6 三 Minor 清零（62→61×2 处+LEGACY_MAPPING+PARITY_MATRIX、注释 19→20、尾句措辞）；✅ 分支纪律（全部提交在 `agent/dsh-glm/t127g-w-f`，每 commit 即 push，零直推 main）；✅ `gradle test build` 全绿。

### 2. 偏离与原因

- 单元测试环境无 datapack 标签绑定，`Gt6StoneLayerFeatureTest` 用 `Registry.bindTags` 显式绑定两个 vanilla 宿主标签（成员表已对照 client-extra jar 核实）——是测试基建选择，非行为偏离。
- 审计世界 region 只成功解压 4 个 chunk（我的 PowerShell region 解析器对部分 chunk 失败），palette 证据基于这 4 个 chunk；足够证明生成发生与 stone 清零，但覆盖率小。
- 深板岩宿主标签成员含 tuff：tuff 会被岩层替换为 `deepslate_<rock>`（vanilla 1.21.1 语义内合理，但 legacy 无对应物，已在 D093(c) 披露为 1.21.1 泛化的一部分）。

### 3. 已知风险点（最可能被挑战）

1. **切片代表性**：8/123 的分布失真不可避免，但「权重=条目份额」机制意味着后续补层会连续改变所有层频率——verifier 可能质疑 8 层选择是否该等 StoneLayerOres 一起迁（我按简报「首批只做岩层本体」执行）。
2. **+126 矿石增量归因**：层先行改变了宿主分布，+126 为实测但机制归因（层替换 granite blob → 宿主标签内仍可放置，为何净增？）未逐桶闭合——D092 先例是 verifier 做了逐块差分，此处我如实标注「归因延后」。
3. **`hostFamily` 对 DEEPSLATE 标签先判**：若某方块同时在两标签（现无），deepslate 优先——顺序敏感但当前成员表无交集。

### 4. 改进建议

- 简报「层定义：材料/权重/Y 带/厚度」的措辞与实际 legacy 机制不符（无权重/Y 带/厚度字段）——本次机制核实推翻了简报预设的模型形状；建议后续简报在机制未核实的子系统上少给模型预设。
- region NBT 抽查可沉淀为 qa 工具（现审计只计矿石方块，岩层类「非矿石世界内容」无 digest 覆盖；建议验收门增加 tracked-stone 扩展或 palette 抽查脚本）。
- `Registry.bindTags` 测试手法可复用——`OreBlockResolver.classifyHost` 的正向路径至今无单元覆盖（只有负向），可顺势补齐（未越界替本批做）。

---

## Fix round 1（2026-08-23，审查后修复）

审查结论：**通过 + 1 Important + 3 Minor**（task-7-review.md）。修复提交：`0c0134e`（分支 `agent/dsh-glm/t127g-w-f`，已 push）。`gradle test build` 全绿。

- **Important-1（归档不实）→ 修复方案 (a)**：对拍 harness 归档为可复跑资产 `qa/stone-layer-noise-parity/run-parity.ps1`——从 pinned legacy 源自动生成 stub（剥离 header/package/imports、删 World 构造器）、javac 编译、200k 固定 RNG 点对 `get` + `index` 两路径做 `Float.floatToIntBits` 比对、非零退出。归档后实跑：`checked=200000 getMismatches=0 indexMismatches=0 / PASS`。D093 evidence 措辞改为指向该脚本 + 注明 verifier 独立复跑（含 offsetY 路径）。开发期三次踩坑（PS 5.1 数字下划线、编辑残留重复行、verifier 清理过 core classes）均在归档前修正，最终脚本干净通过。
- **+126 归因句 → verifier 逐桶结论**：D093 evidence 改为「verifier-closed per-block diff +134/−8 over 31/1,194 buckets，~85% 集中 dripstone_caves，层 pass 与原版 dripstone/tuff 洞穴装饰的同 step 次序交互（非单纯宿主再分布——OreBlockResolver 早已用同一对标签分类 granite/diorite/andesite/tuff）；最大桶 tin_ore +47 / apatite +27；差分表引 task-7-review.md A-4，供 task 8 账本引用」。原「exact attribution deferred」句删除。
- **Minor-2（粘贴伪影）**：`Gt6Blocks.registerOreBlocks` / `Gt6Items.registerDeepslateOreItems` 方法签名与首行分行恢复。
- **Minor-3（monster_egg）**：D093 差异 (d) 补一句——legacy 对 `Blocks.monster_egg`（meta 0，L96）也做层替换，现代端口不替换（宿主标签外），虫蚀石幸存层 pass。
- **Minor-4（排序语义，账本项顺手）**：D093(5) 补注「依赖 NeoForge 同 step 修饰器按 id 排序的框架语义；修饰器 id 排序已核实，+126 次序交互为经验佐证」。
- 未改任何生产代码行为（两处仅为空白/换行修复）；审计 digest `94e9e869…` 不受影响（无需重跑——本修复不含世界生成行为变更）。
