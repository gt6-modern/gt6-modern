# T127G 石层剩余接口审计（2026-08-31）

## 结论

本批没有新增可运行接口项。对 pinned legacy `Loader_Worldgen.java`
L481-L571 的有效代码逐行复核后，得到 21 个调用：19 个
`StoneLayer.bothsides` 和 2 个 `StoneLayer.topbottom`。按 legacy helper
顺序展开后是 40 个有向 pair；current main 已迁移 9 个，另外 31 个至少
有一端没有“已注册材料 + 同语义 StoneLayer host”的闭合组合，因此仍延期：

`40 total = 9 ALREADY_MIGRATED + 0 RUNTIME_READY_NEW + 31 DEFERRED_ENDPOINT_NOT_READY`

L537-L540 是整段注释；其中 L538-L539 的两个文本 constructor 不计入
有效 site。有效接口源共有 44 个 `StoneLayerOres` site，按有向 pair 展开
为 83 个 per-direction site row；现有 9 个 pair 对应 11 个 source site / 19
个 per-direction site row，剩余 31 个 pair 对应 33 / 64。

## 机器可检边界

- `StoneLayerInterfaceAuditCatalog` 固定 21 个调用的源行、helper 类型、端点、
  site 顺序、`U/n` divisor、legacy inclusive Y band、biome group，以及
  L517-L519 的 `HBM_ABSENT` clean-install 条件。
- `bothsides(a,b)` 严格展开为 `a→b` 后 `b→a`；`topbottom(a,b)` 只展开
  `a→b`。所有 40 个 ordinal 都由测试逐项固定。
- readiness 直接读取 `StarterMaterials.createRegistry()` 和
  `OverworldStoneLayers.layers()`；host-ready 必须存在 material identity
  相同的真实 layer definition，不能因为物理 fallback block 相同就把不同
  legacy layer material 当成 ready。
- 已迁 9 个 pair 与 `StoneLayerOreTables.INTERFACE_ENTRIES` 做对象级核对，
  material、divisor、Y remap（`y-64`，下界 clamp `-60`）和 biome set 必须
  一致。
- current-main 的 host-ready material identity 是 8 个石材家族加 D118 的
  `sulfur`、`lignite`；这不为 `stone`、`dolomite`、`gneiss`、`salt` 等
  material 发明同名 StoneLayer host。

## 21 个调用与有向归属

| Legacy 行 | Helper / 端点 | Source sites（按顺序） | 有向归属 |
|---:|---|---|---:|
| 481 | bothsides coal / stone | amber U4 30..70 OCEAN_BEACH; amber U8 30..70 RIVER_LAKE; dominican_amber U8 30..70 SHROOM | 0 已迁 / 2 延期 |
| 486 | bothsides lignite / stone | 同 L481 三项 | 0 / 2 |
| 491 | bothsides oil_shale / stone | 同 L481 三项 | 0 / 2 |
| 496 | bothsides komatiite / basalt | perlite U4 0..16 | 0 / 2 |
| 499 | bothsides gabbro / basalt | perlite U4 0..16 | 0 / 2 |
| 502 | bothsides limestone / basalt | ilmenite U8 0..32; rutile U12 0..32 | 2 / 0 |
| 506 | topbottom dolomite → diorite | opal U64 48..64; diatomite U16 16..64 | 0 / 1 |
| 510 | bothsides dolomite / sylvite | iodine_salt U12 32..64 | 0 / 2 |
| 513 | bothsides dolomite / quartzite | kyanite U16 32..72; lepidolite U32 16..48; spodumene U32 32..64; tantalite U128 16..48; columbite U128 16..48; coltan U32 8..56（后三项 HBM absent） | 0 / 2 |
| 521 | bothsides talc / salt | borax U8 16..48 | 0 / 2 |
| 524 | bothsides chalk / quartzite | asbestos U4 0..48; talc U4 0..80; glauconite U4 32..80 | 0 / 2 |
| 529 | bothsides rhyolite / quartzite | alunite U4 32..80 | 0 / 2 |
| 532 | bothsides gneiss / gypsum | mirabilite U8 16..64; trona U8 16..64 | 0 / 2 |
| 541 | bothsides granite / salt | zeolite U8 16..48 | 0 / 2 |
| 544 | bothsides granite / sylvite | pollucite U8 16..48 | 0 / 2 |
| 547 | bothsides granite_red / gneiss | vermiculite U8 48..80; asbestos U64 16..48 | 0 / 2 |
| 551 | bothsides granite_black / gneiss | mica U8 16..48; biotite U16 16..48 | 0 / 2 |
| 555 | bothsides granite_black / marble | lapis U8; sodalite/lazurite/pyrite U16，均 0..48 | 2 / 0 |
| 561 | topbottom granite_black → basalt | diamond U64; pink_diamond U32 JUNGLE; graphite U8，均 0..32 | 1 / 0 |
| 566 | bothsides granite_black / granite | zircon U24 0..32 | 2 / 0 |
| 569 | bothsides granite_black / granite_red | zircon U24 0..32 | 2 / 0 |

## 不变项与范围排除

- `StoneLayerOreTables.INTERFACE_ENTRIES` 保持 9 项，运行时行为未扩张。
- `sl-group-interface-remainder` 已经是稳定的 grouped count lock 31；本批不拆
  aggregate，不改 ledger generator 或 generated JSON。
- 不改 material registry、layer registry、NeoForge feature、资源、lang、tag
  或 datagen 输出；本批是事实闭合与延期守恒审计。
- 不吸收 CLOSED #75、#81 或任何 batch 2 分支，不 cherry-pick 它们的材料、
  layer 或测试。
- indicator rocks、config gating、未迁 layer tail 和未来 host/material 批次仍
  在原有范围外。

## 验证

远端使用唯一容器 `gt6-b3-10-interfaces-20260831`，镜像
`local/gt6-modern-builder:java21`，所有 Gradle 命令严格串行：

- focused：`:core:test --tests
  org.gt6modern.core.worldgen.StoneLayerInterfaceAuditCatalogTest`，5 tests，
  0 failure；补强计数后复跑仍成功。
- full test：`test --no-daemon --console=plain`，`BUILD SUCCESSFUL`，22
  actionable tasks。
- build：`build --no-daemon --console=plain`，`BUILD SUCCESSFUL`，48
  actionable tasks。
- runData 两次：首次 fresh cache `written: 18329`；第二次
  `old count: 18329 ... written: 0`，两轮均 `BUILD SUCCESSFUL`。
- deferred ledger generator 在 exact submodule HEAD
  `3703e40308c8c030763fd6297dea8b210d2a77b1` 上连续运行两次；每次均
  `219 items`、summary `30/47/7/5/1/129`，SHA-256 都是
  `2f7f1dc8adb2704d7e8da9c445eef9a919534e4ae1f27b01b0716b6b262dd5c6`。
  worktree/base Git blob 都是 `9e3a91caf9c1d993a3b727fe6faa7204db52de91`，
  因而 ledger object diff = 0。

首次远端 full test 因精简隔离归档漏带 ignored submodule，8 个 migration
generator test 报 `NoSuchFileException`；补入上述 exact pinned legacy 后，
完整 full test 已从头复跑通过。这是远端装配失败，不是代码断言失败。

本批没有 runtime worldgen 变更，未运行实际世界生成或客户端视觉验收；这些
也不能由 audit-only 单元测试替代。
