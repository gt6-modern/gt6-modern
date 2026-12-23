# P12-E02 S5 —— 每 tick 预算重置的责任与回归锁定

- 能力包：**P12-E02**；切片：**S5 = 处理 `[review][M7] #289`**
- 分支：`agent/captain/e02-tick-budget-reset`；owner：captain
- 基线：main `95b683a03`；legacy pin：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 来源：issue #289（2026-09-10 审查 M7），mydanyi 2026-09-29 复核：「预算重置由调用方维护的风险**值得测试**，但「当前没有 beginTick」**不成立**；建议 P2 生命周期回归任务」

## 0. 现状（已在 main 实测）

重置入口**存在**，但**只有调用方负责触发**：

- `core/.../energy/EnergyConductor.java:47` `public void beginTick() { packetsThisTick = 0; }`
- `core/.../transport/NativeTransportRuntime.java:72-75`
  ```java
  public void beginTick() {
      usedUnitsThisTick = 0;
      if (energyConductor != null) energyConductor.beginTick();
  }
  ```
- **生产侧唯一调用点**：`neoforge/.../transport/CatalogTransportBlockEntity.java:105` `entity.runtime.beginTick();`
- 其余调用者**全是测试**（`EnergyConductorTest:30`、`BoundedPerTickTransferConservationTest:32/59/102`、`NativeTransportRuntimeTest:39`、`TransportMidTransferSaveReloadTest:87/114`）。

**风险（本片要锁的）**：`usedUnitsThisTick` / `packetsThisTick` 是**每 tick 有界**这一关键不变量的计数器（AGENTS.md「bounded transfer per tick」）。它**不由运行时自重置**，而由宿主 BE 调用 `beginTick()` 维护。若某个宿主（或将来新增的宿主 / 某条早退路径）**漏调**，计数器只增不减 → 上限被静默绕过，且**现有测试抓不到**（它们自己主动调 `beginTick()`）。

> **注意**：复核明确指出原题「当前没有 beginTick」是**错的**——所以本片**不是**去补一个不存在的功能，而是**把「谁负责重置、漏了会怎样」变成可证伪的回归**。

## 1. 交付（最小）

1. **回归锁定（核心）**：新增测试，锁定「宿主 BE 每 tick 都会重置预算」这一契约。二选一，按可行性择优并在 PR 说明理由：
   - **(a) 平台侧（首选，若可行）**：驱动 `CatalogTransportBlockEntity` 的真实 tick 路径（`serverTick`），断言**连续两个 tick 各自都能用满预算**（即第二个 tick 不会被第一个 tick 的用量挤掉）。这是「漏调 beginTick」会直接变红的写法。
   - **(b) core 侧（若 (a) 需要真实 Level 而超出本片门禁）**：在 core 建立「宿主契约」测试——用同一 runtime 连续两轮「重置→传输满预算」，断言第二轮额度与第一轮**相同**；并**必须**在测试注释与本片回报里写明它**不覆盖**「宿主是否真的每 tick 调用」。
2. **责任显式化（文档/注释）**：在 `NativeTransportRuntime.beginTick()` 的 javadoc 写明：**调用方契约**——宿主必须每 tick 调用一次，否则每 tick 上限不成立；并指明当前生产调用点是 `CatalogTransportBlockEntity:105`。
3. **（可选，仅在发现真实缺口时）**：若核查发现某宿主**确实漏调**，那是**缺陷**而非测试缺口 → **停下报告**，不要顺手改生产行为。

## 2. 验收标准

1. 新测试在**移除/短路重置**时**必红**（给红→绿原文；变异方式例如把 `beginTick()` 里的 `usedUnitsThisTick = 0` 注释掉，或让宿主 tick 不调它）。
2. 该不变量与**已有** `BoundedPerTickTransferConservationTest` 的关系写清：后者证明「单 tick 内不超预算」，本片证明「**跨 tick 预算被正确恢复**」——两者互补，不得重复实现。
3. 不得放宽/删除任何既有断言；不改传输行为（这是**加测试 + 补契约注释**）。
4. 若采用 (b)，必须在 PR 与回报中**显式声明未覆盖**「宿主每 tick 调用」这一环。

## 3. 不在本片范围

- `#315` / `#288`（transport 双实现与代码克隆）——那是**结构合并**，与本片的**生命周期契约**不同；
- 传输网络拓扑/预算算法的改动；
- 任何 `beginTick` 之外的重置路径。

## 4. 风险与注意

- **别把「加测试」做成「改生产」**：本片默认只加测试 + 注释。发现真缺口就停下报告。
- (a) 若走平台侧：`runGameTest` 不在本片三门口禁内，且 main 有 **14 条存量红**——若必须用它，只跑自己命名空间，**不要碰存量红**，并在回报里说明该测试的跑法。
- 计数器是 `long`/`int` 语义敏感点：断言要针对**额度恢复**，不要断言与实现耦合的具体中间值。
- 交付形式：**独立 PR，等外部复审（不自行合并）**。