# Task 1（批 A）简报 — core 配方值模型扩展

## 项目位置
GT6 Modern（E:\src\gt6-modern）：GT6 → MC 1.21.1 + NeoForge + Java 21 行为迁移。本任务是 T127F 配方迁移的第一批：只扩展 core 配方值模型，不迁移任何配方数据。先读仓库根 `AGENTS.md`（工作方法与边界）。

## 需求（逐字执行）

扩展 `core/src/main/java/org/gt6modern/core/recipe/` 的 `ProcessingRecipe` 为通用 recipe 值模型：

1. **多物品输入**：`List<MaterialFormStack>` 取代单输入；支持「0 数量模板」语义（匹配但不消耗，对应旧版 `IL.X.get(0)`）。
2. **流体输入/输出**：引用 core FluidCatalog 身份（T127C 产物，自行在 `core` 中找到 fluid 目录的既有 ID/amount 类型并复用，不要新造平行类型）。
3. **chance outputs**：输出条目带万分比概率（旧版 `mChances`/`mMaxChances`，10000 = 100%）。
4. **specialValue**：按 map 类型化的特殊值（Crucible 温度 K / Fusion 启动 LU / BlastFurnace 热容），语义单位由 map 声明。
5. **泛化 EnergyRequirement**：现 `KineticPowerRequirement` 只有 RU 16 一档；需对齐旧 `mEUt` + map `mPower` 档位语义，能量类型必须绑定 map（旧版机器能量类型信息在 `migration/generated/machine-catalog.json` 的 `NBT_ENERGY_ACCEPTED`，core 侧已有 MachineCatalog 可联表）。
6. **标志**：`needsEmptyOutput / noNBTChecks / canBeBuffered`（布尔，默认值对齐旧版）。
7. 同步扩展 `RecipeIndex` 支持**多物品输入 + 流体输入**的确定性匹配（保持既有测试语义，不破坏现有 4 条 Crusher 配方与调用方——保持旧构造路径兼容或一次性迁移调用方，选侵入小的方案）。

## 旧版语义出处（只读参考 E:\src\gt6-modern\legacy-reference\src\main\java\）
- `gregapi/recipes/Recipe.java` L662–714：字段 `mInputs/mOutputs`、`mFluidInputs/mOutputs`、`mChances/mMaxChances`（万分比）、`mDuration/mEUt/mSpecialValue`、标志与链式 setter。
- `gregapi/recipes/Recipe.java` L75–127：RecipeMap 的 `mPower`、`mNEISpecialValuePre/Post/Multiplier`、`mCombinePower`。
- 能量语义：无独立 NU-RU 字段；蒸汽机按 map `mPower` 与机器电压档解释 `mEUt`。

## 边界与约束
- 只改 `core`（+ 其测试）；不改 neoforge、不迁移配方数据、不做提取工具。
- core 禁止 `net.minecraft.*` / `net.neoforged.*`。
- 不可变值对象；验证拒绝畸形配方（负数、空输入、chance 越界等——具体规则自定并测试）。
- `./gradlew test build` 全绿（Windows 下直接用 `gradle.bat`：`& "C:\Users\huang\.gradle\wrapper\dists\gradle-9.2.1-bin\2t0n5ozlw9xmuyvbp7dnzaxug\gradle-9.2.1\bin\gradle.bat" test build --console=plain --no-daemon`；wrapper 本身因沙箱无法用）。
- 完成后用仓库身份提交：`git -c user.name=Codex -c user.email=codex@local.invalid commit`。
- 如需记录决策，追加 `docs/DECISIONS.md` 下一个 D0xx 编号（先读现有最后编号）。

## 报告契约
完整报告写入 `E:\src\gt6-modern\.superpowers\sdd\T127F-recipes-plan\task-1-report.md`（含：实现摘要、旧版引用、测试清单与结果、提交 hash、自审发现）。回传只给：状态（DONE/DONE_WITH_CONCERNS/NEEDS_CONTEXT/BLOCKED）+ 提交 hash + 一行测试小结 + 疑虑（如有）。
