# P12-F03 化学流体域缺口盘点与切片计划（GAP-PLAN）

- 日期：2026-09-11
- 任务：t87（P12-F03 首批）
- 基线：main `2d5bdd070`，pinned legacy `3703e40308c8c030763fd6297dea8b210d2a77b1`
- 分支：`agent/agents-steam/p12-f03-chem`

## 1. 域范围与 legacy 体量（FL/RM 调用计数，recipe-catalog-summary.json）

| 配方域 | legacy 调用 | main 现状 |
|---|---|---|
| Mixer | 536 | batch-003 10 条流体 + 食物/药水批次约 31 条 + 源块 Salz-Wasser 系未迁移 |
| Distillery | 308 | **0 条**（且 machine catalog 无 Distillery 机器行 → D129 fail-closed 阻断） |
| Centrifuge | 114 | batch-003 同位素 4 条 + P12-F02 矿石链 16 条（crushed_purified 离心） |
| Fermenter | 146 | 69 条（T127H 药水批次，D128 选择器模型） |
| Drying | 80 | batch-003 3 条 + 食物/药水批次 |
| Electrolyzer | 51 | **0 条** |
| Smelter | 28 | 退火 2 条 |
| DistillationTower / CryoDistillationTower | 11 / 3 | **0 条** |
| CryoMixer / HeatMixer / BurnMixer | 7 / 10 / 21 | **0 条** |
| SteamCracking / CatalyticCracking | 4 / 4 | 2 / 0 |
| Fusion | 18 | **0 条** |

历史仲裁（resolutions 008，415 条化学域 T120 条目）：已迁移 23+12，dynamic-handler 194，
material 121，circuit-selector 38，form 5，fluid-not-in-catalog 15，item-input 6，item-symbol 1。

## 2. 逐域缺口与阻断证据

### S1 电解域（Electrolyzer，51 调用，0 迁移）——最高优先级
- **水电解家族**（`Loader_Recipes_Chem.java` L311-312，`FL.waters(3000)` ×4 水系 → 2U H₂ + 1U O₂，
  EUt 16，3840t，selector 0）是全域最干净的首批切片：四种水源流体全部在目录
  （water / potion_mineralwater / distilled_water / spectral_dew），电解槽机器行存在（11 行）。
- **阻断（本次实证）**：产物 `oxygen` 流体不在现代流体目录（全 TSV 无 `gt6modern:oxygen` id；
  另缺 deuterium / tritium，而 steam 存在作对照）。根因线索：legacy 中 `MT.O = oxygen()` 与
  `MT.H = hydrogen()` **完全同工厂**（均为 `diatomicgas(...)`，MT.java L380 vs L396），hydrogen
  气体流体已生成而 oxygen 没有 → 现代 material/fluid 目录生成链对 oxygen 的能力列/派生存在
  缺陷或裁决缺失，需先行修复（fluid catalog 270 行 legacy-alias 行中含 "Oxygen" 无 id 行，
  material catalog 的 Oxygen 行能力列为空）。
- 盐电解家族（L66-71、L300-307、L320-325）需要 NaCl/KCl/LiCl/NaOH/KOH/LiOH/Brine/SaltWater
  物料/流体目录扩展（resolutions 008 material 121 桶），第二优先。
- 矾类电解（L73-85，13 行 ST.tag(1) 选择器行）需要 vitriol 流体 + Co/Mg/Mn/Zn 等粉尘物料目录。

### S2 蒸馏域（Distillery 308 / DistillationTower 11 / CryoDistillationTower 3）——被机器目录阻断
- **machine catalog 无任何 Distillery 机器行**（全 TSV 解码 0 处 "Distillery"）→ 即使配方迁移，
  D129 fail-closed 与 D130 运行时 join 测试都不会通过。需要先注册 Distillery 机器（T127E 域）。
- Distillation Tower 机器行存在，但其全部配方（L350-357）依赖缺失的石油流体家族
  （fuel / lube / diesel / kerosine / petrol / propane / butane 全 MISSING）。
- 无阻断子集：水→蒸馏水 4 条（L534-537，流体齐备）属于 Distillery 域，同样被机器行阻断。

### S3 离心域（Centrifuge，114 调用）
- 已迁移：同位素 4 条（batch-003）+ 矿石链 crushed_purified 离心（P12-F02，机器 join 正常）。
- 未迁移主要块：Hot/Cold Water 100000 mB 同位素（L473-475，流体缺失）、Sluice juice 离心
  （`Loader_Recipes_Ores.java` L50，输出 6 种 dustTiny —— 需 generalized 管道扩展 centrifuge 映射，
  当前 ALLOWED_GENERALIZED_RECIPE_MAPS 不含 centrifuge）、空气/原油离心（流体缺失）。

### S4 混合域其余（CryoMixer/HeatMixer/BurnMixer、CatalyticCracking、Fusion）
- CryoMixer 6 条（Loader_Recipes_Other L233-238）需要 cryotheum/redstone/NaNO3 目录；机器存在。
- Fusion 18 条需要聚合成对流体目录扩展。
- 均为第二波之后。

## 3. 切片优先级（结论）

| 优先级 | 切片 | 前置条件 |
|---|---|---|
| S1 | 水电解 4 条 + （可选）D₂O/T₂O 电解 2 条 | **修复 oxygen（deuterium/tritium）流体目录缺失**（material/fluid 生成链缺陷，见 §2 S1 证据） |
| S2 | 盐电解 + 盐水/卤水家族 | NaCl/KCl/LiCl/NaOH/KOH/LiOH/Brine 物料+流体目录扩展 |
| S3 | 蒸馏水 4 条（Distillery） | 注册 Distillery 机器行（T127E） |
| S4 | 石油裂解/蒸馏塔家族 | 石油流体家族（fuel/lube/diesel/…）目录扩展 |
| S5 | Centrifuge generalized 扩展（sluice juice 等） | 生成器 ALLOWED_GENERALIZED_RECIPE_MAPS 增加 centrifuge + 矿粉物料核对 |
| S6 | CryoMixer / Fusion | cryotheum / 聚合流体目录 |

## 4. 执行更正与首批交付（同任务第二轮，2026-09-11）

- **更正**：初版 §2 S1 的"oxygen 流体缺失"结论是**探针误报**——通过运行时
  `CompleteFluidCatalog` 探针证实 `gt6modern:oxygen` / `deuterium` / `tritium` / `fuel` 均
  已在目录（此前基于 TSV 文本解码的检查不可靠；issue #228 据此可关闭）。真正缺失的是
  `minecraft:water` 本体（现代 reviewed 目录仅收 GT6 自有流体）与 boiling/hot/cold 水变体、
  SaltWater/Brine、石油家族（fuel 之外的 diesel/lube 等仍缺）。
- **首批交付（S1 落地）**：`migration/reviewed/batch-008-electrolyzer-water.json`（6 条，
  fluid-processing-recipes，selector 0，EUt 16 ELECTRICITY，3840t）：
  electrolyzer/{potion_mineralwater, distilled_water, spectral_dew, watergeothermal,
  heavy_water, tritiated_water} 各 3000 mB → 2 U 氢/氘/氚气体 + 1 U 氧气。
  vanilla `minecraft:water` 成员暂缓（管道 gt6modern-only，需目录裁决）。
- 生成物与门禁：`generateReviewedContent` 重跑（manifest 129 条流体配方）；GeneratedReviewed
  123→129、Starter 124→130；D130 兼容机器行 26→31（电解槽机器首次承接负载）；datagen 生成
  6 个 JSON 且双跑 written:0；:core/:neoforge/:localization 测试全绿。
