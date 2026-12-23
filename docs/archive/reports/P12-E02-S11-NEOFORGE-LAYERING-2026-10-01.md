# P12-E02 S11 —— `neoforge` main 源集中的平台无关类：按**角色**分类与（有条件）下沉

- 能力包：**P12-E02**；切片：**S11 = 处理 `[review][M12] #294`**
- 分支：`agent/captain/e02-neoforge-layering`；owner：captain
- 基线：main `34717961e`；legacy pin：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 来源：issue #294（审查 M12），mydanyi 2026-09-29 复核：
  > **「仅凭『不 import Minecraft』不能确定类放错层」**，建议 P3 分层整理，**不按数量整体搬迁**。`MultiblockMachineStructures` 的纯结构规则与平台无关，**确有下沉 core 的候选价值**；但 `SteamEngineVisualBands` 即使主要计算颜色/区间，**仍可能属于客户端表现规则**。

## 0. 现状（已在 main 实测）

`neoforge/src/main/java` 共 **645** 个 java 文件，其中**不 import `net.minecraft` / `net.neoforged`** 的有 **43** 个。

**抽查已证明复核的警告成立**（这 44 个里既有真候选、也有按角色属平台层的）：
| 类 | 直接 import | 角色判定 |
|---|---|---|
| `machine/MultiblockMachineStructures` | 仅 `core.machine` / `core.multiblock` / `java.util`；硬编码 legacy 结构规则（`COKE_OVEN_LEGACY_ID = 17000` 等） | **平台无关** ⇒ 真候选 |
| `attachment/Gt6Attachments` | 仅 `core.attachment.*` | **平台**：它是 `DeferredRegister` 侧的注册表持有者（角色属平台，非因 import） |
| `data/StarterTranslations` | `neoforge.registration.*`、`neoforge.data.generated.*` | **平台**：datagen/注册计划 |
| `energy/Gt6EnergyHandler` | 仅 `core.energy.*` | **平台边界**：capability seam（接口本身是平台契约） |

⇒ **不能按「无 MC import」批量搬迁**。

> **口径注（实施时更正）**：切片初稿写 44，**实为 43**。lead 初测之所以多算 1，是因为用了**行首锚定**的正则 `^\s*import\s+net\.minecraft`，而 `machine/ThermosBlock.java` 把 **19 条 `net.minecraft` import 挤在同一行**，于是被误判为「无 MC 依赖」。改用「整文件任意位置出现 `net.minecraft`/`net.neoforged`」复算 = 40（不含字样），与 43 的分母自洽。**教训同 S4：核验口径本身也会带盲区，必须用独立口径复算。**

## 1. 交付顺序（**先分类、后决策、最后才动手**）

### 第一步：按**角色**分类全部 44 个（必须先做，且可能得出「不明显下沉」的结论）
逐类标注：**(1) 直接 import**；**(2) 角色**（平台注册/能力 seam/数据生成/客户端表现/纯规则/工具…）；**(3) 是否与平台解耦**（即：把它移到 core 是否需要改它的语义或依赖）；**(4) 判定**（可下沉 / 留在 neoforge + **理由**）。
**判据**：只有当「直接 import 与传递依赖**均为 core 可达**」**且**「角色本身与平台无关」时，才是可下沉候选。**只满足前者不构成理由**（`Gt6Attachments`/`Gt6EnergyHandler` 就是反例）。

### 第二步：仅对**被证明可下沉**的类做移动
- 移动后**必须**由现有构建期守卫/测试保证不回退；`core/build.gradle` 已有 `VerifyCoreArchitectureTask`（S6/D157 扩展过）——**为「neoforge 侧的 core 可达类」加一条可机读约束**时要谨慎：**不要**做「凡无 MC import 就必须在 core」这种过强规则（它会把平台角色类误判为违规）。
- **硬约束**：行为零变更；**不得**改变任何注册 id/键/生成物（本片是**分层**，不是重构语义）。
- 若某类移动会牵动**注册顺序/静态初始化**（如 `DeferredRegister` 持有者），**停下报告**，不要移。

### 第三步：文档
拟一段「`neoforge` 侧哪些类按角色属平台层、哪些判为可下沉」的边界文字（**编号由我给**）。

## 2. 验收标准

1. **第一步分类清单**覆盖全部 44 个，逐个给「import / 角色 / 判定 / 理由」。
2. 若移动：`core` 与 `neoforge` 编译通过；`:core:test`、`:neoforge:test`、`build -x test` 全绿；**生成物零 diff**（若涉 datagen，`runData` 幂等）。
3. **不得**引入「凡无 MC import 即在 core」的过强守卫；若加守卫，必须**显式列出**允许留在 neoforge 的平台角色。
4. 不得放宽/删除任何既有断言。
5. **若分类后判定「没有值得移动的类」（即 44 个按角色都合理地留在 neoforge）→ 结论即「不明显下沉」**，只交分类文档 + 边界文字。**这是合法结论**（复核本身就把本项列为 P3）。

## 3. 不在本片范围

- `#295`（gametest 混居 main 源集）——**不同主题**（源集划分 vs 分层），另开片；
- `#293`（Gt6Blocks 目录过滤重复）、`#292`（迁移枚举重复）、`#299`（裸位置参数）；
- **跨模块搬迁 `tools/*`**；
- 任何**行为/注册/生成物**变更。

## 4. 风险与注意

- **最大风险**：按「无 MC import」批量搬迁 ⇒ 把平台角色类（注册表、能力 seam、datagen）错误地下沉，破坏 `core` 的纯粹性或引入隐式平台依赖。复核的警告与上面的抽查就是为此。
- **第二风险**：`core` 不得依赖 `neoforge`/`tools`（架构边界）；移动前必须确认**传递依赖**也在 core 侧可达。
- 静态初始化/注册顺序敏感类（`DeferredRegister`、`Registry` 持有者）**不移动**。
- 交付形式：**独立 PR，等外部复审（不自行合并）**。