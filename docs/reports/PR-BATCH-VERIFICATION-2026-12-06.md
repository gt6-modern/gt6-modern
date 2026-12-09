# PR 批次合并态验证（2026-12-06）

> **当前快照（2026-12-08）**：73 个开放 PR 按采集时的 head 重新铺树并重跑四模块（其中 **#685 自身取前一快照**，见下）——`core` **2763** / `neoforge` **2750** / `migration-tools` **423** / `localization-tools` **3** = **5939 tests / 0 failures / 0 errors**，`BUILD SUCCESSFUL in 9m 14s`。
> 证据：`MERGED-73-HEADS.txt`（**72 个当前 head + #685 自身前一快照**）、`MERGED-73-MANIFEST.tsv`（**106** 条落盘路径）、`MERGED-73-DELETIONS.txt`（4 条）、`MERGED-73-JUNIT-SUITES-1..4.tsv`（1193 行逐 suite 导出）、`MERGED-73-BUILD-LOG.txt`（完整日志）、`MERGED-73-RUN.txt`（命令与结果）。
> **自引用披露（重要）**：清单里 **72 个是各 PR 的真实当前 head**，但 **#685 自身固定为采集时的 head `eff2c7e15898fce6e772f5eb1e364a45d461e30f`**——它此后仍在持续更新（后续提交只涉及归档与说明文字，不含生产代码或测试）。**这里刻意不记录本报告自己「最新」的 SHA**：那是一个会随每次文档更新而失准的动态断言，而本快照真正固定的是 `eff2c7e…`。因此本次运行的准确表述是：**其余 72 个 PR 的当前 head + #685 自身的前一快照**，而不是「严格覆盖当前全部 73 个 head」。要用 #685 的最新 head 重跑，需要等它的归档不再变动（自指无法消除，只能声明）。
> 此前 **2026-12-07 的 5886**（后经复审修复增至 5899）对应的 head 与现在不同：73 个 head 中 **22 同 / 51 变**，因此那些数字只作历史记录，不再作为当前 head 的验收证据。
> **审查留痕的区分**：本报告中每个 PR 的 `approve` 都是**独立 codex 子代理的结论，以 PR 评论形式留痕**（`mcp__github-write__add_issue_comment`），**不是** GitHub Review API 的正式 Review；本会话未提交正式 Review，也未合并任何 PR。


## 范围

**基线**：`main` = `5d0cdbcbf`；快照时间 2026-12-06（UTC），来源为本会话的 GitHub API 查询 `list_pull_requests(state=open, perPage=100)`，返回 70 项，编号 #615–#684。

本仓库当时有 **70 个由同一代理提交、尚未合并的开放 PR**（#615–#684；随后增至 73 个，见文末最终验证）。它们绝大多数只新增测试文件，因此单个 PR 的 CI 绿灯不能回答一个更关键的问题：**把它们一起合入 `main` 后，整包测试是否仍然通过？**

本报告记录一次在真实构建环境中的整批验证，以及由此发现的两个问题。

## 方法

1. 通过 GitHub API 取得每个开放 PR 的文件清单，只取 `core/src/test/` 下**新增**的测试文件（共 66 个），以及少数 PR 同时修改的产品文件：
   - #615 `KineticEnergyBuffer.java`、`PacketEnergyBuffer.java`
   - #621 `SolidFuels.java`
   - #663 `FoodFluidRuleCatalog.java`
2. 把这些文件写入 `wslc` 构建容器（`gt6-builder:21-jdk-node`，JDK 21）中挂载的仓库副本。
3. 运行整包测试：
   ```
   GRADLE_USER_HOME=/tmp/gradle-home ./gradlew --console=plain --no-daemon --rerun-tasks :core:test
   ```
   `--rerun-tasks` 是必要的：9p 挂载下 Gradle 可能不感知源文件 mtime 变化而误报 `up-to-date`。

## 首轮结果（当时 66 个 PR 的测试文件）

> 这是第一批快照；随 PR 增加后的**最终**数值见文末「全部 73 个开放 PR 的合并态验证（最终）」。

| 阶段 | tests | failures | errors |
| --- | --- | --- | --- |
| 首跑（全部改动就位） | 2722 | 5 | 0 |
| 修复 #663 的计数断言后 | 2722 | 0 | 0 |

首跑（容器内，2026-12-06 UTC）的 5 个失败全部是同一条断言差异：`expected: <343> but was: <340>`，分布在 4 个既有测试类中。

## 发现 1：#663 合并会打断 `main`

#663 修正了 `FoodFluidRuleCatalog` 对 **legacy 源** `legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java:603` 的建模：该行在源实现中位于四水循环（L581-602）**之外**，只注册一次 mineralsoda，而当前 `main` 把它当作循环内第 4 条。修正后流体配方总数从 **343** 变为 **340**。（`FoodFluidRuleCatalog.java` 本身只有 103 行，这里的 603 是 legacy 行号。）但下列既有断言仍写 343：

- `core/src/test/java/org/gt6modern/core/machine/BasicProcessingConfigTest.java:249`
- `core/src/test/java/org/gt6modern/core/recipe/ChemFluidRecipeBatchTest.java:41,330`
- `core/src/test/java/org/gt6modern/core/recipe/FluidProcessingRecipeTest.java:85`
- `core/src/test/java/org/gt6modern/core/recipe/PotionsFluidRecipeBatchTest.java:97`

若 #663 单独合并，`main` 会在这 4 个类上失败。本会话已通过 GitHub API 在 #663 分支把这 5 处断言改为 340，并在该 PR 留言说明；该改动属于 PR 分支状态，**无法从本地 checkout 复核**。

## 发现 2：同文件冲突与重复 PR

按文件状态审计当时（2026-12-06）的 70 个 PR（`added` / `modified`）后发现两个问题。

### 2a. #674 是**陈旧分支**：合并会与 `main` 冲突，按分支版本解决会丢测试

`main`（`5d0cdbcbf`）的 `LegacyMaterialParserRejectionTest.java` 已有 6 个 `@Test` 方法：
`aValidMinimalDeclarationParses`、`unterminatedDeclarationIsRejected`、`unsupportedDeclarationShapeIsRejected`、`duplicateCanonicalSymbolIsRejected`、`unresolvedBareSymbolIsRejected`、`unresolvableAliasIsRejected`。

#674 分支的**最初快照**只有 3 个 `@Test` 方法（该快照把文件记为 `added`），而该文件现已存在于 `main`，因此合并会形成 **add/add 冲突**；若冲突解决时取分支版本，就会丢弃 `main` 上的多个用例（不是“直接合并静默删除”）。

处理：按并集重建该分支文件。**当前分支 head = `56ddc20938ea27543130549a4f51dea58aaf7e38`**（2026-12-06 23:20:08 UTC），文件含 **22 个 `@Test` 方法**：`main` 的上述 6 个全部保留，另加 16 个分支独有的拒绝/正例用例（完整名单见分支文件 `56ddc209…` 中的 `void` 声明）。

容器内 `--rerun-tasks :migration-tools:test --tests '*LegacyMaterialParserRejectionTest'` → **tests=22 failures=0 errors=0**（XML 时间戳 2026-12-06 23:18:26 UTC，`/tmp/gt6` 树）。

### 2b. #669 与 #674 修改同一文件

#669 分支有 10 个 `@Test` 方法（`main` 的 6 个 + 4 个新增）。它与 #674 的最初快照只共享 `unterminatedDeclarationIsRejected` 一个方法名；与并集重建后的 #674 则全部重合，因此作为重复载体关闭（关闭动作由本会话通过 GitHub API 完成，本地无法复核）。

### 2c. #671 重复覆盖

`main` 上已有 `OtherFusionProcessingRecipesTest`（`core/src/test/java/org/gt6modern/core/recipe/rule/OtherFusionProcessingRecipesTest.java:12-40`，逐行断言 18 条配方、selector、时长、specialValue、流体、物品输出、0 每刻能耗、production profile），#671 只是同一文件的高重叠改写；本会话通过 GitHub API 关闭了它（同样无法从本地复核）。

## 附：跨 PR 文件重叠审计（一次性方法）

两个 PR 各自绿灯、但修改同一个文件时，合并才会暴露冲突（#669/#674 即此类）。检查方法不需要自研工具：

```bash
# 1) 取每个开放 PR 的变更文件（GitHub CLI）
for n in $(gh pr list --state open --json number --jq '.[].number'); do
  gh pr view "$n" --json files --jq ".files[] | \"$n\t\(.path)\""
done > /tmp/pr-files.tsv

# 2) 找出被两个及以上 PR 触碰的路径
cut -f2 /tmp/pr-files.tsv | sort | uniq -d
```

2026-12-07 复测（当前 73 个开放 PR）：**73 个 PR、0 个重叠路径**。路径总数的口径见下：早期快照记作 93 条（90 条落盘路径 + 3 条删除），2026-12-07 归档复现用的口径是**冻结快照**（见下）下的 **92 条落盘路径 + 4 条文件系统删除 = 96 条被触及路径**（92 比早期的 90 多出的 2 条正是 #685 在当时 head 上新增的两个数据文件；4 条删除中 3 条是 GitHub 的 `removed`，第 4 条是 `renamed` 的源，见 `MERGED-73-DELETIONS.txt` 头部说明）。此前用同一方法发现 #669 与 #674 修改同一文件（已在 #674 内合并处理并关闭 #669）。
## 附：可离线运行的 QA 脚本核查

容器内（JDK 21，`git 2.53.0`、`libjson-perl` 安装后）：

| 脚本 | 结果 |
| --- | --- |
| `qa/test-repository-attributes.sh` | **PASS**（需真实 `.git`，在挂载仓库 `/work` 上运行；覆盖 **4 类检查**：三种 `core.autocrlf` 模式下的属性/字节比对、被污染 Git 环境变量下的重复契约、sentinel 不变、tracked metadata 无 CR） |
| `qa/verify-pass-marker-order.js` | **PASS**（exit 0） |
| `qa/verify-attestation-withdrawal.js` | **PASS**（exit 0） |
| `qa/tests/client-log-policy-test.sh` | **PASS**（容器，exit 0） |
| `qa/tests/phase5-powered-chain-test.sh` | **PASS**（容器，exit 0；stderr 的 "unknown processing phase" 是夹具输出，非失败） |
| `qa/tests/canonical-json-test.ps1` | **PASS**（Windows PowerShell 7.7.0） |
| `qa/tests/test_gametest_gate.py` | **53 个用例**（另两个文件 20 + 10，合计 **83**，与 `Ran 83 tests` 一致）；`RunnerTests` 共 **8** 个用例，均依赖 shebang `gradlew`：加 PR #690 守卫前其中 **5 个在 Windows 失败、3 个通过**，加守卫后 Windows 上 8 个全部跳过 |
| `qa/tests/test_known_red_gate.py`（20）/ `qa/tests/test_repair_staging_paths.py`（10） | **PASS**（随 discover 一并运行） |
| `qa/test-worldgen-audit-driver-contract.sh` | **部分**：sh 侧全部通过；ps1 侧无法运行（容器无 `pwsh`），其失败均为 `env: 'pwsh': No such file or directory` |
| `qa/run-acceptance.sh` | 未运行：需要真实 Minecraft 客户端/服务端与 RCON 会话 |

> PR 数量与合计随时间变化：**70**（首轮快照，2026-12-06）、**68**（关闭 #669/#671 后的口径）、**73**（2026-12-07 冻结快照，**5886**）、**73**（2026-12-08 重新采集：72 个当前 head + #685 自身前一快照，**5939**）分别对应不同阶段。**验收请用 2026-12-08 快照**（见文首「当前快照」）；2026-12-07 的数字只作历史记录。

环境备注：`/tmp` ext4 副本不含 `.git`，依赖 git 元数据的脚本必须在挂载仓库上跑；`.gitattributes` 也需随副本复制，否则该脚本以 `cp: cannot stat` 失败。
## 附：工具模块全量测试（首次在容器内跑通）

前置：`legacy-reference` 是 Windows junction，容器无法穿越；把其目标目录打包为 `.legacy.tar`（60,055,175 字节）后在 ext4 树内解压为真实目录。

| 模块 | tests | failures | errors | 说明 |
| --- | --- | --- | --- | --- |
| `:migration-tools:test` | **401** | 0 | 0 | `BUILD SUCCESSFUL in 2m 37s`；需要 legacy 源 + `migration/generated` 数据 |
| `:localization-tools:test` | **3** | 0 | 0 | `BUILD SUCCESSFUL in 8s` |

此前这些测试的失败均为环境缺失（缺 `git`、缺 `legacy-reference`、缺 `migration/generated` 数据），不是代码缺陷。
## 附：全部 73 个开放 PR 的合并态验证（最终）

把 73 个开放 PR 的全部源码/测试/文档改动落地，并在容器内重新生成 datagen 产物后，四个模块同时 `--rerun-tasks`：

| 模块 | tests | failures | errors | suites |
| --- | --- | --- | --- | --- |
| `:core:test` | **2711** | 0 | 0 | 502 |
| `:neoforge:test` | **2749** | 0 | 0 | 570 |
| `:migration-tools:test` | **423** | 0 | 0 | 119 |
| `:localization-tools:test` | **3** | 0 | 0 | 2 |
| **合计**（2026-12-07 冻结快照） | **5886** | **0** | **0** | — |

`BUILD SUCCESSFUL in 8m 7s`。

**2026-12-07 复核（Round 165，早期快照；当时口径为 90 条落盘路径 + 3 条删除，现口径已变为 106 + 4，见 `MERGED-73-MANIFEST.tsv` / `MERGED-73-DELETIONS.txt`）**：按同样方式从 73 个开放 PR 的当前 head 重新取回 90 个改动文件（当时只删了 3 个 L603 旧产物，漏掉 rename 的源，故该次树上多留一个陈旧 JSON）落到 `main`@`5d0cdbcbf` 的 ext4 树上，四模块 `--rerun-tasks` 再跑一次，得到**同数**：`:core` 2711/502、`:neoforge` 2749/570、`:migration-tools` 423/119、`:localization-tools` 3/2，合计 **5886 / 0 / 0**，`BUILD SUCCESSFUL in 8m 11s`。该次运行的树对 `core/src`、`tools`、`neoforge/src` 全部 2965 个 `.java` 排序后取 sha256 摘要为 `70cdf72e…`，逐模块计数与命令行一并留在 [`docs/reports/data/PR-BATCH-MERGED-73-RUN.tsv`](data/PR-BATCH-MERGED-73-RUN.tsv)，任何人在同样树上重跑可复现这两个数字。

验证过程中发现并修复的两处合并阻塞：
1. #663 的 L603 语义修正使流体配方总数 343→340，`main` 上 4 个测试类的 5 处断言需同步（已在 #663 内更新）；
2. #663 同时需要 datagen 产物更新：该 PR 的 datagen 效果只有两件事：**1 个重命名 + 3 个删除**——`f05_food_l603_gt6modern_distilled_water.json` 重命名为 `f05_food_l603.json`，另三个带水后缀文件（`…_minecraft_water`、`…_gt6modern_potion_mineralwater`、`…_gt6modern_spectral_dew`）删除，四个旧路径因此全部消失。该 PR 的 1 个 `added` 文件是 **Java 测试 `FoodFluidRuleCatalogTest.java`**，不是 datagen 产物；`f05_food_l603.json` 在 GitHub 文件状态里属于 `renamed` 的目标，不计入 `added`。全文按此口径（已用 `:neoforge:runData` 生成并推送到该 PR；生成与推送均为本会话动作，本地 checkout 无法复核）。
## 附：关键 PR 的单 PR 独立验证

合并态全绿不能排除 PR 之间的相互依赖，因此对风险最高的 PR 单独应用到干净 `main` 复验（均 `--rerun-tasks`，避免缓存假绿）。表首 5 行性质与其余行不同，分两类单列：**专项复验 4 个**（#663 / #686 / #687 / #688，均为把该 PR 应用到干净 `main` 后单独运行）+ **QA 门禁 1 个**（#690，跑的是 `qa/tests` 的 Python `unittest` 自身，不编译 Java）；其后为其余按测试类逐个应用的 PR。

| PR | 改动性质 | 独立验证 | 结果 |
| --- | --- | --- | --- |
| #663 | 配方计数 + datagen 产物 | `:core:test` 全量；`:neoforge:test --tests '*GeneratedStarterResourcesTest'` | **2445/0**；**28/0** |
| #686 | D142 删除结果记录字段 | `EnergyConductorTest`、`NativeTransportRuntimeTest`、`CatalogTransportTickBudgetResetTest` | **3/0、6/0、2/0** |
| #687 | End Sand 材料 ID 修复 | `OreDictionaryFurnaceNativeDomainTest` | **5/0** |
| #688 | `dark_ashes` 悬空引用修复 | `:core:test` 全量 | **2441/0** |
| #690 | QA 测试的平台守卫 | `python -m unittest discover -s qa/tests` | **83 tests OK（skipped=8）** |
| #616 | StableRandom 序列锁定 | `:core:test --tests '*StableRandomTest'` | **9/0** |
| #617 | worldgen 哈希锁定 | `:core:test --tests '*WorldgenHashingTest'` | **5/0** |
| #619 | 材料表达式语法 | `:core:test --tests '*RuleMaterialExpressionsTest'` | **8/0** |
| #618 | 物品管路由校验 | `:core:test --tests '*ItemPipeRouteTest'` | **7/0** |
| #620 | 蒸汽机状态迁移 | `:core:test --tests '*SteamEngineStateMigrationsTest'` | **4/0** |
| #622 | 喷嘴资格谓词 | `:core:test --tests '*FluidNozzleEligibilityTest'` | **4/0** |
| #623 | 传输组件身份 | `:core:test --tests '*TransportComponentTest'` | **4/0** |
| #624 | 鱼类组成 | `:core:test --tests '*FoodFishCompositionTest'` | **6/0** |
| #626 | 机器 legacy id 分组 | `:core:test --tests '*MachineLegacyIdGroupTest'` | **3/0** |
| #627 | 旋转泵快照 | `*RotationalPumpSnapshotTest` | **5/0** |
| #628 | 硬币物品状态 | `*CoinItemStateTest` | **7/0** |
| #629 | 方块目录条目契约 | `*StandaloneBlockCatalogEntryTest` | **4/0** |
| #630 | 物品目录条目契约 | `*StandaloneItemCatalogEntryTest` | **5/0** |
| #631 | 石层内联站点 | `*CompleteStoneLayerSitesTest` | **5/0** |
| #632 | 石层有序表 | `*CompleteStoneLayersTest` | **2/0** |
| #633 | 切割机规则 | `*CutterRuleDefinitionsTest` | **4/0** |
| #634 | 压缩机规则 | `*CompressorRuleDefinitionsTest` | **5/0** |
| #635 | 铁砧规则 | `*AnvilRuleDefinitionsTest` | **5/0** |
| #636 | 铁砧粉碎规则 | `*AnvilShreddingRuleDefinitionsTest` | **6/0** |
| #637 | 筛选支持规则 | `*SiftingSupportRuleDefinitionsTest` | **4/0** |
| #638 | 金属加工规则 | `*MetalWorkingRuleDefinitionsTest` | **4/0** |
| #639 | 通用化规则 | `*GenerifyingRuleDefinitionsTest` | **3/0** |
| #640 | 材料转化规则 | `*MaterialTransformationRuleDefinitionsTest` | **4/0** |
| #641 | legacy 草配方 | `*LegacyGrassRecipeStacksTest` | **3/0** |
| #642 | 其他纳米装配规则 | `*OtherNanofabRuleDefinitionsTest` | **4/0** |
| #643 | 生食组成 | `*FoodRawItemCompositionTest` | **3/0** |
| #644 | 容器雨水策略 | `*FluidContainerRainPolicyTest` | **4/0** |
| #645 | 食物物品定义 | `*FoodItemDefinitionsTest` | **4/0** |
| #646 | 虎眼石材料 | `*TigerEyeMaterialsTest` | **3/0** |
| #647 | 浴槽规则 | `*MaterialBathRuleDefinitionsTest` | **2/0** |
| #648 | 混合规则 | `*CompoundMixingRuleDefinitionsTest` | **3/0** |
| #649 | 食物切片 | `*FoodSlicingRuleCatalogTest` | **3/0** |
| #650 | 作物研磨 | `*FoodCropMillingRuleCatalogTest` | **3/0** |
| #651 | 作物种子规则 | `*FoodCropSeedRuleCatalogTest` | **3/0** |
| #652 | 作物打包规则 | `*FoodCropPackingRuleCatalogTest` | **3/0** |
| #653 | 原料研磨规则 | `*FoodIngredientMillingRuleCatalogTest` | **3/0** |
| #654 | 双名配对规则 | `*FoodPairedItemRuleCatalogTest` | **3/0** |
| #655 | 谷物捆直连规则 | `*FoodCropBaleDirectRuleCatalogTest` | **3/0** |
| #656 | 面团规则 | `*FoodDoughRuleCatalogTest` | **3/0** |
| #657 | 生成式通用配方不变量 | `*GeneratedReviewedUniversalRecipesTest` | **3/0** |
| #658 | 生成式燃料条目不变量 | `*GeneratedReviewedFuelEntriesTest` | **3/0** |
| #659 | 鱼类规则 | `*FoodFishRuleCatalogTest` | **3/0** |
| #660 | 花卉规则 | `*FoodFlowerRuleCatalogTest` | **3/0** |
| #661 | 材料饮品规则 | `*FoodMaterialDrinkRuleCatalogTest` | **3/0** |
| #662 | 流体后处理规则 | `*FoodPostFluidMaterialRuleCatalogTest` | **3/0** |
| #664 | 作物抽取回退规则 | `*FoodCropExtractionFallbackRuleCatalogTest` | **3/0** |
| #665 | 生物质规则 | `*FoodBiomassRuleCatalogTest` | **3/0** |
| #666 | 作物残余直连规则 | `*FoodCropRemainingDirectRuleCatalogTest` | **3/0** |
| #667 | 传输族标识 | `*TransportFamilyIdTest` | **3/0** |
| #668 | legacy 机器染色配方栈 | `*LegacyMachineColorRecipeStacksTest` | **3/0** |
| #670 | 基岩矿脉目录 | `*BedrockOreCatalogTest` | **4/0** |
| #672 | 材料目录构造契约 | `*MaterialCatalogValidationTest` | **6/0** |
| #673 | 传输目录构造契约 | `*CompleteTransportCatalogValidationTest` | **4/0** |
| #675 | 流体目录构造契约 | `*CompleteFluidCatalogValidationTest` | **6/0** |
| #676 | 合金规则生成器 | `*AlloyRuleSourceGeneratorValidationTest`（`:migration-tools`） | **6/0** |
| #677 | 附着目录构造契约 | `*CompleteAttachmentCatalogValidationTest` | **5/0** |
| #678 | 形态解析分支 | `*CatalogRecipeFormResolverBranchesTest` | **4/0** |
| #679 | 前缀规则展开 | `*PrefixRecipeRuleExpansionTest` | **5/0** |
| #680 | 模式迁移守卫 | `*SchemaMigrationPlanGuardsTest` | **4/0** |
| #681 | 物品管道路由边界 | `*ItemPipeRoutingEdgeCaseTest` | **5/0** |
| #682 | 世界生成分布累加器配置 | `*WorldgenDistributionAccumulatorConfigurationTest` | **4/0** |
| #683 | 矿脉目录守卫 | `*OreVeinCatalogGuardsTest` | **5/0** |
| #684 | 流体罐事务守卫 | `*FluidTankTransactionGuardsTest` | **5/0** |
| #625 | 灌木浆果目录 | `*BushBerryCatalogTest` | **5/0** |
| #674 | 材料解析拒绝（并集重建） | `*LegacyMaterialParserRejectionTest`（`:migration-tools`） | **22/0** |
| #621 | 固体燃料表（测试 + `SolidFuels` 生产校验） | `*SolidFuelsTest` | **7/0** |
| #615 | 能量缓冲抽象下沉（纯重构，无新增测试文件） | `:core:test` 全量（应用该分支两个生产文件后 `--rerun-tasks`） | **2441/0**，`BUILD SUCCESSFUL`，437 个 suite |

说明：#663 的 2445 比基线 2441 多 4 例，正是该 PR 新增的 `FoodFluidRuleCatalogTest`；#688 与基线同为 2441（只替换既有断言，未新增用例）。
覆盖完整度：上述矩阵覆盖 **72/73** 个开放 PR，每一行都有自己的独立运行；66 个普通行的逐行属性（PR、模块、过滤器、`run_head_sha`、实际应用文件的 `applied_sha256s`、`tests/skipped/failures/errors`、XML 自带时间戳）落在 `docs/reports/data/PR-BATCH-STANDALONE-RUNS.tsv`。不在该表的 6 行是 #615、专项 4 个（#663/#686/#687/#688）与 #690，原因见下。未单列的 1 个是 #685（本报告自身，无测试文件）。#615 是纯重构、不新增测试，故以其分支两个生产文件应用后的 `:core:test` 全量为证据（2441/0，与干净 `main` 基线同数，符合「只重构、不改测试面」的预期）。全部 73 个 PR 的合并态另有合并态运行验证：**当前（2026-12-08）5939/0**，历史（2026-12-07）5886/0——后者只作历史记录，见下文。

## 环境限制与后续解除

- **neoforge 无法编译（已于 2026-12-07 解除）**：当时宿主与容器都访问不到 `maven.neoforged.net`——宿主 `Invoke-WebRequest -Uri https://maven.neoforged.net/... -Method Head -TimeoutSec 20` → `The SSL connection could not be established`；容器 `curl -sS -m 10 -o /dev/null -w '%{http_code}' <同一 URL>` → `curl: (28) Connection timed out after 10002 milliseconds`、`HTTP=000`。**后续路线解除了该限制**：把宿主 `C:\Users\huang\.gradle` 挂载为 `/gh` 并复制到 `/tmp/gh`，删除损坏的 `/tmp/gh/caches/9.2.1`，再在线补齐 Linux LWJGL natives（这些来自 Maven Central，可达）。结果：`:neoforge:compileJava` **6m17s 成功**、`:neoforge:test` **2744/0**（这是**干净 `main` 基线**的数字；文末 73-PR 合并态为 **2749**，差异来自新增的 5 个测试用例）。因此 #602/#605 的「无法编译」不再是未解项（其自身测试未单独复核）。
- **`legacy-reference` 是 Windows junction**（`LinkType=Junction`，目标 `E:\gt6-modern-out\.tmp\gregtech6-legacy`）：容器内 `ls` 返回 `Operation not permitted`，直接挂载到 `/work/legacy-reference` 被 runc 拒绝（`openat2 … operation not permitted`）。workaround：宿主机 `tar -C <target> -cf .legacy.tar .`（**60,055,175 字节**）后在容器内解压为真实目录；容器镜像 `gt6-builder:21-jdk-node`、`openjdk 21.0.11`。用该方式已跑通 `:migration-tools:test` **401/0**。
## 复现要点

```
# 容器内
cd /work
GRADLE_USER_HOME=/tmp/gradle-home ./gradlew --no-daemon --rerun-tasks :core:test
# 汇总
cd core/build/test-results/test
grep -h '<testsuite ' *.xml | sed -n 's/.* tests="\([0-9]*\)".*/\1/p' | awk '{s+=$1} END{print s}'
```

### 单 PR 行的证据边界

每一行的「结果」来自一次**独立的单 PR 运行**：把该 PR 当前 head 上的改动文件复制到干净 `main` 验证树，`--rerun-tasks` 只跑该测试类，再读 XML 的 `tests/skipped/failures/errors` 与 `timestamp`。因此每行都是一个独立的单 PR 运行，不是从合并态全量结果里摘出来的数字。

**运行绑定到具体字节**：`docs/reports/data/PR-BATCH-STANDALONE-RUNS.tsv` 的 66 行除 PR / 模块 / 过滤器 / 计数 / XML 时间戳外，还逐行记录 `run_head_sha`（运行前取文件所用的 head）与 `applied_sha256s`（**实际喂给那次运行**的文件哈希，多文件按清单顺序逗号分隔）。外部取 `gh api "repos/gt6-modern/gt6-modern/contents/<path>?ref=<run_head_sha>"`、`base64 -d | sha256sum` 与表内哈希比对，即可确认这一行的结果对应的是哪一份文件字节，而不是依赖会话陈述。66 行全部 `failures=0 / errors=0`，运行窗口 2026-12-07T08:16Z–08:38Z。

其中 65 行只应用单个测试文件；**#621 应用两个文件**（生产 `SolidFuels.java` + `SolidFuelsTest.java`，`applied_sha256s` 依次为生产、测试）。这一行最初只贴测试文件时 `failures=1`——`SolidFuelsTest` 校验的正是该 PR 改动的生产逻辑，缺生产文件即假失败。这是本轮发现并修正的绑定缺陷：**凡是同时改生产代码的 PR，必须应用其全部改动文件**；本批 66 个 PR 中只有 #621 属于此类（逐 PR `get_files` 分类，其余 65 个只动 `src/test/`）。

能被外部只读复核的是两件事：**被测 head 的身份（含其文件字节）**，与**该 head 上测试类的静态 `@Test` 方法数**。`failures=0/errors=0` 本身不能由这两个只读查询推出，只能重跑（命令见下一节）；表内计数是那次运行的 XML 采样。已逐条核对并记入表内的 head 例（2026-12-07 采集）：#687 = `5c90cf802f8474ec0f1b2a15c48f4ea7c5544fb8`（`OreDictionaryFurnaceNativeDomainTest` 5 个 `@Test`，与该次 XML `tests=5` 一致；本会话早期 `.codex-review-v4` 的本地补丁快照只有 4 个，属那次抓取时的旧版本）、#663 = `d74314560715247c50530324dea5278e33d66db0`（4 个）、#686 = `4990fafb11f52c6a75641fd0a512557500b3544f`（3 个）；另 #670 = `agent/lead/bedrockorecatalog-test` 4 个、#673 = 4 个、#677 = 5 个、#674 并集重建 head = `56ddc20938ea27543130549a4f51dea58aaf7e38` 22 个，均与各自 XML 的 `tests=` 一致。复核方式：`gh api repos/gt6-modern/gt6-modern/pulls/<N> --jq '.head.ref,.head.sha'` 后 `gh api "repos/gt6-modern/gt6-modern/contents/<PATH>?ref=<branch>" --jq .content | base64 -d | grep -c '@Test'`。

每次单 PR 运行前，验证树必须与干净 `main` 逐文件一致，否则先清残留：本轮做 #615 时发现验证树里还留着三次旧暂存（`core/.../fuel/SolidFuelsTest.java`、`core/.../rule/FoodFluidRuleCatalogTest.java` 两个 main 上不存在的测试文件，以及 `core/.../fuel/SolidFuels.java` 的 #621 分支版本），第一次运行因此报 `FoodFluidRuleCatalogTest.fourWatersDriveTheInjectionPair()` 失败——那是 main 的 343 条计数对上了 #663 分支的 340 期断言，属污染而非缺陷。清理并用 `diff -r` 确认 `core/src` 与 `tools` 源码与 `main` 一致后重跑，才得到 2441/0。
所有测试计数均为**方法数**：上述测试类不含 `@ParameterizedTest` / `@RepeatedTest` / `@TestFactory`，故 `@Test` 方法数与 XML 的 `tests=` 属性一致。原始 JUnit XML 未随仓库保存（构建日志与逐 suite 导出现在已归档，见 `MERGED-73-BUILD-LOG.txt` / `MERGED-73-JUNIT-SUITES.tsv`），四个模块的合计数（2711 / 2749 / 423 / 3）已随仓库落盘在 `docs/reports/data/PR-BATCH-MERGED-73-RUN.tsv`，并附该合并树的源码摘要，复核方式见下。

### 逐行复现命令

下面两条只读命令能自证的是 **head 身份 + 静态 `@Test` 方法数**，不能自证某次运行成功；运行结果只能靠重跑复现（下一段）或对照 `PR-BATCH-STANDALONE-RUNS.tsv` 的采样，不依赖本会话产物的只有前者：

```
# 1) 该 PR 的当前 head 分支与 commit
gh api repos/gt6-modern/gt6-modern/pulls/<N> --jq '.head.ref, .head.sha'

# 2) 该文件在该 head 上的 @Test 方法数（与 XML 的 tests= 等价，这些类不含参数化/重复/工厂测试）
gh api "repos/gt6-modern/gt6-modern/contents/<PATH>?ref=<branch>" \
  --jq '.content' | base64 -d | grep -c '@Test'
```

```
# 3) 该行实际运行的字节是否就是表内 applied_sha256s（把 <run_head_sha>/<PATH>/<HASH> 换成该行三个字段）
gh api "repos/gt6-modern/gt6-modern/contents/<PATH>?ref=<run_head_sha>" \
  --jq '.content' | base64 -d | sha256sum
# 期望：打印的哈希 == 表内 applied_sha256s 里对应那一项
```

第 3 条命令即哈希绑定本身：它不依赖本会话产物，只依赖该 commit 的仓库内容。2026-12-07 复核抽样 #616 / #621 / #666 / #674 / #683 五行，`sha256sum` 与表内哈希**全部一致**；同时把矩阵 66 行的 `tests/failures` 与 TSV 的 66 行逐一对撞，**66/66 相同**（矩阵数字被独立重跑复现，而非沿用旧值）。

重跑一个普通行时，模块与过滤器直接取证据表的 `module`/`test_filter` 列（模板里的 `:core:test` 只适用于 64 个 `core` 行）：

```
git -C /work checkout -- . && git -C /work clean -fd            # 干净 main
cp <该 PR head 的新增/修改文件> <验证树>/<同路径>
GRADLE_USER_HOME=/tmp/gh ./gradlew --no-daemon --rerun-tasks <module>:test --tests '*<test_filter>'
grep -o '<testsuite [^>]*' <module>/build/test-results/test/TEST-*<TestClass>.xml
```

特殊行不能用上面的模板，各自如下（与矩阵表头 5 行一一对应）：

| 行 | 运行方式 |
|---|---|
| #663 | 该 PR 自身只有 **10** 个改动文件（5 个 Java 修改 / 1 个 Java 测试新增 / 1 个 datagen JSON 重命名 / 3 个 datagen JSON 删除，见 `pull_request_read method:get_files`），不是合并态的 92 条落盘路径：应用这 10 个后 `--rerun-tasks :core:test`（2445/0）与 `:neoforge:runData` + `:neoforge:test`（28/0）；它同时改生产源码、既有断言与生成 JSON，故单列 |
| #686 | 应用后 `:core:test` 跑三个类：`EnergyConductorTest`(3)、`NativeTransportRuntimeTest`(6)、`CatalogTransportTickBudgetResetTest`(2) |
| #687 | 模块为 `:neoforge:test`，过滤器 `*OreDictionaryFurnaceNativeDomainTest`（5/0） |
| #688 | 只替换 `CoalFamilyMaterials`/`StoneLayerMaterials` 与两个既有测试，跑 `:core:test` 全量（2441/0，与基线同数） |
| #690 | 不跑 Java：`cd qa && python3 -m unittest discover -s tests`（83 OK，skipped=8，即本 PR 让 8 个 `RunnerTests` 在非 POSIX 上跳过） |
| #674 / #676 | 模块为 `:migration-tools:test` |

**快照的定义**：当前归档（`MERGED-73-*`，见第 3–5 行）固定的是 **2026-12-08 采集时 73 个开放 PR 的 head**，其中其余 72 个是各自当时的真实 head、**#685 自身固定为 `eff2c7e15898fce6e772f5eb1e364a45d461e30f`**；本报告此后新增的 10 个 `MERGED-73-*` 归档文件（HEADS / MANIFEST / DELETIONS / JUNIT 索引 / 4 个 JUNIT 分卷 / BUILD-LOG / RUN）与这些文字本身不在快照内——本报告不是被测对象，自指的归档文件不会被列进自己的清单，其后续提交也不改变任何生产代码或测试。

作为对照，**2026-12-07 的冻结快照**（那次运行时 #685 固定为 `cc223dc2347aa03e2a39fa9fa9cf446ba7a0fd0d`）**已不保留归档产物**，只留下 `PR-BATCH-MERGED-73-RUN.tsv` 这条历史记录；它的数字（5886）与口径（92+4、`7m 58s`）只作追溯，不用于当前验收。提交。

**历史快照（2026-12-07，5886）没有以 `MERGED-73-*` 文件形式保留。** 这批文件现在记录的是 **2026-12-08 的 5939 运行**（72 个当前 head + #685 自身前一快照、106 条落盘路径 + 4 条删除、`BUILD SUCCESSFUL in 9m 14s`），因此不能用来证明 5886。

2026-12-07 那次运行（92 条落盘路径 + 4 条删除、`7m 58s`）只保留一条**历史记录**：`docs/reports/data/PR-BATCH-MERGED-73-RUN.tsv`（该文件头部已标注「已被取代的历史快照」）。两者口径不同，不可混用。

当前 `MERGED-73-*` 的复现方式：把这 **106** 个文件铺到干净 `main`、删掉 `MERGED-73-DELETIONS.txt` 里那 **4** 个路径，四模块 `--rerun-tasks` 一次跑完；导出与汇总命令见 `MERGED-73-JUNIT-SUITES.tsv` 索引。

两次运行的关系：首次（2026-12-07T09:02–09:10Z，`7m 57s`）漏删 rename 的源，树上多一个陈旧 JSON；补上第 4 条删除后在修正树上重跑，四模块计数**完全相同**（5886/0/0，`7m 58s`），说明该陈旧生成文件不参与测试计数。这两个 2026-12-07 的时间点只作历史对照：**当前**归档的 `MERGED-73-JUNIT-SUITES-1..4.tsv` 的 suite 时间戳落在 **2026-12-08T00:39:36Z–00:48:38Z**（即 5939 那次），与上面的历史记录不是同一批产物。另有源码摘要用于排除「Java 源码被改动而计数不变」，复算命令为

```
cd <合并树> && find core/src tools neoforge/src -name '*.java' -print0 \
  | sort -z | xargs -0 sha256sum | sha256sum
```

该摘要**只覆盖 Java 源码**（`core/src`、`tools`、`neoforge/src` 下的 `*.java`，2965 个文件），不含 Gradle 配置、脚本、`qa/` 的 Python 测试与非 Java 资源——而 #663 的合并内容恰恰包含新增/删除的生成 JSON，这些不在摘要里。因此：合并树的身份由「73 个 PR 的 head SHA + 各 PR 的改动文件清单」界定，Java 摘要只是**附加**校验，用于排除「Java 源码被改动而计数不变」这一类偏差；引用摘要时不能把它当作整棵树的指纹。

### 证据留存与可验证性分层

本报告把每条主张按「外部可复核到什么程度」分成三层，读者据此判断该信到哪一步。**落库的是可复算的输入（head SHA、文件哈希、命令、清单）、由 JUnit XML 逐 suite 导出的汇总，以及合并态那次运行的完整 Gradle 日志；原始 JUnit XML 文件本身未入库**——这是这份报告的已知短板，也是为什么运行成功与否仍留在 B 层。

| 层 | 含义 | 本报告中的例子 |
|---|---|---|
| A 仓库内可复核 | 只读查询即可判定真假（对照的是输入与身份，不是运行产物） | 66 行 TSV 的 `run_head_sha`/`applied_sha256s` 与 GitHub 内容比对一致（抽样 5 行已复算）；矩阵 66 行与 TSV 66 行计数相同；#663 的 10 个改动文件与其 1 重命名 + 3 删除的 datagen 效果；`MERGED-73-HEADS.txt` / `MERGED-73-MANIFEST.tsv` / `MERGED-73-DELETIONS.txt` 与 GitHub 上 73 个 head 的对应关系 |
| B 只能重跑复现 | 输入齐全、步骤可执行，但「当时跑成功了」无法由仓库证明（归档的是派生汇总与日志，不是原始 JUnit XML） | 66 行的 `tests/failures/errors`；#615 与 5 个专项行的结果；**四模块合计 2763 / 2750 / 423 / 3 = 5939**（2026-12-08 快照；`MERGED-73-JUNIT-SUITES.tsv` 是逐 suite 导出，`MERGED-73-BUILD-LOG.txt` 是完整 Gradle 日志，两者都由那次运行产生，但仍属派生证据）；QA 的 attributes / marker-order / attestation / gametest-gate / client-log / phase5 / canonical-json PASS |
| C 本会话动作，不可复核 | 发生在会话里、仓库与本地 checkout 都不留痕 | PR 的创建与关闭（#669/#671/#689）、容器内全部运行、`maven.neoforged.net` 与外网访问失败、`gh` 认证失败 |

换句话说：**B 层数字请当作「作者报告 + 可复现配方」，不是已独立验证的结论**；升级为 A 层只有一条路，即把原始 JUnit XML 与完整构建日志作为不经过人手转换的产物入库。当前归档的合并态证据是 **2026-12-08 的 5939 运行**（72 个当前 head + #685 自身前一快照），已归档输入、逐 suite 导出与完整 Gradle 日志，但仍**留在 B 层**：上述派生文件不是原始 XML，重跑者仍需要一次约 9 分钟的四模块运行来独立确认。历史上的 5886（2026-12-07）只作记录，其产物未保留。C 层则连重跑都无法还原，只能作为叙述。
## 外部审查覆盖（截至 2026-12-07）

本批 72 个开放 PR（#615–#690，排除本报告自身 #685）**全部**有一条独立审查结论落在对应 PR 的评论里。

| 项 | 数量 |
|---|---|
| 独立审查结论已留痕 | **72 / 72** |
| 第一轮直接 `approve` | 24 |
| 复审第一轮即 `approve`（原 request-changes 已修） | 41 |
| 复审要求修改 → 已修 → 第三轮确认 `approve` | 6 |
| 仍待确认 | **0** |

**收敛状态：72 个开放 PR 全部 `approve`**；其中 47 个经历过「发现问题 → 修复 → 复审」的闭环，最长的一个走完三轮才闭合（#643：两次把守卫伪造成语义，第三轮按 legacy 真正建模 MEAT/ROTTEN）。

**审查方式**：每个 PR 单独派一个 **codex 子代理**，只读运行、无本仓库写权限，只审该 PR 自身的 diff；结论原文由维护者转录，不改写。判据固定为四条：

1. `core/` 不得引入 `net.minecraft.*` / `net.neoforged.*`；
2. 资源与形态路径必须是 snake_case；
3. **测试必须执行所声称的语义**——只断言 provenance 字符串、元素个数或「非空」不算覆盖；
4. legacy 相关断言必须可追溯到 pinned commit `3703e403…`，且不得超出 PR 标题范围。

**审查实际抓到的问题类型**：

- 最多的一类是「测了但没执行语义」：`assertTrue(condition.contains(...))`、`assertEquals(n, outputs().size())`、`assertFalse(list.isEmpty())` —— 判据 3 会把它们全部拦下，改成执行谓词、逐行字段表或规范化摘要（见下）。
- 其次是「期望值取自被测实现」：例如从 `CompleteTransportCatalog.find(...)` 取期望管道 id，或 `a.compareTo(b) < 0 ? a : b` 决定期望前驱——两边一起错就发现不了。
- **四处生产端真实错误**：
  - `#621` lonsdaleite 灰分形态（`U*2` 应为 2 个整份 `dust`，原为 `dust_small×2`）；
  - `#643` 鱼的 MEAT/ROTTEN 语义（legacy 累加所有 MEAT 组分并在出现 ROTTEN 时选 `FishRotten`，现代实现只累加 `fish_raw` 且恒返回它）；
  - `#663` mineralsoda 重复建模（343→340 计数）；
  - `#665` biomass 的 water 族查询（`family()` 用 `legacy/<name>` 查，但 `CompleteFluidCatalog.fluidTag` 只把 legacy `WATER` 映射为 `FluidTags.WATER`、其余才生成 `legacy/<name>`，所以 water 族长期匹配为空；修复后 baleGrass/cropRice 由 1003 → **1088** 行、其余标签 944 → **1024** 行）。

**大目录的覆盖手法**：当目录规模超出逐行列举（`#647` 1148 行、`#661` 135、`#662` 53、`#663` 80、`#665` 单标签 1003 行），改用**规范化摘要**：固定字段顺序与分隔符、C collation 排序、`\n` 连接后取 SHA-256，并同时断言行数与若干可读锚点；序列化格式与复算命令写在测试注释里，外部可独立重算。`#621`/`#642`/`#645` 等仍在写入上限内的目录则用逐行期望表。

**工具受限时的处置**：部分 codex 实例拿不到 GitHub 工具。做法是把该 PR 的改动文件落盘到 `.stage-review/<pr>/`，让审查者按本地路径复审；若确实无法访问，审查者被要求返回 `VERDICT: blocked` 而不是编造 finding——这保证了「有结论」的 72 个 PR 里没有一条是把环境故障写成代码缺陷。

**收尾时的两处证据边界**：`#621` 的单类结果最初采自带其他 PR 文件的树，随后已在干净树上补做**全量**复验（`main` 的 `core/src` + 仅本 PR 两个文件 → **2449 tests / 0 failures**，= 基线 2441 + 新增 8 例），此边界已解除；`#687` 的配方执行走到「发布出去的 recipe holder 的 ingredient 与 result」这一层，未走 `RecipeManager` 整链 reload，属已知边界。

## 交付状态（2026-12-07 收口）

| 项 | 值 |
|---|---|
| 开放 PR | **73**（#615–#690），无重叠路径 |
| 独立 codex 审查结论 | **72 / 72**（#685 为报告自身），**全部 approve** |
| 经历「发现 → 修复 → 复审」闭环 | 47 |
| 生产端真实缺陷（本批审查发现并修复） | **4** |
| 已合并 PR | **0** |

四处生产端缺陷：`#621` lonsdaleite 灰分形态；`#643` 鱼的 MEAT/ROTTEN 未实现；`#663` mineralsoda 重复建模（343→340）；`#665` biomass water 族未展开（1003→1088 / 944→1024 行）。

外部审查全部落在对应 PR 的评论里，逐 PR 状态与合并前置见 `docs/reports/EXTERNAL-REVIEW-HANDOFF-2026-12-07.md`。**合并需要 owner 授权**，本会话未执行任何合并。

## 结论

截至 2026-12-08（**72 个当前 head + #685 自身前一快照**的合并态快照），**73 个开放 PR**（#615–#690）在整批合入的形态下：`core` **2763**、`neoforge` **2750**、`migration-tools` **423**、`localization-tools` **3**，合计 **5939 tests / 0 failures / 0 errors**（B 层：输入 `MERGED-73-HEADS/MANIFEST/DELETIONS`、逐 suite 导出 `MERGED-73-JUNIT-SUITES-1..4.tsv`（索引 `MERGED-73-JUNIT-SUITES.tsv`）、完整 Gradle 日志 `MERGED-73-BUILD-LOG.txt` 已归档；`BUILD SUCCESSFUL in 9m 14s`，`24 actionable tasks: 24 executed`；原始 JUnit XML 未入库）。QA 方面：attributes / marker-order / attestation / gametest-gate(py) / client-log / phase5 / canonical-json 均 PASS；`test-worldgen-audit-driver-contract.sh` 仅 sh 侧 PASS（ps1 侧因容器无 `pwsh` 未测）；`run-acceptance.sh` 未运行（需真实客户端）。上述 QA 结论同为 B 层：输入与命令可复现，运行产物未落库。

合并前需注意两处**在最终 73-PR 运行中发现**并已修复的阻塞，均属 #663：5 处 `343→340` 计数断言、以及 datagen 产物（1 个重命名 + 3 个删除：`f05_food_l603_gt6modern_distilled_water.json` → `f05_food_l603.json`，另 3 个带水后缀文件删除，四个旧路径全部消失）。更早一轮审计还发现 #674 的 add/add 冲突（已在 #674 内按并集重建）。
![](https://img.shields.io/badge/powered_by-dsh-4D6BFE?style=flat-square&logo=deepseek&logoColor=white)