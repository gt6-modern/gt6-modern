# B06 食物与药水剩余配方缺口诊断（2026-12-31）

- 交付包：B06 树木农业食物与蜂类（首阶段：仅诊断与证据留档）
- Owner：huangsijun17（lead；实现与自查，独立审查另行执行）
- 窗口：[`docs/coordination/windows/B06.md`](../../coordination/windows/B06.md)
- 分支：`agent/lead/b06-trees-agriculture-food-bees-20261231`
- main 基线：`6351e28b1`（`docs(coordination): add package dependency map (2026-12-31) (#1165)`）；诊断在 `2048a66d8` 树计算，已核对 `2048a66d8..6351e28b1` 的 15 个变更文件均不含 `migration/**`、`core/.../recipe/rule/Food*` 或 `legacy-reference` 内容，数据不变
- Pinned legacy：`3703e40308c8c030763fd6297dea8b210d2a77b1`（`legacy-reference` submodule HEAD 一致）
- 本阶段不修改任何产品 Java/资源/配方/生成物，不写 `migration/reviewed/**`、`migration/resolutions/**`、`migration/generated/**`；不声称 B06 完成。

## 0. 结论摘要

- **Food**：`semantic-coverage-ledger.json` 中 `Loader_Recipes_Food.java` 共 **304** 条（`MIGRATED 1` / `UNREVIEWED 303`）；`migration/reviewed/*.json` 按 `sourceEntryKey` union 覆盖 **124/304**；剩余 **180** 条全部为 ledger `UNREVIEWED`。
- **Potions**：ledger 中 `Loader_Recipes_Potions.java` 共 **352** 条（`MIGRATED 99` / `UNREVIEWED 253`）；reviewed union 覆盖 **348/352**；剩余 **4** 条（L159 / L274 / L311 / L402），全部被 `if (FL.Poison.exists())` 单独门控；根阻塞为 **missing fluid identity（`poison`，fluid-catalog alias `PHASE_13_COMPAT` / `D072` / target 空）**。
- **180 条 Food 的真实构成**（本轮新核实）：**160 条已由 F05 运行时规则目录实现**（`core/.../recipe/rule/Food*RuleCatalog` 的 `FoodRecipeSource.sourceEntryKey` 哈希与 ledger key 后缀 join，命中 160/160，无 reviewed 重叠）；**20 条为显式条件延期**（14 `missing-fluid-identity` + 6 `external-mod-output`）。因此这 180 条并非「未实现」，而是「未走 reviewed 批次、未在 ledger 登记 MIGRATED」。
- **口径差**：ledger 由 `SemanticCoverageGenerator` 仅以 `legacy-inventory.json` + `migration/resolutions/*.json` 生成，不读 `migration/reviewed`；目前只有 `resolutions/017`（99 Potions）与 `resolutions/018`（1 Food L742）登记 → 123 Food + 249 Potions 属「已 reviewed、已生成，但未登记 resolutions」。**reviewed 覆盖 ≠ ledger MIGRATED**。
- **下一批可落库提案**：180 条中没有可立即新增且不与现有规则重复的 reviewed 配方。建议顺序：(A) 先把已 reviewed 的 `batch-018-food-fluids` 123 条补登记进 `migration/resolutions/018-t128-recipes-food.json`（B00 暂管；通道 `fluid_processing_recipes`，账本 Food `MIGRATED 1→124`、`UNREVIEWED 303→180`）；(B) 若产品窗口决定把 F05 规则目录覆盖的 160 条并入 reviewed 账本，先取 30 条静态候选（28 `universal_recipes` + 2 `fluid_processing_recipes`）并同步撤下对应 rule-catalog 条目以免重复；(C) 20 条 deferred 的流体身份 / 外部模组决策见 §5.4。
- **编译链**：wslc 容器 `gt6-builder:21-jdk-node`（Temurin 21.0.11）对 main `2048a66d8` 树执行 `:neoforge:createMinecraftArtifacts` 成功（详见 §6.2；最新 main `6351e28b1` 复验受阻见 §6.1）。

## 1. 基线与可复核方法

### 1.1 树与基线
- 工作副本：`E:\src\gt6-modern`，分支 `agent/lead/b06-trees-agriculture-food-bees-20261231`（已 `merge main` 至 `6351e28b1`，merge commit `cda92bc37`）。
- `2048a66d8..6351e28b1` 共 15 个文件变动：`docs/coordination/DEPENDENCIES.md`、`docs/coordination/README.md`、`docs/coordination/windows/B02.md`、`B03.md`、`docs/evidence/reports/B02-SMELTER-FLUID-BOUNDARY-2026-12-30.md`、`docs/reference/LEGACY_MAPPING.md`、`PARITY_MATRIX.md`，以及 neoforge/tools 的 B02 Smelter 边界修复与测试；**不含** `migration/**`、`core/.../recipe/rule/Food*` 或 `legacy-reference` 子模块内容。
- `legacy-reference` 子模块 HEAD = `3703e40308c8c030763fd6297dea8b210d2a77b1`（与 pinned 一致）。

### 1.2 数据源
- `migration/generated/semantic-coverage-ledger.json`（schemaVersion 1，legacyCommit `3703e403…`，inventoryEntryCount 29119，entries 29119）。
- `migration/reviewed/*.json`（26 个批次文件；700 个 distinct `sourceEntryKey`）。
- legacy 源：`legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java`（832 行）、`Loader_Recipes_Potions.java`（428 行）。
- `migration/generated/recipe-catalog.json`（Food 304 条调用：resolved 156 / dynamic-argument 104 / loop-context 44）、`migration/generated/fluid-catalog.json`、`migration/generated/semantic-coverage-summary.json`。
- `core/src/main/java/org/gt6modern/core/recipe/rule/Food*.java`（`FoodRecipeSource` 的 16-hex `sourceEntryKey` 尾码）。

### 1.3 复算脚本（只读 Node v24.14.0，仓库根运行）
```js
const fs=require('fs'),path=require('path');
const led=JSON.parse(fs.readFileSync('migration/generated/semantic-coverage-ledger.json','utf8'));
const F=led.entries.filter(e=>/Loader_Recipes_Food\.java$/.test(e.sourcePath||''));
const P=led.entries.filter(e=>/Loader_Recipes_Potions\.java$/.test(e.sourcePath||''));
const tally=a=>{const m={};for(const e of a)m[e.resolution]=(m[e.resolution]||0)+1;return m};
console.log('LEDGER Food',F.length,tally(F),'Potions',P.length,tally(P));
const keys=new Set();
const walk=o=>{if(Array.isArray(o))o.forEach(walk);else if(o&&typeof o==='object'){if(typeof o.sourceEntryKey==='string')keys.add(o.sourceEntryKey);Object.values(o).forEach(walk);}};
for(const f of fs.readdirSync('migration/reviewed').filter(x=>x.endsWith('.json')))walk(JSON.parse(fs.readFileSync(path.join('migration/reviewed',f),'utf8')));
const uf=F.filter(e=>!keys.has(e.sourceEntryKey)), up=P.filter(e=>!keys.has(e.sourceEntryKey));
console.log('reviewed covered Food',F.length-uf.length,'/',F.length,'Potions',P.length-up.length,'/',P.length);
console.log('uncovered Food',uf.length,'lines',uf.map(e=>e.sourceLine).sort((a,b)=>a-b).join(','));
console.log('uncovered Potions',up.length,'lines',up.map(e=>e.sourceLine).join(','));
```

实测输出：`LEDGER Food 304 { UNREVIEWED: 303, MIGRATED: 1 }`、`LEDGER Potions 352 { UNREVIEWED: 253, MIGRATED: 99 }`、`reviewed covered Food 124/304 Potions 348/352`、`uncovered Food 180`、`uncovered Potions 4 (159,274,311,402)`。

### 1.4 sourceEntryKey 规则与 join 方式
- 形如 `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-<line>-c<col>-<method>-<16hex>`；`Loader_Recipes_Food.java` 的 304 个 sourceEntryKey 对应 304 个互异 sourceLine，因此按 `sourceLine` 可与 ledger 唯一 join（§3.4 的 180 行表即由 ledger 的 sourceLine→sourceEntryKey 生成）。
- 160 条 rule-catalog 的判定：`Food*RuleCatalog` 源文件中的 16-hex 尾码与 ledger key 后缀逐一对齐（命中 160 个 distinct 行号，全部落在 180 内）。

## 2. reviewed 覆盖与 ledger 口径差

### 2.1 两种口径的数字

| 口径 | Food | Potions |
| --- | ---: | ---: |
| ledger 条目数 | 304 | 352 |
| ledger `MIGRATED` | 1 | 99 |
| ledger `UNREVIEWED` | 303 | 253 |
| reviewed union 覆盖（按 sourceEntryKey） | 124 | 348 |
| reviewed 未覆盖（=本轮剩余） | **180** | **4** |
| reviewed 覆盖但 ledger 仍 UNREVIEWED | 123 | 249 |

### 2.2 逐 batch 贡献

Food（总 304；union 124）：

| batch | 命中 Food | 新增 | 覆盖行 |
| --- | ---: | ---: | --- |
| `batch-007-food-fluids.json` | 1 | 1 | L742（已登记 resolutions/018 → ledger MIGRATED） |
| `batch-018-food-fluids.json` | 123 | 123 | L552–826 的 123 条 fluid_processing_recipes（未登记 resolutions） |
| 其余 24 个 batch | 0 | 0 | — |
| **union** | **124 / 304** | 124 | 未覆盖 180 |

Potions（总 352；union 348）：

| batch | 命中 | 新增 | 覆盖行/备注 |
| --- | ---: | ---: | --- |
| `batch-006-potions-fluids.json` | 99 | 99 | L325–426 = ledger MIGRATED 99（mixer 30 + fermenter 69；缺 L402） |
| `batch-015-potions-distillery-basics.json` | 16 | 16 | L35–58 |
| `batch-016-potions-distillery-ingredient-dusts.json` | 26 | 26 | L61–107 |
| `batch-017-potions-distillery-fermented-conversions.json` | 70 | 70 | L110–180（该段 L159 被 defer） |
| `batch-018-food-crops-potions-materials.json` | 4 | 0 | 与 batch-016 重叠 |
| `batch-018-potions-distillery-glowstone-empower.json` | 52 | 52 | L183–234 |
| `batch-018-potions-universal.json` | 193 | 85 | 与 batch-015/016/017p 等重叠 |
| `batch-019-potions-distillery-redstone-extend.json` | 52 | 0 | 已被 batch-018-universal 覆盖；L274 缺 |
| `batch-020-potions-distillery-gunpowder-boost.json` | 30 | 0 | 已被 batch-018-universal 覆盖；L311 缺 |
| **union** | **348 / 352** | 348 | 未覆盖 = L159 / L274 / L311 / L402；逐批求和 542，去重后 348（重复 194） |

### 2.3 机制：为什么是口径差而不是缺陷
- `tools/migration/.../SemanticCoverageGenerator.java`：输入只有 `migration/generated/legacy-inventory.json`（:90）与 `migration/resolutions/*.json`（:122、:226–276）；全文不读 `migration/reviewed/`；输出固定 `semantic-coverage-ledger.json` + `semantic-coverage-summary.json`（:220–222）。
- 未登记 key → `UNREVIEWED`（:154–155）；`validateResolution`（:278–314）：`MIGRATED` 需 target + testEvidence；`PHASE_13_COMPAT` / `DROP_PENDING` / `INTENTIONAL_DROP` 只需 decision；`MODERN_REPLACEMENT` 需 target + decision + testEvidence；重复 key 报错（:134–138）。
- `reviewed` 由 `ReviewedContentGenerator` 消费生成 core 生成物（`tools/migration/build.gradle:178–198`）；`resolutions` 由 `generateSemanticCoverage` / `verifySemanticCoverage` 消费（`:310–330`）。两者是独立登记面。
- 既有登记：`migration/resolutions/017-t128-recipes-potions.json`（99 条 Potions，= `batch-006-potions-fluids.json` 的 99 个 key，一一对应，MIGRATED）；`migration/resolutions/018-t128-recipes-food.json`（1 条 Food = L742 = `batch-007-food-fluids.json` 的 1 个 key，MIGRATED）。其余 reviewed 覆盖（123 Food + 249 Potions）没有对应 resolution。
- `verifySemanticCoverage` 只做「重新生成的 ledger/summary 与已跟踪文件 byte-compare」（`SemanticCoverageGenerator.java:463–476`）；Phase 12 出口门另为 `verifyPhase12Coverage`（`build.gradle:359–368`）。因此该 verify PASS 不代表 reviewed 已登记。
- 归属：`docs/coordination/CLAIMS.md:14`（规则 6）与 B00 行：**聚合账本由 B00 恢复 owner 暂管**；`docs/coordination/windows/B06.md` 明确本阶段不写 `migration/resolutions/**`、`migration/generated/**`。
- 当前全局 summary（`migration/generated/semantic-coverage-summary.json`）：terminal 5465 / partial 2898 / unreviewed 20756 / pending 23654 / `coverageBasisPoints` 1876 / `reviewedBasisPoints` 2872 / `complete:false`。

### 2.4 文档引用勘误
- 任务书写的 `PARITY_MATRIX.md`「180/181 行」是旧行号；当前 `docs/reference/PARITY_MATRIX.md` 的 Bulk recipe generation 行是 **第 187 行**、Phase 12 semantic inventory closure 行是 **第 191 行**（185/186 为 inventory/fluid 背景）。
- `PARITY_MATRIX.md:191` 的「2,402 terminal / 1,290 partial / 25,427 unreviewed」是 T127C 历史快照；当前 summary 见 §2.3。`PARITY_MATRIX.md:187` 的「253 / 303 deferred」与当前 ledger 一致。
- `docs/reference/DECISIONS.md:364`（D128）明确：`This decision does not unlock the optional external-fluid Poison row, any of the 252 item-to-fluid Distillery rows…` 及 `Resolution 017 contains only the 99 migrated keys; the other 253 Potions keys and all 304 unaudited Food keys remain deferred.`

## 3. Food 180 条逐行诊断

### 3.1 RM map 分布（180 条）

| RM map | 条数 |
| --- | ---: |
| Mixer | 66 |
| Fermenter | 32 |
| Distillery | 15 |
| Coagulator | 13 |
| Mortar | 8 |
| Juicer | 7 |
| Bath | 6 |
| Squeezer | 6 |
| Injector | 6 |
| Press | 5 |
| Centrifuge | 4 |
| Drying | 3 |
| Shredder | 2 |
| Slicer | 2 |
| Compressor | 1 |
| RollingMill | 1 |
| Boxinator | 1 |
| Autoclave | 1 |
| CryoMixer | 1 |

合计 180。

### 3.2 blocked-by 分类与可实施性

| blocked-by | 行数 | 定义 / 源码依据 | rule-catalog / deferred | 可实施性 |
| --- | ---: | --- | --- | --- |
| loop-context | 43 | 调用在 for 循环体内，运行期枚举集合 | 43 / 0 | C |
| aEvent-listener | 54 | IOreDictListenerEvent / TwoNames 回调内，输入为 aEvent.mStack | 54 / 0 | C |
| mat-material-form | 57 | material-form 物品：OM.dust / OP.stick.mat / 前缀 .mat(MT.X,n) | 57 / 0 | B |
| item-symbol-binding | 4 | IL.Food_* / ST.make(Items.*) 物品符号（L664/692/694/695） | 4 / 0 | B |
| fluid-map-parity | 2 | 纯流体静态配方（L567/L603），fluid 身份齐全，仅缺 reviewed 记录 | 2 / 0 | A |
| missing-fluid-identity | 14 | 依赖未迁移流体（fluid-catalog alias=PHASE_13_COMPAT, target 空, D072） | 0 / 14 | C |
| external-mod-output | 6 | 输出物品依赖外部模组存在性（getFirstOre / FR_ / HaC_ / MD.TiC） | 0 / 6 | C |

- 对账：`43 + 54 + 57 + 4 + 2 + 14 + 6 = 180`；各类两两不交、并集 = 180 个 UNREVIEWED sourceLine。
- 归类口径：按主因**单标签**归类。部分行同时满足多个定义（如 L247、L322、L523、L524 既在 `addListener` 回调内、又在 `for` 循环体内），表中统一归入 loop-context；因此分类计数是互斥分区，不代表多重定义的并集。
- 可实施性：**A** = 静态可直译、fluid 身份齐全（2 条）；**B** = 需 material-form / item-symbol 共享通道（61 条）；**C** = 运行期循环/事件或缺失流体/外部模组前置（117 条）。`2 + 61 + 117 = 180`。
- 注：`ST.tag(0)` 在 180 条中有 12 行（L313、559–565、567、575、647、649），但 batch-018 已把 `ST.tag(0)` 审为 `selector: 0`（如 L614 记录 `selector: 0`），**不构成阻塞**。
- 注：`CR.remove`（L651–652）不在 T120 304 条 inventory 内。

### 3.3 关键发现：180 条中 160 条已由 F05 运行时规则目录实现，20 条为显式延期
- `core/.../rule/Food*RuleCatalog` 通过 `FoodRecipeSource` 记录 `sourceEntryKey`；将其中 16-hex 尾码与 ledger key 后缀 join，命中 **160 个 distinct sourceLine（全在 180 内，与 124 reviewed 覆盖 0 重叠）**。未命中的 20 行恰为 `P12_F05_COMPLETE_REPORT_2026-09-10.md:25–30` 的显式条件延期表（Food 304 = 284 migrated + 20 deferral + 0 gap；Potions 352 = 348 + 4 + 0）。`124 + 160 + 20 = 304`。
- 20 条延期行号：`307,309,311,394,395,396,397,575,647,649,655,674,675,676,679,681,684,686,689,691`（与 F05 报告 L45 一致）。
- 运行时接线：`neoforge/.../recipe/FoodProcessingDomain.java:19–30` 注册 `f05_food`（FoodFish/FoodMaterial/FoodPotion/FoodCanning）与 `f05_crops`（FoodItemRuleCatalog / FoodCropRuleCatalog expand）；`core/.../recipe/StarterFluidProcessingRecipes.java:26–33` 同时挂 `GeneratedReviewedFluidProcessingRecipes.all()` 与 `FoodFluidRuleCatalog.all()`。
- 因此这 160 条若再写成 reviewed 批次会产生**重复注册**（同一能力两个通道）；要转 ledger reviewed 需先做去重/撤下决策（见 §5）。

### 3.4 180 条逐行表

列：序号 | legacy 行号 | sourceEntryKey | RM map | blocked-by | 当前实现通道 | 可实施性 | 前置 / 决策。

| # | 行 | sourceEntryKey | map | blocked-by | 当前实现 | 可实施性 | 前置 / 决策 |
| ---: | ---: | --- | --- | --- | --- | --- | --- |
| 1 | 57 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-57-c17-addrecipe1-f0aed86ddb50b603` | Compressor | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 2 | 61 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-61-c15-addrecipe1-619dda2be1fc4e94` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 3 | 62 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-62-c15-addrecipe1-5facc2357fcfdce4` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 4 | 63 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-63-c15-addrecipe1-287f2e96524307f5` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 5 | 64 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-64-c15-addrecipe1-07fd5f0dc88be948` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 6 | 65 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-65-c15-addrecipe1-9aaf3d8f489b975b` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 7 | 66 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-66-c15-addrecipe1-ed0649a1b808aa8a` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 8 | 67 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-67-c15-addrecipe1-5fd3df3048ca6046` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 9 | 68 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-68-c15-addrecipe1-4604c80c5b64479c` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 10 | 69 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-69-c15-addrecipe1-fe9177f1bc3db4fa` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 11 | 70 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-70-c15-addrecipe1-9e72ee9b2f90fb14` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 12 | 71 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-71-c15-addrecipe1-d8b9601378d1ace3` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 13 | 72 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-72-c15-addrecipe1-5f225b2dc0d14a0c` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 14 | 73 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-73-c15-addrecipe1-300057673f464915` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 15 | 74 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-74-c15-addrecipe1-5e22fb8627d28220` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 16 | 76 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-76-c15-addrecipe1-2125508ca81b79b3` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 17 | 77 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-77-c15-addrecipe1-9328eb584755ca64` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 18 | 78 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-78-c15-addrecipe1-413fdefa59650f7b` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 19 | 79 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-79-c15-addrecipe1-fb7891142297443f` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 20 | 80 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-80-c15-addrecipe1-eab620b452625241` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 21 | 81 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-81-c15-addrecipe1-cbd6e9de3b4ee56c` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 22 | 82 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-82-c15-addrecipe1-63d6b1406332e1ee` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 23 | 83 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-83-c15-addrecipe1-59ab521aa8cd4077` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 24 | 84 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-84-c15-addrecipe1-5f175c5dd48283cb` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 25 | 85 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-85-c15-addrecipe1-97fbb8907c0eee2e` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 26 | 86 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-86-c15-addrecipe1-4544cfda1e16d705` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 27 | 87 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-87-c15-addrecipe1-196f23ea98a68bb1` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 28 | 88 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-88-c15-addrecipe1-b5384f2c56291e20` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 29 | 89 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-89-c15-addrecipe1-26e0ff1ae553e6bf` | Fermenter | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 30 | 125 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-125-c24-addrecipe1-87e51d2696a7ee80` | Shredder | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 31 | 126 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-126-c24-addrecipe1-af791d6a07f9dd5f` | Mortar | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 32 | 130 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-130-c24-addrecipe2-af701bc729161d7d` | Slicer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 33 | 132 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-132-c24-addrecipe1-fd67b85a75c4ed6a` | Shredder | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 34 | 133 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-133-c24-addrecipe1-50ff2e2c025edbd7` | Mortar | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 35 | 139 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-139-c24-addrecipe1-6885ee1b947eb1b7` | RollingMill | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 36 | 140 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-140-c24-addrecipe2-49446bdb1ce2868f` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 37 | 141 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-141-c24-addrecipe2-f1e87f35e74626a6` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 38 | 142 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-142-c24-addrecipe2-38732385314ca504` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 39 | 143 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-143-c24-addrecipe2-7ec6be679c79d3de` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 40 | 146 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-146-c24-addrecipe2-2000eeaf53c9cbf1` | Press | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 41 | 147 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-147-c24-addrecipe2-d86c2bbbc8983d06` | Press | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 42 | 148 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-148-c24-addrecipe2-9150b49a894c76e7` | Press | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 43 | 149 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-149-c24-addrecipe2-dfd8b0d4710eb9d3` | Press | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 44 | 152 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-152-c24-addrecipe2-34dea15779d8073c` | Press | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 45 | 155 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-155-c24-addrecipe1-5b9ae84f71c18d7b` | Bath | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 46 | 156 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-156-c24-addrecipe2-8880bae0aa8787f1` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 47 | 189 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-189-c12-addrecipe2-7a7437577c6da10c` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 48 | 231 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-231-c24-addrecipe2-db66291f6f40c0ea` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 49 | 245 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-245-c24-addrecipe2-beab92e8d502311b` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 50 | 247 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-247-c24-addrecipe2-9c1290d1edf42d61` | Boxinator | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 51 | 255 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-255-c24-addrecipe2-4c5317ab578a0700` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 52 | 259 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-259-c24-addrecipe2-dc415a647428623c` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 53 | 264 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-264-c24-addrecipe1-c5a8846399b41263` | Centrifuge | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 54 | 265 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-265-c24-addrecipe1-4a433310e88662b0` | Squeezer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 55 | 266 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-266-c24-addrecipe1-dbc34ef33727ba0b` | Juicer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 56 | 267 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-267-c24-addrecipe1-630869967e0994ee` | Mortar | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 57 | 271 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-271-c24-addrecipe1-4d47f8e6edda54a6` | Centrifuge | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 58 | 272 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-272-c24-addrecipe1-a9b29b8a86f104b6` | Squeezer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 59 | 273 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-273-c24-addrecipe1-55ab92c632094d5d` | Juicer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 60 | 274 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-274-c24-addrecipe1-de192636c1499ae6` | Mortar | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 61 | 297 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-297-c24-addrecipe2-1a3f311554e806f4` | Slicer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 62 | 307 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-307-c24-addrecipe1-680691cd52c0efbd` | Bath | missing-fluid-identity | deferred | C | FL.Water_Hot（alias PHASE_13_COMPAT/D072） |
| 63 | 309 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-309-c24-addrecipe1-bd862168de308889` | Bath | missing-fluid-identity | deferred | C | FL.Hot_Water（PHASE_13_COMPAT/D072） |
| 64 | 311 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-311-c24-addrecipe1-2a404db02c0c45c0` | Bath | missing-fluid-identity | deferred | C | FL.Water_Boiling（PHASE_13_COMPAT/D072） |
| 65 | 312 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-312-c24-addrecipe1-6d9f42183457165b` | Bath | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 66 | 313 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-313-c24-addrecipe2-e5089b584a8bb095` | Autoclave | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 67 | 314 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-314-c24-addrecipe1-6669f01acfbd8a54` | Juicer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 68 | 315 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-315-c24-addrecipe1-d0bedbd2c69352fe` | Centrifuge | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 69 | 322 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-322-c24-addrecipe2-328b184f9915f14c` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 70 | 354 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-354-c17-addrecipe1-e71ceeddfc782b70` | Fermenter | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 71 | 355 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-355-c14-addrecipe1-dd65cea819025c58` | Mortar | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 72 | 357 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-357-c17-addrecipe1-8a5f8679e5467b65` | Fermenter | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 73 | 364 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-364-c31-addrecipe1-03692cc6e8fcc037` | Mortar | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 74 | 376 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-376-c14-addrecipe1-252c07fbcd6a8f0a` | Mortar | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 75 | 384 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-384-c31-addrecipe1-dba6206f9e5ac47a` | Mortar | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 76 | 394 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-394-c13-addrecipex-50f70416d8d78c13` | Mixer | missing-fluid-identity | deferred | C | FL.Sludge（PHASE_13_COMPAT/D072）+ 输入 IL.IC2_Scrap |
| 77 | 395 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-395-c13-addrecipex-27683b8f6f5b18d3` | Mixer | missing-fluid-identity | deferred | C | FL.Sludge + IL.IC2_Scrap |
| 78 | 396 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-396-c13-addrecipex-a34cb2f2dba87259` | Mixer | missing-fluid-identity | deferred | C | FL.Sludge + IL.IC2_Scrap |
| 79 | 397 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-397-c13-addrecipex-e5ed068611606770` | Mixer | missing-fluid-identity | deferred | C | FL.Sludge + IL.IC2_Scrap |
| 80 | 412 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-412-c16-addrecipe1-b06114b1808641b9` | Squeezer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 81 | 413 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-413-c16-addrecipe1-f341e980e678210d` | Juicer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 82 | 430 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-430-c16-addrecipe1-07aa85bdb2753a8b` | Bath | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 83 | 519 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-519-c20-addrecipe2-8a0d673fd8acd6a0` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 84 | 523 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-523-c20-addrecipex-05910f6f02ef602a` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 85 | 524 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-524-c20-addrecipex-0a325ce8598f9ee2` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 86 | 529 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-529-c20-addrecipe2-6e9f2429926bdd3d` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 87 | 530 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-530-c20-addrecipe2-c328a68c0b627271` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 88 | 536 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-536-c20-addrecipe1-7faa0313a56bbec2` | Squeezer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 89 | 537 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-537-c20-addrecipe1-82fc4ad7c3c7ac8b` | Juicer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 90 | 541 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-541-c20-addrecipe1-581eea28c06dad92` | Squeezer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 91 | 542 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-542-c20-addrecipe1-3a4aeb076da6623b` | Juicer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 92 | 546 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-546-c20-addrecipe1-1c13541ce6595593` | Mixer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 93 | 547 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-547-c20-addrecipe1-431d5d6afe1ed7f0` | Squeezer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 94 | 548 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-548-c20-addrecipe1-a03e92ab5fb4f8b5` | Juicer | aEvent-listener | rule-catalog | C | 运行期 oreDict 事件参数；已 rule-catalog 实现；不可静态 reviewed |
| 95 | 555 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-555-c19-addrecipe1-335f281cbbbc9e94` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 96 | 559 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-559-c19-addrecipe1-61f50af8cb5e5ef1` | Distillery | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 97 | 560 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-560-c19-addrecipe1-d26669e4eca80644` | Distillery | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 98 | 561 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-561-c19-addrecipe1-38a8a6e0ce3484ed` | Distillery | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 99 | 562 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-562-c19-addrecipe1-c152ff84db4b7ccb` | Distillery | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 100 | 563 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-563-c19-addrecipe1-cd43e6e7e4afdffb` | Distillery | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 101 | 564 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-564-c19-addrecipe1-2f9ff3fea02f36e2` | Distillery | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 102 | 565 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-565-c19-addrecipe1-636bff615b2f3b8a` | Distillery | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 103 | 567 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-567-c19-addrecipe1-923871ce9367cbea` | Distillery | fluid-map-parity | rule-catalog | A | fluid 身份齐全、静态；已 rule-catalog 实现；转 reviewed 需去重 |
| 104 | 575 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-575-c19-addrecipe1-6b18457343fe7e45` | Distillery | missing-fluid-identity | deferred | C | FL.Sap（PHASE_13_COMPAT/D072）+ 非默认 flags T,T,F,F,F |
| 105 | 576 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-576-c19-addrecipe1-4498f7741532f201` | Distillery | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 106 | 577 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-577-c19-addrecipe1-60bbe73a23fb9005` | Distillery | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 107 | 578 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-578-c19-addrecipe1-8372b09f44919273` | Distillery | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 108 | 579 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-579-c19-addrecipe1-5d01597198b8c635` | Distillery | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 109 | 582 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-582-c19-addrecipe1-d1215b402af84f9c` | Distillery | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 110 | 583 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-583-c19-addrecipe1-b795d0cfe32b6fc5` | Distillery | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 111 | 586 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-586-c19-addrecipe1-43f1358996a7a062` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 112 | 588 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-588-c19-addrecipe1-b7e1edc154c5e131` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 113 | 589 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-589-c19-addrecipe1-d3f7340d4cb1ffdf` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 114 | 590 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-590-c19-addrecipe1-53158603b0573b35` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 115 | 592 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-592-c19-addrecipe1-f609a547c0e28315` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 116 | 593 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-593-c19-addrecipe1-27848b7409a63d94` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 117 | 594 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-594-c19-addrecipe1-6167300a9e94a4a2` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 118 | 596 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-596-c19-addrecipe1-e77fe9fbac3f5945` | Injector | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 119 | 597 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-597-c19-addrecipe1-f37a36a1f402deb0` | Injector | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 120 | 598 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-598-c19-addrecipe1-189beba6af63a459` | Injector | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 121 | 599 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-599-c19-addrecipe1-7a18e3a26f8e22ed` | Injector | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 122 | 601 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-601-c19-addrecipe0-5efc42e728df123f` | Injector | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 123 | 603 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-603-c19-addrecipe0-f99abbdefd0ad609` | Injector | fluid-map-parity | rule-catalog | A | fluid 身份齐全、静态；已 rule-catalog 实现；转 reviewed 需去重 |
| 124 | 647 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-647-c19-addrecipe1-72cf97438c8e6457` | Fermenter | missing-fluid-identity | deferred | C | FL.Wine_Fortified（binnie.winefortified；PHASE_13_COMPAT/D072） |
| 125 | 649 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-649-c19-addrecipe1-7c7b25eda0a1d7d5` | Fermenter | missing-fluid-identity | deferred | C | FL.Wine_Fruit（binnie.juice；PHASE_13_COMPAT/D072） |
| 126 | 655 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-655-c23-addrecipe0-9e889a1986500f45` | Drying | missing-fluid-identity | deferred | C | FL.Sap（PHASE_13_COMPAT/D072） |
| 127 | 656 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-656-c23-addrecipe0-9c1820de9497c800` | Drying | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 128 | 657 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-657-c23-addrecipe0-5e5c80501f807bb3` | Drying | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 129 | 664 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-664-c23-addrecipe0-66fcfd935da19767` | Centrifuge | item-symbol-binding | rule-catalog | B | IL.Food_* 绑定；已 rule-catalog 实现；转 reviewed 需去重 |
| 130 | 666 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-666-c23-addrecipe1-bf6bd8729672c47e` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 131 | 667 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-667-c23-addrecipe1-b4eec25a0178a946` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 132 | 668 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-668-c23-addrecipe1-f311f2403a0e6a4f` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 133 | 669 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-669-c23-addrecipe1-38dccba8ed4ad0c9` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 134 | 670 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-670-c23-addrecipe1-33b4f35e12cb7b8e` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 135 | 674 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-674-c23-addrecipe0-d6c6cb98943f47ff` | Coagulator | external-mod-output | deferred | C | 输出 getFirstOre("dropHoney")（外部注册门控） |
| 136 | 675 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-675-c23-addrecipe0-7daf67e17ce42f07` | Coagulator | external-mod-output | deferred | C | 输出 getFirstOre("dropHoney")（外部注册门控） |
| 137 | 676 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-676-c23-addrecipe0-54e5986d80b22787` | Coagulator | external-mod-output | deferred | C | 输出 getFirstOre("dropHoney")（外部注册门控） |
| 138 | 679 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-679-c23-addrecipe0-f163130bdf8d4851` | Coagulator | external-mod-output | deferred | C | 输出 getFirstOre("dropHoneydew")（外部注册门控） |
| 139 | 681 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-681-c23-addrecipe0-408e0e836bf73b75` | Coagulator | external-mod-output | deferred | C | 输出 IL.FR_Royal_Jelly / IL.HaC_Royal_Jelly（外部模组） |
| 140 | 684 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-684-c23-addrecipe0-83e219fdcdc1c329` | Coagulator | external-mod-output | deferred | C | 输出 MD.TiC materials:36（Tinkers） |
| 141 | 686 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-686-c23-addrecipe0-e26f7825884bc08d` | Coagulator | missing-fluid-identity | deferred | C | FL.Blood（PHASE_13_COMPAT/D072）+ 输出 MD.TiC strangeFood |
| 142 | 689 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-689-c23-addrecipe0-750da9348c7375e7` | Coagulator | missing-fluid-identity | deferred | C | FL.Slime_Pink（PHASE_13_COMPAT/D072） |
| 143 | 691 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-691-c23-addrecipe0-26eb84c55750f749` | Coagulator | missing-fluid-identity | deferred | C | FL.Slime_Blue（slime.blue；PHASE_13_COMPAT/D072） |
| 144 | 692 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-692-c23-addrecipe0-653e8fea2dfc7d2b` | Coagulator | item-symbol-binding | rule-catalog | B | ST.make(Items.slime_ball) 绑定；已 rule-catalog 实现；转 reviewed 需去重 |
| 145 | 694 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-694-c23-addrecipe0-e8d8820240b68125` | Coagulator | item-symbol-binding | rule-catalog | B | IL.Food_* 绑定；已 rule-catalog 实现；转 reviewed 需去重 |
| 146 | 695 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-695-c23-addrecipe0-acb35e6e9e7e48ec` | Coagulator | item-symbol-binding | rule-catalog | B | IL.Food_* 绑定；已 rule-catalog 实现；转 reviewed 需去重 |
| 147 | 696 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-696-c23-addrecipe0-1b475a2074b97886` | Coagulator | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 148 | 720 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-720-c23-addrecipe2-51285d74a285ea22` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 149 | 721 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-721-c23-addrecipe2-04492dc5b08e681c` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 150 | 722 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-722-c23-addrecipe2-833ddc0163d6b4ea` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 151 | 723 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-723-c23-addrecipe2-ab1401418273cb30` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 152 | 725 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-725-c23-addrecipe1-3a742f902938a9d8` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 153 | 729 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-729-c23-addrecipe2-af02d18a197b47c6` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 154 | 730 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-730-c23-addrecipe2-5b99471b0cbf9dbd` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 155 | 731 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-731-c23-addrecipe2-5343442529919824` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 156 | 733 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-733-c23-addrecipe2-00c9639851e07c38` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 157 | 734 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-734-c23-addrecipe2-6c8b24ed7f13faa7` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 158 | 735 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-735-c23-addrecipe2-91a9c23d68021107` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 159 | 736 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-736-c23-addrecipe2-733ac4dcb9a58b4b` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 160 | 737 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-737-c23-addrecipe2-6e079453df4db5e5` | Mixer | mat-material-form | rule-catalog | B | material-form item；已 rule-catalog 实现；转 reviewed 需 universal 形态支持 + 去重 |
| 161 | 747 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-747-c23-addrecipe1-1e4e8f78dd0ef9cc` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 162 | 750 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-750-c23-addrecipe1-f2b6e09f083a23bb` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 163 | 753 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-753-c23-addrecipe1-0765487ca7204912` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 164 | 756 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-756-c23-addrecipe1-f13e3c29c96dc00c` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 165 | 757 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-757-c23-addrecipe1-d797947d6838d564` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 166 | 758 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-758-c23-addrecipe1-3d323e5f21b55d32` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 167 | 759 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-759-c23-addrecipe1-f715021a1951149d` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 168 | 762 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-762-c23-addrecipe1-884bdf583dc6e0dc` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 169 | 763 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-763-c23-addrecipe1-2ce7fade9f70e06c` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 170 | 764 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-764-c23-addrecipe1-d0025d8689311f9c` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 171 | 765 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-765-c23-addrecipe1-3d692c91f203dbbb` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 172 | 766 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-766-c23-addrecipe1-a677c465a821a986` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 173 | 767 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-767-c23-addrecipe1-ccbf77ebe6b43b2f` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 174 | 768 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-768-c23-addrecipe1-ce7a0a16a7a40670` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 175 | 771 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-771-c23-addrecipe2-843229f3d7011bab` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 176 | 772 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-772-c23-addrecipe1-080a7312023c28c1` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 177 | 775 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-775-c23-addrecipe1-cc46c6abab4e7f09` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 178 | 776 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-776-c23-addrecipe2-d5257f360abf18b9` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 179 | 828 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-828-c23-addrecipe0-df31688b6bb4f5b8` | Mixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |
| 180 | 829 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-829-c23-addrecipe0-7dcaa5b97420bec8` | CryoMixer | loop-context | rule-catalog | C | 运行期循环枚举；已 rule-catalog 实现；转 reviewed 需去重决策 |

## 4. Potions 剩余 4 条逐条诊断

### 4.1 逐条表

| 行 | sourceEntryKey | RM map | 门控 | blocked-by | 可实施 | 上下文 |
| ---: | --- | --- | --- | --- | --- | --- |
| 159 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-159-c16-addrecipe1-8a43597eef1ef6dd` | RM.Distillery | L158 行末 `if (FL.Poison.exists())` 仅门控本行 | missing-fluid-identity（FL.Poison / "poison"） | 否（需决策） | Distillery；EUt 16 / 48t；位于 tStack 循环内；poison 750→potion 750 |
| 274 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-274-c16-addrecipe1-51de899c0d232a4d` | RM.Distillery | L273 行末 `if (FL.Poison.exists())` 仅门控本行 | missing-fluid-identity（FL.Poison / "poison"） | 否（需决策） | Distillery；EUt 16 / 48t；位于 tStack 循环内；poison 750→potion 750 |
| 311 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-311-c16-addrecipe1-537cb76b9cf5176e` | RM.Distillery | L310 行末 `if (FL.Poison.exists())` 仅门控本行 | missing-fluid-identity（FL.Poison / "poison"） | 否（需决策） | Distillery；EUt 16 / 48t；位于 tStack 循环内；poison 750→potion 750 |
| 402 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-402-c15-addrecipe1-57c1ce39440b1668` | RM.Fermenter | L401 行末 `if (FL.Poison.exists())` 仅门控本行 | missing-fluid-identity（FL.Poison / "poison"） | 否（需决策） | Fermenter 顶层、无循环；ST.tag(0)→selector 0；EUt 16 / 128t；poison 50→potion.harm 10 |

### 4.2 legacy 上下文（`legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Potions.java`）
```java
158: RM.Distillery.addRecipe1(T, 16, 48, tStack, FL.Potion_Poison_1LD .make(750), FL.Potion_Harm_1D .make(750), ZL_IS); if (FL.Poison.exists())
159: RM.Distillery.addRecipe1(T, 16, 48, tStack, FL.Poison .make(750), FL.Potion_Harm_2 .make(750), ZL_IS);
273: ... if (FL.Poison.exists())
274: RM.Distillery.addRecipe1(T, 16, 48, tStack, FL.Poison .make(750), FL.Potion_Poison_1 .make(750), ZL_IS);
310: ... if (FL.Poison.exists())
311: RM.Distillery.addRecipe1(T, 16, 48, tStack, FL.Poison .make(750), FL.Potion_Poison_2S .make(750), ZL_IS);
401: ... if (FL.Poison.exists())
402: RM.Fermenter.addRecipe1(T, 16,128, ST.tag(0), FL.Poison .make(50), FL.Potion_Harm_2 .make(10), ZL_IS);
```
- Java 的 `if (cond) stmt;` 无花括号只约束紧随的 1 条语句；4 处 `if (FL.Poison.exists())` 都在前一行行末，只门控本行。
- 外层作用域：L159 在 L109 的 `for (ItemStack tStack : ST.array(...fermented_spider_eye...))` 循环内；L274 在 L236 的 redstone dust 循环内；L311 在 L291 的 gunpowder dust 循环内；L402 在 `run()` 顶层、无循环。同循环兄弟行已 reviewed，说明循环本身不是阻塞。

### 4.3 FL.Poison 证据
- `legacy-reference/src/main/java/gregapi/data/FL.java:53`：`public enum FL {`；`:466`：`, Poison ("poison" , SIMPLE, LIQUID, BATH)`（枚举常量，隐式 `public static final`）。
- `FL.java:601–602` / `:652`：`fluid() { return fluid_(mName); }`、`exists() { return fluid() != null; }`、`fluid_(name) = FluidRegistry.getFluid(name)` → 读取“是否有外部/兼容注册的 `poison` 流体”。
- GT6 自身不创建 `poison`（Loader_Fluids 无 create；仅 Aether/BoP 兼容分支与 recipe 引用）；`migration/resolutions/004-t127c-fluids.json:2367–2371` 将其定为 `PHASE_13_COMPAT` / `D072`。
- 现代 fluid catalog：`fluid-catalog.json` 的 `aliases` 中 `legacyId: "poison"` → `{sourceEntryKey: "fluids/poison-83247d53e6c1881b", resolution: "PHASE_13_COMPAT", target: "", decision: "D072"}`（实测）；owned 流体 0 条 legacyNames 含 `poison`。9 个 `gt6modern:potion_poison*` 是药水变体，不是 `FL.Poison`。

### 4.4 可实施性与前置决策
- 现状**不可实施**：4 条都需要一个现代 owned `poison` 流体作为输入；没有任何 reviewed/resolutions 决定创建它（batch-006/017/019/020 的 domain 明确 defer 这 4 行）。
- 前置决策（三选一，需 Owner / 后续窗口）：① 维持 `PHASE_13_COMPAT`（D072）→ 以终态 resolution（`PHASE_13_COMPAT` / `DROP_PENDING` / `INTENTIONAL_DROP`，需 decision）登记到 resolutions 才能把 ledger `UNREVIEWED` 清掉；② 将 `poison` 提升为 GT6-owned 现代流体（新 D-record 覆盖/修订 D072，重生成 T127C fluid catalog 与 NeoForge 注册，可能连带桶/容器语义与测试）；③ `MODERN_REPLACEMENT` 映射到既有流体（需 target + decision + testEvidence，会改变玩法语义）。
- 若走实施：L159/274/311 参照同循环已 reviewed 兄弟行的 `gt6modern:distillery` 通道；L402 参照 D128 的 Fermenter 通道（`ST.tag(0)→selector 0`、`16 HU/t`、输入 poison 50 mB、输出 potion.harm 10 mB、duration 128）。

## 5. 下一批可落库 reviewed 配方提案

### 5.1 决定前提
- 180 条中 160 条已由 F05 规则目录实现（§3.3），20 条是显式条件延期。**没有「可立即新增且不与现有规则重复」的 reviewed 配方**。
- 直接把这 160 条写进 reviewed 会造成重复注册：`StarterFluidProcessingRecipes.all()` 同时合并 `GeneratedReviewedFluidProcessingRecipes` 与 `FoodFluidRuleCatalog`，`FoodProcessingDomain` 已注册 `f05_food`；`UniversalProcessingRecipeManager.java:225–230` 还会把 `FluidProcessingRecipe` 转成 `UniversalProcessingRecipe`（且 `itemOutputs` 传空 `List.of()`）。
- 若走 `fluid_processing_recipes`：只支持 fluid 输入 + fluid / `MaterialFormStack` item 输出；不支持任意 item 输入，且其 `item_outputs` 在 UniversalRecipeIndex 转换时被丢弃（所以带 item 输出/输入的只能走 `universal_recipes`）。

### 5.2 批次 A（推荐，先落库：账本登记，无新配方）
- 内容：`migration/reviewed/batch-018-food-fluids.json` 的 **123 条**（`kind: fluid-processing-recipes`，`APPROVED_FOR_GENERATION`，已在生成链产物 `GeneratedReviewedFluidProcessingRecipes` 中）；目标通道 **fluid_processing_recipes**。
- 所需共享文件：`migration/resolutions/018-t128-recipes-food.json`（追加 123 条 MIGRATED：target + testEvidence + evidence；或新建 resolution 文件并在 `tools/migration/build.gradle` 注册——需 **B00 恢复 owner** 同意，CLAIMS 规则 6）；随后重生成 `migration/generated/semantic-coverage-ledger.json` 与 `migration/generated/semantic-coverage-summary.json`。
- 账本影响（逐条）：`UNREVIEWED −1`、`MIGRATED +1`、`terminalEntryCount +1`、`unreviewedEntryCount −1`、`pendingEntryCount −1`。
- 合计（123 条）：Food `MIGRATED 1→124`、`UNREVIEWED 303→180`；全局 `terminal 5465→5588`、`unreviewed 20756→20633`、`pending 23654→23531`、`MIGRATED 4244→4367`、`coverageBasisPoints 1876→1919`、`reviewedBasisPoints 2872→2914`（`floor(n*10000/29119)` 复算）；`resolutionBatchCount` 追加到 018 则仍 45，新建文件则 45→46。
- 精确清单见附录 A（123 行，line / map / sourceEntryKey）。

### 5.3 批次 B（条件性：若产品窗口决定把 F05 规则目录覆盖的 160 条并入 reviewed 账本）
- 首批静态候选 **30 条** = `recipe-catalog.json` status=resolved ∩ rule-catalog 160（两行延期的 resolved 575/655 不在内）。
- 通道：L567、L603 为纯流体 → `fluid_processing_recipes`；其余 28 条含 item 输入/输出 → `universal_recipes`（fluid 通道不支持任意 item 输入且会丢 item_outputs）。

| 行 | sourceEntryKey | map | 建议通道 | 现状 |
| ---: | --- | --- | --- | --- |
| 555 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-555-c19-addrecipe1-335f281cbbbc9e94` | Mixer | universal_recipes | 已在 Food*RuleCatalog |
| 559 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-559-c19-addrecipe1-61f50af8cb5e5ef1` | Distillery | universal_recipes | 已在 Food*RuleCatalog |
| 560 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-560-c19-addrecipe1-d26669e4eca80644` | Distillery | universal_recipes | 已在 Food*RuleCatalog |
| 561 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-561-c19-addrecipe1-38a8a6e0ce3484ed` | Distillery | universal_recipes | 已在 Food*RuleCatalog |
| 562 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-562-c19-addrecipe1-c152ff84db4b7ccb` | Distillery | universal_recipes | 已在 Food*RuleCatalog |
| 563 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-563-c19-addrecipe1-cd43e6e7e4afdffb` | Distillery | universal_recipes | 已在 Food*RuleCatalog |
| 564 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-564-c19-addrecipe1-2f9ff3fea02f36e2` | Distillery | universal_recipes | 已在 Food*RuleCatalog |
| 565 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-565-c19-addrecipe1-636bff615b2f3b8a` | Distillery | universal_recipes | 已在 Food*RuleCatalog |
| 567 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-567-c19-addrecipe1-923871ce9367cbea` | Distillery | fluid_processing_recipes | 已在 Food*RuleCatalog |
| 576 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-576-c19-addrecipe1-4498f7741532f201` | Distillery | universal_recipes | 已在 Food*RuleCatalog |
| 577 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-577-c19-addrecipe1-60bbe73a23fb9005` | Distillery | universal_recipes | 已在 Food*RuleCatalog |
| 578 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-578-c19-addrecipe1-8372b09f44919273` | Distillery | universal_recipes | 已在 Food*RuleCatalog |
| 579 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-579-c19-addrecipe1-5d01597198b8c635` | Distillery | universal_recipes | 已在 Food*RuleCatalog |
| 603 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-603-c19-addrecipe0-f99abbdefd0ad609` | Injector | fluid_processing_recipes | 已在 Food*RuleCatalog |
| 656 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-656-c23-addrecipe0-9c1820de9497c800` | Drying | universal_recipes | 已在 Food*RuleCatalog |
| 657 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-657-c23-addrecipe0-5e5c80501f807bb3` | Drying | universal_recipes | 已在 Food*RuleCatalog |
| 664 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-664-c23-addrecipe0-66fcfd935da19767` | Centrifuge | universal_recipes | 已在 Food*RuleCatalog |
| 666 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-666-c23-addrecipe1-bf6bd8729672c47e` | Mixer | universal_recipes | 已在 Food*RuleCatalog |
| 667 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-667-c23-addrecipe1-b4eec25a0178a946` | Mixer | universal_recipes | 已在 Food*RuleCatalog |
| 668 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-668-c23-addrecipe1-f311f2403a0e6a4f` | Mixer | universal_recipes | 已在 Food*RuleCatalog |
| 669 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-669-c23-addrecipe1-38dccba8ed4ad0c9` | Mixer | universal_recipes | 已在 Food*RuleCatalog |
| 670 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-670-c23-addrecipe1-33b4f35e12cb7b8e` | Mixer | universal_recipes | 已在 Food*RuleCatalog |
| 692 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-692-c23-addrecipe0-653e8fea2dfc7d2b` | Coagulator | universal_recipes | 已在 Food*RuleCatalog |
| 694 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-694-c23-addrecipe0-e8d8820240b68125` | Coagulator | universal_recipes | 已在 Food*RuleCatalog |
| 695 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-695-c23-addrecipe0-acb35e6e9e7e48ec` | Coagulator | universal_recipes | 已在 Food*RuleCatalog |
| 696 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-696-c23-addrecipe0-1b475a2074b97886` | Coagulator | universal_recipes | 已在 Food*RuleCatalog |
| 725 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-725-c23-addrecipe1-3a742f902938a9d8` | Mixer | universal_recipes | 已在 Food*RuleCatalog |
| 733 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-733-c23-addrecipe2-00c9639851e07c38` | Mixer | universal_recipes | 已在 Food*RuleCatalog |
| 735 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-735-c23-addrecipe2-91a9c23d68021107` | Mixer | universal_recipes | 已在 Food*RuleCatalog |
| 737 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-737-c23-addrecipe2-6e079453df4db5e5` | Mixer | universal_recipes | 已在 Food*RuleCatalog |

- 所需共享文件（均为后续 product 窗口范围，本阶段不写）：
  - `migration/reviewed/batch-023-food-universal.json`（新建，`kind: universal-recipes`，`APPROVED_FOR_GENERATION`）与/或 fluid 批次文件；
  - `core/src/main/java/org/gt6modern/core/recipe/generated/GeneratedReviewedUniversalRecipes.java`（现有 1074 条 → 1104 条，PART_COUNT 68→69）与/或 `GeneratedReviewedFluidProcessingRecipes.java`；
  - `neoforge/src/generated/resources/data/gt6modern/gt6modern/universal_recipes/<map>/f05_food_l<line>.json`（28 个新文件）；
  - `migration/generated/reviewed-universal-provenance.json`、`migration/generated/reviewed-content-manifest.json`（universalRecipeCount +28 / fluidRecipeCount +2 / payloadDigest / batchIds）；
  - `migration/resolutions/...` 新条目（B00 同意）+ 重生成 ledger/summary；
  - **去重前置**：必须同时移除/停用对应的 `Food*RuleCatalog` 条目（FoodDirectMaterialFluidRuleCatalog、FoodPostFluidMaterialRuleCatalog、FoodMaterialRuleCatalog 等，以及 FoodFluidRuleCatalog 的 L567/L603），否则重复注册——这是 core/neoforge 产品文件修改，须单独登记窗口。
- 账本影响（30 条）：`terminal 5465→5495`、`unreviewed 20756→20726`、`pending 23654→23624`、`MIGRATED 4244→4274`、`coverageBasisPoints 1876→1887`、`reviewedBasisPoints 2872→2882`。

### 5.4 20 条 deferred 的前置决策（当前不可落库）
- 14 条 `missing-fluid-identity`：307/309/311（Water_Hot / Hot_Water / Water_Boiling）、394–397（Sludge，另含 IC2_Scrap）、575/655（Sap；575 另有非默认 flags）、647/649（Wine_Fortified / Wine_Fruit）、686（Blood，另含 MD.TiC 输出）、689/691（Slime_Pink / Slime_Blue）→ 需对每个流体做「维持 PHASE_13_COMPAT/D072 终态登记 / 提升 owned / MODERN_REPLACEMENT」决策。
- 6 条 `external-mod-output`：674–676/679（getFirstOre dropHoney/dropHoneydew）、681（FR/HaC Royal Jelly）、684（MD.TiC materials:36）→ 需外部模组输出兼容决策（或终态 drop/PHASE_13_COMPAT 登记）。
- 每行精确 sourceEntryKey 见 §3.4 表。

### 5.5 历史风险线索（未在本次修）
- `migration/reviewed/*.json` 全量 700 个 distinct `sourceEntryKey` 中有 **195 个**出现在 >1 个 batch 文件里（同 key 跨 batch/file 通道重复；例如 potions L35 在 batch-015 与 batch-018-potions-universal），后续 product 窗口做 reviewed/ledger 对账时应一并复核（本次只记录，不改）。
- `UniversalProcessingRecipeManager.java:225–230`：FluidProcessingRecipe 转 UniversalProcessingRecipe 时 `itemOutputs/outputChances` 传空，fluid 通道的 item 输出在机器驱动路径被丢弃——带 item 输出条目只能走 universal_recipes。

## 6. 编译链证据（wslc 容器 `gt6-builder:21-jdk-node`）

（6351e28b1 复验受阻见 §6.1；已完成 2048a66d8 结果见 §6.2）

### 6.1 最新 main 6351e28b1 复验（受阻未完成）
- 本任务进行中 `main` 从 `2048a66d8` 前进到 `6351e28b1`（#1156/#1161/#1163/#1165），因此追加一次最新 main 复验。
- 已准备：`git archive --format=tar 6351e28b1` → `.tmp/b06-src-6351e28b1.tar`（280,954,880 B）；`git status --porcelain` 为空。
- 未完成原因：`mcp__wslc__*` 后端整体失去响应——`container_run` 30s 超时，随后 `list_containers` / `list_images` / `container_exec` / `container_inspect` 均 30s 超时，宿主直接跑 `wslc container list` 也无输出；持续约 8 分钟后仍未恢复。构建未启动、无新日志（`.tmp/b06-createMinecraftArtifacts-6351e28b1.log` 未产生）。
- 未重启 wslc 会话：重启 `wslcsession.exe`/`wsl --shutdown` 会连带销毁其他成员正在使用的容器 `gt6-main-build-be942f358`（非本任务容器）。
- 结论：编译链证据以 §6.2 的 `2048a66d8`（本阶段开工时 main，且为本任务分支的 merge 基线）为准；`6351e28b1` 复验留待 wslc 恢复后补跑（准备物 `.tmp/b06-src-6351e28b1.tar` 可直接复用）。

### 6.2 main 2048a66d8 复验（本任务已完成）
- 镜像 `gt6-builder:21-jdk-node`（image id c5125b827a39），容器内 JDK：Temurin-21.0.11+10。
- 源树：`git archive --format=tar 2048a66d8`（280,842,240 B）→ 容器 `/root/src`（ext4），`chmod +x gradlew`；`legacy-reference` 为 submodule gitlink，不进 archive，构建不需要。
- 命令：`cd /root/src && ./gradlew --no-daemon --no-watch-fs --console=plain :neoforge:createMinecraftArtifacts`（`GRADLE_USER_HOME=/tmp/gradle-home`，只复制 `wrapper` + `caches/modules-2`，未复制 `caches/9.2.1`）。
- 代理：`192.168.65.188:7890`（探测 `.101` → 000 失败、`.188` → 200 可用），env + `JAVA_TOOL_OPTIONS` 同时设置。
- 结果：`BUILD SUCCESSFUL in 3m 8s`（墙钟 188.44s、`Total runtime: 173.75s`），退出码 0；`sourcesWithNeoForge`：`Compiling 5364 source files` → `15.91s`；`decompile 54.11s`、`inject 13.66s`、`recompile 38.56s`、`compiledWithNeoForge 33.42s`、`sourcesAndCompiledWithNeoForge 2.66s`；`Configuration cache entry stored.`
- 产物：`neoforge-21.1.230-merged.jar`、`neoforge-21.1.230.jar`、`neoforge-21.1.230-sources.jar`、`neoforge-21.1.230-client-extra-aka-minecraft-resources.jar`（`neoforge/build/moddev/artifacts/`）。
- 对照旧日志 `.tmp/b06-createMinecraftArtifacts-2c8d7ddb3.log`（98.52s / 1m50s，sourcesWithNeoForge 5364 files 20.60s）：差异来自本次 NFRT 冷缓存（旧日志 decompile/inject 为 cache 0.00s）；`sourcesWithNeoForge` 文件数一致（5364）。
- 日志：`.tmp/b06-createMinecraftArtifacts-2048a66d8.log`（80 行）；`.tmp/b06-createMinecraftArtifacts-2c8d7ddb3.log`（旧）。
- 清理：`container_stop` + `container_remove` 完成；`list_containers` 只剩非本任务容器 `gt6-main-build-be942f358`（未触碰）；`git status --porcelain` 为空。

## 7. 范围、未决项与风险
- 写入范围：本阶段仅新增本报告、更新 `docs/coordination/windows/B06.md` 与 `docs/coordination/CLAIMS.md` 的 B06 行；未改任何产品 Java/资源/配方/生成物，未动 `migration/**`、其他窗口。
- 未决项（需 Owner/后续窗口）：1) 160 条 rule-catalog 覆盖是否并入 reviewed 账本并撤下 rule-catalog（§5.3 前置）；2) 20 条 deferred 的流体身份/外部模组决策（§5.4）；3) 4 条 Potions `FL.Poison` 的终态登记或 owned 流体决策（§4.4）；4) 批次 A 的 resolutions 补登记需 B00 同意；5) 195 个跨 batch 重复 key 的清理决策（§5.5）。
- 环境风险：wslc 后端在 `6351e28b1` 补跑时整体超时（§6.1），未重启会话（避免销毁他人容器 `gt6-main-build-be942f358`）；恢复后应补跑最新 main 的 `:neoforge:createMinecraftArtifacts`。
- B06 本阶段**不声称完成**；产品阶段另行修订窗口。

## 附录 A：batch-018-food-fluids 123 条（批次 A 精确清单）

| # | 行 | map | sourceEntryKey |
| ---: | ---: | --- | --- |
| 1 | 552 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-552-c19-addrecipe0-6ec9cc43cad7f60f` |
| 2 | 566 | distillery | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-566-c19-addrecipe1-40dc637301f2d308` |
| 3 | 568 | distillery | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-568-c19-addrecipe1-db56597116b2350d` |
| 4 | 569 | distillery | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-569-c19-addrecipe1-56ecc31b5f5a2292` |
| 5 | 570 | distillery | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-570-c19-addrecipe1-d0126d9dc4c02d1a` |
| 6 | 571 | distillery | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-571-c19-addrecipe1-3e357dffa099b3ea` |
| 7 | 572 | distillery | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-572-c19-addrecipe1-cca645b09aeee7c1` |
| 8 | 573 | distillery | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-573-c19-addrecipe1-b3c4aab91ccca877` |
| 9 | 574 | distillery | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-574-c19-addrecipe1-360e9147a2b0cd02` |
| 10 | 605 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-605-c19-addrecipe1-ae64bdb5b972f777` |
| 11 | 606 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-606-c19-addrecipe1-7105108f17bc3175` |
| 12 | 607 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-607-c19-addrecipe1-80243bee03c51f3b` |
| 13 | 608 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-608-c19-addrecipe1-fabad1ba3924d6d3` |
| 14 | 609 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-609-c19-addrecipe1-8349daf50e670a22` |
| 15 | 610 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-610-c19-addrecipe1-cda4066db495d2e4` |
| 16 | 611 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-611-c19-addrecipe1-c795276959fd491a` |
| 17 | 612 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-612-c19-addrecipe1-6df8d9c3418df8df` |
| 18 | 613 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-613-c19-addrecipe1-83195ad32465ba9b` |
| 19 | 614 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-614-c19-addrecipe1-c86fc68c4d19031b` |
| 20 | 615 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-615-c19-addrecipe1-e3ea36110c6d63d6` |
| 21 | 616 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-616-c19-addrecipe1-e47f0de3b1dc61d1` |
| 22 | 617 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-617-c19-addrecipe1-5e43044ff8884c68` |
| 23 | 618 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-618-c19-addrecipe1-733e9265715fc4ae` |
| 24 | 619 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-619-c19-addrecipe1-171d23c71a7e13da` |
| 25 | 620 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-620-c19-addrecipe1-0b404f8e40b4a943` |
| 26 | 621 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-621-c19-addrecipe1-c75d5494b7af1b81` |
| 27 | 622 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-622-c19-addrecipe1-b9c56aa773a83c50` |
| 28 | 623 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-623-c19-addrecipe1-833b1249f7e0d8cb` |
| 29 | 624 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-624-c19-addrecipe1-57c34f6c9cb254c1` |
| 30 | 625 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-625-c19-addrecipe1-fbcade8946774d37` |
| 31 | 626 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-626-c19-addrecipe1-a439bc3f7fcb8d4e` |
| 32 | 627 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-627-c19-addrecipe1-a372ce08e7162dff` |
| 33 | 628 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-628-c19-addrecipe1-e90ffc3b1e9036f0` |
| 34 | 629 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-629-c19-addrecipe1-5246c17bd6f92d53` |
| 35 | 630 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-630-c19-addrecipe1-fb74e4650f23e5d1` |
| 36 | 631 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-631-c19-addrecipe1-ba1abae7bac8fbc5` |
| 37 | 632 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-632-c19-addrecipe1-8d87e0206099ed9a` |
| 38 | 633 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-633-c19-addrecipe1-bc4efdcd98732373` |
| 39 | 634 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-634-c19-addrecipe1-92f2183bcb21eca0` |
| 40 | 635 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-635-c19-addrecipe1-bafd614f83a04e05` |
| 41 | 636 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-636-c19-addrecipe1-72843bef797e5520` |
| 42 | 637 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-637-c19-addrecipe1-436fc27ec74eccf6` |
| 43 | 638 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-638-c19-addrecipe1-7914a5c9d321b88b` |
| 44 | 639 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-639-c19-addrecipe1-7372dcc6f216e68e` |
| 45 | 640 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-640-c19-addrecipe1-1c4291fe1500b3cc` |
| 46 | 641 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-641-c19-addrecipe1-64ba1f6804efe5f1` |
| 47 | 642 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-642-c19-addrecipe1-c3acdfcfd01e249c` |
| 48 | 643 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-643-c19-addrecipe1-bbfe009ebd86ebca` |
| 49 | 644 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-644-c19-addrecipe1-15029ba3729623e8` |
| 50 | 645 | fermenter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-645-c19-addrecipe1-8513ac219e3d8457` |
| 51 | 658 | drying | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-658-c23-addrecipe0-ca7c6783703ceae6` |
| 52 | 660 | centrifuge | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-660-c23-addrecipe0-f8ec30238b59d6d7` |
| 53 | 661 | centrifuge | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-661-c23-addrecipe0-e35845204f7bac30` |
| 54 | 662 | centrifuge | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-662-c23-addrecipe0-d5569feb0767f509` |
| 55 | 663 | centrifuge | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-663-c23-addrecipe0-23da79e22e338cc4` |
| 56 | 699 | melter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-699-c23-addrecipe0-4f7a7cef0da8ac10` |
| 57 | 700 | melter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-700-c23-addrecipe0-64edb76e24d278d3` |
| 58 | 701 | melter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-701-c23-addrecipe0-0ac8bd372af67a24` |
| 59 | 702 | melter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-702-c23-addrecipe0-b851768f88c0bc0b` |
| 60 | 703 | melter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-703-c23-addrecipe0-901317a0f74b4a33` |
| 61 | 704 | melter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-704-c23-addrecipe0-6c30b4eff9378bc3` |
| 62 | 705 | melter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-705-c23-addrecipe0-726f56071e2b24e6` |
| 63 | 706 | melter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-706-c23-addrecipe0-4e7370a91dd63f77` |
| 64 | 707 | melter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-707-c23-addrecipe0-78e3cf6b9207bc27` |
| 65 | 709 | smelter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-709-c23-addrecipe0-eb92afe370980512` |
| 66 | 710 | smelter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-710-c23-addrecipe0-82dbedbbcfaf3f1e` |
| 67 | 711 | smelter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-711-c23-addrecipe0-44c0fa6e1bb0c0a6` |
| 68 | 712 | smelter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-712-c23-addrecipe0-fb65b31b5adcda3a` |
| 69 | 713 | smelter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-713-c23-addrecipe0-1f6ca503a7f2cc5e` |
| 70 | 714 | smelter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-714-c23-addrecipe0-5455fe46123a5319` |
| 71 | 715 | smelter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-715-c23-addrecipe0-3c1327c9493abcd9` |
| 72 | 716 | smelter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-716-c23-addrecipe0-a8a590f0798f7443` |
| 73 | 717 | smelter | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-717-c23-addrecipe0-244148d802f250a5` |
| 74 | 727 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-727-c23-addrecipe0-27aaee00daf2842e` |
| 75 | 739 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-739-c23-addrecipe0-8d502028d5495e02` |
| 76 | 740 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-740-c23-addrecipe0-cf6066223534250e` |
| 77 | 743 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-743-c23-addrecipe0-45cfdb58b4fdbcf5` |
| 78 | 744 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-744-c23-addrecipe0-1f0ddc61809123cc` |
| 79 | 779 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-779-c23-addrecipe0-b052590ee3524efc` |
| 80 | 780 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-780-c23-addrecipe0-94b732297584065e` |
| 81 | 781 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-781-c23-addrecipe0-b696769bb9d1da55` |
| 82 | 782 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-782-c23-addrecipe0-49496b48654407a4` |
| 83 | 783 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-783-c23-addrecipe0-7d944afc98602bc2` |
| 84 | 784 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-784-c23-addrecipe0-eead244aee2a83e9` |
| 85 | 785 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-785-c23-addrecipe0-358070001ec92627` |
| 86 | 786 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-786-c23-addrecipe0-43363a3c67a57fb7` |
| 87 | 787 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-787-c23-addrecipe0-ebe27d7f6f7b70cc` |
| 88 | 789 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-789-c23-addrecipe0-ad50e6e3cd9dc4d0` |
| 89 | 792 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-792-c23-addrecipe0-11d5bd51726c0b8d` |
| 90 | 793 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-793-c23-addrecipe0-d7113985014ff1cb` |
| 91 | 794 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-794-c23-addrecipe0-d697b74158edcb5d` |
| 92 | 795 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-795-c23-addrecipe0-80d0b955874acc27` |
| 93 | 796 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-796-c23-addrecipe0-a84d6c197cf0406c` |
| 94 | 797 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-797-c23-addrecipe0-4699ce9a2d25d6df` |
| 95 | 798 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-798-c23-addrecipe0-900f60ef13750ff2` |
| 96 | 799 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-799-c23-addrecipe0-ecc374ef143fc456` |
| 97 | 800 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-800-c23-addrecipe0-565e99b28afa2842` |
| 98 | 801 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-801-c23-addrecipe0-98b613d7478fded4` |
| 99 | 802 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-802-c23-addrecipe0-c26e521d47ac9848` |
| 100 | 803 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-803-c23-addrecipe0-5e8ad61090d4b53b` |
| 101 | 804 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-804-c23-addrecipe0-cdd3f64367c59f38` |
| 102 | 805 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-805-c23-addrecipe0-28584a9239c9d1f2` |
| 103 | 806 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-806-c23-addrecipe0-c452ae38a2bb97f5` |
| 104 | 807 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-807-c23-addrecipe0-f5c322d007b01dfe` |
| 105 | 808 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-808-c23-addrecipe0-75a03082b8902a2f` |
| 106 | 809 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-809-c23-addrecipe0-3fd56e50889b042d` |
| 107 | 810 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-810-c23-addrecipe0-e56489f7fd8827dd` |
| 108 | 811 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-811-c23-addrecipe0-631319fc359c2bf1` |
| 109 | 812 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-812-c23-addrecipe0-57801a25b57feeb4` |
| 110 | 813 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-813-c23-addrecipe0-14f753a4bde0e122` |
| 111 | 814 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-814-c23-addrecipe0-dfb14a071e900f7c` |
| 112 | 815 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-815-c23-addrecipe0-e83d4c57a752c3d8` |
| 113 | 816 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-816-c23-addrecipe0-c921bcb32f92d742` |
| 114 | 817 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-817-c23-addrecipe0-91416df869dc3bab` |
| 115 | 818 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-818-c23-addrecipe0-4667f6ebe1f00969` |
| 116 | 819 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-819-c23-addrecipe0-8135c14ddd0df310` |
| 117 | 820 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-820-c23-addrecipe0-aa2ae6ac2acb0be5` |
| 118 | 821 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-821-c23-addrecipe0-45a5b9c5dd12d0e0` |
| 119 | 822 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-822-c23-addrecipe0-0938ff14656e845d` |
| 120 | 823 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-823-c23-addrecipe0-5d8ac29281f837d4` |
| 121 | 824 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-824-c23-addrecipe0-13d60ed744c20f76` |
| 122 | 825 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-825-c23-addrecipe0-ae823c675de78503` |
| 123 | 826 | mixer | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-826-c23-addrecipe0-2203423ab1ea26f0` |
