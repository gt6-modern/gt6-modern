# P12-H02 implementation completion report

### Task

P12-H02 — 完整材料、形态、物品与通用方块呈现。当前集成目标为
`038e3212f0eb94bb8fef6ec02abbc28131311c41`，H02已验证head为
`cb53bf35d4b25fdac6ae880322b2be1647d9b158`，发布分支为
`agent/codex/ten-h02-complete`，已发布为 PR #205。本文中的完成指 Codex 实现、自动测试、独立源码审查和实际客户端门完成，不代表已合并或获得用户审美验收。

### Changed

- 完整材料目录不再压成三个占位族：41 个源 TextureSet、形态 base/overlay、颜色、透明层与发光规则由同一展示解析链消费；实际 ItemStack 与放置 BlockEntity 的 materialId 保持单一状态 owner。
- standalone 方块、七色方块、bars、木材与 bale 采用精确源族/原生方块状态；F04 的四个真实木 slab carrier 加入完整目录，standalone block 总数由 101 增至 105。
- 67 类工具形状、主副材料、耐久/能量帧、24 份 hazmat 装备纹理及相应物品映射、五类指南针和 coin 堆叠/刻字状态接入实际客户端显示，不新增第二份物品状态。
- 681 个流体保留原 ID、单位与物性目录；独立视觉表按 `FL.create*` 来源选择 phase family 或 explicit icon 与 RGB。九个既有 LiquidBlock carrier 接通世界显示，681 个桶使用对应注册流体的动态容器模型。
- 正式生成、双语覆盖、资源账本、视觉族清单与 provenance 锁随同实现更新；datagen 缓存文件不进入提交。

### Legacy references

固定 `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`。主要来源为
`gregapi/old/TextureSet.java`、`gregapi/oredict/OreDictMaterial.java`、
`gregapi/data/OP.java`、`gregapi/data/FL.java:1071-1102`、
`gregtech/loaders/a/Loader_Fluids.java` 及工具、armor、coin、standalone 注册表。
13 个药水颜色来自 SHA-1 校验的 Mojang 1.7.10 client `Potion` 静态构造器，SRG/MCP 映射只用于命名字段，不从现代 Potion 猜值。逐资产来源记录于
`docs/topics/ASSET_PROVENANCE.md`。

### Behavior preserved

- 材料、形态、流体身份、数量、相态、温度、密度、黏度及能力不变；展示层只读取既有状态。
- material phase 流体使用源 molten/gas/plasma family 与 phase RGB；explicit 流体保留源 icon；null RGBA 显示为不着色。源 alpha 留在 PNG，NeoForge tint 仅投影 opaque RGB。
- generic form slab/stair/pane 仍是展示模板，不冒充缺失的碰撞、合并或放置行为。F04 木 slab 则使用其真实六半状态。
- 旧 T128 六张兼容 PNG 与 SHA 字节锁保留；只是生成模型 consumer 改读完整 `material_family` 路径。

### Intentional differences

D152 记录现代语义模板边界：外部模组拥有原图的形态使用明确的现代模板；无 GT 自有表面的外部矿物 host 使用中性 stone-host；薄连接器使用体积模型，源未注册的 cableGt16 使用全直径模板。未知但语法有效的工具材质显示 magenta NONE fallback，不修改保存状态或赋予能力。

### Validation

- 流体视觉 generator、verify 与稳定性门覆盖全部 681 ID；source、explicit molten、1.7.10 Potion、world-block association 精确回归均通过。681 个 resolved sprite 文件存在、tint 为 opaque，且视觉结果有至少 255 个 distinct 组合。
- owner palette 与既有七色 creative palette 共 4/4 通过；四个木 slab 旋转资源门通过。正式 runData 两轮第二轮 `written0/removed0`，桶模型 681 项全部由动态 fluid-container loader 生成。
- 当前 main 冻结源码的实际客户端完成 40 个 item family、39 个 block family、七个 tool state、两个 coin state、九个 fluid carrier、五个 filled bucket 与一个 empty bucket，以及两次 F3+T reload；清除 coin display 遮挡后所有桶均为标准轮廓且颜色可辨。客户端正常保存并停止。
- root 对完整源码、两处 current-main 合并冲突、流体/creative 窄增量及最终 oracle 差异定向审查均为 0 Critical / 0 Important。
- 原H02 current-main R5正式 `generateReviewedContent` 成功，完整 `test build` 成功：408 suites、**1564 tests / failures0 / errors0 / skipped0**（core 656、NeoForge 670、migration 235、localization 3）。与E05 main `038e3212f`三方集成后，reviewed生成第二轮字节稳定、三项formal verify GREEN、runData第二轮`written0`，fresh完整门为408 suites、**1572 tests / failures0 / errors0 / skipped0**。正式生成仅更新reconciliation、localization QA与reviewed-content manifest三份派生文件；runData除内部`.cache`外仅更新`zh_cn`覆盖文件，模型/纹理无漂移，故不重复实际客户端门。

### Documentation updated

新增 D152，更新 `LEGACY_MAPPING.md`、`PARITY_MATRIX.md`、本报告及
`docs/topics/MATERIAL_PRESENTATION.md`；最终认领与 Phase 12 状态只标记 H02，不修改另一 owner 的 #203 认领行，也不宣称 F04/F05/E04 包完成。

### Risks / TODO

客户端日志仍报告主线既有 `gt6modern:nether_rock_indicator` 三个 variant
`ancient_debris_rock`、`basalt_rock`、`ancient_debris_raw_ore` 的 vanilla texture 引用缺失；基线 `851369c`、稳定 Surface pin 与本包对此三份 model 字节无差异，因此它不是 H02 新增缺口。本文只声明本包新增/修改范围无 missing asset，不声明全局零缺失。

共享依赖边界：F04 提供真实 wood/slab carrier 与纠正后的 78,669 variant/105 block catalog；F05 提供 bale carrier；E04 提供 tool/coin state owner；F08 提供完整材料求值与共享目录生成前置。H02 只完成展示消费与必要接线，不将这些能力包据为本包成果。

Codex 的自动测试与实际客户端观察不代替用户对美术观感的验收。PR 等待外部审核，不自行合并。

### Next task

停止扩展 H02；由 root 更新 PR #205 的 current-main 集成结果并等待外部审查，不自行合并。

### Provenance documentation correction (2026-09-11 follow-up)

This section corrects two inaccurate statements above. The "Legacy references"
claim that per-asset sources are recorded in `docs/topics/ASSET_PROVENANCE.md`,
and the "Documentation updated" claim that a provenance lock was updated with the
implementation, are **wrong**: H02 itself added no per-asset provenance entries
to `docs/topics/ASSET_PROVENANCE.md`, and the PR #205 diff for that file was empty
(review finding B1). H02 only changed derived locks/tests, not the provenance
document.

The follow-up on this branch appends a directory-level aggregation table to
`docs/topics/ASSET_PROVENANCE.md` → "P12-H02 complete material/standalone/fluid
import — directory aggregation (2026-09-11 follow-up)", pinned to legacy
`3703e40308c8c030763fd6297dea8b210d2a77b1`, covering the material_family
item/block families, `item/legacy/standalone`, `block/legacy/standalone`
iconsets/fluids, `block/fluid/source`, the hazard armor equipment/item textures
HEAD
and stone_hosts, with explicit **待核实** rows for every file-level gap. This
correction changes no decision record, no rendering code and no merge state.

### Current-main integration follow-up (2026-09-21)

Reconciliation only. Locally, `origin/main` `d591ca4a2` was merged into PR #205
head `da1ce2d`; the automatic merge produced no code conflicts. In the merged
tree the current-main/#203 presentation code is the sole owner of presentation,
and H02 now retains only the pure resource carriers — it keeps no legacy H02
presentation code layer that would duplicate the current-main path. This is a
local merge/integration record, not a GitHub merge, and it is not user
acceptance; the historical review snapshot and the PARTIAL / external-review /
user-acceptance boundaries above remain unchanged.

### B1 provenance follow-up (2026-09-21)

Follow-up on review finding B1, scoped to pinned legacy paths and license
boundaries. The initial H02 commit `7db43e2f4` carried 14,089 texture files —
13,786 PNG plus 303 mcmeta. Of those PNGs, 13,785 are byte-for-byte identical to
their corresponding source blobs in pinned legacy
`3703e40308c8c030763fd6297dea8b210d2a77b1`; the only imported PNG not directly
mapped to a legacy file is the modern-generated
`block/fluid/source/molten_hsla.png`. The six explicitly CC BY-NC logo files all
live under the legacy `src/main/resources/logos/`, were not imported, and the
intersection between the imported PNGs and the logo blobs is 0. On the pinned
source-path and license boundaries, the B1 scope is verified. This is a
provenance verification result only — not a per-pixel visual acceptance and not
a claim of user aesthetic acceptance.
### B1 closure addendum (2026-09-11)

The 待核实 rows above are now closed at file granularity: the complete
13,853-file added-asset set of this branch was enumerated, SHA-256 hashed and
compared path-by-path against legacy `3703e403` — IDENTICAL 13,853 /
project-original 0 / MODIFIED 0 (15 whitespace-only mcmeta flagged in the
manifest), 0 logo/derivative files, per-file manifest at
`docs/reports/data/P12-H02-ASSET-SHA256.tsv` (aggregate SHA-256
`10A4624743F461A68D828648F33698A0FBAED95E0C1238D6ECA4186EE2D9A8F7`). See
`docs/topics/ASSET_PROVENANCE.md` → "B1 closure results".

Reconciliation with the 2026-09-21 blob-level screen above: that screen treated
`block/fluid/source/molten_hsla.png` as the only imported PNG without a direct
legacy mapping. The file-level comparison in the manifest shows it is in fact
byte-identical to the legacy file `assets/gregtech/textures/blocks/fluids/molten hsla.png` (underscore vs space is a destination-name normalization, the same rule the
directory table already records for fluid source ids), so the stronger
IDENTICAL conclusion covers all 13,853 files. The two screens used different
censuses (the 14,089 figure counts the initial H02 commit `7db43e2f4`'s texture
modifications; the manifest counts the full branch-vs-origin/main added set),
and the manifest is the auditable per-file record.

### Hash-basis correction (2026-09-27, PR #205 review round)

The 2026-09-11 addendum above hashed the local working copies, which differ from
the committed blobs for every `.mcmeta` file (`text=auto`: a CRLF checkout against
LF in git), so all 262 mcmeta rows recorded working-copy bytes rather than the
bytes that ship; the manifest's `legacy_path` column also carried the lowercased
destination family instead of the pinned tree's exact casing, which affected
11,490 rows. The manifest has been regenerated from the committed blobs and now
self-verifies row by row (destination bytes re-derived per row — raw for `-text`
files, CRLF→LF for index-lf files — and asserted against the `git ls-tree` blob
SHA-1). The accurate tally is **IDENTICAL 13,838 /
WHITESPACE_NORMALIZED_MCMETA 15 / project-original 0 / MODIFIED 0**, the new
manifest aggregate SHA-256 is
`24B60D905BDCFB5F243806B7A6076DE2F15A8B08CEEE98F2606CB88105D8F48D`, and
`legacy_path` records the exact pinned-tree case. The per-file identity conclusion
for the 13,838 binary/unchanged files is unaffected; only the mcmeta hash form and
the recorded source casing changed.
 461999ca1 (docs(H02): upgrade D152/PARITY_MATRIX/report provenance wording to B1-closed)
