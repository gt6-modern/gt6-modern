# Task 13b 报告 — T127G-W-I3b 下界地表岩石 + NetherCrystals 裁定（D102）

> 子代理运行时连续 10 次早夭（供应商 429；预设已改 zai-coding-cn/glm-5.2 待 DSH 重启生效），本批由控制者直接实现，复用前任 stash 草稿。

## 实现
- core：`NetherRackPayload`（10 载荷枚举）、`NetherRacks`（50% 骰、24 分支表 verbatim + 行注释、debris 1/4 子掷、Contact 分类）、`NetherRacksTest`（表驱动逐分支锁 + 子掷仅 debris 分支消耗证明）。
- neoforge：`NetherRackBlock`（十变体、无 BlockItem、交互拾取、W-F1 范式）、`NetherRackDrops`（gem/原版方块/flint；debris 载荷零掉落——D098 parity-by-absence）、`NetherRackAssetsProvider`、`Gt6NetherRacksFeature`（稳定区块种子流；y255 天花板基岩探测重锚 maxBuild-1；Material 移除→满碰撞体实心判定，D102 差异声明）、Gt6Blocks/Gt6Worldgen/datagen 接线、3×JSON + `add_nether_surface_rocks` modifier。
- NetherCrystals：读源裁定**具体阻塞延后**（CrystalOres 16 变体族未迁 + Crystalline Crag 群系在 1.21.1 无对应 + 1500 步单触生长环无基底）；非静默 PHASE_13（vanilla Nether 属 T127G 范围）；账本 rationale 重写。
- 账本：`sr-nether.rocks` 翻 MIGRATED_NOW（17/48/12/140），生成器双跑字节一致 SHA `f09d3cc4…`。
- D102 全文 + LEGACY_MAPPING/PARITY_MATRIX/CLAIMS 同步。

## 验证（实测）
- gradle test build 全绿（5m03s，首跑即绿——rack 无 BlockItem，无计数锁涟漪）。
- runData 双跑：首跑 +14 文件（rack 资产/语言），次跑 0 写入。
- **审计**：Overworld `1e5c265f…` 与 Nether `85fff1ae…` 双基线均逐位不变——rack 为未跟踪装饰块（同 red_clay 先例），闭合仅由摘要承载（D102 声明口径）。
- WSL Docker 全量验收：（后台运行中，结果待补）。

## WORKFLOW 自评四段
1. 旧据核实：WorldgenRacks L40-78、WorldgenNetherCrystals L40-62 本会话实读；分支表逐行转写。
2. 结构披露：Material 判定等效替换、NeLi/NePl soul soil → vanilla soul_soil、稳定种子族不承诺跨版本相等、载荷为方块状态变体而非 TE——均入 D102 差异声明。
3. 验证证据：如上；验收结果落 PR 描述。
4. 改进回流：子代理 429 事故的根因（liangshen 预设另一供应商池限流）已定位并改预设，待 DSH 重启验证。

## 状态契约
DONE — 验收补证：WSL Docker 全量验收**通过**（构建/datagen 一致/专服 Phase 5-9/300s 客户端；JAR 见 summary）。期间修复：reviewed content 重生成 + 语言覆盖锁 6,281（补提交 `24c29e52`）；误入提交的会话本地 .superpowers 已移出并 gitignore（`9bce07df`/`857e48c7`）。