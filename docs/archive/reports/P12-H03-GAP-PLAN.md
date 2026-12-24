# P12-H03 — 机器/多方块视觉域缺口盘点 + 切片计划

状态：PARTIAL（盘点完成 + 首个切片已落地）；日期：2026-09-09；分支：`agent/agents-steam/p12-h03-machine-visuals`。
Pinned legacy：`gregtech6 @ 3703e40308c8c030763fd6297dea8b210d2a77b1`。

## 1. 现状盘点（main @ c51ea0ebc）

### 1.1 现代侧生成资产

机器资产由 `MachineBlockAssetsProvider`（datagen）按 `MachineCatalog`（T127E，1,354 条）逐条生成
blockstate + block model + item model（`neoforge/src/generated/resources/assets/gt6modern/`）：

| 指标 | 数值 |
|---|---|
| machine blockstate / block model / item model | 各 1,354 |
| 仍引用 `minecraft:block/iron_block` 占位的 block model | **1,309** |
| 已使用真实 GT6 纹理的 block model | 45（cell 40 + pipeline endpoint 1 + 专用 provider 4 族） |

目录分布（`models/block/machine/<family>/`，= 占位缺口规模）：

| family | 模型数 | family | 模型数 |
|---|---|---|---|
| basic_processing | 247 | battery_box | 42 |
| tool_machine | 204 | flux_compat | 35 |
| placeable | 117 | multiblock_processor | 32 |
| burning_box_generator | 108 | steam_engine | 28 |
| energy_converter | 93 | boiler_tank | 26 |
| fluid_tank | 88 | multiblock_storage | 25 |
| gear_box | 61 | sensor | 21 |
| nuclear_reactor | 49 | portal | 19 |
| multiblock_part | 45 | multiblock_energy | 18 |
| storage_item | 44 | laser_chain | 15 |
| transport | 12 | autotool | 10 |
| buildcraft_compat | 5 | fluid_pump / crystal_charger | 4 |
| computer | 2 | | |

已落地（非占位）机器视觉路径：

- `MachineStateModelProvider`：Crusher、Bronze Steam Engine 的分层状态模型（idle/processing/blocked、stopped/ready/running，colored+overlay+状态色层）。
- `cell`（P12-E07）、`pipeline_fluid`（P12-E07，10061 端点含 6 向 facing blockstate）、`long_dist_pipe_fluid`、`crusher`（T111）、`bronze_steam_engine`（T111–T112）、`fluid_pump`（本任务 S1，见 §3）。
- 专用几何：TreeHole/SapBag/MeasuringPot 由专门分支生成。

### 1.2 已导入的 CC0 机器纹理（`textures/block/machine/`）

`bronze_steam_engine` 16、`crusher` 26（含 mcmeta）、`cell` 8、`pipeline_fluid` 6、`fluid_pump` 6（S1 新增）。
来源与 SHA-256 均记录于 `docs/topics/ASSET_PROVENANCE.md`。

### 1.3 Legacy 侧可导入资产（CC0 `LICENSE.assets`，默认）

`assets/gregtech/textures/blocks/machines/` 38 个目录、约 9,640 PNG，主要族：
`basicmachines` 1,896（78 个机器子目录，`{colored,overlay,overlay_active,…}` 分层）、
`multiblockparts` 386、`covers` 263（归 D047/covers 域）、`generators` 145、`multiblockmains` 146、
`tanks` 76、`batteries` 58、`energystorages` 56、`engines` 52、`tools` 155、`redstone` 878、
`transformers` 39、`motors` 36、`lasers` 31 等。
另有 `gui/` 105 张（机器 GUI 背景/部件）。
texture family 与 legacyClass 的权威对应关系在每族的 legacy 类构造器
`Textures.BlockIcons.CustomIcon("machines/<dir>/…")` 处（如 `MultiTileEntityPump.java:309–320`）。

### 1.4 缺口结论

1. **1,309/1,354（96.7%）机器 block model 仍是 vanilla 铁块占位**——H03 主缺口。
2. **运行状态不可见**：除 Crusher/Steam Engine 外，catalog 机器无 active/stopped 视觉通道
   （legacy 用 `overlay_active`/`mActive`）。多方块"形成动画"在 legacy 本质上也是分状态纹理切换，
   modern 需要先建立 BE 状态→客户端可见层 的通用通道（blockstate property 或 BE renderer 层），
   再逐族接入 `overlay_active`。
3. **GUI 背景**：modern 仅 CrusherScreen 且引用 vanilla furnace 贴图；legacy `gui/` 105 张 CC0 背景未导入。
4. **多方块形成视觉**：`multiblock_*` 4 族 120 个模型全占位，且无成型状态可视化。
5. 非缺口（域外）：`covers/`（D047 已覆盖）、`redstone/` 多数属传感器/面板域、`materialicons/`（T110/H02 已覆盖）。

## 2. 分批切片计划

通用切片契约（每批必须满足）：

- 每个 texture family 先在 legacy 类中定位 `CustomIcon("machines/…")` 权威路径，再复制；
- 仅导入经目检非 logo 的 PNG；逐文件 SHA-256 源/目的一致并写入 `ASSET_PROVENANCE.md` 表；
- 模型/blockstate 由 datagen 生成（`MachineBlockAssetsProvider` 或新 provider），不改运行时行为语义；
- 门禁：`:neoforge:test` 通过；`:neoforge:runData` 双跑第二次 `written: 0`；
- 每批一个 commit + 独立 review。

| 批次 | 内容 | 规模 | 依赖/备注 |
|---|---|---|---|
| S1 ✅ | fluid_pump（`machines/pump/rotation` colored+overlay，6 向 facing blockstate + 双层模型） | 6 PNG / 4 机器 | 已落地本分支 |
| S2 ✅ | **状态通道地基**：把 Crusher/SteamEngine 的分层状态模型模式泛化（复用 or 抽出通用 provider/渲染层约定），明确 BE 运行状态→模型变体的推荐机制；不批量换纹理 | 代码 + 决策记录 | 后续所有 `overlay_active` 批次的前置 |
| S3 | 小型静态族：crystal_charger(4)、computer(2)、autotool(10)、laser_chain(15)、portal(19)、sensor(21)、buildcraft_compat(5)、transport(12) | ~88 机器 | 纹理族：`quantumenergizer`、`hdd/usb`、`autotools`、`lasers/laserabsorbers`、`redstone`(面板)、`craftingtables` 等 |
| S4 | 储能/变电：battery_box(42)、multiblock_energy(18)、energy_converter(93)（dynamos/motors/heaters/magnets/transformers/cooler） | ~153 | `batteries/energystorages/dynamos/motors/heaters/magnets/transformers/cooler`。batch 1 ✅（transformer_electric 10040-10048 / longdistancetransformer_electric 10064-10068 / magnet_electric 10031-10035，19 机器）、batch 2 ✅（heat_electric 10001-10005 / kinetic_electric 10011-10015 / rotation_electric 10021-10025 / electric_rotation 10111-10115 / cryo_electric 10161-10165，25 机器）、batch 3 ✅（rotation_steam 1512-1548 / motor_liquid 9145-9149+9197-9199，23 机器）、batch 4 ✅（kinetic_rotation 24777-24897 / transformer_rotation 24778-24898，26 机器，`colored_active` 动画底座）、batch 5 ✅（eu standard 14000-14024 / eu advanced 14030-14044，25 机器，非朝向 cube_bottom_top；充电压条 `bar` 未移植——无电量通道）、batch 6 ✅ 收官（lu 14500-14515 / battery_electric 10080 / battery_electric_large 10090 / powercell 14700-14701 / zpm 14999，17 机器）。**S4 完成：135/135 台单机储能/变电机器有真 CC0 纹理（+D145 变体或电量方块模型）；有意差异：电机/涡轮 `overlay_active_{lf,ls,rf,rs}` 取默认 rs（D145 无旋转通道）、电引擎无 overlay_active（legacy 走 render-pass 着色）、`overlay_blinking`/`overlay_unloaded`/charge bar 未移植**。**映射审计**：multiblock_energy 18 台的 legacy 纹理是 `tanks/boiler_steam` 与 `multiblockmains/turbine` 等（LargeBoiler/LargeTurbine/LargeDynamo 基类 CustomIcon），归 S5/S10 域，S4 不做；S4 单机覆盖 = energy_converter(93) + battery_box(42) = 135 台 |
| S5 | 流体/蒸汽：boiler_tank(26)、fluid_tank(88)（drum/barrel/tank3x3/tank5x5） | ~114 | `tanks/`；tank 透明渲染需 render_type 决策 |
| S6 | 动力/发电：steam_engine(28)、burning_box_generator(108)（generators/engines/solarpanels） | ~136 | engines/generators 已有 T111 模式可复制 |
| S7 | 工具/手工：tool_machine(204)（Mortar/Basin/Smelter/Crossing/Faucet/craftingtables） | ~204 | 纹理族 `tools/basicmachines/<name>/craftingtables` |
| S8 | 加工机主体：basic_processing(247)，逐机器映射 `basicmachines/<name>/{colored,overlay,…}` | ~247 | 最大批，可按 10–15 机器一组再分 commit。batch 1 ✅（oven/shredder/lathe/squeezer/centrifuge 5 族 20 机器，D145 `machine_state=idle→overlay / active→overlay_active`；legacy 第三层 `overlay_running` 未移植）、batch 2 ✅（sifter/buzzsaw/compressor/rollingmill/rollbender 5 族 20 机器）、batch 3 ✅（electrolyzer/canner/roaster/mixer/distillery/extruder 6 族 26 机器）、batch 4 ✅（loom/polarizer/press/smelter/crystallisationcrucible 5 族 21 机器）、batch 5 ✅（injector/printer/scannervisuals/sluice/magneticseparator 5 族 24 机器）、batch 6 ✅（dryer/laserengraver/laserwelder/autocrafter/electricmixer 5 族 24 机器）、batch 7 ✅（electricloom/electricsifter/slicer/laminator/massfab 5 族 24 机器）、batch 8 ✅（scannermolecular/replicator/nanofab/catalyticcracker/steamcracker/lightning 6 族 24 机器）、batch 9 ✅（sander/burnmixer/plantalyzer/bumblelyzer/debarker/freezer 6 族 27 机器）、batch 10 ✅ 收官（cryomixer/boxinator/unboxinator 3 族 15 机器 + coagulator/generifier/bath/fermenter/autoclave/melter 6 台单机 + 补齐 batch 2 遗漏的 rollformer/clustermill/wiremill 3 族 12 机器）。**S8 完成：243/247 台 basic_processing 机器有真 CC0 纹理 + D145 machine_state 变体；仅 crusher 20021-20024 保留 T111 专用视觉族（by design）** |
| S9 | 容器/放置：storage_item(44)、multiblock_storage(25)、placeable(117)、multiblock_part(45)、nuclear_reactor(49)、gear_box(61)、flux_compat(35)、multiblock_processor(32) | ~408 | 部分与 S2 状态通道联动（reactor rod 等） |
| S10 | **多方块形成视觉**：multiblockmains 146 PNG + 成型状态可视化（依赖 S2 通道 + 多方块形成逻辑任务） | 代码+纹理 | 需与多方块行为任务协同，避免纯视觉先行造成返工 |
| S11 | **GUI 背景**：Crusher 等已实现 Screen 换用 legacy `gui/` CC0 背景（105 张中按需子集），逐张目检非 logo | 按需 | 逐 Screen 落地，跟随已实现界面 |

排序原则：先小族验证管线（S1/S3）→ 状态通道（S2）→ 大批按族推进 → 依赖行为逻辑的 S10 最后。
每批完成后更新本表勾选状态与 `PARITY_MATRIX.md` 视觉行。

## 3. S1 已落地内容（本分支）

- 导入 `machines/pump/rotation/{colored,overlay}/{front,back,side}.png` 6 张（源/目的 SHA-256 一致，
  目检非 logo）→ `textures/block/machine/fluid_pump/`；未导入动画层 `overlay_active`（无客户端
  状态通道，避免死资产；S2 落地后再补）。
- `MachineBlockAssetsProvider`：`FLUID_PUMP` 族改用 6 向 facing blockstate（复用 P12-E07
  pipeline endpoint 已评审的 x/y 旋转方案）+ colored/overlay 双层 cube 模型（`cutout_mipped`）。
- `ASSET_PROVENANCE.md` 增加 S1 行（含逐文件 SHA-256）。
- 覆盖 4 个 catalog 机器：`gt6modern:machine/fluid_pump/16001..16004`（legacy `MultiTileEntityPump`，
  texture 权威来源 `MultiTileEntityPump.java:309–320`）。

## 4. 验收标准（整个 H03）

1. catalog 全部机器 block model 不再引用 vanilla 占位纹理（或对保留占位者逐条记录决策）。
2. 机器运行/停机状态在客户端可见（至少覆盖 S6/S8 已实现行为的机器）。
3. 每个 texture family 有 provenance 行（源路径、revision、license、SHA-256、目检结论）。
4. `:neoforge:test` 通过；`:neoforge:runData` 双跑第二次 `written: 0`。
5. 无 logo/NC 资产进入 `resources/`。
