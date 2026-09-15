# Task 1（批 A）报告 — core 配方值模型扩展

## 状态

DONE — `./gradlew test build` 全绿，提交 `70100a7`。

## 实现摘要

只改 `core`（+ 测试）与 `docs/DECISIONS.md`，未动 neoforge、未迁移配方数据。

- `ProcessingRecipe`（重写为 13 分量 record，保留旧 6 参构造器逐字兼容）：
  - 新增 `itemInputs: List<RecipeItemInput>`：多物品输入；`RecipeItemInput.itemCount == 0` 即「0 数量模板」语义（匹配但永不消耗，对应旧版 `IL.X.get(0)`）。首项必须是被消耗的主输入且与既有 `input` 分量一致（保持旧调用方/索引键语义）。
  - 新增 `fluidInputs/fluidOutputs: List<FluidVolume>`：复用 T127C 的 `FluidId`/`FluidVolume`（mB 计量），未新造平行类型；禁止重复流体身份。
  - 新增 `outputChances: List<Integer>`：万分比（10000 = 100%），长度必须与 outputs 对齐；存量 0 = 旧版未设置 → 行为上视为必出（旧版 `Recipe.java` L756–767：chance ≤ 0 直接给产出）。提供 `outputChanceBasisPoints(int)`（归一化后概率）与 `hasChanceOutputs()`。
  - 新增 `specialValue: long`（默认 0）：按 map 类型化的特殊值（Crucible 温度 K / Fusion 启动 LU / BlastFurnace 热容），单位由 map 声明，模型只存数值（对应旧 `mSpecialValue` + map `mNEISpecialValuePre/Post/Multiplier`）。
  - 新增 `energy: EnergyRequirement`：泛化能量需求（family + unitsPerTick），与旧 `mEUt` 对齐；family 必须绑定 map（见下）。`requiredPower`（RU 16 档的旧字段）保留为旧调用方的动能速率别名，两者速率强制一致。
  - 新增 `flags: RecipeFlags`（`needsEmptyOutput/noNBTChecks/canBeBuffered`），默认值对齐旧版 L679–683：`F/F/T`；提供 `withNeedsEmptyOutput()/withNoNBTChecks()/withNoBuffering()` 对应旧链式 setter。
  - 构造期验证拒绝：负数量、空输出、chance 越界（<0 或 >10000）、chance 数量不匹配、重复物品输入 variant、重复流体身份、能量/动能速率不一致、负 specialValue。
  - 静态工厂 `ProcessingRecipe.generalized(...)` 供后续批次构造通用配方。
- `RecipeEnergyBinding`（新）：能量 family ↔ map 绑定。旧版机器能量类型来自 `migration/generated/machine-catalog.json` 的 `NBT_ENERGY_ACCEPTED`（CU/EU/HU/KU/LU/MU/QU/RF/RU/STEAM/TU），core 侧经 `MachineCatalog`（`energyAccepted` × `recipeMapId = gt6modern:recipe_map/<path>`）联表：`acceptedLegacyUnitCodes(catalog, map)` 返回该 map 全部机器接受的旧单位码；`isEnergyTypeAccepted(catalog, recipe)` 校验配方的 energy family（core family → 旧单位码映射：KINETIC_ROTATION=RU、KINETIC_PUSH=KU、ELECTRICITY=EU、HEAT=HU）。无 catalog 行的 map 不做校验（放行）。未知的 energy family 显式 fail 而非静默绑定。
- `RecipeIndex`（扩展）：
  - 旧 `find(map, input, power)` 语义不变：永不匹配需要额外物品输入或流体输入的配方。
  - 新 `find(map, List<MaterialFormStack>, List<FluidVolume>, power)`：确定性匹配——消耗型输入按 variant 聚合计数（同一 variant 可拆多栈求和）；模板输入只要求存在 ≥1；流体输入按 fluidId 聚合 mB 求和；候选集合并去重后按稳定 recipe ID 升序取首个（与既有测试语义一致）。
  - 既有 4 条 Crusher 配方、`StarterProcessingRecipes`、`ProcessingStateMachine`、neoforge 全部调用方零改动（旧构造路径兼容方案，侵入最小）。

## 旧版引用（已逐行核对）

- `legacy-reference/src/main/java/gregapi/recipes/Recipe.java` L662–714：`mInputs/mOutputs`、`mFluidInputs/mFluidOutputs`、`mChances/mMaxChances`（"A chance of 10000 equals 100% if the MaxChance Value is default"）、`mDuration/mEUt/mSpecialValue`、`mCanBeBuffered=T/mNeedsEmptyOutput=F/mNoNBTChecks=F` 默认值与 `setSpecialNumber/setNoBuffering/setNeedEmptyOut/setNoNBTChecks` 链式 setter。
- L749–767 `getOutputs(Random, int)`：chance ≤ 0 → 产出必给；0 < chance < max → 逐个 Bernoulli；chance ≥ max → 全给。据此确立「存量 0 = 未设置 = 必出」的归一化规则。
- L75–127（RecipeMap 构造器/mPower/mNEISpecialValuePre/Post/Multiplier/mCombinePower）：能量档位与 special value 展示语义归 map 声明，配方只存一个数值。
- `migration/generated/machine-catalog.json`：`energyAccepted` 实际取值集合 CU|EU|HU|KU|LU|MU|QU|RF|RU|STEAM|TU；crusher map 机器 = {KU, RU}，mixer map 机器 = {RU, EU}（联表验证用例）。

## 行为保留

- 0 数量模板输入：匹配但不消耗。
- 万分比 chance，10000 = 100%；未设置（0）视为必出。
- 三个布尔标志的旧默认值（F/F/T）与三个链式 setter 语义。
- 单一 `mEUt` 速率由 map/机器决定含义 → family 绑定 map 并由机器目录联表校验。
- specialValue 只存数值、单位由 map 声明。
- 既有单输入匹配语义与 4 条 Crusher starter 配方、全部调用方行为不变。

## 有意差异（记录于 D077）

- 不可变值对象 + 构造期全量验证（旧版是可变字段 + 运行期守卫）。
- 未建模 `mMaxChances`（恒等于默认 10000）；概率滚动（逐个 Bernoulli）属机器侧行为，本批只存概率。
- 能量 family 是显式身份（EnergyTypeId + 旧单位码映射），非隐式全局单位算术；旧 6 参构造器默认 `KINETIC_PUSH`（对齐 D025 Crusher 切片实际消耗的 KU）。
- `mSpecialItems`、`mHidden/mFakeRecipe/mEnabled` 等非本批字段未建模（属后续批次）。

## 测试清单与结果

`./gradlew test build`（gradle.bat 9.2.1，JDK 21）BUILD SUCCESSFUL：

- `ProcessingRecipeTest`（扩展）：旧构造器默认值（单输入/满 chance/无流体/KINETIC_PUSH/默认 flags）；generalized 全语义；unset-chance 必出；畸形拒绝（模板主输入、chance 10001、chance 数量 0、重复物品 variant、重复流体、负 specialValue、energy/kinetic 速率不一致）。
- `RecipeIndexTest`（扩展，原 6 条全保留）：模板存在性匹配且不消耗；多消耗输入逐一足量才匹配；流体门槛（旧单输入 find 永不匹配含流体配方；同 identity 多源 mB 求和）；generalized 候选跨注册顺序确定性。
- `RecipeEnergyBindingTest`（新）：单位码映射；catalog 联表（crusher={KU,RU}、mixer 拒 KU 收 RU）；无 catalog 行的 map 放行。
- 既有全部 core/neoforge/migration-tools 测试无回归（Crusher 4 配方、状态机、序列化、数据生成等全绿）。

构建备注：沙箱下 gradle 原生库无法写入默认 `~/.gradle`，改用 `GRADLE_USER_HOME=E:\src\gt6-modern\.tmp\gradle-home` + `JAVA_HOME=LibericaJDK-21` 运行（wrapper 因沙箱不可用，与简报一致）。stderr 中 "File watcher server" NativeException 为沙箱下文件监视器噪音，不影响构建结果（exit 0）。

## 提交

`70100a7`（main）— 9 files changed, 849 insertions(+), 15 deletions(-)。

## 自审发现

1. `mMaxChances` 未建模：旧版允许非默认 max（如 chance 5000/max 20000 = 25%）。GT6 实际配方绝大多数用默认 10000；若后续批次遇到真实非默认 max 用例，需扩展为成对 chance/max（已在 D077 差异中注明）。
2. 旧 6 参构造器把 energy family 硬默认为 `KINETIC_PUSH`：对 4 条 Crusher 配方正确（其机器收 KU），但未来任何复用旧构造器的非动能 map 配方应改走 `generalized(...)` 显式声明 family，`RecipeEnergyBinding` 可在加载期兜底校验。
3. `RecipeIndex` 候选收集从单桶变为「每个可用 variant 的桶并集 + TreeSet 去重排序」：对当前 4 条配方量级无影响；万级配方目录下多输入配方查找代价 ≈ 输入槽位数 × 桶大小，仍远小于全表扫描，符合确定性要求。
4. 重复物品输入检测用 `MaterialFormVariant` 值相等（record 语义，与索引键一致），与 core 既有「语义身份」约定吻合（见既有 equivalent-identity 测试）。
5. `.tmp/`、`.superpowers/`、`docs/PLANS/` 为本仓库既有未跟踪工作区目录，未纳入提交。

## 文档更新

- `docs/DECISIONS.md`：新增 D077（泛化配方值模型 + 能量 family 绑定 map）。
- LEGACY_MAPPING / PARITY_MATRIX：本批为纯模型扩展，未迁移具体 legacy 符号到终端态，未改动（配方子系统的映射条目随实际数据迁移批次更新）。
