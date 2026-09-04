# P12-E03 basic_processing 共享运行时实现计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:executing-plans 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法跟踪；最终独立审查使用 requesting-code-review。

**目标：** 让全部 `basic_processing` 目录机器通过一个共享运行时真实消费已加载配方，并保留并行、堵塞输出、能源约束与保存恢复。

**架构：** core 负责目录配置、事务计划和运行状态；NeoForge 负责 12+12 物品槽、6+9 流体 tank、packet energy 与 BlockEntity/capability/NBT 适配。现有专用 Crusher 不改，配方内容和完整 GUI/侧面退出门不在本计划内。

**技术栈：** Java 21、JUnit 5、NeoForge 21.1、Gradle、Minecraft/NeoForge capabilities 与 NBT。

---

## 文件结构

- 创建 `core/src/main/java/org/gt6modern/core/machine/BasicProcessingConfig.java`：目录字段归一化和能量/并行约束。
- 创建 `core/src/main/java/org/gt6modern/core/machine/BasicProcessingPlan.java`：一次已固化批次的 consumed/pending 数据。
- 创建 `core/src/main/java/org/gt6modern/core/machine/BasicProcessingPlanner.java`：最大批次、最坏输出和逐单位 chance roll。
- 创建 `core/src/main/java/org/gt6modern/core/machine/BasicProcessingSnapshot.java`：可保存运行状态。
- 创建 `core/src/main/java/org/gt6modern/core/machine/BasicProcessingRuntime.java`、`BasicProcessingTickResult.java`：暂停、推进、堵塞和一次性完成。
- 创建对应 core 测试 `BasicProcessingConfigTest.java`、`BasicProcessingPlannerTest.java`、`BasicProcessingRuntimeTest.java`。
- 创建 `neoforge/.../machine/BasicProcessingInventory.java`：真实物品端点与原子事务。
- 创建 `neoforge/.../machine/BasicProcessingFluidStorage.java`：真实流体端点与原子事务。
- 创建 `neoforge/.../machine/BasicProcessingMachineRuntime.java`：平台编排。
- 创建 `neoforge/.../machine/BasicProcessingSnapshotNbt.java`：core 快照 NBT。
- 创建对应 NeoForge 测试 `BasicProcessingInventoryTest.java`、`BasicProcessingFluidStorageTest.java`、`BasicProcessingMachineRuntimeTest.java`。
- 修改 `MachineBlockEntity.java`、`Gt6MachineCapabilities.java` 与 `MachineBlockEntityTest.java`：接入 shared runtime、capabilities、schema 2 与 schema 1 迁移。
- 修改 `docs/DECISIONS.md`、`docs/LEGACY_MAPPING.md`、`docs/PARITY_MATRIX.md`、`docs/topics/ARCHITECTURE.md`：记录依据、差异、覆盖与剩余边界。

### 任务 1：目录配置与批次计划器

- [x] **步骤 1：编写失败测试**

在 `BasicProcessingConfigTest` 用 legacy ID 20021/22004 的真实目录行断言 map ID、KU/TU、32→16/32/64、parallel 4/1 和 parallel-duration；在 `BasicProcessingPlannerTest` 构造多 item/fluid recipe，断言资源限制、普通并行功率、并行时长、600 tick cap 和逐单位 chance 字面量结果。

- [x] **步骤 2：运行测试验证失败**

运行：`./gradlew --no-daemon --console=plain :core:test --tests '*BasicProcessingConfigTest' --tests '*BasicProcessingPlannerTest'`

预期：编译失败，缺少 `BasicProcessingConfig` / `BasicProcessingPlanner`。

- [x] **步骤 3：最小实现**

实现不可变配置、checked arithmetic、最大批次和计划输出。chance roller 必须拒绝 `<0` 或 `>=10000`：

```java
for (long unit = 0; unit < output.itemCount() * batchCount; unit++) {
    if (roll.applyAsInt(10000) < recipe.outputChanceBasisPoints(index)) hits++;
}
```

- [x] **步骤 4：重跑 focused tests 验证通过**

运行任务 1 focused 命令，预期全部 PASS。

- [x] **步骤 5：提交并立即推送**

提交信息：`feat(P12-E03): model basic processing batches`

### 任务 2：可保存的处理生命周期

- [x] **步骤 1：编写失败测试**

`BasicProcessingRuntimeTest` 断言普通运行能量不足不前进、最终 tick 输出不合适进入 `OUTPUT_BLOCKED`、恢复容量后物品与流体仅完成一次，以及 snapshot restore 不重新消费输入。

- [x] **步骤 2：运行测试验证失败**

运行：`./gradlew --no-daemon --console=plain :core:test --tests '*BasicProcessingRuntimeTest'`

预期：编译失败，缺少 runtime/snapshot/result。

- [x] **步骤 3：最小实现**

实现 `IDLE → PROCESSING → OUTPUT_BLOCKED/IDLE`，零功率运行由调用方传入可推进状态，active snapshot 固化全部输出和批次。

- [x] **步骤 4：重跑 focused tests 验证通过**

运行任务 2 focused 命令，预期全部 PASS。

- [x] **步骤 5：提交并立即推送**

提交信息：`feat(P12-E03): add shared processing lifecycle`

### 任务 3：真实物品与流体事务

- [x] **步骤 1：编写失败测试**

`BasicProcessingInventoryTest` 用两个输入槽和预置输出验证跨槽精确消费、template 不消费、输出分堆、容量失败零变更、外部视图不能抽输入/塞输出。`BasicProcessingFluidStorageTest` 用两个输入 tank 验证聚合消费、多输出填充、堵塞零变更、fill-only/drain-only 和 NBT round trip。

- [x] **步骤 2：运行测试验证失败**

运行：`./gradlew --no-daemon --console=plain :neoforge:test --tests '*BasicProcessingInventoryTest' --tests '*BasicProcessingFluidStorageTest'`

预期：编译失败，缺少两个 storage 类。

- [x] **步骤 3：最小实现**

实现 12+12 槽和 6+9 tank；所有 commit 方法先完整 simulate，再改变真实状态；ItemStack 大输出按 max stack size 切分。

- [x] **步骤 4：重跑 focused tests 验证通过**

运行任务 3 focused 命令，预期全部 PASS。

- [x] **步骤 5：提交并立即推送**

提交信息：`feat(P12-E03): add basic processing storage transactions`

### 任务 4：BlockEntity、capability 与保存接线

- [x] **步骤 1：编写失败测试**

`BasicProcessingMachineRuntimeTest` 证明一个 Crusher catalog entry 选择正确 map、按 parallel-duration 开 4 批、逐 tick 消耗 KU、输出堵塞后完成；零功率 Autoclave fixture 消耗两个 item+steam 并产生持久化 fluid/chance output。扩展 `MachineBlockEntityTest` 断言所有 basic rows 构造 shared runtime、item/fluid/native capability 非空、schema 2 往返和 schema 1 能量迁移。

- [x] **步骤 2：运行测试验证失败**

运行：`./gradlew --no-daemon --console=plain :neoforge:test --tests '*BasicProcessingMachineRuntimeTest' --tests '*MachineBlockEntityTest'`

预期：缺少平台 runtime 或 basic capabilities/schema 断言失败。

- [x] **步骤 3：最小实现**

实现 `BasicProcessingMachineRuntime`；`MachineBlockEntity.tickServer` 在 basic family 委托它并跳过发电占位逻辑；注册 family BlockEntityType 的三种 capability；外层 schema 2 读取 schema 1，nested basic 状态使用 schema 1。

- [x] **步骤 4：重跑全部 P12-E03 focused tests**

运行：`./gradlew --no-daemon --console=plain :core:test --tests '*BasicProcessing*' :neoforge:test --tests '*BasicProcessing*' --tests '*MachineBlockEntityTest'`

预期：全部 PASS。

- [x] **步骤 5：提交并立即推送**

提交信息：`feat(P12-E03): wire catalog processing consumers`

### 任务 5：文档、完整验证与审查

- [x] **步骤 1：更新行为文档**

添加一个新 Decision，更新 legacy mapping、parity matrix 与 architecture；明确 fixed global slot/tank envelope、exact-rate modern energy、未扩充配方内容、GUI/侧面与最终多人门仍待 E02/E10。

- [x] **步骤 2：运行格式与差异检查**

运行：`git diff --check`；检查只修改计划列出的文件，没有生成物漂移。

- [x] **步骤 3：远端 Docker 完整验证**

分别运行：

```text
./gradlew --no-daemon --console=plain test
./gradlew --no-daemon --console=plain build
```

预期：两条命令分别 `BUILD SUCCESSFUL`。

- [x] **步骤 4：提交并立即推送**

提交信息：`docs(P12-E03): document shared processing runtime`

- [x] **步骤 5：独立审查并处理发现**

向独立 reviewer 提供 capability package、设计、base SHA、head SHA、测试证据和 diff。Critical/Important 发现必须修复并重新验证；最终记录结论。

首轮审查发现 1 Critical、2 Important 和 1 Warning；候选提交逐项修复后，第二轮独立复审结论为 0 Critical / 0 Important / 0 Minor / 1 Warning。剩余 Warning 是完整玩家侧 recipe selector 入口按冻结范围延至 P12-E10，不阻塞 Ready PR，且 PR 不得宣称 selector 2 的 molten Bronze 已可由玩家直接选择运行。

- [x] **步骤 6：创建 Ready PR 后停止**

PR 目标 `main`，正文包含范围、旧版依据、验证、审查、已知剩余边界与回滚提交。不要 merge；等待其他审核者。

已创建 Ready PR #159；状态保持 OPEN，未合并，等待其他审核者。
