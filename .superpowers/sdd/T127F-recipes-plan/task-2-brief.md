# Task 2（批 B）简报 — 旧版配方提取工具

## 项目位置
GT6 Modern（E:\src\gt6-modern）。本任务是 T127F 第二批：在 `tools/migration`（模块名 `migration-tools`）新增旧版配方静态提取器，产出确定性配方清单。先读仓库根 `AGENTS.md`。

## 前序接口（来自批 A）
读 `E:\src\gt6-modern\.superpowers\sdd\T127F-recipes-plan\task-1-report.md` 了解批 A 扩展后的 core `ProcessingRecipe` 值模型字段（多输入/流体/chance/specialValue/能量绑定/标志）——提取器的输出字段名与语义应与之对齐，便于批 C 起直接映射。

## 需求

1. 新增 `LegacyRecipeCatalogGenerator`（仿 `LegacyMachineCatalogGenerator` 的模式：确定性、provenance、生成物入 `migration/generated/`）。
2. 解析 `legacy-reference/src/main/java/gregtech/loaders/`（含 `gregapi/data/RM.java` 的静态辅助调用可先跳过，计数报告即可）中静态 `RM.X.addRecipeN(...)` 调用（正则或轻量 Java 解析均可，但必须处理多行调用与注释——参考机器目录生成器的 comment-aware 做法）。
3. 输出 `migration/generated/recipe-catalog.json` + `recipe-catalog-summary.json`：每条含来源文件/行号/目标 map 符号、可解析的输入输出（OP/MT/OM/FL/IL/ST 符号形式保留 + 已知符号的解析结果）、EUt/duration/chances/specialValue/标志。符号解析走 resolutions 仲裁表模式（未识别符号标 `unresolved`，不要猜）。
4. 静态无法求值的调用（循环体、OreDict 回调、方法参数透传）标 `unresolved` 并在 summary 中按文件计数——这是后续批次的范围地图，不是失败。
5. compat（`gregtech/compat/`）与 fake（`addFakeRecipe`）不提取，summary 里记总量即可。
6. 挂接 Gradle 任务 + verify（两次运行零 diff 的确定性检查），沿用 migration-tools 现有 verify 模式；生成与验证用两个独立 Gradle 调用（仓库已知约束：任务图不保证顺序）。
7. 单元测试覆盖解析器的代表性样本（多行调用、注释内调用被忽略、chances 数组、流体参数、unresolved 分类）。

## 边界与约束
- 只改 `tools/migration`（+ 测试）与 `migration/generated/` 产物；不改 core/neoforge 运行时。
- 旧参考只读。
- `gradle.bat` 直连调用方式见仓库 HANDOFF「远端编译环境」节（wrapper 在本机沙箱不可用）：`& "C:\Users\huang\.gradle\wrapper\dists\gradle-9.2.1-bin\2t0n5ozlw9xmuyvbp7dnzaxug\gradle-9.2.1\bin\gradle.bat" test build --console=plain --no-daemon`。
- `./gradlew test build` 全绿后用仓库身份提交（`-c user.name=Codex -c user.email=codex@local.invalid`）。
- 如需记录决策，追加 `docs/DECISIONS.md` 下一个编号。

## 报告契约
完整报告写入 `E:\src\gt6-modern\.superpowers\sdd\T127F-recipes-plan\task-2-report.md`（实现摘要、旧版引用、提取统计[总调用/解析/unresolved/跳过]、测试清单与结果、提交 hash、自审发现）。回传：状态 + 提交 hash + 一行统计与测试小结 + 疑虑。
