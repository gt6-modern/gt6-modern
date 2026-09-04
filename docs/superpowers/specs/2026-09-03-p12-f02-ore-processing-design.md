# P12-F02 矿石处理完整链设计规格

日期：2026-09-03

状态：分支实现、最终验证及 E03 一次性组合验证完成，待 Ready PR 独立审查

分支：`agent/codex-sol/p12-f02-ore-processing`

目标 PR：`main`（Ready for review，保持 OPEN，不合并）

## 1. 目标与完成定义

P12-F02 将 GT6 自有矿石物料从原矿到粉末的主要加工路径闭合为可执行配方，并保留有序副产物语义：

`ore -> crushed -> purified -> centrifuged -> dust`

“完整”在本任务中指：

1. 对当前现代注册表中满足矿石加工门槛、且所需形态可解析的 GT6 自有材料，确定性生成本任务负责的矿石链配方；
2. 生成结果进入现有 `ProcessingRecipe` / recipe map / data generation 管线，能够被 P12-E03 的通用基础加工消费者发现并执行；
3. P12-F02 所属的旧版动态矿石规则和静态特殊项均得到迁移或明确的终态裁定，不用伪造条目补数量；
4. `migration/resolutions/007-recipe-ore-processing.json` 中不再留下本任务可解析范围内的 `UNREVIEWED` 或仅因缺少本任务规则而保持的 `PARTIALLY_MIGRATED`；
5. 规则、配方 ID、输出顺序和副产物顺序在相同输入下稳定不变，并由测试锁定。

本定义不表示 Phase 12 的所有化学、跨模组兼容、展示型假配方或通用动态 handler 已完成。

## 2. 已确认的旧版依据

实现以固定旧版提交 `3703e40308c8c030763fd6297dea8b210d2a77b1` 为行为依据，重点参考：

- `src/main/java/gregapi/recipes/handlers/RecipeMapHandlerCrushing.java`
  - 原矿使用目标 crushing/pulver 形态；
  - 产量受 ore multiplier 与 ore-processing multiplier 影响；
  - 加工时间受 tool quality 影响；
  - 确定输出与概率副产物具有稳定顺序。
- `src/main/java/gregtech/loaders/a/Loader_Recipes_Handlers.java`
  - crushed、purified、centrifuged 及 tiny 形态到粉末族的 Shredder 规则；
  - 对应物料单位换算及 16 EU/t 级别语义。
- `src/main/java/gregtech/loaders/c/Loader_OreProcessing.java`
  - 矿石 profile 中有序 `mByProducts`；
  - maceration 监听器的形态转换语义。
- `src/main/java/gregtech/loaders/c/Loader_Recipes_Ores.java`
  - crushed 清洗为 purified；
  - purified 分离为 centrifuged；
  - 水、汞、过硫酸盐、Firestone 等静态特殊路线；
  - 副产物槽位和概率语义。
- `src/main/java/gregapi/data/MT.java`
  - Cu、Au、Sn、Bauxite、Ilmenite、TiO2 等材料的有序 ore/by-product 声明。

现代仓库现状中 `batch-002-ore-processing.json` 仅有 Cu、Au、Fe、Sn 的少量 Crusher 行，不能代表矿石处理链已闭合。D079、D081 和 D086 已分别记录材料目录缺口、加工形态引入与通用动态 handler 延后边界。

## 3. 方案选择

采用方案 A：P12-F02 从当前 `main` 独立开发并直接向 `main` 提交 PR。

- 不在本分支复制或修改 PR #159 的实现；
- 不合并 PR #159；
- 开发完成后，用一次性的远端集成分支把 PR #159 与 P12-F02 组合起来验证真实消费者闭环；
- P12-F02 自身仍须在当前 `main` 基线上通过能够独立完成的单元、生成和构建验证。

这样可保持任务所有权清晰，同时验证 F02 产生的配方能够被 E03 消费，而不提前决定另一位审阅者尚未批准的代码。

## 4. 所有权边界

P12-F02 负责：

- 以 ore/crushed/purified/centrifuged/dust 形态为主输入或主输出的 GT6 自有矿石加工规则；
- 上述规则直接携带的、有顺序的固体或流体副产物；
- 为这些规则所必需的纯 Java profile、确定性展开器、校验器和数据生成接线；
- 少量不能由统一规则准确表达、但旧版依据明确且当前依赖可解析的静态特殊配方；
- 本能力包对应的迁移裁定、parity 和 provenance 文档。

P12-F02 不负责：

- P12-F08 所有配方域共用的通用动态 handler DSL；
- P12-F03 主导的复杂化学、蒸馏、电解、高炉和通用流体处理域；
- Phase 13 跨模组镜像或兼容配方；
- JEI/NEI 的 `ByProductList` 等展示型 fake recipe；
- 世界内炼药锅交互、旧版 Forge 事件监听器或其他平台行为；
- 为了扩大覆盖率而虚构当前目录不存在的材料、流体、物品或加工机器。

边界判断以“主加工能力”而非旧文件位置为准。若某行虽位于 `Loader_Recipes_Ores`，但主语义是复杂化学域，则在 resolution 007 中记录明确的 P12-F03 所有权，不在本任务实现。

## 5. 核心领域模型

在 `core` 增加不可变的矿石加工 profile。它以稳定的 `MaterialId` 为键，表达旧版矿物定义中当前任务真正需要的语义：

- crushing 目标材料与 pulver 目标材料；
- ore amount、ore multiplier、ore-processing multiplier；
- tool quality；
- 按旧版顺序排列的副产物；
- 控制清洗、离心/分选或已确认特殊路线的显式标志。

profile 使用值对象，不依赖 Minecraft/NeoForge 类型。数值必须用仓库现有的精确物料单位表示；不能用浮点近似。缺失、溢出、非整数输出或无法解析的引用一律报错并停止生成，不能静默截断。

profile 数据通过 reviewed、可审计的静态清单引入。清单内容从固定旧版提交逐项提取并带 provenance；运行时不读取或解释旧版 Java 源码。

## 6. 规则展开与静态特殊项

领域展开器接受：

1. 当前 `MaterialCatalog` / `CompleteContentCatalog`；
2. reviewed ore profile；
3. 当前可用的 form、fluid 和 recipe map 集合。

随后按固定阶段生成：

1. 原矿破碎：`ore -> crushed`，若旧版目标明确落到 dust/gem，则遵循 profile 的目标而非强行制造 crushed；
2. 粗矿清洗：`crushed -> purified`，附带旧版有序副产物；
3. 净矿分离：`purified -> centrifuged`，附带旧版允许的前若干副产物；
4. 机械粉碎：`crushed/purified/centrifuged` 及可表示的 tiny 形态转为 dust 族；
5. reviewed 静态特殊项：仅加入旧版条件、现代输入和消费者都可验证的汞洗、过硫酸盐洗、Firestone 等例外。

每条生成配方都必须包含：

- 稳定、可推导且不依赖遍历偶然顺序的 recipe ID；
- 明确 recipe map；
- 精确 item/fluid 输入输出、时长、功率和概率；
- legacy provenance 与生成规则来源；
- 确定的主输出、副产物槽位和排列。

静态特殊项继续使用 reviewed batch 形式，不把任意条件塞进通用规则，也不借此建立 P12-F08 的全局 DSL。

## 7. 数据流与平台接线

数据流如下：

`reviewed profile + modern catalogs -> core validator -> ore rule expander -> ProcessingRecipe rows -> existing NeoForge recipe datagen -> runtime recipe maps`

职责划分：

- `core`：profile、规则展开、精确数量计算、ID/顺序确定性和错误报告；
- `neoforge`：把已经验证的 `ProcessingRecipe` 序列化到现有数据生成格式，并交给现有 recipe map 注册/加载路径；
- PR #159 / P12-E03：共享机器消费者及查询执行能力，不属于本分支代码。

本任务不新建每台机器的重复运行时，也不让 `core` 导入 `net.minecraft.*` 或 `net.neoforged.*`。

## 8. 校验与失败策略

生成器采用 fail-closed：

- profile 引用的材料、形态、流体或 map 不存在：失败并报告具体引用；
- recipe ID 重复，或同一 map/input 形成不可裁定的冲突：失败；
- 必需输出不能用精确整数单位表达：失败；
- 概率越界、输出槽位超限或副产物顺序不确定：失败；
- 旧版表达依赖当前未实现的外部模组项：不生成，并在迁移 ledger 中给出终态理由；
- fake/display-only 行：明确标为非运行时条目，不伪装成可执行配方。

错误应在测试或数据生成阶段暴露，而不是在游戏运行中静默跳过。

## 9. 测试策略

实现严格遵循 red-green-refactor，每一类行为先加入会因缺失能力而失败的测试，再写最小实现。

核心测试至少覆盖：

- Cu、Au、Sn、Bauxite、Ilmenite/TiO2 等旧版字面样本；
- ore multiplier、ore-processing multiplier 与 tool quality 的计算；
- crushed/purified/centrifuged 到 dust 族的物料守恒和精确单位；
- 有序副产物、概率和槽位裁剪；
- 相同输入多次生成得到完全相同的 ID、顺序和内容；
- 缺失引用、重复 ID、歧义 input、非整数数量和越界概率均失败；
- 所有生成行在当前 catalog/form/fluid/map 中可解析；
- resolution 007 的 F02 所属条目全部达到明确终态。

平台与集成验证至少覆盖：

- NeoForge 数据生成能够序列化全部新配方；
- 生成资源校验和 dedicated-server 相关的现有窄测试通过；
- 当前分支在远端 Docker 中分别通过 `test` 与 `build`；
- 一次性集成 PR #159 后，代表性 Crusher、Sluice/Bath、Centrifuge/Separator 和 Shredder 配方能够被对应 E03 消费者查询并完整执行；
- 集成验证不向 PR #159 或 `main` 写回、不创建合并提交，也不作为合并授权。

## 10. 文档与迁移裁定

实现提交同步更新：

- `docs/LEGACY_MAPPING.md`：记录 inspected symbols 及 `KEEP_LOGIC` / `TRANSLATE_MODEL` / `REWRITE_PLATFORM` / `DROP_PENDING` / `INTENTIONAL_CHANGE` 分类；
- `docs/DECISIONS.md`：只在确有新的行为差异时新增决定，不重复已有 D079/D081/D086；
- `docs/PARITY_MATRIX.md` 与 Phase 12 package 状态：只按实证更新，不因 PR 创建就宣称主线完成；
- `migration/resolutions/007-recipe-ore-processing.json` 及对应生成 ledger：每个本任务条目有可复核终态和 provenance。

## 11. 交付与审查

1. 在独立分支完成实现、测试、文档和自审；
2. 在指定远端 Docker 主机完成正式 `test`、`build` 和必要集成验证；
3. 请求独立代码审查并处理阻塞意见；
4. 创建面向 `main` 的 Ready PR；
5. PR 保持 OPEN，不合并，等待其他人审核。

任何 PR、CI 或临时集成验证的成功都不等同于用户验收或合并授权。
