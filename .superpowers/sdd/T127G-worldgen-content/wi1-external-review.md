# T127G-W-I1 外部评审 — 下界小矿石宿主批（Niter/Efrine/Cinnabar）

- 分支: origin/agent/codex-gpt5/t127g-w-i1-nether-small-ores（commit 75ed83b3，base a1805a34/origin/main）
- 日期: 2026-08-25（外部评审，pre-PR）
- 结论: **READY**

## 评审范围与证据

- 通读全量 diff（80 文件，+1579/−94）。
- 核对 legacy-reference（commit 3703e403）：Loader_Worldgen.java L849-851、WorldgenOresSmall.java L40-63、WD.java L761-779。
- 在 .tmp 分离 worktree 实际运行测试（已清理）：
  - :core:test NetherSmallOresTest / SmallOreMaterialsTest / WorldgenAuditPolicyTest — PASS
  - :neoforge:test NetherSmallOreWorldgenResourcesTest / OreBlockResolverTest / Gt6BlocksTest / NetherSmallOreResolutionLedgerTest — PASS

## 逐项核查

### 1. Legacy fidelity — 通过

- 三条注册参数逐字匹配 legacy L849-851：niter 10-120 amount 32；efrine 90-120 amount 8；cinnabar 5-250 amount 16（core NetherSmallOres.java:33-36，测试 NetherSmallOresTest 锁定顺序与数值）。
- 计数公式 `max(1, amount/2 + nextInt(1+amount)/2)` 与 x→y→z 抽取顺序与 WorldgenOresSmall.generate 逐 roll 一致（core SmallOreCatalog.plan，unchanged from D092）。
- 无 biome 过滤：catalog isBiomeAgnostic() 断言为 true。
- netherrack 宿主：OreBlockResolver.classifyHost 精确匹配 Blocks.NETHERRACK（不接受 basalt/blackstone/tag），resolveSmall 仅解析 3 个 netherrack_small_*_ore，normal ore 查询对该宿主显式返回空 —— 与 legacy WD.setSmallOre 的 exact-block netherrack 载体车道一致；legacy isReplaceableOreGen 的宽回退在 D099 中被有意收窄并记录（见 note 1）。
- Y 无重映射：Overworld 的 y−64 remap 不适用于此 catalog，Y 值原样保留；cinnabar 上界 250 超出 127 在放置时按世界高度裁剪，等价于 legacy 的尝试失败语义（文档 WORLDGEN_MODEL.md 明确记录）。
- 命名/计数锁：netherrack_small_<m>_ore 命名由 family 推导；Gt6Blocks 372→377（+2 Efrine 常规 +3 netherrack 小矿）多处测试锁死；audit GT6_REPLACEMENT_ORES 同步 377。

### 2. Scope discipline — 通过（1 note）

- 仅 3 条纯 Nether 小矿 + netherrack 宿主族 + Efrine 材料身份，符合 CLAIMS.md W-I1 行与 recce 勘察。
- 未触碰：shared-ore Nether membership（17 条保持 UNREVIEWED）、基岩矿（legacy L758-761 nether bedrock efrine 等留给 W-I2）、decor、下界岩石/蜂巢、vanilla Nether Gold/Quartz/Ancient Debris 移除（有测试断言不存在移除 modifier）。
- WorldgenAuditPolicy 改动最小化（+3 派生 id + 注释）。StarterItemTagsProvider 重构为 smallOreIds() 循环，行为保持。
- Efrine 常规 stone/deepslate 矿对与 dust 物品略超"3 小矿+宿主"字面范围，但这是 ORE_FORMS tag 的必然推导产物且 D099 明确记录并断言无 ingot — note 2。

### 3. Audit/determinism — 通过

- 固定种子证据：NetherSmallOresTest.fixedSeedSweepIsDeterministicAndLocksPerMaterialTotals（seed 602,214,076,000，169 chunks，niter 3969 / efrine 990 / cinnabar 2016，双次相等）；边界 min/max roll 锁定（bounds 33/16/110/16，最小 (0,10,0) 最大 x=15,y=119/z=15,cinnabar 至 249）。
- Overworld 基线未动：Gt6SmallOreFeature、OverworldSmallOres、SmallOreCatalog 均不在 diff 中；无 is_overworld 修改。
- 种子混合维度感知：chunkSeed(worldSeed ^ dimId, catalogId, chunkX, chunkZ) — dimension + catalog 双隔离（Gt6SmallOreFeature.java:106-117，未改动）。

### 4. Core boundary — 通过

- 新增 core 文件（NetherSmallOres.java、SmallOreMaterials 增量）仅 import org.gt6modern.* / java.*；无 net.minecraft/neoforged。

### 5. Tests — 通过（已实跑）

见上文；两组均 exit 0。

### 6. Docs/ledger — 通过

- D099 完整（决策、legacy 行号、intentional differences、证据）；PARITY_MATRIX 小矿行更新；WORLDGEN_MODEL.md 新增 W-I1 节并修正三处旧表述。
- T128 batch 010 仅关闭 3 个 key 为 MIGRATED/target gt6modern:nether_small_ores，ledger batchCount 9→10，其余 17 条 shared-Nether 保持 UNREVIEWED — 与 D098 生成器断言一致（NetherSmallOreResolutionLedgerTest 通过）。

## Findings

### Must-fix
（无）

### Should-fix
（无）

### Notes
1. **宿主回退收窄**：legacy setSmallOre 对非精确块走 isReplaceableOreGereplaceableOreGen 回退（任何 netherrack-可替换块均可承载）；现代仅精确 vanilla netherrack。D099 intentional difference (b) 已声明（modded Nether 岩不产生回退载体），接受，无需修改。
2. **Efrine 常规矿对/dust 物品** 属 ORE_FORMS/DUST_FORMS 推导的必然产出，超出 claim 字面的"3 小矿+宿主族"但已文档化且有计数锁；建议 PR 描述中显式提及以免 reviewer 误判 scope creep。
3. Efrine 中文译名暂用 "Efrine" fallback，待 T127H 术语评审（StarterTranslations.java:978 已注明）。
4. D099 未包含固定种子 worldgen audit re-baseline（如 D098 的 digest 证据）；core 级 fixed-seed plan 测试已足够本批次，世界级审计基线可随 W-I2 或 PR 时统一重跑。
