# Task 2（批 B）报告 — 旧版配方静态提取工具

## 状态

DONE — `gradle test build`（gradle.bat 9.2.1 直连，JDK 21）BUILD SUCCESSFUL，提交 `55c3235`。

## 实现摘要

- 新增 `LegacyRecipeCatalogGenerator`（`tools/migration`，模块 `migration-tools`，仿 T127E 机器目录生成器模式：确定性、provenance、产物入 `migration/generated/`、generate/verify 双命令 + SHA-256 摘要）。
- 扫描 `legacy-reference/src/main/java/gregtech/loaders/`（37 个文件，含子目录 a/b/c），用既有 `JavaSourceSanitizer` 做保偏移注释剥离（行号对得上原始源码），再以正则 + 平衡括号提取器捕获全部 `*.addRecipeN(...)` 调用，天然支持多行调用；注释内的调用被剥成空白不会命中。
- 每条 entry：来源文件/行号、receiver、`RM.<Map>` 符号 + `recipeMapId = gt6modern:recipe_map/<lowercase>`（与 T127E 机器目录约定一致）、方法名、签名族（simple 1 布尔 / extended 5 布尔 / raw 11 参，对照 `Recipe.java` L163–279 逐行核对）、字面可求值的 `euPerTick`/`duration`/`outputChance(s)`（万分比，字段名与批 A `ProcessingRecipe` 模型对齐）/`specialValue`、extended 族标志（optimize/checkForCollisions/fakeRecipe/hidden/logErrors）、以及全部参数的逐字符号表达式（空白归一）+ kind（boolean/number/string/chance-array/constant/symbol/expression）+ dynamic 标记。
- 符号解析走仲裁表，绝不猜测：`MT.*` → T127A material-catalog（1497 符号）、`OP.*` → T127B form-catalog（452）、`FL.*` 与 `FL.make("name")` → T127C fluid-catalog（1068 名字/标签）；`OM/IL/ST` 等暂无仲裁表 → 保留符号、标 `unresolved`。
- 静态不可求值调用保留为 entry 并标 `unresolved` + 机器可读原因（优先级：`non-rm-receiver` > `loop-context` > `dynamic-argument`；loop 检测用 for/while/do 花括号域扫描器）。resolved 门槛：RM 字面 receiver、非循环体、全部参数非 dynamic 且 eut/duration（及出现的 chance）为字面量。
- compat（`gregtech/compat/`，1494 调用）、`addFakeRecipe`（21）、extended 族 fake 标志字面 T、`gregapi/data/RM.java` 静态辅助（148）不提取，仅计入 summary。
- Gradle：`generateRecipeCatalog`（dependsOn generateMachineCatalog）与 `verifyRecipeCatalog`（dependsOn verifyMachineCatalog，挂入 `check`），生成与验证按仓库约束用两次独立 Gradle 调用执行，摘要一致（`4f312061…`）零 diff。
- `docs/DECISIONS.md` 追加 D078（提取器语义、unresolved-as-scope-map 政策、有意差异）。

## 旧版引用（已核对）

- `gregapi/recipes/Recipe.java` L163–279：addRecipeN 三族签名（simple `aOptimize,aEUt,aDuration,[aChance|long[] aChances],…`；extended 前置 5 布尔；raw 11 参 `aInputs,aOutputs,aSpecial,aChances,aFluidInputs,aFluidOutputs,aDuration,aEUt,aSpecialValue`）；`addFakeRecipe` 语义。
- `gregtech/loaders/c/Loader_Recipes_Extruder.java` L44（extended 族样例，逐字段比对）、`Loader_OreProcessing.java` L247/300/351（chance 数组、OM 多输出、循环/OreDict 回调）、`Loader_Recipes_Decomp.java` L64–98（参数 receiver 透传）、`Loader_Recipes_Alloys.java` L34/100（FL.make/FL.make_）、`Loader_Recipes_Furnace.java` L71–99（Map 循环 dynamic 输入）、`Loader_Recipes_Foreign.java` L44–120（chance 单值 + 非 RM receiver ArcFurnaceRecipe）。

## 提取统计

- 总调用（loaders，含 fake/非 RM）2881；提取 entries 2860；跳过 fake 21（含 fake 标志字面 T：0）；compat 计数 1494；RM.java 辅助计数 148。
- resolved 971 / unresolved 1889（dynamic-argument 1350、loop-context 288、non-rm-receiver 251）。
- 签名族：simple 2529、extended 194、raw 137；覆盖 54 个 RM map（Mixer 424、Distillery 308、Bath 209、Extruder 178…）。
- unresolved 按文件 Top：Potions 236、Other 376、Ores 223、Chem 183、Food 142 —— 即批 C+ 的范围地图。

## 测试清单与结果

`LegacyRecipeCatalogGeneratorTest`（5 用例，全绿）：

1. `commentCallsAreIgnoredAndMultiLineCallsAreJoined` — 注释内调用被忽略；多行调用参数接合并归一（行号 4 命中）。
2. `chanceArraysAndFluidArgumentsAreParsed` — `new long[]{10000,1500}` 解析为 outputChances；FL.make 流体参数 kind=symbol。
3. `unresolvedClassificationsCarryReasons` — dynamic-argument / loop-context / non-rm-receiver（tRecipeMap 透传，extended 族 eut=null duration=128）。
4. `symbolResolutionUsesArbitrationTablesOnly` — OM 无表→unresolved；FL.make("molten.copper")→resolved `gt6modern:molten_copper`。
5. `fullCatalogGenerationIsDeterministic` — 两次 generate 全文件零 diff；summary 阈值断言（totalCalls>2800、fake≥21、compat>0、RM 辅助>0、双状态非零、按文件/原因分布）；catalog 全量不变式（resolved 必有 euPerTick/duration，unresolved 必有原因）。

验证命令（按简报用 gradle.bat 直连，`GRADLE_USER_HOME=.tmp\gradle-home`）：

- `:migration-tools:generateRecipeCatalog` → `:migration-tools:verifyRecipeCatalog`（两次独立调用，digest 相同 `4f312061…`，零 diff）。
- `gradle test build --console=plain --no-daemon` → BUILD SUCCESSFUL（含既有全部 core/neoforge/migration-tools 测试与 verify* 任务，无回归）。

## 提交

`55c3235`（main）— 6 files changed, 190,920 insertions(+)：生成器 900 行、测试 183 行、build.gradle 挂接、D078、recipe-catalog.json（4.5 MB，2860 entries）+ summary。

## 自审发现

1. **chance 与输入的歧义**：simple/extended 族 index 3/7 既可能是 `aChance` 也可能是首个输入（旧版重载歧义）。只在该位为字面 `long`/`new long[]{...}`/`ZL_LONG` 时按 chance 解读，否则不产出 chance 字段——永不猜（如 `Furnace L49 addRecipe1(T,16,Math.max(...),500,…)` 的 500 正确落入 chance 位，而 `Mortar L247` 的 `aEvent.mStack` 位不会被误读）。
2. **dynamic 判定是保守启发式**：裸小写标识符（非点后成员、非白名单方法名）即 dynamic；字符串字面量内容已剔除。极端命名（如单字母局部常量传参）会被保守地归入 dynamic-argument——宁可多标 unresolved 也不错标 resolved。
3. **符号 leaf 记录含链式后缀**（如 `IL.Module_Blackstone_Generator.get`）——unresolved 符号名的显示形态，不影响解析判定；批 C 建 IL/OM 仲裁表时可按首段匹配。
4. **行尾约束**：产物以 `System.lineSeparator()` 写出（Windows CRLF），与既有全部生成器一致；跨平台 checkout 后首次 verify 前需行尾归一（HANDOFF 已有同约束记录）。
5. `skippedFakeFlagCalls=0`：loaders 中 extended 族 fake 参数从未字面 T，fake 全部走 `addFakeRecipe`；计数兜底逻辑保留。
6. `HANDOFF.md` 的未提交改动系父会话既有工作区内容，未纳入本提交；`.tmp/`、`.superpowers/`、`docs/PLANS/` 为既有未跟踪目录。

## 文档更新

- `docs/DECISIONS.md`：D078。
- LEGACY_MAPPING / PARITY_MATRIX：本批为工具与数据目录，不迁移运行时符号，未改动（配方子系统映射条目随实际数据迁移批次更新）。

---

# 修复报告 — 审查 Important 1 & 2（基线 `55c3235`）

审查报告：`task-2-review.md`。两条 Important 均为"范围地图精度/防未来误判"性质；修复后重生成、重验证、统计对比如下。

## 修复 1：无花括号循环体不被 loopRegions 识别

- `loopRegions` 增加 `statementBodyStart` 状态：for/while 头之后下一个非空白字符不是 `{` 时，从该偏移起跟踪"单语句循环体"，至第一个 `;` 结束（参数列表内部的 `;` 不存在——调用参数以 `,` 分隔；区域覆盖整个调用表达式）。带花括号路径不变。
- 效果：`Loader_Recipes_Other.java` L467–472 六条 `for (FluidStack tDye : DYE_FLUIDS[...]) RM.Bath.addRecipe1(...)` 从 `dynamic-argument` 改判 `loop-context`；其余无花括号形态（如 for 头内联字符串等）一并覆盖。
- 新测试 `braceLessLoopBodiesAreLoopContext`：样本镜像 Other L467 原文形态，断言 Bath entry reason=loop-context。

## 修复 2：非 RM receiver 误套 raw 模板

- `classify` 的 raw 族判定收紧为 `method.equals("addRecipe") && rmReceiver`；非 RM receiver 的 `addRecipe` 调用归 `signatureFamily:"unknown"`，eut/duration/specialValue/chance/flags 全部抑制（unknown 族索引全 -1，flags.optimize 为 null）。
- simple/extended 族判定不变——`tRecipeMap.addRecipe1(T,T,F,F,F,...)` 这类参数透传仍正确识别为 extended（审查仅指出 raw 模板误套）。
- 效果（catalog 实测）：raw 137 → **2**（仅剩 Foreign L67 `RM.Centrifuge`、L76 `RM.Squeezer`，均为字面 RM receiver，正确）；unknown 0 → **135**（GameRegistry 83、ArcFurnaceRecipe 38、CrusherRecipe 13、mTargetRecipeMap 1，全部 non-rm-receiver，不再产出误导性 flags/eut/duration 字段）。
- 新测试 `nonRmRawReceiverIsUnknownWithoutSignatureFields`：GameRegistry.addRecipe 断言 unknown 族 + 全字段 null + flags.optimize 为 JSON null；同时保留 RM raw 样例断言 raw 模板仍生效（duration=64/eut=16/specialValue=0）。

## 统计变化（旧 → 新）

- bySignatureFamily：simple 2529（不变）、extended 194（不变）、raw 137→**2**、unknown 0→**135**。
- unresolvedReasons：loop-context 288→**370**、dynamic-argument 1350→**1268**（82 条无花括号循环体正确改判；净变化 82 = 370-288）、non-rm-receiver 251（不变）。
- 其余不变：totalCalls 2881 / entries 2860 / resolved 971 / fake 21 / compat 1494 / RM 辅助 148。
- resolved 集合零变化（971 条逐字节不变）——两条修复只影响 unresolved 条目的原因分类与非 RM 条目的字段抑制，不影响任何已发布 resolved 数据。

## 验证

- 两次独立 Gradle 调用：`:migration-tools:generateRecipeCatalog` → digest `9f246ff6…`；`:migration-tools:verifyRecipeCatalog` → 同 digest，零 diff。
- `gradle test build --console=plain --no-daemon` → **BUILD SUCCESSFUL**（7 用例全绿：原 5 + 新 2；既有全部测试无回归）。
- D078 Intentional differences 与 Tests 段已补充两项修复语义。

## 提交

修复 commit 见下（本节由修复批次追加；报告主体为基线 `55c3235` 的原始交付记录）。
