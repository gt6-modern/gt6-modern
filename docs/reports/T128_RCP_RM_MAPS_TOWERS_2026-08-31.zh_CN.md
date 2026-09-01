# T128 `RM.java` towers map identity 分片审计（2026-08-31）

- 任务：`T128-RCP-RM-MAPS-TOWERS`
- 固定旧版：GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`
- 唯一旧源：`src/main/java/gregapi/data/RM.java` L62、L63、L65、L66、L67、L68
- 输出：`migration/resolutions/034-t128-rm-maps-towers.json`、局部门禁与本报告

## 结论

六个 T120 候选都是 `recipe-map:*` **声明身份**，不是其 map 下的实际配方调用。逐项对拍固定旧源、现有 `StarterRecipeMaps` 与 T127E machine catalog 后，只有五项已有可引用的现代稳定身份，因此裁为 `MODERN_REPLACEMENT`；`DidYouKnow`/`Other` 没有现成现代 display feature 或稳定 `StarterRecipeMaps` identity，继续 `UNREVIEWED`。本批没有为了提高终态数新增未消费常量。

| 固定行 | legacy 符号 / id | 已存在现代 identity | T127E machine catalog 符号使用 | 034 裁定 |
|---:|---|---|---:|---|
| 62 | `DidYouKnow`，alias `Other` / `gt.recipe.other` | 无 `DID_YOU_KNOW`/`OTHER` constant；无现代 display feature 证据 | 0 | `UNREVIEWED` |
| 63 | `Autocrafter` / `gt.recipe.autocrafting` | `StarterRecipeMaps.AUTOCRAFTER` = `gt6modern:autocrafter` | 5 | `MODERN_REPLACEMENT` |
| 65 | `DistillationTower` / `gt.recipe.distillationtower` | `StarterRecipeMaps.DISTILLATION_TOWER` = `gt6modern:distillation_tower` | 1 | `MODERN_REPLACEMENT` |
| 66 | `CryoDistillationTower` / `gt.recipe.cryodistillationtower` | `StarterRecipeMaps.CRYO_DISTILLATION_TOWER` = `gt6modern:cryo_distillation_tower` | 1 | `MODERN_REPLACEMENT` |
| 67 | `SteamCracking` / `gt.recipe.steamcracking` | `StarterRecipeMaps.STEAM_CRACKING` = `gt6modern:steam_cracking` | 4 | `MODERN_REPLACEMENT` |
| 68 | `CatalyticCracking` / `gt.recipe.catalyticcracking` | `StarterRecipeMaps.CATALYTIC_CRACKING` = `gt6modern:catalytic_cracking` | 4 | `MODERN_REPLACEMENT` |

## 裁定边界

`034` 的五个 target 使用 `StarterRecipeMaps` 中现有 `RecipeMapId` 的 exact namespaced value，即 `gt6modern:<literal>`。它们不是 machine catalog 的内部 `gt6modern:recipe_map/...` 记录，也不是配方资源路径。

终态只说明旧版 `RecipeMap` 单例声明的**身份表示**已被现代不可变 `RecipeMapId` 取代。它不说明：

- Autocrafter 的九格匹配、输出或实际运行时已经迁移；
- 两种 Distillation Tower 的配方集合、并行、流体槽或机器状态已经迁移；
- Steam/Catalytic Cracking 的全部配方、催化剂、能量约束或机器执行已经迁移；
- `DidYouKnow` 的 NEI/JEI/EMI display-only 行为已经有现代替代。

实际 recipe call sites 在 T120 中拥有各自独立 key，不能由 map identity 的终态代替。L62 继续 `UNREVIEWED` 也防止把“可新建一个字符串常量”误当作已有现代 feature。

## 覆盖账本变化

局部生成后的全仓账本保持 29,119 个 inventory entry：

- terminal：4,180 → **4,185**；
- `UNREVIEWED`：21,940 → **21,935**；
- `MODERN_REPLACEMENT`：35 → **40**；
- recipes 类：terminal 0 → **5**，`UNREVIEWED` 1,460 → **1,455**；
- `PARTIALLY_MIGRATED` 保持 2,999；L62 仍是明确的 T129 阻塞项。

生成 digest：`bbd8afad9f12cc93dc100a393e7b55cce0e8447916f9dc7a30fd9a4de35ef5f2`。

## 局部门禁

`RmTowersRecipeMapResolutionTest` 锁定：

1. 六个 audit bucket key 无重复、并集精确等于 T120 inventory 中指定的六行；
2. 只有 L63/L65–L68 五项进入 `MODERN_REPLACEMENT`，target 与现有 `StarterRecipeMaps` literal 一致；
3. L62 在生成后的语义账本中仍为 `UNREVIEWED`；
4. 固定旧源六行的符号、legacy id、构造类型与 `Other = DidYouKnow` alias 未漂移；
5. 现代源码不存在人为补造的 `DID_YOU_KNOW`/`gt6modern:other` identity；
6. T127E machine catalog 只对五个已成立符号保有 5/1/1/4/4 条引用，未出现 `DidYouKnow`/`Other`。

已通过：

```text
./gradlew :migration-tools:test --tests org.gt6modern.tools.migration.RmTowersRecipeMapResolutionTest
./gradlew :migration-tools:generateSemanticCoverage
```

本批未改 `StarterRecipeMaps`、`docs/COORDINATION/CLAIMS.md`、其他 RM 分片、实际 recipe runtime、外部 012–016 resolution、`DECISIONS.md`、`LEGACY_MAPPING.md` 或 `PARITY_MATRIX.md`。
