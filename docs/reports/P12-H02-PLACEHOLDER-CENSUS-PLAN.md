# P12-H02 占位方块模型清点与分批实施计划（混合来源裁定落实）

- 任务：T-H02-16（B3 后续：2,772 占位模型来源清点与分批实施计划）
- 基线：分支 `agent/agents-steam/p12-h02-visual-consolidation`（含 B2-A/B2-B/B3 复核），专属工作区 `.wt/e03`
- 裁定依据（captain，2026-09-09）：**混合来源**——有 legacy CC0 直接视觉对应的优先 pinned 验证过的 CC0 资产（逐批 provenance 行登记，不碰 logo 派生）；无对应的项目原创 + tint。
- 性质：只读清点 + 计划；未改资产与生产代码。
- 日期：2026-09-09

## 1. 清点结果（逐模型明细见附录 TSV）

机器可读逐模型清点：`docs/reports/data/P12-H02-B3-VANILLA-CENSUS.tsv`（2,772 行 + 表头；列 = model_path / vanilla_texture / source_class / legacy_candidate_path / note）。聚类结果：

| 聚类 | 数量 | 引用的 vanilla 纹理 | source_class | 说明 |
|---|---|---|---|---|
| 金属占位 | **2,569** | `minecraft:block/iron_block` | **A-legacy-candidate** | D081 政策的金属系材料/装饰方块主体；legacy pinned 已验证存在逐 SET 形状集：`assets/gregtech/textures/blocks/materialicons/<SET>/<shape>{,_OVERLAY}.png`（METALLIC 目录实测 75 文件 ≈ 37 形状 × base/overlay，含 blockPlate/blockSolid/casingMachine/crateGt* 等），CC0、非 logo |
| 石质 | 119 | `minecraft:block/stone` | B-review | 需在批内区分 D093 设计宿主与真占位 |
| 尾部 | 84 | oak_log/amethyst/terracotta/bedrock/netherrack 等 23 个小簇 | B-review | 绝大多数为 D091/D099/D100/D122 worldgen 通道的**设计性 vanilla 宿主**（按设计不改），个别真占位批内裁定 |

附录中每个模型的 `source_class` 与派生的 legacy 候选路径已逐行标注；SHA-256 按既有纪律在**各批实施时**锁定进 `ASSET_PROVENANCE.md`（pinned `3703e403` 逐文件核验），不在计划文档预填，避免与实施时逐文件验证脱节。

## 2. 分批实施计划（每批 = 一个视觉/形状族 = 一个 Ready PR）

| 批次 | 范围 | 来源 | 实施要点 |
|---|---|---|---|
| **C1 金属占位主体（2,569）拆 4–6 个形状子批** | bars/beam/frame、casing 系列、crate 系列、plate/solid 系、其余 | **A 优先**：legacy `materialicons/<SET>/<shape>.png` 逐文件 SHA 核验导入（SET 由材质的 legacy 形状集元数据决定——`StarterMaterialTextureCatalog` 各批注释已记录 SET_GLASS/SET_LAPIS/SET_RUBY 等）；无对应形状的子集走 B（项目原创形状+tint，沿用 B2 的 `FormIconShapeArt` datagen 绘制） | datagen 生成 host+tint 或直接贴图 cube 模型；每子批 focused 测试（模型↔贴图存在性、SHA 对）+ runData 双跑 written:0 |
| **C2 石质（119）** | stone 簇 | 先甄别：D093 stone-layer 设计宿主 → 标记 by-design 不动；真占位 → B（项目原创 tint）或 A（SET_STONE 若 legacy 存在，需逐文件核验） | 甄别清单随批交付 |
| **C3 尾部（84）** | 23 个小簇 | 以 **by-design 确认**为主（worldgen 通道 vanilla 宿主），输出"不改"清单；确认真占位的走 B | 小批收口 |
| **C4 收口核验** | 全量 | — | census TSV 重生成后应零 A/B-review 残留；manifest 9 族分母与 `--check` 全程字节稳定 |

批次顺序理由：C1 覆盖 92.7% 的分母且 legacy 来源已验证存在，先做消减最大；C2/C3 体量小、甄别成分高，放后集中处理。

## 3. 统一验收门（继承整合计划 §4，补充混合来源两条）

1. A 类导入：逐文件 pinned 路径 + SHA-256 进 `ASSET_PROVENANCE.md` 同一变更；仅 CC0 非 logo；字节零改动。
2. B 类绘制：datagen 确定性生成（`FormIconShapeArt` 同机制），测试逐字节锁定；不进 provenance（项目原创）。
3. 其余五门（族内完整性/账本纪律/生成零漂移/构建门/H06 衔接）照旧；manifest 分母不得变化（本计划全部为模型纹理面，不改 blockstate 结构）。

## 4. 开放点

- C1 各子批的形状→SET 映射以各材质 legacy 元数据为准；若个别材质的 legacy SET 无对应 block 形状文件，落入 B 类子集，随批报告。
- 批次数量（C1 拆 4–6）与顺序可由 captain 按并行资源调整；本计划提供清点与门禁，不含实施。
