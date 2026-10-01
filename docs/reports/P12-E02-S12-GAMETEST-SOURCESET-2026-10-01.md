# P12-E02 S12 —— 把混居在 `main` 源集里的 GameTest 收拢到统一包路径

- 能力包：**P12-E02**；切片：**S12 = 处理 `[review][M13] #295`**
- 分支：`agent/captain/e02-gametest-sourceset`；owner：captain
- 基线：main `2ebfe6e9f`；legacy pin：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 来源：issue #295（审查 M13），mydanyi 2026-09-29 复核：
  > 「GameTest 与产品源码混在 main 的现状成立，建议 **P2 构建/测试整理**；**优先级低于 #325 的真实失败与运行崩溃**。当前源码计数为 **456 处 `@GameTest` 注解、206 个 `@GameTestHolder` 文件，其中 22 个 holder 文件不在 gametest 包路径**。原 Issue 的 181/585 不是当前基线，**也不能把静态注解数量当作实际执行数**。」

## 0. 现状（已在 main 实测）

- `@GameTestHolder` 文件共 **206** 个：**184** 在 `org.gt6modern.neoforge.gametest` 包路径下，**22** 散落在别处（**与复核数字一致**）：`machine/` 6 个、`recipe/` 2 个、`worldgen/` 14 个。
- 全部 206 个（含这 22 个）都在 **`neoforge/src/main/java`** 源集内 —— 即**测试代码与产品源码同源集**。

**关键实测（决定本片是否为机械搬迁）**：
| 检查 | 结果 | 含义 |
|---|---|---|
| 这 22 个类的 `@GameTestHolder` 值 | 全为 **`"gt6modern"`**（**命名空间字符串**） | 与**包路径无关** |
| 其模板引用方式 | `@PrefixGameTestTemplate(false)` + **显式 `template = "…"` 名**（如 `transportconnectiongametests.itempipeconnectstoexistingneighbouronplace`） | 模板按**命名空间+显式名**解析，与类所在包无关 |
| `data/gt6modern/structure/*.nbt` | 仅 **1** 个模板 | 同上 |
| `neoforge/build.gradle` 的 `gameTest { }` | 有 `gameDirectory`/`jvmArgument`；**无任何包路径过滤**；`sourceSet sourceSets.main` | 搬迁**不触**构建过滤 |

⇒ **搬迁本身是机械的**（改 `package` 行 + 修正 import/消费点）；**风险不在路径，而在「搬迁后测试是否仍被发现并执行」**。

## 1. 交付

1. **搬迁这 22 个类**到 `org.gt6modern.neoforge.gametest`（若其中某类引用了同包的其他类，按需加 import）。
   - 建议**按子域分批**（`gametest.machine` / `gametest.recipe` / `gametest.worldgen`）或**统一进 `gametest`**——**由你择一并说明理由**；若分批，注意 `@GameTestHolder("gt6modern")` 与模板名**都不随包变化**，因此两种都可行。
2. **修正所有消费点**：任何 `import org.gt6modern.neoforge.machine.XxxGameTests` 之类的引用（生产与测试两侧）都要跟着改。
3. **验证「仍被发现且被执行」**（本片的真验收，见 §2）。
4. **不得**顺手改任何测试内容（断言、模板名、timeout、命名空间）——本片只搬位置。

## 2. 验收标准

1. **搬迁后全树扫描**：`@GameTestHolder` 文件 **= 206**，且**落在 `neoforge/gametest/` 包路径下的 = 206**（22 → 0 个例外）；给出前后计数对照。
2. **执行验证（关键）**：用**命名空间过滤**跑一次 `:neoforge:runGameTest`（`JAVA_TOOL_OPTIONS=-Dneoforge.enabledGameTestNamespaces=gt6modern`），证明**类数/用例数不减少**。
   - ⚠️ **基线陷阱**：main 上 `:neoforge:runGameTest` 有**存量 required 失败**（本会话实测 13–14 条，见 issue #325）。因此判据**不是「全绿」**，而是 **「搬迁前后失败集合与用例总数一致」**——即**不得新增失败、不得减少用例**。
   - 若某命名空间跑不动或耗时过长，可用**更小的命名空间子集**做对照（例如只跑搬迁涉及的那几个命名空间），但必须**前后同样口径**。
3. **编译与既有门禁**：`:core:test --rerun`、`:neoforge:test --rerun`、`build -x test` 全绿。
4. **零内容变更**：`git diff` 中**除** `package` 行、import 行、文件路径外**无其他改动**（给出 `git diff -M --stat` 与「仅 package/import」的核验方式）。
5. 不得放宽/删除任何断言。

## 3. 不在本片范围

- **`#325`**（GameTest 真实失败 + NPE + CI 门禁）——**不同问题且优先级更高**，本片**不动**任何存量失败、**不碰** `docs/reports/data/P12-GAMETEST-KNOWN-RED-BASELINE.tsv` 的语义（若基线记录了**类名/包名**，搬迁会使其失配 → **停下报告**，见 §4）；
- 把 GameTest 移出 `main` 源集（那是**构建结构**变更，需 owner 决策：会影响 `runGameTest`、datagen 与产物）；
- `#294`（已 S11/D161）、`#293`/`#292`/`#299`。

## 4. 风险与注意

- **最重要**：issue #325 的 known-red 基线文件里若以**类名或包路径**记录红项，搬迁会**改变这些标识**（GameTest 名通常由方法名/模板名决定，但**必须核实**）。**若发现基线会失配 → 停下报告**，不要自行改基线（那是 #325 的交付物）。
- **第二**：`@GameTest` 的**测试名**由 `@GameTestHolder` 命名空间 + **方法名**（及 `@PrefixGameTestTemplate` 设置）决定 —— 搬迁**不应**改名；若改名，等于让 #325 的基线与既有证据全部失配。
- **第三**：`main` 源集里的 GameTest 会被打进**生产产物**（jar）—— 本片**不改变**这一点（移出源集是另一件事，属 owner 决策）。
- 交付形式：**独立 PR，等外部复审（不自行合并）**。