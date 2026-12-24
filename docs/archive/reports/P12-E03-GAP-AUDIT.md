# P12-E03 缺口审计报告 — d5e9d0bd 对照 legacy 语义逐条核对

- 任务：T7 [E03]（captain 修订范围：从零实现 → 对已合并 `d5e9d0bd` 的语义核对与缺口补齐）
- 分支：`agent/agents-steam/p12-e03-gap-audit`（基于 `origin/main` `d4ece674`，包含 `d5e9d0bd`）
- 基线语义清单：`docs/reports/P12-E03-SLICE-DESIGN.md` §1
- 结论：**无需要补代码的运行时缺口**；发现 1 个已记录的语义缺口（点火档），按决策 D132 记录为有意推迟；另有 2 项既有有意差异复核确认已在 D130 背书。无生产代码改动。

## 1. 逐条核对结果

| # | legacy 语义（出处） | d5e9d0bd 实现 | 裁定 |
|---|---|---|---|
| 1 | 配方 map 派生容量/槽位（`MultiTileEntityBasicMachine.getDefaultInventory` L524–531；tank 按 `mInputFluidCount/mOutputFluidCount`，L159–162） | `BasicProcessingConfig.fromCatalog`（map 归一化，含 `steamcracking`→`steam_cracking`）+ 弹性 12+12 槽 / 6+9 tank（`BasicProcessingInventory.SLOT_COUNT`、`BasicProcessingFluidStorage`） | ✅ 一致；弹性槽数为 D130 已记录的有意差异 |
| 2 | 并行两档：pd=false 按 `mInput/mEUt` 限倍数放大产量（L743）；pd=true 按 `mInputMax*600` 功-时包络拉长时长（L628、L768） | `BasicProcessingPlanner.constrainBatch`：pd=false 用 `recommendedInputUnits/rate` 封顶、rate 乘 batch；pd=true 用 `maximumInputUnits*600` 包络、时长乘 batch（L92–104）；效率只作用于时长（`applyEfficiency`，对应 legacy L771 只除进 `mMaxProgress`） | ✅ 一致；catalog 中 Smelter/Drying/BurnMixer 等行 `parallelDuration=T` 已随 TSV 数据保留 |
| 3 | 堵塞输出缓冲保留：完成 tick 输出放不下→产物留在缓冲、进度钉住、能量清零（L837–841）；`mNeedsEmptyOutput`/mode bit0 要求全空（L633） | `BasicProcessingRuntime.tick`：`OUTPUT_BLOCKED` 保留 pending 输出、`outputsFit` 恢复后一次性完成（L57–61）；`BasicProcessingMachineRuntime.tryStart` 在 `needsEmptyOutput` 时不启动（L269–272）；runtime 测试 `crusherCatalogRuntimeUsesParallelDurationKuAndRetriesBlockedOutput` | ✅ 一致 |
| 4 | 能源窗口 `mInputMin=input/2`、`mInputMax=input*2`（L126）与超限爆机（L493–495） | `BasicProcessingConfig`（min=rec/2、max=rec×2）+ `PacketEnergyBuffer`（minimum/recommended/maximum + overcharge 标志）；CU/QU/TU size-irrelevant、LU/MU/QU exploding 特质在 `supplementalPacketFamilies`（runtime 测试 `supplementalPacketFamiliesKeepPinnedTdTraits`） | ✅ 一致；「按精确 rate 消费」替代「每 tick 满额扣电 + cheap overclocking」为 D130 已记录的有意差异 |
| 5 | 点火档：`NBT_NEEDS_IGNITION` 行（如 BurnMixer 20521–20524，`Loader_MultiTileEntities` L1595–1598）未点燃不 apply 配方（`MultiTileEntityBasicMachine` L724/L737；igniter 工具 L373–379） | **未建模**：`MachineCatalogEntry` 无点火字段，runtime/config/core 无 ignition 概念，DECISIONS 亦无记录 | ⚠️ 缺口 → 记录为 D132 有意推迟（见 §2） |
| 6 | 破坏/持久化：打掉机器 trash input/output tank 与产物缓冲（`breakBlock` L600–607）；产物缓冲持久化（L243–247）；tick 失败清零防复制（L434–440） | schema-2 嵌套持久化（inventory/fluids/processing/selector）+ schema-1 迁移（`BasicProcessingMachineRuntime.save/load`、`BasicProcessingSnapshotNbt`）；原子事务消费/插入保证零复制零丢失（`consumeInputsExact` preflight + exact commit） | ✅ 一致且优于 legacy（现代无设计内丢失；machine 方块掉落物为 E01 注册期占位，非本包缺口） |
| 7 | 其他：mode 螺丝刀位（仅空输出生产/仅空槽输入，L358–364）与完整 side mask/自动 IO 面 | 未建模；D130 已把 DOWN 输出端点/无完整 GUI 记为推迟至 P12-E02/E10 | ✅ 已有决策背书 |

## 2. 缺口裁定：点火档（D132）

- 现状差异仅在 catalog 行 `20521–20524`（BurnMixer）等点火行：legacy 需 igniter 点燃后才开始（且 active 后持续）；现代直接开工。
- **当前游戏面影响为零**：P12-E03 未添加任何配方（D130），BurnMixer map 无已加载配方，机器保持 idle；`RCP` 管线也未生成 BurnMixer 配方。
- 完整复刻需要 T127E catalog 生成器新增字段 + 玩家 igniter 工具交互（E04 范围）+ 点火状态进 GUI/持久化退出门（E10 范围）。按能力包边界，推迟并记录优于在本包内打洞。已新增 `docs/DECISIONS.md` **D132**。
- 若未来向 BurnMixer map 引入配方（F 域任务），必须先落实 D132 或实现点火门。

## 3. PHASE12 计划勘误

`docs/PLANS/PHASE12-capability-packages.md` 第 54 行 P12-E03 的 `PARTIAL`（"Crusher 纵切片已在 main"）为 PR #159 合并前的旧文案，与 CLAIMS.md/DECISIONS/PARITY_MATRIX 矛盾。本次改为 `COMPLETE_ON_MAIN` 并更新证据行（纯文档改动，随本分支一并提交）。

## 4. 验证

- 本分支无生产代码改动；为证明审计基线自洽，在本地运行 core+neoforge basic-processing focused 测试（结果见任务 output/PR 描述）。
- `git merge-base --is-ancestor d5e9d0bd origin/main` 为真（被审实现确在 main）。

## 5. 主要参考

- `docs/reports/P12-E03-SLICE-DESIGN.md` §1（legacy 行号出处）
- `core/.../machine/BasicProcessing{Config,Planner,Runtime,Snapshot}.java`
- `neoforge/.../machine/BasicProcessing{MachineRuntime,Inventory,FluidStorage,SnapshotNbt}.java`
- `docs/DECISIONS.md` D130、新增 D132
