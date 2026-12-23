# T127G Schist 石层余量审计（2026-08-31）

## 范围与结论

- 任务：`T127G-SL-REM-SCHISTS-L406-434`
- 现代基线：`d83dc89de9505eea32ad299764ea09c5f025a60b`
- 固定旧源：`3703e40308c8c030763fd6297dea8b210d2a77b1`
  的 `gregtech/loaders/b/Loader_Worldgen.java` L406-L434。
- 原子事实：12 个 `StoneLayer.LAYERS.add`、0 个 interface direction、
  8 个 inline `StoneLayerOres`（6 个 clean-install、2 个 HBM-gated）。
- 当前裁决：0 个 layer runtime-ready，0 个 inline site runtime-executable；
  生产 `OverworldStoneLayers` 仍为 29 项。本批不注册材料、不创建 Schist
  host block、不改 feature 或 built-in worldgen。

## 12 个 layer-add

| 旧行 | 审计 ID | 语义材料 | clean-install host | 可选来源 | 当前裁决 |
|---:|---|---|---|---|---|
| 409 | `gneiss_min` | `gneiss` | `minecraft:stone` | MIN | 缺材料 + model material/host mismatch |
| 410 | `gneiss_pfaa` | `gneiss` | `minecraft:stone` | PFAA | 缺材料 + model material/host mismatch |
| 411 | `gneiss_ub` | `gneiss` | `minecraft:stone` | UB | 缺材料 + model material/host mismatch |
| 412 | `gneiss_hbm` | `gneiss` | `minecraft:stone` | HBM | 缺材料 + model material/host mismatch |
| 419 | `pinkschist_pfaa` | `pinkschist` | `minecraft:stone` | PFAA | 缺材料 + model material/host mismatch |
| 421 | `grayschist_enhanced_biomes` | `grayschist` | `minecraft:stone` | Enhanced Biomes | 缺材料 + model material/host mismatch |
| 423 | `greenschist_ub` | `greenschist` | `BlocksGT.SchistGreen` | UB | 缺材料与 host |
| 424 | `greenschist_pfaa` | `greenschist` | `BlocksGT.SchistGreen` | PFAA | 缺材料与 host |
| 425 | `greenschist_primary` | `greenschist` | `BlocksGT.SchistGreen` | 无 | 缺材料与 host |
| 429 | `blueschist_ub` | `blueschist` | `BlocksGT.SchistBlue` | UB | 缺材料与 host |
| 430 | `blueschist_min` | `blueschist` | `BlocksGT.SchistBlue` | MIN | 缺材料与 host |
| 431 | `blueschist_primary` | `blueschist` | `BlocksGT.SchistBlue` | 无 | 缺材料与 host |

旧构造器对前六项的 `null` own-host 或缺失可选块回退到 vanilla stone；
后六项依赖 GT6 自有 Green/Blue Schist host。当前 main 的 material registry
没有 `gneiss`、`pinkschist`、`grayschist`、`greenschist`、`blueschist`，
也没有可替代两个 GT6 Schist host 的已注册块，因此不能诚实接入 runtime。
此外，旧版允许前六项把 Schist/Gneiss 语义材料附着在 vanilla stone
fallback 上，而当前 `StoneLayerDefinition` 要求语义材料与 host family 一致，
不能表达这种 material/host mismatch。`VANILLA_STONE` 只是旧版 fallback
事实，不是现代 host-ready 证明；即使以后只注册前三种材料，这六项也继续以
`MODEL_UNSUPPORTED_MATERIAL_HOST_MISMATCH` fail-closed，而不是变成 READY。

## 8 个 inline site

| 旧行 | 审计 ID | 材料 | 几率 | 旧 Y | 门 | 当前 carrier | 最终阻塞 |
|---:|---|---|---:|---:|---|---|---|
| 413 | `gneiss_graphite` | graphite | U/8 | 0..64 | clean | ready | parent layer |
| 414 | `gneiss_asbestos` | asbestos | U/8 | 0..48 | clean | ready | parent layer |
| 415 | `gneiss_methane_hbm` | methane | U/6 | 0..48 | HBM | missing | external gate + parent |
| 416 | `gneiss_uraninite_hbm` | uraninite | U/16 | 0..48 | HBM | ready | external gate + parent |
| 426 | `greenschist_andradite` | andradite | U/32 | 8..40 | clean | ready | parent material + host |
| 427 | `greenschist_almandine` | almandine | U/32 | 16..48 | clean | ready | parent material + host |
| 432 | `blueschist_spessartine` | spessartine | U/32 | 8..40 | clean | ready | parent material + host |
| 433 | `blueschist_pyrope` | pyrope | U/32 | 16..48 | clean | ready | parent material + host |

L414 的 asbestos 以及 L415-L416 的两个 HBM 条目带显式外模 ore target；
这不会让它们在 clean install 中可执行。catalog 分开记录 material 注册、
`ORE_FORMS` carrier、外模门与 parent-layer readiness，拒绝以 carrier-ready
替代完整 layer-ready。

## Ledger 对象与守恒

本批不拆分 aggregate ledger 对象，也不新增 ruling row。生成器只为下列
三个既有对象补充 Schist subset 的可机检 `modernRef` 与 rationale：

- `sl-group-site-remainder`：94（其中本审计分类 12；未细分部分 82）；
- `sl-group-interface-remainder`：31（本段 0）；
- `sl-group-inline-remainder`：85（其中本审计分类 8；未细分部分 77）。

因此三个原子总数继续满足 `29 + 94 = 123`、`9 + 31 = 40`、
`71 + 85 = 156`；账本仍为 219 行，summary 保持
MIGRATED_NOW 30 / DEFERRED-MATERIAL 47 / DEFERRED-MACHINE 7 /
INTENTIONAL_DROP 5 / DEFERRED-STRUCTURE 1 / PHASE_13_COMPAT 129。

## 决策与后续边界

本批没有新的 intentional difference，也不占用新 decision 编号。它按
D093/D096 已有边界 fail-closed：未来任务除注册逐项核实的材料外，还必须先
为 vanilla fallback 的 material/host mismatch 提供经决策的可表达模型或专用
host；Greenschist/Blueschist 同样必须明确决定并实现 host，parent layer 才
可能进入 runtime；
HBM 两项还必须留在 Phase 13 外模兼容工作中。不能从本报告推导默认注册、
可选模 adapter 或推测性 Schist block。

## 验证

- 隔离 Java 21 容器 focused：
  `:core:test --tests ...SchistStoneLayerAuditCatalogTest --rerun-tasks`，
  最终 review-fix HEAD 为 5 tests / 0 failures / 0 errors；其中专门注入已注册的
  gneiss/pinkschist/grayschist，证明六个 vanilla fallback 仍不 READY，且 HBM
  门和全部 parent-site 阻塞保持不变。
- 原批次 HEAD `c36a34d2` 的隔离 Java 21 容器 full：
  `test --rerun-tasks`，1007 tests / 0 failures / 0 errors / 0 skipped。
- 原批次 HEAD `c36a34d2` 的独立 `build --rerun-tasks`：48/48 tasks executed，包含
  `verifyReviewedContent`、`verifySemanticCoverage`、`verifyLegacyInventory`
  和各 catalog verifier；inventory SHA-256 为
  `fa221400106b964e14cd3ebf1371bff63c93fe80070a4289231af3b734232d63`。
- 原批次 HEAD `c36a34d2` 的 `:neoforge:runData --rerun-tasks` 严格串行双跑：传输后的隔离树未携带
  `.cache`，所以首跑重写既有 18329 个文件；第二跑 `written: 0`。
  排除 17 个 `.cache` 文件后的 18329 个资源在首跑前后保持同一树摘要
  `7479a43e36442997a5adccee7d75e98351a750e302cd7532491b2c1b1b6e536b`。
- deferred ledger 双跑均为 219 项，字节 SHA-256 均为
  `4ea8441a6e71016c94c864bdf17ea666cebde542fdea80d3e63d8691a1515fdf`；
  对基线的对象级语义 diff 精确只有三个既有 aggregate ID：
  `sl-group-site-remainder`、`sl-group-interface-remainder`、
  `sl-group-inline-remainder`，summary 完全不变。
- `git diff --check` 通过。catalog 单测直接锁定顺序、行号、几率/Y、门、
  carrier、0 runtime-ready、0 executable、生产 29 项和三个 aggregate
  守恒式。
