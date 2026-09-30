# P12-E02 S8 —— transport 两条 lane 的合一评估与（有条件）收敛

- 能力包：**P12-E02**；切片：**S8 = 处理 `[review][M6] #288` + `[review][M2? H2] #315`**（复核建议**两者一起规划**）
- 分支：`agent/captain/e02-transport-lanes`；owner：captain
- 基线：main `92ea61ffa`；legacy pin：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 来源：issue #288（审查 M6）、#315（审查，最大代码克隆对 ≈144 行）；mydanyi 2026-09-29 复核：
  - #288：「两套路径**当前确实都在主线**；建议与 #315 **一起规划**，避免重复开两个大规模重构任务」
  - #315：「重复结构存在，可与 #288 合并规划，但『**直接落到 `CatalogTransportBlock`**』**不是已经证明安全的替换方案**」

## 0. 现状（已在 main 实测）

三个**并列**的 `BaseEntityBlock` 子类，**无共同基类**：

| 类 | 行数 | 形态 |
|---|---|---|
| `CatalogTransportBlock` | 141 | **通用**：构造接受 `TransportCatalogEntry definition`，行为由 definition 驱动 |
| `BrassItemPipeBlock` | 248 | **具名 lane**：物品管道，硬编码 |
| `BronzeFluidPipeBlock` | 213 | **具名 lane**：流体管道，硬编码 |

**方法面高度同构**（三者都实现）：`codec` / `getRenderShape` / `newBlockEntity` / `createBlockStateDefinition` / `getShape` / `getOcclusionShape` / `useItemOn` / `useWithoutItem` / `isSignalSource`+`getSignal`+`getDirectSignal` / `onPlace` / `neighborChanged` / `allowsConnection`。

**差异点（已观察，须在第一步精确化）**：
- `BrassItemPipeBlock` 独有：`useSideAttachment()`、`blockEntityAt(BlockPos)`、`isClientSide()`、`isItemPipe(BlockEntity)`；
- `BronzeFluidPipeBlock` 独有：自身的 `createBlockStateDefinition`（catalog 版经 definition 委派）；
- 两者的 `getShape`/`allowsConnection`/`neighborChanged` 体需要逐行比对确认是否等价；
- BE 侧同样三套：`BrassItemPipeBlockEntity` / `BronzeFluidPipeBlockEntity` / `CatalogTransportBlockEntity`。

## 1. 交付顺序（**先度量、后决策、最后才动手**，顺序不可颠倒）

### 第一步：量化真实 delta（**必须先做，且可能得出「不合」的结论**）
产出三份对照，附行号与代码片段：
1. **方法级对照矩阵**：12 个共用方法逐个标注「三边等价 / 仅参数化差异 / 语义不同」，**等价必须给证据**（diff 或断言），不得凭方法名相同就判等价；
2. **行为差异清单**：具名 lane 独有的行为（如 `Brass` 的 4 个独有方法）在 catalog lane 里**由什么承担**——若**无人承担**，那是**真实行为差**，合一即回归；
3. **BE 与注册面**：三套 BE 的差异；`Gt6Blocks:233/245/900` 三处注册是否可统一（含 blockstate/model/lang 影响面）。

**判据**：只有当「12 个方法全部等价或可参数化」且「独有行为能找到归属」时，合一才是安全候选。**否则本片结论 = 「不合一，记录边界」**——这不是失败，是正确结论（复核已预先警告该替换「不是已证明安全的方案」）。

### 第二步：若第一步判断安全，做最小收敛
- 收敛方向**优先**「具名 lane 变为 catalog lane 的薄适配/注册入口」，**而不是**把行为塞进 `CatalogTransportBlock` 让它变成上帝类；
- **硬约束**：`Gt6Blocks` 的**注册 id/方块外形/blockstate 变体/模型/lang 键**必须**逐项不变**（这些是已验收面）；
- 若 `CatalogTransportBlock` 需要新增构造参数或 hook，**必须默认保持现行为**（catalog 路径零行为变更）。

### 第三步：文档
拟一段「transport 两条 lane 与 catalog lane 的权威边界」文字（**决策编号由我给**），含：谁拥有什么、具名 lane 为何存在/是否保留、以及**若不合一，明确记录「有意并存」的理由**。

## 2. 验收标准

1. **第一步的对照矩阵与差异清单**：逐方法给证据；**「等价」必须有 diff 或测试支撑**。
2. 若收敛：**行为等价证据**——既有 transport 测试全绿（`CatalogTransportBlockEntityTest`、`BrassItemPipeBlockEntityTest`、`BronzeFluidPipeBlockEntityTest`、`TransportLevelGraphTest`、`TransportChunkLifecycleNetworkTest`、`BoundedPerTickTransferConservationTest`、**`CatalogTransportTickBudgetResetTest`（S5 刚锁的 tick 预算契约）**），且**注册 id / blockstate 变体数 / lang 键逐项不变**（给出前后计数与键集比较）。
3. 若不合一：产出**可复核的边界文档 + 差异清单**，且**不留下半成品**（不引入「为将来合并预留」的空壳抽象）。
4. 不得放宽/删除任何既有断言。
5. **不得**在未证明等价的前提下替换具名 lane。

## 3. 不在本片范围

- `#316`（已由 S6/D157）、`#283`（已由 S7/D158）、`#296`；
- **传输行为/预算算法**改动（S5 刚把每 tick 预算契约锁住，本片不得动它）；
- 传输网络拓扑与图算法。

## 4. 风险与注意

- **这是本轮最大且最危险的一片**：三个类都在**已验收的传输面**上（`PARITY_MATRIX` 的 fluid transport 标 `TESTED`），合一若出错会**静默改变玩家可见行为**（连接规则、红石、形状、存档）。
- 复核的警告是本片的方法论基线：**「重复存在」不等于「合一是安全的」**。第一步很可能得出「部分等价、部分不等价」——那就只收敛等价的部分，或**整体不合**。
- `Gt6Blocks:900` 的 catalog 注册是**表驱动**的（`registerCatalogTransportBlocks()`），具名 lane 是**常量注册**；两者 id 来源不同，改注册路径风险高于改实现。
- 交付形式：**独立 PR，等外部复审（不自行合并）**。