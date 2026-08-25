# Task 9 报告 — W-F3 岩层余额 + W-E 泉（D096）

状态：DONE_WITH_CONCERNS（疑虑见自评 §3）
分支：`agent/dsh-glm/t127g-w-f3`（认领 04defb5 @main；代码全部在分支，零直推 main —— 期间一次误推已即时回滚，见「偏离」）
提交：`2bc2899`（实现+测试+文档+生成产物）→ `b7bd3d4`（泉互斥探针移除 + 文档同步）= 最终提交

## 摘要

- **基线先行**（简报要求）：新 main 基线 `fb1a205` 实测 = digest `95f28bbf…`、231,121 GT6 矿石、169 chunks ×2、surface_rock digest `fbe375d6…` 不变（surface rocks 已在计数内，简报预警正确）。基线三件套已存档（task9-baseline-{summary.json,counts-a.csv}）。
- **岩层余额切片**：**18 条新层条目**（8→26，legacy 列表序）+ **71 条内联 site 逐字迁移**。选取理由：已注册 8 岩族中，凡「回退宿主落在已注册岩族 AND 内联表在干净安装下存活」的 legacy 条目全迁（材料就绪优先）；含 mod 宿主回退条目（UB/PFAA/CHSL/HBM 宿主干净安装下回退为 GT 岩块但保留矿表——矿表是干净安装活跃的）与 bare 自有条目。**6 条缺材料 site 留痕延后**：FluoriteWhite（L239）、Bromargyrite（L262）、Dioptase（L286）、Phosphorite（L380）、PhosphorusRed（L381）、Alexandrite（L402，HBM 反转门 = 干净安装活跃，如实披露）。
- **模型演化（D096 核心）**：legacy 频率 = 条目份额、同岩族多合法——`StoneLayerDefinition` 取消重复材料拒绝、增加 `inlineSites`（legacy `mOres`）与 `noDeep` 数据位；层 id 唯一（后缀条目 id）。选择器 interior 分支按 legacy L152-L157 跑内联表（宽窗 normal/small，无带边 50/50）。
- **材料/方块增量**：5 新主材料 T120 逐字（stannite 9214 / kesterite 9213 / tantalite 9148 / columbite 9246 / sapphire 8304），144→149 材料；348→358 矿石方块（+5 族×2 host）。
- **泉 7 条**：core `FluidSpringDefinition`/`OverworldFluidSprings`（概率/指示类型/泵流体量逐字；T127C 身份：4 油 modern liquid_* 名、gas_natural_gas、watergeothermal、lava=vanilla）+ `gt6modern:fluid_spring` Feature（稳定 chunk-seed 族、`minBuildHeight` 基岩门、封顶 Y1-6 泵体 + 深板岩封壁；6 个新 `LiquidBlock` 绑 T127C 流体，无 BlockItem）。**泉 TE（无限产流）与指示草按 D091 先例延后**（body-only = legacy 配置关 `mSpringFluid == NF` 形态）。
- **scanner 两跑**：digest `e3bd4f89a735118d3f7c63804dbeef9f2a286451c02a69cbd934388e30bbdc8e`（两跑逐位一致；config digest 不变；334,985 GT6 矿石 + **3,336 泉体方块**〔gas×4 + heavy×1 + light×1 = 6 口泉，期望 169/33.7≈5.0 吻合，fix-round M-3 修正：初版 31.9/5.3 为笔误，P(任一泉)≈2.96% → 1/33.7〕；0 原版目标矿；surface_rock digest 不变）。
- **逐桶差分闭合**（桶键 block|minY|maxYExcl|biome，全表 `task9-counts-diff.csv`）：**+120,106 / −12,906，748 变化桶，231,121 + 120,106 − 12,906 = 338,321 = 334,985 矿石 + 3,336 泉体（含泉体的 tracked 总数）精确闭合**。机制归因：
  - **增益主体 = 新内联 site**：cassiterite +13,830、galena +13,674、stannite +11,393、kesterite +10,699、garnierite +6,045、pentlandite +5,838、salt +5,472、cobaltite +5,132、tetrahedrite +4,029（最高桶：deepslate_salt_ore@forest,0-32 +4,492；tetrahedrite_ore@forest,0-32 +3,811；deepslate_cassiterite/stannite/kesterite_ore@dripstone_caves,-64..-32 各 +3.4-3.8k）——与各 site 的 chance×带宽×岩族份额排序一致；
  - **增益次要 = 份额再分布**：列表 8→26 条使噪声索引映射到不同岩层，界面/深板岩 site 命中面移动（redstone small +3,120、copper +2,249、gold +891 等）；
  - **损失 −12,906 = 同 step 次序交互 + 份额再分布**（task-8 −2,048 的同类延续，量级随内联 site 大面积占用宿主而放大）：small_redstone −3,307、lapis −2,389、hematite −1,257、lead −1,177（已赋矿方块退出可替换宿主标签，后续矿脉/小矿 feature 损失宿主）+ zircon/sodalite/lazurite/pyrite/borax −0.2-0.6k（granite_black 三界面对与 marble 对的宽窗/界面命中随份额再分布移动）。
- **过程发现（泉互斥探针否决）**：首版以「矿床足迹 GT6 矿石探针」表达 legacy `CAN_GENERATE_BEDROCK_ORE` 闭锁；诊断审计运行显示探针在**普通岩层深板岩区矿块**上误燃（task 8 起 DEEPSLATE 表 U16/U8 + 本批内联表在 y=−60..−57 全chunk密度放置，与矿床不可区分），导致 0 泉产出。已移除探针，互斥仅保留次序半（D096(e)：共存 ≈0.015% 区块接受，body 覆写镜像 legacy 写序）。

### Task

`T127G — task 9: W-F3 岩层余额切片 + W-E Overworld 流体泉（D096）`

### Changed

- core 新增：`worldgen/FluidSpringDefinition.java`（泉定义：概率/泵体流体/TE 载荷量/指示类型，校验拒绝）、`worldgen/OverworldFluidSprings.java`（7 条 Overworld 注册，T127C 身份）。
- core 编辑：`StoneLayerDefinition`（+inlineSites/+noDeep，重复材料合法化，4 参兼容构造）、`OverworldStoneLayers`（8→26 条，71 内联 site 逐字，行号注释）、`StoneLayerOreSelector`（+inlineSites 参数，interior 分支跑内联表）、`StoneLayerOreMaterials`（+5 材料 T120 锁定）、`audit/WorldgenAuditPolicy`（+GT6_SPRING_FLUID_BODIES 6 块入 tracked 集使 digest 覆盖泉体）。
- core 测试：`OverworldStoneLayersTest` 重写（26 条序锁/71 site 计数锁/逐字值锁含 legacy 行号/generateIndicators=T/全索引可达/冻结噪声点值/垂直成层）、`OverworldFluidSpringsTest` 新增（7 条序值锁 + T127C 身份解析）、`StoneLayerOreSelectorTest`（+2 测试：interior 内联表宽窗 normal/small、空表零消耗；全部调用点适配新参数）、`StarterMaterialsTest`/`ChemistryMaterialsTest`（149）、`WorldgenAuditPolicyTest`（358 + 6 泵体块）。
- neoforge 新增：`worldgen/Gt6FluidSpringFeature.java`（roll/门/封顶泵体/深板岩封壁/互斥次序半）、`Gt6Worldgen.FLUID_SPRING` 注册、configured/placed/biome-modifier JSON ×3（`add_overworld_fluid_springs` 字典序居 bedrock_ores 与 small_ores 之间 = legacy 注册序）。
- neoforge 编辑：`Gt6Blocks`（+FLUID_BODY_BLOCKS 6 LiquidBlock 绑 T127C 流体、无 BlockItem；ore 358/泵体 6 校验；stoneLayer 注册按 id 去重——同族条目共享族块）、`Gt6StoneLayerFeature`（传当前层 inlineSites）、`StarterTranslations`（zh +5 材料〔纯蓝宝石消歧〕+ en/zh 各 6 泵体块键）。
- neoforge 测试更新：`Gt6BlocksTest`（358 + 新锚点 + 2,929 self-drops + 6 泵体）、`Gt6ItemsTest`（883/358）、`StarterRegistrationPlanTest`/`MaterialFormTagResolverTest`（883）、`Gt6ItemStateAuditTest`（6,099/1,135）、`StarterMaterialTextureCatalogTest`（149）、`GeneratedStarterResourcesTest`（6,110）。
- 脚本：`qa/run-worldgen-audit.ps1`/`.sh`（泵体块从矿石计数分离、单独计数列 + 摘要行）。
- 生成产物：`neoforge/src/generated/**`（runData 两跑，第二次 written: 0，16,622 缓存文件）；账本 generate×2 + verify 独立调用幂等（digest `ac2012d8…`）。
- 文档：`DECISIONS.md` D096；`LEGACY_MAPPING.md` 泵新行 + 岩层行补 task 9 句；`PARITY_MATRIX.md` 岩层行扩写 + 泵新行；`WORLDGEN_MODEL.md` task 9 节；`CLAIMS.md` DONE。

### Legacy references

`gregtech/loaders/b/Loader_Worldgen.java` L110-L475（123 层全量，重点 L212-L251/L254-L267/L273-L336/L342-L403）+ L481-L571（界面对参照）+ L782-L788（泉 7 条）+ L56-L57（tInfiniteOil/Gas 默认 T）；`gregtech/worldgen/WorldgenFluidSpring.java` L61-L106 全文；`gregtech/tileentity/misc/MultiTileEntityFluidSpring.java` L77-L109（TE 延后依据）；`gregapi/worldgen/WorldgenOresBedrock.java` L136-L145（CAN_GENERATE 闭锁）；`gregapi/worldgen/StoneLayer.java` L55-L131（构造器族/mOres/setNoDeep）；`gregtech/worldgen/WorldgenStoneLayers.java` L148-L176（interior/interface 分支）；`gregapi/data/MT.java` L3720/L3721/L3744/L3745/L1380（5 新材料）；`migration/generated/fluid-catalog.json`（T127C 身份核对）。

### Behavior preserved

- 份额=条目占比机制（同族多合法）；条目序 = 族内保序的两段拼接（task-7 片 + task-9 片，非 legacy 绝对列表序，M-1 修正；fix 后 27 条）；噪声映射位级不变（冻结点值锁）。
- 71 条内联 site 的材料/chance 除数/含端带（y−64 重映射，−60 钳）/生物群系组/顺序逐字，源行号入注释；generateIndicators=T 全量携带。
- interior 分支语义：带宽内逐 site 短路序（band→roll→biome）、每带内 site 恰一次 nextInt(U)、宽窗 tScan[6]==tScan[0] ? normal : small、放置失败回退、首成功止。
- 泉：概率/注册序 roll 链、基岩门（chunk 中心地板行）、每区块一口（roll 链首过即止）、封顶 Y1-6 泵体（i 层 (16−2i)² 累计 556 块/口）、非实体上壁深板岩封堵、Y0 保留基岩。
- 泵体方块 = 流体自身源方块（legacy mBlock）；lava 用原版块；无限 TE 缺席 = legacy 配置关形态。

### Intentional differences（D096 全文见 DECISIONS）

(a) 26 vs 123 条：无矿表的 bare mod 宿主条目未加，族份额仍部分压缩（绝对分布平价随全量表延后，D093）；(b) mod 宿主带表条目以回退宿主单条目表示（同表异宿主不可表达）；(c) 6 缺材料 site 延后（含 HBM 反转门的 Alexandrite）；(d) 泵 TE/指示草延后（D091 先例）；(e) **每区块互斥仅保留次序半**——矿床探针不可行（岩层深板岩区矿块与矿床不可区分，诊断运行证实），≈0.015% 共存接受；(f) 泉 roll 走稳定 chunk-seed 族非共享 RNG（D092/D095(e) 政策）；(g) 泵体块本批无客户端模型（专服审计先行，表现随流体资产批）；(h) zh 纯蓝宝石 消歧 plain Sapphire vs BlueSapphire。

### Validation

`gradle test build` 全绿（三轮确认）；runData 两跑 written: 0；账本 generate/verify 两次独立调用幂等（`ac2012d8…`）；审计两跑 digest `e3bd4f89…` 精确一致、0 原版、334,985 矿石 + 3,336 泵体、surface_rock digest 不变、性能 738ms/725ms 生成扫描（限值内）；逐桶差分 +120,106/−12,906/748 桶精确闭合（表 `task9-counts-diff.csv`）；泉频率 6/169 ≈ 解析期望 5.0 吻合（fix-round M-3 修正）。

### Documentation updated

`DECISIONS.md`（D096）、`LEGACY_MAPPING.md`（泵新行）、`PARITY_MATRIX.md`（岩层行扩写+泵新行）、`docs/topics/WORLDGEN_MODEL.md`（task 9 节）、`docs/COORDINATION/CLAIMS.md`（DONE）。

### Risks / TODO（后续批素材）

- 剩余层条目：null 宿主 Stone 族（L110-L133/L141-L206/L409-L425 含 156 余额内联矿的大部分——注意「156 层内矿」口径中 71 已迁，余额 ≈85 + Komatiite/Kimberlite/Gabbro/Schist/Shale/Slate/Quartzite 全族表）、6 缺材料 site。
- 泉 TE（无限产流/激活语义）与指示草随机器域批；泵体客户端模型/纹理随流体资产批。
- setNoDeep（L367/L369/L371 sulfur/nitrate/lignite 条目）本体延后。
- 差分损失 −12,906 的次序交互已连续三批出现（+126/−2,048/−12,906），随赋矿面扩大单调放大——建议验收门将「跨 feature 占用损耗」固化为常规差分列（与 task 8 建议合并）。

### Next task

由控制者指派（候选：Task 10 岩石坑穴蜂巢树木植物 或岩层 null 宿主 Stone 族余额）——未实现。

---

## WORKFLOW 自评四段（强制）

### 1. 合规清单

1. ✅ 基线 scanner 先行（fb1a205 实测 `95f28bbf`/231,121/表面岩石已含——简报预警正确）；2. ✅ 余额切片 18 条（10-20 建议区间上沿，理由：材料就绪全集 + 单批可审）+ 71 内联 site 逐字 + 6 缺材料留痕；3. ✅ 泉 7 条 core 定义 + feature 放置本体，TE 按 D091 先例延后并记 D096(d)；流体身份走 T127C（油 modern liquid_* 名 = legacy-name 解析先例）；4. ✅ 两跑新 digest `e3bd4f89…` + 逐桶差分精确闭合（+120,106/−12,906 = 338,321，无「量级吻合」主张）；5. ✅ 测试（层序/site 值锁/泉序值锁/interior 选择器语义/两跑/差分表）；6. ✅ 五文档更新（D096 + CLAIMS DONE/Elapsed ~8h）；7. ✅ 分支纪律（代码全在分支并逐 commit push）；✅ `gradle test build` 全绿。

### 2. 偏离与原因

- **一次误推 main（已完全回滚）**：修复轮提交后误将分支整体推到 main（`04defb5..b7bd3d4`）；数秒内 `+04defb5:main` 回滚并改走纯 CLAIMS 单文件提交（`eee1e97`），代码零残留 main。根因：复用了「push origin <branch>:main」的认领期肌肉记忆；已在本报告披露供控制者裁定是否记流程违规。
- 泉互斥首版探针方案在验证中被机制否决（task 8 起岩层深板岩矿与矿床不可区分），改为「次序半 + 接受罕见共存」并记 D096(e)——实现中推翻自己初版设计，已留诊断证据链。
- 简报「建议 10-20 层」取 18 条上沿：材料就绪集的自然闭包（少迁任一条即留悬空份额/矿表），未机械取 10。

### 3. 已知风险点（最可能被挑战）

1. **差分损失归因的非解析性**：−12,906 中我只对小头（界面材料移动）给了机制归因，大头 small_redstone/lapis/hematite/lead 的损失我只归为「次序交互 + 份额再分布」定性——未做独立解析解复算（可由 U 值×宿主占用估计）；verifier 可能要求更细的逐机制分解。
2. **泵体 3,336 块的口径**：泵体现在计入 tracked digest（否则泉生成无 digest 证据），`observed_ore_blocks` 语义因此从「矿石」扩为「tracked 块」——两个审计脚本的 gt6 矿石计数已剔除泵体，但 summary.json 的 observed_ore_blocks 字段名未改（含泵体）。verifier 可能挑战口径混用。
3. **18 条中 mod 回退条目的表语义**：legacy 中 UB/PFAA 宿主条目的矿表挂在「宿主存在」的形态上（宿主缺席时表仍在但整层回退为 GT 块份额）——我按「回退后条目=GT 块 + 矿表」迁移，与 legacy 干净安装行为一致，但与「带宿主安装」的形态（同表双宿主）不可比，D096(b) 已披露；verifier 可能主张这类条目应等宿主模型整体延后。

### 4. 改进建议

- 误推 main 根因是「认领期 push branch:main」与「交付期禁推 main」共用同一命令形态——建议 CONVENTIONS §6 增加一行：CLAIMS 单文件更新用 `git push origin HEAD:main` 前先 `git diff --cached --stat` 确认仅协调文档（本次事故的机械防呆）。
- 跨 feature 占用损耗三批连续放大（task 8 建议 + 本批 Risks 重申）：建议验收门固定「宿主占用损耗」差分列并跟踪其随批单调性，超过阈值（如 −5% 总量）时触发次序审查。
- 泉类 feature 的「期望计数 vs 实测」解析核对（1/33.7 → 6/169）成本极低且本次直接定位了探针缺陷——建议涉概率 feature 的简报统一要求「解析期望 + 实测对照」行。

---

## Fix round 1（2026-08-24，审查后修复：I-1 + I-2 + 顺手 M-1/M-3）

审查结论：**DONE_WITH_CONCERNS 维持，2 Important + 5 Minor**（task-9-review.md）。修复提交见 git log（分支 `agent/dsh-glm/t127g-w-f3`，遵守新「提交三步」防呆自检）。`gradle test build` 全绿。

- **I-1（lava 泉指示错值）→ 修复**：core `OverworldFluidSprings` lava 条目指示 0→1（legacy L788 第 6 参 = 1，构造序 `(name, default, block, meta, probability, indicatorType, fluid)`）；`OverworldFluidSpringsTest` 断言与注释同步（`hasIndicator=true`）；D096 Context「(1000 mB, 0)」→1；LEGACY_MAPPING「1000 0」→「1000 1 [fix-round I-1 注记]」——四处同步完成。零行为影响（指示草延后中）。
- **I-2（L299/Bone 漏迁）→ 修复（控制者裁定 (a) 补迁）**：`OverworldStoneLayers` 补迁 `limestone_sedimentary_5` 条目（27 条）——legacy L299 Limestone/UB sedimentaryStone 5+8 宿主干净安装回退为 Limestone 块，L300 Bone U8 30-60 site 缺材料留痕（与 andesite_igeous_3 同型）；**材料注意点（超出裁定文字的必要披露）**：legacy 该条目材料为 MT.Dolomite（未注册），条目按回退宿主携带 limestone 族身份，keyed-on-Dolomite 的界面对随材料批延后（条目注释与 D096 已记）。测试同步：27 条序锁（族内保序两段拼接）、`limestone_sedimentary_5` 0 site 计数锁、总 site 71 不变、噪声索引界 26→27。
- **顺手 Minor**：M-3 报告「169/31.9≈5.3」→「169/33.7≈5.0」（含推导注记）；M-1「legacy 列表序」→「族内保序的两段拼接」（javadoc/测试注释/报告 Behavior preserved 三处）。M-2/M-4/M-5 未处理（账本延后，终审甄别）。
- **审计两跑（fix 后）**：新 digest `9dc3799f0335139379064ab567bcdb95f8fc34af6009b5f58d109429bbe6bfaf`（两跑逐位一致；config digest 不变；**352,806 GT6 矿石 + 3,336 泉体**——泉组成不变 gas×4/heavy×1/light×1；surface_rock digest 不变；性能 757ms/789ms）。
- **逐桶差分重闭合**（对 fb1a205 基线，新表 `task9-fix-counts-diff.csv`）：**+135,804 / −10,783，774 变化桶，231,121 + 135,804 − 10,783 = 356,142 = 352,806 矿石 + 3,336 泉体 精确闭合**。相对修复前运行（26 条态）的隔离差分：+55,415 / −29,002（净 +26,413，720 桶）——机制归因：噪声索引 `index = value × N` 的 N 从 26→27 使**全部**层映射整体重排（与 8→26 时同类、非仅新增条目的局部效应），limestone 族份额 +1/27 与全族界面/内联 site 命中面连锁移动；这是「份额=条目占比」机制的必然结果，绝对分布平价仍随全量表延后（D093/D096(a)）。
- 修复产物三件套已存档：`task9-fix-summary.json` / `task9-fix-counts-a.csv` / `task9-fix-counts-diff.csv`。
