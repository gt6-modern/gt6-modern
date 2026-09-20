# P12-H02 B2 执行计划 — 物品图标规则扩展（含 item 流体视觉清点）

- 任务：T-H02-9（B2 物品图标规则扩展，含 item 流体视觉清点）
- 基线：分支 `agent/agents-steam/p12-h02-visual-consolidation` @ 最新 main（`71030d427`，rebase 后 head `d525b204a`），专属工作区 `.wt/e03`
- 性质：只读盘点 + 执行计划（不实施——理由见 §5）；不改资产与生产代码。
- 日期：2026-09-09

## 1. item 侧流体视觉清点（captain 裁定纳入 B2 的部分）

| 清点对象 | 实测数据 | 现状 | 族归属 |
|---|---|---|---|
| 流体 catalog 行 | `fluid-catalog.tsv` 共 833 行 = 681 流体 + **152 容器行**（`standalone_multi_item_bottles_0…`，映射 `MultiItemBottles:N` → 具体流体 id，如 `_202`→`gt6modern:limoncello`） | 容器 item 已注册并生成 model | item model 面（manifest 不统计，属 `custom-element-cutout` 同构的 item 图标规则面） |
| 容器 item model | `StarterItemModelProvider.standaloneTexture`：`BOTTLE`→`minecraft:item/glass_bottle`、`CAN`→`minecraft:item/bucket` 等 vanilla 占位 | **全部为 vanilla 占位纹理**，无流体识别度 | B2 范围：容器图标规则 |
| 流体桶 item model | `bucketModel`：`Gt6Items.fluidBuckets()` 全部 → `minecraft:item/bucket` 单层 | 同上，无 tint/内容层 | B2 范围 |
| 世界内流体渲染 | 共享 `gt6modern:block/fluid/{still,flowing}`（2×83B 项目原创 PNG，`0f8b1b53b`）+ 目录 RgbaColor tint，681 FluidType 全覆盖（issue #38 修复，`FluidTypeClientExtensionTest` 锁定） | 已是 MODERN_REPLACEMENT 终态（B1 复核确认） | 不动；B2 仅引用其 tint 体系 |
| legacy 参照 | pinned legacy `assets/gregtech/textures/items/fluids.*`、`gt.multiitem.bottles` 等逐流体/逐容器图标 | 未导入 | B2/B3 决策点（见 §2.3） |

清点结论：item 侧流体视觉缺口 = **152 容器 + `fluidBuckets()` 桶**的图标仍是 vanilla 占位；共享贴图/tint 体系已闭合，缺的是"容器形状 × 流体内容"的 item 图标规则。

## 2. B2 规则扩展定义（按整合计划批次契约）

### 2.1 范围（一批 = custom-element-cutout 物品图标族，一个 Ready PR）

1. **材料物品图标规则扩展**：以 T110/T127 batch 001 已锁定的 `METALLIC/COPPER/SHINY` 三模板规则为基线，把 base+overlay+颜色映射规则覆盖到 catalog 中尚缺图标的材料形态（以 `StarterMaterialTextureCatalog` 现有映射为起点，逐形态补齐；已导入 68 张 material PNG 不动）。
2. **item 流体视觉（本批新增，captain 裁定）**：
   - 容器（152）：采用"**共享容器形状模板 × 内容 tint 层**"规则（复用 §1 的 catalog tint 体系），不逐容器导入 152 张 legacy 图标；
   - 流体桶：`item/bucket` 底层 + tint 内容层（或经 `ItemStack` tint 的双层 generated model），与共享贴图口径一致；
   - 不迁移 legacy `.mcmeta` 逐帧动画（与 B1 裁定的 MODERN_REPLACEMENT 口径一致）。
3. **明确不在 B2**：方块侧任何资产（B3）；machine 贴图（B4）；LEGACY 逐流体图标字节迁移（与 MODERN_REPLACEMENT 精神冲突，如需另立决策）。

### 2.2 实施落点（供实施子任务引用）

- 生成规则：`neoforge/.../data/StarterItemModelProvider.java`（容器/桶分支）+ `StarterMaterialTextureCatalog`（材料形态映射）；必要时新增 core 侧纯规则目录（形同 machine-catalog 的 TSV 锁）。
- 模型形态：双层 `item/generated`（layer0=容器/桶形状模板，layer1=内容 tint），tint 值取自 fluid-catalog 既有颜色列——不新增外部 PNG 亦可先闭合"识别度"缺口；若决定导入少量 legacy 容器形状模板（非逐流体），逐张走 ASSET_PROVENANCE + SHA-256 对流程。
- 防回归：新增 focused 资源测试锁（容器 152 model 全覆盖、tint 列与 fluid-catalog 一致、runData 双跑零 diff），并扩展 `AssetCoverageLockTest` 口径。

### 2.3 需 captain/owner 裁定的开放点

- 容器形状模板是否导入 legacy CC0 非 logo 图标（约 3–5 张形状级模板）还是用项目原创形状：前者需 provenance 批次，后者零导入。默认建议：先项目原创形状+tint（零导入、立即可锁），legacy 形状模板留作后续美化批。

## 3. 验收门（继承整合计划 §4 全部七门，B2 具体化）

1. 覆盖完整性：152 容器 item model + 全部 `fluidBuckets()` + B2 纳入的材料形态，逐项有生成 model；不允许族外顺手改。
2. provenance：本批若零外部导入则 ASSET_PROVENANCE 零新增（并在报告声明）；若导入形状模板逐张登记 + SHA 对。
3. 字节锁：新增/变更 model 双跑 `runData` diff=0；tint 列与 fluid-catalog 一致性由测试锁定。
4. 账本纪律：如需补裁定（容器图标 MODERN_REPLACEMENT 决策），整批一次重生成、双跑 SHA 一致、批号避让在途 PR。
5. 生成零漂移：manifest `--check` 字节一致（B2 只动 item model，不应触碰 blockstate manifest 分母）。
6. 构建门：focused 资源测试 + 完整 `./gradlew test build` 绿。
7. H06 衔接：B2 合并后 H06 截图新增"容器/桶图标识别度"抽查点（不新增族 PNG，9 张族代表口径不变）。

## 4. B1 报告 Minor 衔接说明（本计划补记）

B1 报告 §2 指出 item 侧流体视觉在 manifest（仅 blockstate）之外；captain 已裁：**纳入 B2 处理，manifest 保持 blockstate 口径不变**。落实方式即本计划 §1 清点 + §2.1-2 范围；item 视觉的验收不进 visual-families manifest 分母，由 §3 的 focused 测试与 H06 抽查点承接。

## 5. 实施方式裁定：本任务出计划，不直接实施

理由：B2 核心涉及**新外部资产决策**（§2.3 形状模板来源）与逐形态图标来源核验（非"纯规则/资源生成可锁"的最小形态），按任务契约选择计划文档路线；§2.2 已把实施落点、模型形态与测试锁写到位，实施子任务可直接开工。若 captain 认定"项目原创形状 + tint 层"路径可即行（零导入），该路径确实纯规则可锁，可将 §2.1-1（材料形态）与 §2.1-2（流体 item）拆为两个实施子任务并行。
