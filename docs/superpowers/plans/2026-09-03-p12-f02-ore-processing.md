# P12-F02 矿石处理完整链实现计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development（推荐）或 superpowers:executing-plans 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法来跟踪进度；实现必须遵守 test-driven-development，提交 PR 前使用 verification-before-completion 与 requesting-code-review。

**目标：** 为当前八种可执行矿石材料生成确定、可审计的 ore/crushed/purified/centrifuged/dust 加工链及有序副产物，并接入现有配方加载与 P12-E03 共享消费者。

**架构：** `migration/reviewed/batch-002-ore-processing.json` 保存人工核定的矿石 profile，现有 reviewed-content 生成器产出纯 Java profile 清单；`core` 的矿石专用规则目录将 profile、材料/形态/流体目录展开为 `ProcessingRecipe`，同时保留现有四条 Crusher 配方。NeoForge 只复用现有处理配方 codec、datagen 与 reload 路径；PR #159 只在一次性远端集成分支参与验证，不被修改或合并。

**技术栈：** Java 21、JUnit 5、Gson、NeoForge 21.1、Gradle reviewed-content/datagen 管线、PowerShell 迁移账本生成器。

---

## 执行环境

所有 Gradle 编译、测试、生成和构建命令都在 `192.168.88.9` 的隔离 Docker 工作副本中运行，进程级 `GRADLE_USER_HOME` 使用项目持久缓存；本机只做 Git、文本检查和轻量仓库检查。远端不可用时停止并报告，不回退到本机重负载构建。任务结束只删除已确认属于 P12-F02 的临时容器、临时 worktree 和临时 integration branch，不删除持久 Gradle 缓存，不执行 Docker prune。

## 文件结构

- 修改 `migration/reviewed/batch-002-ore-processing.json`：增加八种材料的 reviewed ore profiles、顺序副产物与特殊洗矿能力。
- 修改 `tools/migration/src/main/java/org/gt6modern/tools/migration/ReviewedContentGenerator.java`：解析、校验并生成 ore profile Java 清单及 manifest 计数。
- 修改 `tools/migration/src/test/java/org/gt6modern/tools/migration/ReviewedContentGeneratorTest.java`：锁定 profile 生成、顺序和 fail-closed 校验。
- 创建 `core/src/main/java/org/gt6modern/core/recipe/ore/OreProcessingProfile.java`：不可变矿石语义值对象。
- 创建 `core/src/main/java/org/gt6modern/core/recipe/ore/OreProcessingWash.java`：`MERCURY`、`PERSULFATE`、`FIRESTONE` 三种已审核特殊洗矿能力。
- 创建 `core/src/main/java/org/gt6modern/core/recipe/generated/GeneratedReviewedOreProcessingProfiles.java`：由 reviewed-content 管线生成的八条 profile。
- 创建 `core/src/main/java/org/gt6modern/core/recipe/ore/OreProcessingRuleCatalog.java`：确定性展开 Crusher、Sluice、Centrifuge 与 Shredder 配方。
- 修改 `core/src/main/java/org/gt6modern/core/form/StarterMaterialForms.java`：注册精确 `dust_div72 = U/72` 形态。
- 修改 `core/src/main/java/org/gt6modern/core/recipe/StarterProcessingRecipes.java`：将既有四条 reviewed Crusher 配方与矿石规则展开结果合并。
- 创建 `core/src/test/java/org/gt6modern/core/recipe/ore/OreProcessingProfileTest.java`：锁 profile 字面量、顺序与输入拒绝。
- 创建 `core/src/test/java/org/gt6modern/core/recipe/ore/OreProcessingRuleCatalogTest.java`：锁完整链、守恒、概率、排序、冲突和缺失引用。
- 修改 `core/src/test/java/org/gt6modern/core/form/MaterialFormModelTest.java`：锁 `dust_div72` 精确单位与注册。
- 修改 `core/src/test/java/org/gt6modern/core/recipe/OreProcessingRecipeChainTest.java`：把四条 Crusher 回归断言扩展为八材料完整链断言。
- 创建 `neoforge/src/test/java/org/gt6modern/neoforge/recipe/OreProcessingRecipeSerializationTest.java`：对全部矿石链配方执行真实 codec round trip。
- 生成/更新 `neoforge/src/generated/resources/data/gt6modern/gt6modern/processing_recipes/**`：由现有 provider 写出的完整矿链 JSON。
- 修改 `tools/migration/scripts/generate-ore-processing-resolutions.ps1`：将 F02 已覆盖行、F03 所有权、Phase 13 compat 和 fake display 行分别裁定。
- 修改 `tools/migration/src/test/java/org/gt6modern/tools/migration/OreProcessingResolutionLedgerTest.java`：锁 296 条守恒和 F02 零非终态。
- 更新 `migration/resolutions/007-t127f-ore-processing-recipes.json`、`migration/generated/semantic-coverage-ledger.json`、`migration/generated/semantic-coverage-summary.json`：保存重新生成的裁定。
- 更新 `docs/LEGACY_MAPPING.md`、`docs/PARITY_MATRIX.md`、`docs/topics/ARCHITECTURE.md` 与 `docs/PLANS/PHASE12-capability-packages.md`：记录实现证据和仍未进入主线的状态；仅在出现现有决定无法覆盖的行为差异时修改 `docs/DECISIONS.md`。

## 任务 1：精确形态与 profile 领域约束

- [x] **步骤 1：编写失败测试**

先扩展 `MaterialFormModelTest`，断言 `DUST_DIV72` 每件含 `U/72`、要求 `DUST_FORMS` 且出现在默认 registry。再创建 `OreProcessingProfileTest`，用手工构造的 Cu profile 断言：

- multiplier 必须大于零，tool quality 不得为负，material 不得同时出现在 byproducts，wash 集合不得含空值。
- 构造器保留 Cu 的副产物顺序与 immutable copy，且目标数量使用精确 `MaterialAmount`。

独立字面量示例：

```java
assertEquals(List.of("cobaltite", "gold", "nickel", "malachite", "arsenic"),
    copper.byproducts().stream().map(id -> id.value().path()).toList());
assertEquals(MaterialAmount.ofWholeFraction(1, 72),
    StarterMaterialForms.DUST_DIV72.materialPerItem().orElseThrow());
```

- [x] **步骤 2：运行测试验证正确失败**

运行：

```text
./gradlew --no-daemon --console=plain :core:test --tests '*MaterialFormModelTest' --tests '*OreProcessingProfileTest'
```

预期：编译失败，缺少 `DUST_DIV72`、`OreProcessingProfile` 或 `OreProcessingWash`。

- [x] **步骤 3：编写最小领域实现**

创建 `OreProcessingWash` 与 `OreProcessingProfile`。record 构造器复制集合、验证数值，并公开精确目标：

```java
public record OreProcessingProfile(
    MaterialId materialId,
    MaterialId crushingTargetMaterial,
    MaterialAmount crushingTargetAmount,
    MaterialId pulverTargetMaterial,
    MaterialAmount pulverTargetAmount,
    long oreMultiplier,
    long oreProcessingMultiplier,
    int toolQuality,
    List<MaterialId> byproducts,
    Set<OreProcessingWash> specialWashes,
    String sourceEntryKey,
    Map<String, String> legacyProvenance
) {}
```

在 `StarterMaterialForms` 注册 `DUST_DIV72`，不改其他形态数量或标签。

- [x] **步骤 4：运行 focused tests 验证绿灯**

重跑任务 1 命令，预期全部 PASS 且输出无 warning/error。

- [x] **步骤 5：提交并立即推送**

提交信息：

```text
feat(P12-F02): model exact ore processing profiles
```

## 任务 2：Reviewed profile 生成管线

- [x] **步骤 1：编写失败测试**

扩展 `ReviewedContentGeneratorTest`，用真实 batch fixture 断言生成文件包含 `GeneratedReviewedOreProcessingProfiles.java`，Cu 的副产物顺序严格为 `cobaltite, gold, nickel, malachite, arsenic`，Gold 带 `MERCURY`，Cu 带 `PERSULFATE`，Ilmenite 带 `FIRESTONE`。另加重复 material、负 multiplier、负 tool quality、空 provenance 和未知 wash 名称的拒绝测试。

测试断言使用生成文件中的固定 profile 片段：

```java
assertTrue(source.contains("MaterialId.gt6Modern(\"copper\")"));
assertTrue(source.indexOf("cobaltite") < source.indexOf("gold"));
assertThrows(IllegalArgumentException.class, () -> generate(duplicateMaterialBatch));
```

- [x] **步骤 2：运行测试验证正确失败**

在远端 Docker 工作副本运行：

```text
./gradlew --no-daemon --console=plain :migration-tools:test --tests '*ReviewedContentGeneratorTest'
```

预期：FAIL，原因是生成结果尚无 `GeneratedReviewedOreProcessingProfiles.java`，而不是 fixture 解析错误。

- [x] **步骤 3：加入 reviewed profile 数据与最小生成实现**

在 batch-002 增加 `oreProfiles`。每条 profile 必须含 `sourceEntryKey`、material、crushing/pulver target 与精确分数、ore multiplier、ore-processing multiplier、tool quality、有序 byproducts、special washes 和四字段 legacy provenance。八条 material 固定为：

```text
bauxite, copper, gold, ilmenite, iron, oil_shale, rutile, tin
```

在 `ReviewedContentGenerator` 增加一致的记录类型并保持排序：

```java
private record OreProfileDef(
    String sourceEntryKey,
    String material,
    TargetDef crushingTarget,
    TargetDef pulverTarget,
    long oreMultiplier,
    long oreProcessingMultiplier,
    int toolQuality,
    List<String> byproducts,
    Set<String> specialWashes,
    Map<String, String> legacyProvenance
) {}
```

生成类构造 `MaterialAmount.ofWholeFraction(numerator, denominator)`，不得在生成阶段做浮点换算。profile material、target 与 byproduct 重复或空值必须抛出带 material ID 的异常。扩展 `OreProcessingProfileTest`，断言八条生成 profile 均能解析，且 Cu/Gold/Tin/Bauxite/Ilmenite/Rutile/Oil Shale 的副产物顺序与 `MT.java:3025,3029-3032,3040` 的字面序列一致。

- [x] **步骤 4：重新生成并验证绿灯**

运行：

```text
./gradlew --no-daemon --console=plain :migration-tools:generateReviewedContent
./gradlew --no-daemon --console=plain :migration-tools:test --tests '*ReviewedContentGeneratorTest'
./gradlew --no-daemon --console=plain :migration-tools:verifyReviewedContent
./gradlew --no-daemon --console=plain :core:test --tests '*OreProcessingProfileTest'
```

预期：四条均 `BUILD SUCCESSFUL`；第二次生成 profile 顺序与第一遍相同。

- [x] **步骤 5：提交并立即推送**

提交文件仅含 batch、生成器、生成器测试、生成 profile 类、profile 测试扩展和 reviewed manifest；提交信息：

```text
feat(P12-F02): generate reviewed ore profiles
```

## 任务 3：Crusher 与 Shredder 的确定性展开

- [x] **步骤 1：编写失败测试**

创建 `OreProcessingRuleCatalogTest`，先点名会被捕获的破坏：错误 multiplier 会改变 Crusher 产量，错误 tool quality 会改变 duration，错误 dust 组合会破坏物料守恒，遍历顺序变化会改变 ID/顺序。

测试使用手工字面量：

```java
assertRecipe("crusher/copper_ore", "ore", 1, "crushed", 2, 128, 16);
assertRecipe("crusher/gold_ore", "ore", 1, "crushed", 2, 384, 16);
assertOutputs("shredder/copper_crushed",
    List.of("dust", "tiny_dust", "dust_div72"), List.of(1L, 1L, 1L));
assertMaterialUnitsConserved("shredder/copper_crushed");
```

增加以下失败输入测试：缺 profile material、缺 target、目标形态不受材料支持、相同 recipe ID 但语义不同的 reviewed row、两个 profile 使用同 material。对 profiles 正序与反序展开后比较完整 recipe list 相等。

- [x] **步骤 2：运行测试验证正确失败**

运行：

```text
./gradlew --no-daemon --console=plain :core:test --tests '*OreProcessingRuleCatalogTest'
```

预期：编译失败，缺少 `OreProcessingRuleCatalog`。

- [x] **步骤 3：实现 Crusher/Shredder 最小规则**

创建 `OreProcessingRuleCatalog`，默认入口签名保持稳定：

```java
public static List<ProcessingRecipe> expand(
    Collection<OreProcessingProfile> profiles,
    Collection<ProcessingRecipe> reviewedRecipes,
    MaterialRegistry materials,
    MaterialFormRegistry forms,
    CompleteContentCatalog content,
    CompleteFluidCatalog fluids
)
```

先按 material ID 排 profiles，再按 recipe ID 排输出。Crusher 候选若与既有四条 ID 相同，只有 record 完全相等时复用既有行；语义不等立即失败。既有 Copper/Tin 行保持不变；Gold 的主产物和时长保持不变，并补回旧版 5% Cinnabar gem 副产物；Iron 行按固定旧源中的 `Fe.setOreMultiplier(3).setCrushing(Fe2O3, U)` 纠正为 `hematite crushed ×6 / 1152 ticks`，替代 D079 在缺少完整 profile 时写入的 `iron dust ×2 / 384 ticks`。Shredder 为每种可支持形态生成下列精确输出，保持重复 `dust_div72` 为独立槽位：

```text
crushed                 -> dust + tiny_dust + dust_div72
crushed_purified        -> dust + small_dust
crushed_centrifuged     -> dust + small_dust + tiny_dust + dust_div72
crushed_tiny            -> tiny_dust + dust_div72
crushed_purified_tiny   -> tiny_dust + dust_div72 + dust_div72
crushed_centrifuged_tiny-> tiny_dust + dust_div72 + dust_div72 + dust_div72
```

带 `MORTAR_GRINDABLE` 的材料使用 16 ticks，否则使用 256 ticks；Shredder 统一 16 EU/t 并通过现有 map-energy binding 校验。

- [x] **步骤 4：运行 focused tests 与既有 Crusher 回归**

运行：

```text
./gradlew --no-daemon --console=plain :core:test --tests '*OreProcessingRuleCatalogTest' --tests '*OreProcessingRecipeChainTest' --tests '*RecipeIndexTest'
```

预期：全部 PASS；既有四条 Crusher 的 ID 和功率不变，Copper/Tin 行不变，Gold 保持主产物与时长并增加 5% Cinnabar gem，Iron 通过新 profile 锁定上述纠正值。

- [x] **步骤 5：提交并立即推送**

提交信息：

```text
feat(P12-F02): expand crusher and shredder ore rules
```

## 任务 4：Sluice、Centrifuge 与有序副产物

- [x] **步骤 1：添加下一组失败测试**

继续扩展 `OreProcessingRuleCatalogTest`，先点名破坏：交换 byproducts 会改变输出槽位，复用主材料代替缺失引用会掩盖 catalog 错误，错误 chance 会改变收益，fluid/solid 判定错误会把常温流体放入物品槽。

锁定旧版字面行为：

```java
assertEquals(List.of(10000, 300, 300, 300, 300, 300, 300, 300, 300),
    sluice.outputChances());
assertEquals(900, requireFluid(sluice.fluidInputs(), "minecraft:water").amountMb());
assertEquals(900, requireFluid(sluice.fluidOutputs(), "gt6modern:sluicejuice").amountMb());
assertEquals(144L, sluice.durationTicks());
```

同时断言 tiny 路线为 100 mB/16 ticks；Centrifuge 只取前三个有序副产物，常温可用 fluid 进入 fluid outputs，否则进入 `crushed_centrifuged_tiny`；时长分别为 `144 * (toolQuality + 1)` 与 `16 * (toolQuality + 1)`，均为 16 EU/t。

- [x] **步骤 2：运行测试验证正确失败**

运行任务 3 的 focused 命令，预期：测试失败，原因是尚无 Sluice/Centrifuge recipe ID。

- [x] **步骤 3：加入最小清洗与分离规则**

使用 `ProcessingRecipe.generalized` 创建真实多输入/流体配方。Sluice 对每个 profile 生成 normal/tiny 两条；副产物不足八个时按旧版 `UT.Code.select(index, aMat, byproducts)` 规则用主材料补足，输出顺序不压缩。

Centrifuge 对 purified normal/tiny 各生成一条。通过 `CompleteFluidCatalog.entries()` 建立唯一的 material-id→常温 fluid 映射；零个映射走固体，恰好一个映射走 fluid，多于一个映射 fail-closed。不要加入 IC2 mirror、Sifting gem 支线或 Steam Cracking。

- [x] **步骤 4：运行 focused tests 验证绿灯**

运行：

```text
./gradlew --no-daemon --console=plain :core:test --tests '*OreProcessingRuleCatalogTest' --tests '*ProcessingRecipeTest' --tests '*RecipeIndexTest'
```

预期：全部 PASS，输出顺序、概率与 exact material units 均被字面断言锁住。

- [x] **步骤 5：提交并立即推送**

提交信息：

```text
feat(P12-F02): add washing and separation ore rules
```

## 任务 5：Reviewed 特殊洗矿、运行时入口与序列化

- [x] **步骤 1：编写失败测试**

在 `OreProcessingRuleCatalogTest` 增加三种 profile-gated 特殊路线：Gold/Mercury、Copper/Persulfate、Ilmenite/Firestone。测试按每个 profile 实际声明的 `specialWashes` 逐项断言：未声明某种 wash 的材料不得生成对应 Bath ID；这也覆盖 Bauxite、Rutile 以及同时声明 Firestone/Mercury 的 Tin。所有 reagent material/fluid 和 water-family fluid 必须先由 catalog 解析。

在 `OreProcessingRecipeChainTest` 断言 `StarterProcessingRecipes.all()` 含完整八材料链、没有重复 recipe ID 或重复 map+完整输入签名，且原四条 Crusher 对象仍可由公开常量找到。

创建 `OreProcessingRecipeSerializationTest`，对 `StarterProcessingRecipeProvider.all()` 中 ID 路径属于 `crusher/`、`shredder/`、`sluice/`、`centrifuge/`、`bath/ore_` 的每条配方执行：

```java
JsonElement encoded = ProcessingRecipeJson.encode(recipe);
ResourceLocation resourceId = ResourceLocation.fromNamespaceAndPath(
    recipe.id().value().namespace(), recipe.id().value().path());
ProcessingRecipe decoded = ProcessingRecipeJson.decode(resourceId, encoded);
assertEquals(recipe, decoded, recipe.id().toString());
```

- [x] **步骤 2：运行测试验证正确失败**

运行：

```text
./gradlew --no-daemon --console=plain :core:test --tests '*OreProcessing*' :neoforge:test --tests '*OreProcessingRecipeSerializationTest'
```

预期：FAIL，原因是特殊 Bath rows 尚未生成、starter 入口尚未接线或序列化测试发现缺失 catalog 引用。

- [x] **步骤 3：最小实现特殊路线与接线**

特殊路线只由 reviewed profile 的 `specialWashes` 枚举触发：

- `MERCURY`：Hg 流体洗 normal/tiny crushed；
- `PERSULFATE`：只使用 reviewed sodium/potassium persulfate dust 与 water-family fluid；
- `FIRESTONE`：只使用已解析的 Firestone/Pyrotheum/Octine reagent 与 water-family fluid，并输出相应 steam。

每条 ID 包含 material、wash 类型、reagent、water ID 与 size，避免不同流体候选碰撞。将 `StarterProcessingRecipes.ALL` 改为 `OreProcessingRuleCatalog.expand(...)` 的不可变结果；NeoForge provider 保持现有 `StarterProcessingRecipes + GeneratedReviewedGeneralizedRecipes` 组合，不新建运行时。

- [x] **步骤 4：运行 focused tests、生成数据并验证幂等**

远端 Docker 中串行运行：

```text
./gradlew --no-daemon --console=plain :core:test --tests '*OreProcessing*' :neoforge:test --tests '*OreProcessingRecipeSerializationTest'
./gradlew --no-daemon --console=plain :neoforge:runData
./gradlew --no-daemon --console=plain :neoforge:runData
```

预期：focused tests PASS；第二次 datagen 报告 `written: 0`，生成树无额外漂移。

- [x] **步骤 5：提交并立即推送**

提交 runtime、测试与 datagen 生成资源；提交信息：

```text
feat(P12-F02): publish complete ore processing recipes
```

## 任务 6：迁移裁定、文档、完整验证与开放 PR

- [x] **步骤 1：先写失败的 ledger 测试**

修改 `OreProcessingResolutionLedgerTest`，断言总数仍为 296，并逐行验证：

- `decision` 以 `P12-F02/` 开头的条目全部为 `MIGRATED`；
- fake `ByProductList` 为 `INTENTIONAL_DROP` 且带既有 decision 引用；
- 旧 IC2/cross-mod mirror 为 `PHASE_13_COMPAT`；
- 主能力属于化学域的行仍为 `PARTIALLY_MIGRATED`，decision 明确以 `P12-F03/` 开头；
- 任何 `PARTIALLY_MIGRATED` 行都不得以 `P12-F02/` 开头；
- summary 与 entries 实际计数完全相等。

运行：

```text
./gradlew --no-daemon --console=plain :migration-tools:test --tests '*OreProcessingResolutionLedgerTest'
```

预期：FAIL，因为旧生成脚本仍输出 `T127F-C/*` 裁定。

- [x] **步骤 2：最小修改 ledger 生成器并重新生成**

在 `generate-ore-processing-resolutions.ps1` 用固定 legacy 文件+行区间和 sourceEntryKey 做所有权表，不以正则猜测能力。每个 `MIGRATED` 行指向 `batch-002`、生成 profile 或具体核心测试；F03/Phase 13/fake 行携带精确原因。

运行两次生成器并比较工作树，随后运行：

```text
./gradlew --no-daemon --console=plain :migration-tools:test --tests '*OreProcessingResolutionLedgerTest'
./gradlew --no-daemon --console=plain :migration-tools:generateSemanticCoverage
./gradlew --no-daemon --console=plain :migration-tools:verifySemanticCoverage
```

预期：测试和两项 coverage 任务均通过，第二次 ledger 生成无 diff。

已知边界：当前 `ProgressionReachabilityChecker` 只读取静态 reviewed batches 和 Bronze starter，不执行 `OreProcessingRuleCatalog` 的 316 条 profile 动态展开。因此现有 `progression-report.json` 仍是 P12-F09 收口前的静态子图报告，不能解读为当前完整配方图；本任务只记录该边界，不扩大到 P12-F09 的全图分析实现。

- [x] **步骤 3：更新任务文档**

更新 legacy mapping、parity、architecture 和 Phase 12 package 表，内容必须区分：分支实现已验证、PR 尚未合并、主线状态仍未改变。若实现没有新增 intentional difference，不创建新的 Decision。

- [x] **步骤 4：运行最终格式与远端 Docker 验证**

确认分支、staged 文件和工作树边界后，分别运行：

```text
./gradlew --no-daemon --console=plain test
./gradlew --no-daemon --console=plain build
./gradlew --no-daemon --console=plain :migration-tools:verifyReviewedContent :migration-tools:verifySemanticCoverage
./gradlew --no-daemon --console=plain :neoforge:runData
./gradlew --no-daemon --console=plain :neoforge:runData
git diff --check
```

预期：test/build 各自 `BUILD SUCCESSFUL`；verifier 通过；第二次 datagen `written: 0`；`git diff --check` 无输出。

实测：远端 Docker 中独立执行的 `test`（45 秒）与 `build`（19 秒）均为
`BUILD SUCCESSFUL`；reviewed-content digest 为
`45a4b4d2bfe064e661c9ae13657c6d54fedbf69d4d7773cf0c279aeab31fef1c3`，
semantic-coverage digest 为
`f37c06d65596ca2b0e6282078f459c0249d3b0ff008df77a210e50dcc7db9aa8`；
连续两次 datagen 均报告 `written: 0`，且 `git diff --check` 无输出。

- [x] **步骤 5：一次性组合验证 PR #159**

在远端临时 integration branch/worktree 合并当前 P12-F02 head 与 `origin/agent/codex-sol/p12-e03-basic-processing`，不推送、不写回任一源分支。添加或运行临时测试，证明至少一个 Crusher、Sluice、Centrifuge 和 Shredder 配方能被 `BasicProcessingPlanner` 找到并执行完整事务；验证结束删除该临时 branch/worktree，不删除 Gradle 持久缓存。

预期（制定计划时）：组合 `test` 与 `build` 通过；源分支 SHA 不变；不修改或合并 PR #159。

实测：开始组合验证前，PR #159 已由外部于 2026-09-04 02:23 UTC 合并；
本任务未修改或合并它。一次性组合树精确使用 P12-F02 `f0a63de4` 与
P12-E03/PR #159 原 head `d5e9d0bd`，重新生成两边共享的 reviewed-content
与 semantic-coverage 产物。临时测试证明 Crusher、Shredder、Sluice、
Centrifuge 各一条代表配方均可被 `RecipeIndex` 找到，经
`BasicProcessingPlanner` 规划并由 `BasicProcessingRuntime` 跑到
`COMPLETED`；focused test、完整 `test`（52 秒）及独立 `build`（22 秒）
全部 `BUILD SUCCESSFUL`。两个源 SHA 均未变化，也没有推送组合分支；
临时测试、分支和 worktree 已删除。

- [x] **步骤 6：提交文档/ledger 并立即推送**

提交信息：

```text
docs(P12-F02): close ore processing migration evidence
```

已提交并推送：`f0a63de4`。

- [ ] **步骤 7：独立审查并逐项处理发现**

向独立 reviewer 提供设计、计划、base/head SHA、完整 diff、旧版符号、focused/full/datagen/ledger/integration 证据。Critical 或 Important 必须修复并重新跑受影响测试及最终验证；复审结论必须明确剩余 warning 是否阻塞 Ready PR。

- [ ] **步骤 8：创建 Ready PR 后停止**

PR 目标为 `main`，正文使用第一人称，列出范围、旧版依据、验证、独立审查、已知边界与回滚提交。创建后检查 `isDraft=false`、state=`OPEN`、merge 状态；不合并，等待其他人审核。
