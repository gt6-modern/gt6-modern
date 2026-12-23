# PR #93 追溯审计报告（verifier-b2，2026-09-03）

- **PR**: #93 "T127G: finalize reviewed Aventurine-B random gems"（MERGED，merge commit `aa14f31d`，分支 `agent/codex-sol/gem-aventurine-b`，147 文件 +3368/−182）
- **审计方式**: 三重核对（legacy 规格 / 代码实现 / 文档·账本数字）+ 远端 CI 采信
- **结论**: **PASS（追溯性通过）**，附 2 条非本 PR 引入的低危遗留记录

## 1. Legacy 规格核对（pinned `3703e403`）

| 项 | Legacy | PR 实现 | 判定 |
|---|---|---|---|
| 材料 | `MT.java` L1420–1422: AventurineBlack 8449 / Blue 8450 / Red 8451 | `AventurineBMaterials` BLACK/BLUE/RED，注释与 id 对应 | ✅ |
| RGB/alpha | (50,50,50) / (67,103,138) / (116,46,33)，alpha 200（L214 工厂 `aR,aG,aB,200`） | `RgbaColor(r,g,b,200)` 逐字一致，`AventurineBMaterialsTest` 锁定 | ✅ |
| 成分 | `uumMcfg(0, SiO2, 1*U)` | 单组分 silicon_dioxide ×1 | ✅ |
| 热属性 | 工厂无 `.heat()` → 默认 1000/3000 | `ThermalProperties(1000, 3000)` + 注释 | ✅ |
| 小矿注册 | L878 loop `(5, 250, 1, GEN_GEMS)`，MATERIAL_ARRAY id 升序 | `smallOre(..., -59, 186, 1, ...)`，black→blue→red 插在 green(8448) 之后、almandine(9101+) 之前，id 升序 | ✅ |
| 岩层 random-gem 兜底 | L879 `StoneLayer.RANDOM_SMALL_GEM_ORES.add` | `RandomSmallGemOres.MATERIALS` 同位追加 3 条，selector 种子迹线测试同步更新 | ✅ |
| 范围 | — | 仅 Black/Blue/Red 三条，未吸收 Aventurine-A（#86）/Jasper 批 | ✅ |

## 2. 数字一致性核对（代码 ↔ 账本 ↔ 文档）

- 小矿目录 88 → **91**（37 fixed + nikolite + 53 GEN_GEMS）：`OverworldSmallOres` 守卫、测试 `assertEquals(91, ...)`、PARITY_MATRIX 三处一致 ✅；53+8 deferred = 61 census ✅
- 裁定账本 221 条不变：MIGRATED_NOW 69→**72**、DEFERRED-MATERIAL 14→**11**，JSON 实测 summary 与 `T127gAventurineBAdjudicationTest`、PARITY_MATRIX、生成器脚本 `Assert-Count`（53 registered / 8 deferred / 72 / 11）四方一致 ✅
- 块数守卫 854 → **872**（3 材料 × 6 载体 = +18）✅；alt-host union 119→**122** primaries、238→**244** gravel/sand carriers（+3/+6）与 PARITY/WORLDGEN_MODEL 一致 ✅
- 本地化：en_us/zh_cn 生成键齐全（18 block + item 键），由 `AventurineBGeneratedResourcesTest` 覆盖 ✅

## 3. CI 采信

- `gh workflow run ci.yml --ref agent/codex-sol/gem-aventurine-b`（run `33739334767`）：**failure，失败步骤为 "Set up Gradle"**（wrapper validation），与 t2 记录的 main 基线红同因，属基础设施基线问题，**非本 PR 引入**。分支历史仅 startup_failure（合并时该 ref 无 workflow），无任何本 PR 代码导致的测试失败证据。
- 本地复跑不可行：共享工作区当前停留在 main 且有他人已暂存的 End 批改动（EndMaterials 等，不可触碰），gradle wrapper dist 被 `.lck` 锁拒绝访问。代码级验证以三重核对 + 既有远端证据为准。

## 4. 遗留记录（均早于本 PR，不阻塞）

1. **L-1 (low)** `RandomSmallGemOres.MATERIALS`（52 条）缺 `dioptase`：legacy `MT.java` L1437 Dioptase 8325 携带 RANDOM_SMALL_GEM_ORE 且 L879 默认加入兜底表；该材料由 stone-site 切片先行注册但未进兜底表。建议 stone-layer 后续批次补齐并用 id 位次测试锁定。
2. **L-2 (low)** `docs/PARITY_MATRIX.md` Worldgen/stone-layers 行仍写 "48-material random-small-gem fallback"，实际现为 52（本 PR 后）。文档数字漂移，建议随 L-1 一并修正。

## 5. 判定

PR #93 范围、数值、顺序、账本翻转与文档同步全部核验一致，测试锁定充分（材料字面 oracle、目录顺序、账本精确 3 行翻转、生成资源、selector 种子迹线），**追溯审计通过**。
