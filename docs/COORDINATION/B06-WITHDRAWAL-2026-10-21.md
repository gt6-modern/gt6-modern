
## B06 认领退回记录 — 2026-10-21

B06（树木农业食物与蜂类）于 2026-10-20 由 lead（dsh / Team2 副本）认领为 ACTIVE，2026-10-21 **退回为 GATED**，认领 PR [#479](https://github.com/gt6-modern/gt6-modern/pull/479) 已关闭未合并。原认领提交保留在 main 历史：`53e1bccc7`。

### 退回原因

**1. 本机 `neoforge` 模块无法编译，B06 主体无法编写也无法验收。**

B06 范围为「植物取得/生长/采收，Food/Crops/Potions，蜂巢、育蜂和分析机器」，绝大部分落在 `neoforge`：作物方块（`BushBlock`/`Gt6SaplingBlock`）、蜂箱 BlockEntity（`BumbleHiveBlockEntity`）、分析机菜单/屏幕（`BumblelyzerMenu`/`BumblelyzerScreen`）、模型/纹理/语言资源接线。

实测 `:neoforge:createMinecraftArtifacts` 失败：

```
Node action for recompile failed
Caused by: IOException: Compilation failed
    at RecompilationSourcesActionWithJDK.run(RecompileSourcesActionWithJDK.java:77)
Compiling 5364 source files
ERROR Line: 1, ..net.minecraft.world.ticks.package-info...: null
```

宿主 JDK 由 21.0.2 升级到 21.0.12.1 后该错误未消除，后续失败转为 Gradle 缓存索引损坏（`CorruptedCacheException` on `journal-1/file-access.bin`），属环境层面问题。**在该状态下列平台代码无法验证。**

**2. 唯一可在 `core` 内推进的方向不构成独立交付单元。**

PR #479 的实测结论：`Loader_Recipes_Food.java` 静态可迁集在四种解析策略下得到 63 / 81 / 88 / ≥97 四个结果，无法稳定复现；且撞上两处结构性阻塞——6 个文件 / 10 条硬编码计数断言在写入范围外，`migration/resolutions/*.json` 是 B00 暂管聚合账本的输入。

替代方向「Food 材料注册进 `StarterMaterials`」虽在 `core` 范围内可行，但作为前置缺少可验证消费者（配方仍不可迁），且大概率同样触及账本耦合，故不另开 PR。

### 保留的实测结论（后续接手者可复用，避免重走）

1. **reviewed recipe 两条 lane 对运行时材料注册表的依赖不同**：`universal-recipes` lane 校验 `CompleteContentCatalog`，`materials.require` 出现 **0 次**、`variant(...)` **零调用点**；`fluid-processing-recipes` lane 通过 `stack()` 调用 1 处（`GeneratedReviewedFluidProcessingRecipes.java:2891`）。→ 食物材料未注册只是 fluid lane 的 item-output 前置，不是 universal lane 的阻塞。
2. **`IL.Food_*` 可静态解析**：`FoodItemTagBindings` 映射到 `gt6modern:standalone_multi_item_food_<meta>`，`form-item-block-catalog.json` 实测 **266 条**（`_1000`=Cheese、`_32117`=Butter、`_32119`=Salted Butter）。仅 `IL.FR_/HaC_/FZ_/IE_/TE_` 前缀为外部 mod。
3. **`addRecipe2` 双输入零先例**：现有 1,074 条 universal recipe 全部 `itemInputs=1`。
4. **L603 在 `for (FluidStack tWater : FL.waters(1000))` 循环体外**：该 `for`（L581）由 L602 的 `}` 关闭。
5. **聚合账本强耦合**：追加 `migration/resolutions/*.json` 会使 `verifySemanticCoverage` 报 `Stale generated coverage file`，而 ledger/summary 为已跟踪文件且 `verifySemanticCoverage` 挂在 `check` 链（`tools/migration/build.gradle:398`）。
6. **D128 / PARITY `:180`/`:181` 的「Potions 253 / Food 303 仍 deferred」为 2026-10-03 账本口径**：按 `sourceEntryKey` 逐行比对，reviewed 批次已覆盖 Potions **348/352**（余 4 条均为 `FL.Poison.exists()` 门控，`FL.Poison` 不在 fluid-catalog）与 Food **124/304**。

### 重新认领的前置条件

- 本机 `neoforge` 编译链可用（`:neoforge:createMinecraftArtifacts` 通过），否则该包任何阶段都无法验收；
- B02/B04 加工接口证据（正式计划 `:83`，不要求整包 COMPLETE）；
- 若涉及 reviewed recipe 或材料注册，须先解决 6 文件 / 10 断言写入范围与 B00 账本归属。

### 证据留档

- PR #479 关闭说明（含四方口径分歧与验证记录）
- PR #479 分支 `agent/lead/b06-trees-agriculture-bees`（保留，未删除）
