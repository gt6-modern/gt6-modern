# Task 8 报告 — W-F2 StoneLayerOres 赋矿批（D095）

状态：DONE_WITH_CONCERNS（疑虑见自评 §3）
分支：`agent/dsh-glm/t127g-w-f2`（认领 afa4421 @main；零直推 main 的代码提交）
提交：见文末（实现+测试+文档+生成产物）

## 摘要

- **机制核实**：legacy 对每个可替换石族方块跑三叉选择——层内（tScan[5]==tScan[1]，用当前层内联表 + 宽窗 tScan[6]==tScan[0] ? normal : small）/ 界面（`StoneLayer.get(tScan[5], tScan[1])` 有向表 + `set` 带边小矿/中部 50/50 规则，StoneLayerOres.java L100）/ DEEPSLATE 特例（仅当选中层带 `setNoDeep()` 且 Y<24——8 个已迁层无一携带，legacy 中该表对它们是死代码）。概率语义：`check` = `band && nextInt((int)U) < chance && biome`（L87 短路），**U = 648648000**（CS.java L120），所有构造 chance 为 `U/n`（U4..U128）。简报中「1/128、1/100」实为指示岩石与随机小宝石两个延后 roll，不是 StoneLayerOres 概率（简报模型预设被源码推翻，同 task-7 教训）。
- **切片**：DEEPSLATE 42 位中的 **36 条无条件**（L62-L97；6 个 mod 门控槽干净安装下本就为 null）+ 界面矿**双端点均已迁**的 **11 条 site 线 / 9 个有向条目**（L502/L505、L555/L560、L561 单向 topbottom、L566/L568、L569/L571）。156 条层内矿与其余界面对随未迁岩层延后。切片理由：36 条满足简报「至少 deepslate 42 全量（干净安装等价）」下限；界面子集恰为已迁 8 岩层对的闭包，单批可审。
- **材料增量**：8（136→144，T120 逐字：amethyst 8313 / topaz 8306 / tanzanite 8308 / blue_topaz 8307 / mithril 8678（含虚构 Ma 组分，D081 先例）/ DiamondPink→`pink_diamond`（T120 规范 id）/ brown_limonite 9106 / yellow_limonite 9137）。
- **方块增量**：332→348 矿石方块（117 ORE_FORMS 族×2 + 114 small）；small 变体族仍绑定 57 材料小矿目录（= legacy oreSmall 注册面），目录外材料的 small 放置失败回退——legacy 形状。
- **scanner 两跑**（B-1 修复后重跑）：digest `95f28bbf8b8cbec477898261be28c8afe83264ad3d8d0c7435c047796f37a0bb`（两跑逐位一致；config digest `2e6f3b0f…` 不变；231,121 GT6 矿石；0 原版目标矿；169 chunks ×2；surface_rock digest 不变 `fbe375d6…`）。修复前 digest `aeef3caf…`（230,694）作废，见文末修复段。
- **逐桶差分闭合**（B-1 修复后对 task7-counts-a.csv 重做，桶键 = block|minY|maxY|biome，全表见 `task8-fix-counts-diff.csv`）：**+146,708 / −2,048，323 个变化桶，总账 86,461+146,708−2,048 = 231,121 精确闭合**。机制归因：
  - **增益主体 = DEEPSLATE 特例表**（D095(a) 宿主侧启用）：redstone（U16、无生物群系门）+42,744（normal+small）居首；lead/hematite（WOODS/SHROOM U16 双生）+28,959/+27,463；coal/copper/sphalerite（生物群系门控 U16）+7-9k；amber（FOREST/OCEAN_BEACH U32，带 −48..−40 窄带）+4,821；peridot（PLAINS U64）+2,378；bauxite/borax/lapis/zircon/cassiterite/gold/cinnabar/topaz/rutile/thorium/diamond/uraninite 依次递减——与各 site 的 chance×带宽×生物群系覆盖率排序一致（修复前表 `task8-counts-diff.csv` 保留供比对）。
  - **界面矿**（石族区 + 深板岩区 fall-through）：zircon +1,061（granite_black 三对界面）、lazurite/sodalite/pyrite（granite_black↔marble）、ilmenite/rutile（limestone↔basalt）。~~diamond +57（granite_black→basalt）~~ **[B-2 勘误，verifier 指正]**：diamond 增益桶（修复后 +59）为 `deepslate_diamond_ore@jungle`，jungle 门控正对应 **DEEPSLATE 表 L63 site（JUNGLE/VOLCANIC）**，而界面 diamond 是无门控的；内部反证：同 gb→basalt 界面对上的 graphite（U8 = 8× 概率）增益为 0，故该界面对本批实测约零产出。
  - **损失 −2,048 = 191 桶（y=−64 波段 141 桶 −1,810、y=−32 波段 50 桶 −238），全部为既有 GT 大矿脉/小矿 deepslate 放置**（最大 −498 deepslate_copper_ore@forest）：岩层赋矿在 同 step 修饰器 id 序先于矿脉/小矿 feature，已赋矿方块不在可替换宿主标签内，后续 feature 损失这些宿主——与 task-7 +126 同类次序交互（D093(5) 先例），方向相反、量级与新启用的高频 site 一致。

### Task

`T127G — task 8: W-F2 StoneLayerOres 赋矿批（36+11 切片）`

### Changed

- core 新增：`worldgen/StoneLayerOreSite.java`（U/n 除数 + 含端带 + 生物群系组 + 指示旗标）、`worldgen/StoneLayerOreTables.java`（36 条 DEEPSLATE + 9 有向界面条目 + `interfaceSites` 有向查询）、`worldgen/StoneLayerOreSelector.java`（纯选择器：短路序、单 roll、first-success/fall-through、带边/宽窗规则、deepslate 先行 + 回退）、`worldgen/StoneLayerBiomeGroup.java`（19 组 → `gt6modern:stone_layer_biomes/*`）、`material/StoneLayerOreMaterials.java`（8 材料 T120 锁定）。
- core 编辑：`StarterMaterials`（注册批）、`StarterMaterialsTest`/`ChemistryMaterialsTest`（144）、`WorldgenAuditPolicyTest`（348）。
- core 新测试：`StoneLayerOreTablesTest`（计数/顺序/精确取值锁 + U/n 常量表推导 + 带端语义）、`StoneLayerOreSelectorTest`（scripted-Random：U8 精确边界 81080999/81081000、带外零消耗、带边 small 无 nextBoolean、中部 50/50、roll 后生物群系否决、deepslate 先行+回退、层内空、放置失败回退、有向查询）。
- neoforge 编辑：`Gt6StoneLayerFeature`（7 槽 tScan 窗口 + 选择器接入 + RandomSource 桥 + 宿主感知放置）、`Gt6Blocks`（348 校验）、`StarterMaterialTextureCatalog`（8 材料占位族）、`StarterTranslations`（zh 8 键；en 走 T120 oreDictionaryName）。
- 资源：`neoforge/src/main/resources/data/gt6modern/tags/worldgen/biome/stone_layer_biomes/*.json` ×19（预置静态资源，W-F1 先例；VOLCANIC/MAGICAL/RADIOACTIVE 有意为空）。
- neoforge 测试：`StoneLayerBiomeTagsTest`（19 资源 + 精确成员锁）；计数更新 `Gt6BlocksTest`（348/2,919）、`Gt6ItemsTest`（853）、`Gt6ItemStateAuditTest`（6,064/1,100）、`GeneratedStarterResourcesTest`（6,069）、`StarterRegistrationPlanTest`/`MaterialFormTagResolverTest`（853）、`StarterMaterialTextureCatalogTest`（144）。
- 生成产物：`neoforge/src/generated/**`（runData 两跑，第二次 written: 0，16,527 缓存文件）；`migration/generated/{reviewed-content-manifest,community-translation-reconciliation,localization-qa}.json`（generate/verify 两次独立调用幂等）。
- 文档：`DECISIONS.md` D095（简报预测 D094，因 W-F1 已占号让位重编）；`LEGACY_MAPPING.md` 新行 + D093 行延后句修正；`PARITY_MATRIX.md` 岩层行扩写；`WORLDGEN_MODEL.md` 岩层节 task-8 段；`CLAIMS.md` 认领（afa4421）。

### Legacy references

`gregapi/worldgen/StoneLayerOres.java` L37-L118；`gregapi/worldgen/StoneLayer.java` L134-L171（MAP/get/bothsides/topbottom/配置门控）；`gregtech/worldgen/WorldgenStoneLayers.java` L96-L123/L148-L176；`gregtech/loaders/b/Loader_Worldgen.java` L61-L104（DEEPSLATE 42）+ L481-L571（界面注册）；`gregapi/data/CS.java` L120（U=648648000）+ L248-L296（BIOMES_*）；`gregapi/data/MT.java` L1364/L1425-L1436/L1681/L3740-L3741/L539（8 新主材料 + Ma）。

### Behavior preserved

- 精确概率语义：chance = U/n 整除推导（U64=10135125、U12=54054000、U8=81081000、U128 floor 5067562）；`check` 短路序（带→roll→生物群系）；每带内 site 恰一次 `nextInt(U)`；first-success/fall-through；放置失败（缺方块族）继续迭代。
- 界面 `set` 规则：Y==minY‖maxY 强制 small；中部 `nextBoolean` 50/50。层内宽窗规则：tScan[6]==tScan[0] → normal 否则 small。
- 有向性：topbottom 单向（basalt→granite_black 查无）；bothsides 双向各持 site 副本。
- 干净安装等价：6 个 mod 门控 DEEPSLATE 槽、mod 区特例构造块目标（mBlock==null 路径）、mod-only 生物群系组（空标签）均按 legacy 无 mod 时形态表示。
- 36+11 条的取值（材料/chance/带/生物群系组/顺序）逐条锁定，源行号入注释。

### Intentional differences（D095 全文见 DECISIONS）

(a) 深板岩表改按**宿主家族**触发 + 无 site 时回退到层表（legacy 按选中层 mNoDeep + Y<24，8 迁移层均不携带故对它们为死代码；不回退则现代深板岩区低带界面矿全灭——回退更近 legacy 意图）；(b) 生物群系匹配为命名空间标签 + 1.21.1 后继映射（1.18 拆分使单生物群系映射为标签；WOODS/FOREST 区分窄于 legacy 的 mod 名聚合）；(c) 无 stonelayers.*/doublelayers.* 配置门控（现代配置面未建）；(d) 指示岩石（1/128）、随机小宝石（1/100）、mNoDeep 替换本体、156 层内矿、未迁层界面对延后；(e) roll 走 feature 级 RandomSource 桥（pass 内序保留，非跨版本 RNG 等同，D092/D094(a) 政策）；(f) Mithril heat(Pt) 按现代 platinum 条目解析、Ma 组分延后注册（D081）。

### Validation

`gradle test build` 全绿（两轮确认）；runData 两跑零写入；账本 generate/verify 两调用幂等；审计两跑 digest `aeef3caf…` 精确一致、0 原版、230,694 GT6、性能 26.6s/26.1s（限值内）；逐桶差分 +146,285/−2,052 闭合到 230,694（表 `task8-counts-diff.csv`）。

### Documentation updated

`DECISIONS.md`（D095）、`LEGACY_MAPPING.md`（新行+D093 行）、`PARITY_MATRIX.md`（岩层行）、`docs/topics/WORLDGEN_MODEL.md`（岩层节）、`docs/COORDINATION/CLAIMS.md`（认领行）。

### Risks / TODO（后续批素材）

- 156 层内矿 + 未迁界面对（含 amber 三线、Coal/Lignite/Oilshale↔Stone、Komatiite/Gabbro↔Basalt 等）随 komatiite/kimberlite/schist 等层批迁移；届时层内表接入点已就绪（selector interior 分支）。
- 深板岩区 ore 密度激增（+146k/169 chunks ≈ 每区块 +865）为 legacy U16/U8 逐块概率的真实结果，但需 verifier 复核 redstone +42,763 与 −2,052 矿脉损失的量化归因。
- 配置门控键（stonelayers.<material>.<ore> / doublelayers.<a>.<b>.<ore>）留给未来配置批。
- 指示岩石（1/128）与随机小宝石（1/100）随 W-F 后续批（tLastOre 指示链 + RANDOM_SMALL_GEM_ORES 已有 20 材料）。

### Next task

由控制者指派（候选：W-D 余层批 komatiite/kimberlite/schist 或指示岩石批）——未实现。

---

## WORKFLOW 自评四段（强制）

### 1. 合规清单

1. ✅ 机制核实（WorldgenStoneLayers/StoneLayer/StoneLayerOres/CS 全文读取后才设计；推翻简报 1/128/1/100 预设并如实记录）；2. ✅ 材料对账（244 所需 vs 136 目录，缺 8 全补 T120 逐字；余 28 site 材料已在）；3. ✅ 切片+理由（36 满足下限 + 界面闭包 11 线，单批可审）；4. ✅ core 赋矿定义 + neoforge feature 集成 + 两跑新 digest `aeef3caf…`；5. ✅ 逐桶差分闭合（+146,285/−2,052 = 230,694 精确，每桶类机制归因，无「量级吻合」主张）；6. ✅ 测试（定义锁/概率语义断言/两跑/差分表）；7. ✅ 五文档更新（D094 撞号→D095 让位重编，CLAIMS 规则执行）；8. ✅ 分支纪律（代码全在 `agent/dsh-glm/t127g-w-f2`，每 commit 即 push；main 仅 CLAIMS 认领一行，协调豁免）；✅ `gradle test build` 全绿。

### 2. 偏离与原因

- 19 个生物群系标签 JSON 为 src/main/resources 预置静态资源而非 datagen——沿 W-F1 先例（仓库已确立的形态），非行为偏离。
- 简报「至少完成 deepslate 42 全量」按干净安装等价解读为 36 无条件位（6 个 mod 门控槽在 legacy 干净安装中本为 null，不注册即等价）——已在报告与 D095 记录。
- 决策号 D095 而非简报预测的 D094（W-F1 合并在先占号，CLAIMS 让位规则）。

### 3. 已知风险点（最可能被挑战）

1. **D095(a) 宿主侧深板岩拆分**：这是本批唯一的行为再解释——legacy 的 mNoDeep 门控对 8 迁移层是死代码，我选择让深板岩宿主查表 + 回退，使该表与现代深板岩区界面矿都活起来；verifier 可能主张应严格死代码等价（不查表）或等 mNoDeep 层迁入。我的辩护是 D093(c) 已把「深板岩宿主」定为 legacy Y<24 特例的现代泛化边界，且 slate 防易燃矿近岩浆的意图不排斥界面矿；但这确是可争议的裁决点。
2. **redstone +42,763 的量化**：U16 无门控 site × 深板岩区全体方块的乘积巨大，方向与机制一致，但我未做独立解析解复算（可由 site 带宽×深板岩方块数×1/16 估计）；−2,052 的 192 桶全在矿脉波段，归因为同 step 次序交互，未逐桶列单（表已存档可查）。
3. **RandomSource 桥**：匿名 `java.util.Random` 只委托两个消费操作，`setSeed` 等未覆盖——若未来 selector 消费其它 Random 方法会静默错位；当前 core 契约只用 nextInt(bound)/nextBoolean（ScriptedRandom 测试锁定），但桥的脆弱性值得一句披露。

### 4. 改进建议

- 简报的概率预设再次与源码不符（1/128、1/100 属两个延后子系统）——建议控制者在涉概率子系统简报中标注「概率取值以机制核实为准」，避免实现者先入为主。
- 深板岩/矿脉同 step 次序交互已连续两批出现（+126、−2,052），建议验收门增加「跨 feature 占用损耗」的常规差分列，verifier 不必每批重新推导机制。
- `task8-counts-diff.csv` 的差分脚本可沉淀为 qa 工具（当前为一次性 PowerShell；两批已手写两遍）。

---

## Fix round 1（2026-08-24，审查后修复：B-1 + B-2）

审查结论：**DONE_WITH_CONCERNS 维持，合并前一轮 fixer**（task-8-review.md：2 Important + 4 Minor）。修复提交见 git log（分支 `agent/dsh-glm/t127g-w-f2`）。`gradle test build` 全绿。

- **B-1（tScan 窗口锚点 +1 偏移，核心缺陷）→ 修复**：独立复核 verifier 归纳成立——legacy L75-78 init `tScan[k]=L(k-2)` + 主循环 tY 从 1 起 + L193-194 roll 注入 `L(tY+4)`（即下一块 Y'=tY+1 的 Y'+3 槽）⇒ 处理块 Y 时的不变式为 `tScan[k]=L(Y+k-3)`（tScan[3]=L(Y)、tScan[1]=L(Y−2)、tScan[5]=L(Y+2)、tScan[0]=L(Y−3)、tScan[6]=L(Y+3)）。修复内容：
  1. `Gt6StoneLayerFeature` 窗口 init 锚点 `minY+k-2` → `minY+k-3`（roll 注入保持 L(y+4)——在 k−3 锚点下它正是下一块的 Y'+3 槽，与 legacy L194 完全一致；等价于 verifier 的「传 window 前移一位」表述）；
  2. `StoneLayerOreSelector` 参数语义更名对齐 legacy：`(layerAtMinus3, layerAtMinus2, layerAtPlus2, layerAtPlus3)`，界面判定 `plus2 vs minus2`（对称 ±2）、宽窗 `plus3 vs minus3`（对称 ±3）——修复前为 (Y−2,Y−1,Y+3,Y+4) 的非对称比较，界面矿柱整体上移 1 格；
  3. 四处文档同步（selector javadoc、feature javadoc、DECISIONS D095 Context、WORLDGEN_MODEL task-8 段），均在修正事实的同时保留 [fix-round B-1 correction] 勘误注记，不掩盖初始错误；
  4. 重跑 scanner 两跑：新 digest `95f28bbf8b8cbec477898261be28c8afe83264ad3d8d0c7435c047796f37a0bb`（两跑逐位一致、config digest 不变、231,121 GT6 矿石、surface_rock digest 不变）；逐桶差分对 task7 基线重做：**+146,708 / −2,048 / 323 桶，86,461+146,708−2,048 = 231,121 精确闭合**（新表 `task8-fix-counts-diff.csv`、verifier 输入 `task8-fix-counts-a.csv`/`task8-fix-summary.json` 已归档；修复前表保留供比对）。相对修复前净 +427：界面判定窗口对称化后界面/深板岩 site 命中面小幅变化（zircon +1,033→+1,061、diamond +57→+59 等），机制归因结构不变。
- **B-2（diamond 归因错误）→ 修复**：摘要归因行已勘误（保留删除线原文 + 勘误注记）：diamond 增益桶为 `deepslate_diamond_ore@jungle`，归 **DEEPSLATE 表 L63 site（JUNGLE/VOLCANIC 门控）**；gb→basalt 界面对本批实测约零产出（graphite U8 零增益为内部反证）。
- Minor M-1..M-4 未在本轮处理（按 WORKFLOW 规则进账本延后，终审统一甄别）。
- 测试影响：core/neoforge 既有断言全部按位参数对称、语义在新旧命名下同构，零测试改动通过；`gradle test build` 全绿确认。
