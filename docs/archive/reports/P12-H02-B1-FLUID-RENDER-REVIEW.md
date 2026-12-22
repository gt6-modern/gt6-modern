# P12-H02 B1 族级吸收复核报告 — 已合并 resolution047–056 与 batch6 内容

- 任务：T-H02-7（B1：已合并流体裁定内容的族级吸收复核）
- 基线：`origin/main@edf03c432`（20 个资产 PR 头均已在祖先链，t19/t18 已确认）；工作树 `.tmp/h02-worktree`，分支 `agent/agents-steam/p12-h02-visual-consolidation`
- 性质：只读复核 + 报告文档；不改资产与生产代码。
- 日期：2026-09-09

## 1. resolution047–056（batch7 流体 sprite/tint 裁定）实测核对

逐文件解析 `migration/resolutions/047…056`：

| 文件 | scope | terminal | entries | uniqueTargets |
|---|---|---|---|---|
| 047-t128-fluid-assets-a | 65 | 65 | 65 | 33 |
| 048-t128-fluid-assets-b | 63 | 63 | 63 | 35 |
| 049-t128-fluid-assets-c | 64 | 64 | 64 | 36 |
| 050-t128-assets-fluid-render-d | 64 | 64 | 64 | 35 |
| 051-t128-fluid-assets-e | 65 | 65 | 65 | 37 |
| 052-t128-assets-fluid-render-f | 64 | 64 | 64 | 32 |
| 053-t128-assets-fluid-render-g | - | 64 | 64 | 32 |
| 054-t128-assets-fluid-render-h | - | 64 | 64 | 32 |
| 055-t128-assets-fluid-render-i | 63 | 63 | 63 | 32 |
| 056-t128-assets-fluid-render-j | - | 64 | 64 | 33 |
| **合计** | — | **640** | **640** | **337 unique** |

勘误 A（低级，随本报告带上）：CLAIMS 行内"10 片共 650 keys/330 targets"为约数文案，实测 **640 entries / 337 unique targets**（每片 63–65，目标 32–37）。后续文档引用应以 640/337 为准。

完整性验证：
- 640/640 条全部 `resolution=MODERN_REPLACEMENT`、`reviewStatus=APPROVED_FOR_COVERAGE`、terminal，无 PARTIALLY_MIGRATED/UNREVIEWED 残留。
- 337 个 unique target 与 `core/.../generated/fluid-catalog.tsv`（解码后 833 fluids）逐一交叉核对：**missingInCatalog=0**（base64url 解码第一列后精确匹配）。
- 既有测试锁定在位：`tools/migration/src/test/.../T128FluidAssetResolution{A,C,F,I}Test`、`FluidAssetResolution{D,E,J}LedgerTest`、`FluidAssetResolution053Test`、`FluidAssetResolutionDLedgerTest` 等，条目 evidence 引用的 `CompleteFluidCatalogTest`/`FluidTypeClientExtensionTest`（issue #38 防回归）均在 main。

## 2. 族归属（对照 B0 锁定基线：9 族/3,708）

| batch7 内容 | 落入视觉族 | 说明 |
|---|---|---|
| 337 流体的共享 sprite+tint 裁定 | **liquid-fallback（9，代表 gas_natural_gas）** 直接命中 | 9 个世界流体 body 方块经 `gt_liquid_body` 调色板 + `LiquidBlockRenderer` 用 FluidType 共享贴图渲染，正是裁定声明的 MODERN_REPLACEMENT 路径 |
| 同批裁定的流体物品/容器视觉（bucket/cell 等 item model 面） | 不在 manifest 内（manifest 只统计 blockstate） | 影响面是 item model + 客户端 FluidType 贴图，H02 若需覆盖应记为 item 侧缺口而非方块族缺口 |
| batch6 十片审计内容 | plain-cube（ore masks/clay）、custom-element-cutout（material 图标）、machine-oriented（crusher/steam engine）、cross-plant+single-variant（glowtus/indicator 花）、multipart-connection（covers） | 均为已合并 byte-identical 资产，provenance 表已逐项登记（见 §3） |

## 3. provenance 同步核查

- batch7（resolution047–056）：**零新外部资产**。MODERN_REPLACEMENT 的定义就是"共享 sprite + 目录 RGB tint 替代逐流体贴图，不做字节迁移"——无需（也不得）在 `ASSET_PROVENANCE.md` 新增行。共享贴图本体是项目原创 2 张 83 字节 PNG（`textures/block/fluid/{still,flowing}.png`，commit `0f8b1b53b`，issue #38/#39 修复线），非外部衍生，按 provenance 政策（仅外部衍生文件须登记）无需行项。✅ 一致。
- batch6：十片 byte-identical 导入的 provenance 行（ore masks、crusher 24+2 anim、steam engine 16、clay 4、glowtus 16、indicator 花 17、cover 族、material 图标 68）全部已在 `docs/topics/ASSET_PROVENANCE.md` 登记表中。✅ 一致。

## 4. H06 九张族代表 PNG 的影响预期

B1 之后 H06 的 liquid-fallback 代表截图（`t127h-family-liquid-fallback.png`，代表 `gas_natural_gas`）**必然呈现共享 sprite + tint 的统一外观，而非 legacy 逐流体动画**：
1. 九个流体 body 方块在同一截图里只有 tint 差异、贴图相同（含 mcmeta 动画被有意不迁移——各裁定 evidence 明示"no pixel-identical animation or client aesthetic acceptance claim"）。
2. H06 验收判据必须按 MODERN_REPLACEMENT 口径写：验证"共享贴图 + 目录 tint 正确应用"，不判"逐流体还原度"。建议 t-H06 截图任务在其验收里显式引用本节，避免审查时误判为缺纹理。
3. 其余 8 族代表不受 batch7 影响；batch6 内容已在 main，截图直接呈现最终资产。

## 5. 勘误汇总（随本报告一并更正）

- **勘误 A**：batch7 规模实测 640 entries / 337 unique targets（非 CLAIMS 文案的 650/330）。
- **勘误 B（captain 指出）**：t21 output 中"cross/top-bottom/machine/multipart/liquid 计数稳定"不准确——cross-plant 初建期 1 → 当前 **27**（bedrock indicator 花批量入库所致），并非稳定；其余四族计数确实未变。以本报告 §1/§2 数据为准。

## 6. 结论

B1 族级吸收复核**无缺口需要补代码或补资产**：batch7 裁定完整合并、目标全部命中流体目录、测试锁定在位；batch6 内容与 provenance 一致。H02 下一批次（B2 材料物品图标族）可按整合计划启动；item 侧流体视觉是否纳入 H02 范围建议 captain 裁定（见 §2 说明）。
