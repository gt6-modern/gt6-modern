# P12-E02 S7 —— 双目录体系的方向性交叉校验

- 能力包：**P12-E02**；切片：**S7 = 处理 `[review][M1] #283`**
- 分支：`agent/captain/e02-catalog-crosscheck`；owner：captain
- 基线：main `a5c26fa6d`；legacy pin：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 来源：issue #283（2026-09-10 审查 M1），mydanyi 2026-09-29 复核：「双目录需要明确的映射与交叉校验，**但不能要求两份数据全量相等**；建议 P2，先以 #312 的实际转换缺口为切入口」

## 0. 现状（已在 main 实测）

两个目录职责不同、规模不同，**并非同一事实源**：

| 目录 | 位置 | 资源 | 规模 | 职责 |
|---|---|---|---|---|
| `MaterialCatalog` | `core/.../material/` | `material-catalog.tsv` | **1,498 行**（含表头） | 材料**身份**元数据：`entries()`、`get(MaterialId)`、`resolveLegacySymbol(symbol)`、factory profiles |
| `CompleteContentCatalog` | `core/.../content/` | `form-item-block-catalog.tsv` | **3,334 行** | **形态/变体**目录：`forms()`、`variants()`、`formPaths(materialId)`、`supports(materialId, formPath)` |

第三处相关集合：`StarterMaterials.createRegistry()`（**60 处调用点**）产出的运行时**起步**材料集（当前 **258** 条，被 `StarterMaterialsTest:70` 用 `assertEquals(258, registry.size())` 与精确并集钉住）。

**关键事实**：`core/material/` 包**从不引用** `CompleteContentCatalog`（已 `grep` 确认无 import）—— 即三套数据之间**目前没有任何交叉校验**；某个材料「注册了但没有形态」或「有 legacy 符号但解析不到」都不会被任何东西发现。

> **复核的口径必须尊重**：`MaterialCatalog` 是运行时起步子集、`CompleteContentCatalog` 是完整目录 → **不得**断言两者全量相等。本片只做**方向性**不变量。

## 1. 交付：先验证、再固化（顺序不可颠倒）

**第一步（必须先做）**：对下列每条候选不变量，**在真实数据上跑一次判定**，把「成立 / 不成立 / 附带例外清单」写进 PR 与回报。**不得先写断言再让它通过。**

候选不变量（方向性，逐条独立）：
1. **`registry ⊆ catalog`**：`createRegistry()` 的每个材料 id 都能在 `MaterialCatalog.loadDefault().get(id)` 解析到（起步集是完整目录的子集）——**这是最可能有价值的一条**。
2. **legacy 符号往返**：对 `MaterialCatalog` 中**声明了** legacy 符号的条目，`resolveLegacySymbol(symbol).id()` 回到该条目自身（自洽性，不跨目录）。
3. **形态归属自洽**：`CompleteContentCatalog.supports(m, form)` 为真时，`m` 必须出现在该目录自身的 `variants()` 里（目录内部一致性）。
4. **（可选）形态存在性**：`registry` 中的材料若**声明**了某形态（如 tags），`CompleteContentCatalog.supports(...)` 应能确认——**此条最可能与「起步子集」语义冲突，若数据不支持就如实报告并放弃，不要强行断言**。

**第二步**：把**第一步中被证明成立**的不变量写成**可证伪的测试**（core 侧，读真实资源），并对每条给出「改动前必红」的证伪方式（例如临时从 registry 里去掉一个材料、或改坏一条 catalog 行 → 断言必须失败）。

**第三步**：`docs/DECISIONS.md` **或** `docs/LEGACY_MAPPING.md` 记录「三套材料数据的关系与各自权威边界」（**由我在收到你的第一步结论后给决策编号**；你先把拟记录的内容写进 commit message 与回报，不要自行占用编号）。

## 2. 验收标准

1. **第一步的判定结果**：逐条给出「成立 / 不成立（附反例 id 与数量）」——**不成立的要如实报告，不得通过放宽断言来「让它成立」**。
2. 被固化的不变量有**可证伪证据**（改动前必红），且失败消息**指出具体的材料 id / 形态**（可定位，不是「集合不相等」）。
3. 既有测试全绿；**不得放宽/删除任何断言**（尤其 `StarterMaterialsTest` 的 258 与精确并集）。
4. 若某条不变量**今天不成立**（例如 registry 里有材料不在 catalog 中）→ 那是**真实缺口**：**停下报告**，不要在同一个 PR 里顺手补数据（补数据属内容变更，需 owner 决定）。

## 3. 不在本片范围

- **`#312`**（form 词汇方言 `small_dust`/`dust_small`）——复核建议「以它为切入口」指的是**判定口径**，不代表把 #312 的修复并进来；#312 的修复在 mydanyi 的 **#335**（未合并）。本片**不得**依赖 #335 的内容，也**不得**重复它的修复。
- `#316`（已由 S6/D157 处理）、`#296`（recipe↔machine）、`#315`/`#288`（transport 双实现）。
- 任何**数据内容**改动（增删材料/形态）。

## 4. 风险与注意

- **最大风险：把「方向性」写成「相等」**。复核已明确禁止；本片所有断言都必须是子集/自洽方向。
- **第二风险：为了让不变量成立而裁剪数据**。硬约束同 S6 —— 用「前后集合计数」作证，且不成立就报告。
- 资源是 **base64 逐字段编码**的 TSV（且有续行）→ 解析必须走既有 `loadDefault()`，**不要自己重写解析器**（否则你测的是你的解析器，不是产品）。
- 交付形式：**独立 PR，等外部复审（不自行合并）**。