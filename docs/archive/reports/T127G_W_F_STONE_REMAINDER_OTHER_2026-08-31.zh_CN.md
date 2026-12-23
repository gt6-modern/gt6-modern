# T127G W-F 石层余项审计：Shale / Slate / Quartzite

## 结论

本批对 pinned legacy `Loader_Worldgen.java` L437-L475 的 “Other Stuff”
自然段做逐构造审计，结论是 **0 个 current-main-ready runtime 项**。
因此本批不向 `OverworldStoneLayers` 追加层，不注册材料或方块，也不产生资源
变更。新增的是 batch-local 的机器可检 catalog 与测试，避免将“已查清”误写成
“已迁移”。

5 个 inline site 的材料 Niter、Certus Quartz、Barite 在 current main 均已注册；
阻塞点不是 inline material 缺失，而是它们所属的 Shale / Slate / Quartzite
父层尚不可构造。审计不会自动把 grouped remainder 翻为 `MIGRATED_NOW`。

## 证据边界

- 现代基线：`d83dc89de9505eea32ad299764ea09c5f025a60b`。
- 旧源基线：`3703e40308c8c030763fd6297dea8b210d2a77b1`。
- 旧源文件：`src/main/java/gregtech/loaders/b/Loader_Worldgen.java`。
- 独占自然段：L437-L475，构造顺序保持 Shale → Slate → Quartzite。
- catalog：`OtherStoneLayerRemainderCatalog`；它不被 runtime 层列表消费。

## 24 个构造

“外模 alias”表示 legacy 构造给出了可选 mod host；目标 mod 不存在时，legacy
仍会回退到第一个 `BlocksGT.*` host。它不等于可直接迁移：本批三个 GT6 回退
host family 都还没有现代 layer identity/方块注册。“GT6 bare”表示构造只给出
GT6 自有 host。

| 顺序 | legacy 行 | audit id | 分类 | semantic material | GT6 fallback | inline |
|---:|---:|---|---|---|---|---|
| 1 | 440 | `shale_eb` | 外模 alias | `MT.STONES.Shale` | `shale` | 0 |
| 2 | 441 | `shale_pfaa` | 外模 alias | `MT.STONES.Shale` | `shale` | 0 |
| 3 | 442 | `shale_bop` | 外模 alias | `MT.STONES.Shale` | `shale` | 0 |
| 4 | 443 | `shale_min` | 外模 alias | `MT.STONES.Shale` | `shale` | 0 |
| 5 | 444 | `shale_ub` | 外模 alias | `MT.STONES.Shale` | `shale` | 0 |
| 6 | 445 | `shale_primary` | GT6 bare | `MT.STONES.Shale` | `shale` | 0 |
| 7 | 447 | `slate_min` | 外模 alias | `MT.STONES.Slate` | `slate` | 0 |
| 8 | 448 | `slate_eb` | 外模 alias | `MT.STONES.Slate` | `slate` | 0 |
| 9 | 449 | `slate_pfaa` | 外模 alias | `MT.STONES.Slate` | `slate` | 0 |
| 10 | 450 | `slate_sc2_dark_0` | 外模 alias | `MT.STONES.Slate` | `slate` | 0 |
| 11 | 451 | `slate_sc2_dark_1` | 外模 alias | `MT.STONES.Slate` | `slate` | 0 |
| 12 | 452 | `slate_sc2_dark_2` | 外模 alias | `MT.STONES.Slate` | `slate` | 0 |
| 13 | 453 | `slate_sc2_light_0` | 外模 alias | `MT.STONES.Slate` | `slate` | 0 |
| 14 | 454 | `slate_sc2_light_1` | 外模 alias | `MT.STONES.Slate` | `slate` | 0 |
| 15 | 455 | `slate_sc2_light_2` | 外模 alias | `MT.STONES.Slate` | `slate` | 0 |
| 16 | 456 | `slate_primary` | GT6 bare | `MT.STONES.Slate` | `slate` | 0 |
| 17 | 458-460 | `quartzite_red_sand_pfaa` | 外模 alias | `MT.RedSand` | `quartzite` | Niter L459 |
| 18 | 461-463 | `quartzite_sand_pfaa` | 外模 alias | `MT.Sand` | `quartzite` | Niter L462 |
| 19 | 464-466 | `quartzite_sand_eb` | 外模 alias | `MT.Sand` | `quartzite` | Niter L465 |
| 20 | 468 | `quartzite_siltstone_bop` | 外模 alias | `MT.STONES.Siltstone` | `quartzite` | 0 |
| 21 | 469 | `quartzite_siltstone_ub` | 外模 alias | `MT.STONES.Siltstone` | `quartzite` | 0 |
| 22 | 470 | `quartzite_pfaa` | 外模 alias | `MT.STONES.Quartzite` | `quartzite` | 0 |
| 23 | 471 | `quartzite_ub` | 外模 alias | `MT.STONES.Quartzite` | `quartzite` | 0 |
| 24 | 472-475 | `quartzite_primary` | GT6 bare | `MT.STONES.Quartzite` | `quartzite` | Certus Quartz L473；Barite L474 |

## Current main 就绪度

父层 semantic material 需求共有六个稳定 identity：`shale`、`slate`、
`red_sand`、`sand`、`siltstone`、`quartzite`；当前
`StarterMaterials.createRegistry()` 均不存在。`OverworldStoneLayers` 也不存在
`shale`、`slate`、`quartzite` 三个宿主层 identity/方块族。

Quartzite 的前五个构造（L458、L461、L464、L468、L469）还有一个独立模型
阻塞：semantic material 分别为 RedSand、Sand、Siltstone，而 fallback host 为
Quartzite；当前 `StoneLayerDefinition` 只允许 `noDeep` 层使用 material/host
不一致，这五项不是 `noDeep`。本批不放宽模型，也不把这些 material 强改为
Quartzite。

## 5 个 inline site

| legacy 行 | 父构造 | 材料 | chance | legacy Y | biome | current material |
|---:|---|---|---:|---|---|---|
| 459 | `quartzite_red_sand_pfaa` | `MT.Niter` → `niter` | U/6 | 40..70 | DESERT | 已注册 |
| 462 | `quartzite_sand_pfaa` | `MT.Niter` → `niter` | U/6 | 40..70 | DESERT | 已注册 |
| 465 | `quartzite_sand_eb` | `MT.Niter` → `niter` | U/6 | 40..70 | DESERT | 已注册 |
| 473 | `quartzite_primary` | `MT.CertusQuartz` → `certus_quartz` | U/16 | 16..48 | 无 | 已注册 |
| 474 | `quartzite_primary` | `MT.OREMATS.Barite` → `barite` | U/32 | 0..32 | 无 | 已注册 |

这些 site 保留 legacy 原始 Y 值；只有真正进入 runtime catalog 时才应用既有
的 D092 `y - 64` remap。它们不是独立 feature，不能脱离父层单独翻迁移状态。

## 机器守恒式

三套互斥 entry 分区都回到同一 24 总量：

- family：`24 = 6 + 10 + 8`（Shale + Slate + Quartzite）。
- ownership：`24 = 21 + 3`（外模 alias + GT6 bare）。
- readiness：`24 = 0 + 24`（current-main ready + deferred）。

inline site 另有两套交叉核对：

- material：`5 = 3 + 1 + 1`（Niter + Certus Quartz + Barite）。
- parent ownership：`5 = 3 + 2`（alias 父构造 + bare 父构造）。

## Ledger 边界

`migration/generated/t127g-deferred-adjudication.json` 的三个 grouped remainder
保持原样：

- `sl-group-site-remainder`：`DEFERRED-MATERIAL`，count lock 94。
- `sl-group-interface-remainder`：`DEFERRED-MATERIAL`，count lock 31。
- `sl-group-inline-remainder`：`DEFERRED-MATERIAL`，count lock 85。

本 audit 只是把其中 L437-L475 的事实展开为 24 构造和 5 site；因为 0 个
runtime 项落地，不能从 94/31/85 中扣数，也不更新 generated ledger。

## 验证

`OtherStoneLayerRemainderCatalogTest` 锁定完整构造顺序、行号、ownership、
semantic material、fallback host、五个 inline site、current registry
存在/缺失关系、三套 24 守恒、两套 5 守恒、report 文本锚点以及三个 grouped
ledger 项仍为 `DEFERRED-MATERIAL`。完整命令与结果在 PR 证据中报告。
