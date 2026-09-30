# P12-E02 S9 —— `MultiblockFormedState` 的位布局契约与两条 codec 的一致性

- 能力包：**P12-E02**；切片：**S9 = 处理 `[review][M9] #291`**
- 分支：`agent/captain/e02-formed-state-codec`；owner：captain
- 基线：main `fc27e2f0a`；legacy pin：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 来源：issue #291（审查 M9），mydanyi 2026-09-29 复核：「两个持久化包装的**键名不同属实**，但原题『**无版本**』表述**过强**，也尚不能由此判定存档损坏」

## 0. 现状（已在 main 实测）

`core/.../multiblock/MultiblockFormedState.java`（**34 行**）是一个 `record(boolean formed, int design, int mode)`，用**位打包**成一个 `long`：

- `:28` `packed()`；`:32-35` `unpack(long)`：
  ```java
  (packed & 1L) != 0L                             // bit 0  = formed
  (int) ((packed >>> 1) & 0xFFFFFFFFL)            // bit 1..32  = design（32 位）
  (int) ((packed >>> 33) & 0x7FFFFFFFL)           // bit 33..63 = mode（31 位）
  ```

**两条独立的持久化路径**（同一个 packed 值、**两个不同的键名**）：

| 路径 | 写 | 读 | 缺失时 |
|---|---|---|---|
| `MultiblockControllerRuntime:117-121 / 124-130` | `tag.putLong("formed_v1", packed)` | `tag.getLong("formed_v1")` | → `UNFORMED` |
| `MultiblockStructureRuntime:76-80 / 82-87` | `tag.putLong("v1", packed)`（外层 `TAG_FORMED_STATE`） | `tag.getLong("v1")` | → `UNFORMED` |

**复核的口径修正成立**：两者**都是带版本的**（`formed_v1` / `v1`），所以「无版本」确实**表述过强**；`load` 路径也都做了缺失回退（防御到位）。

**真实缺口（本片要处理的）**：
1. **位布局未被任何东西钉住**：现有 `MultiblockFormedStateTest` 只做**往返**（`unpack(packed()) == 原值`）与几个构造校验；**没有任何断言锁定「bit0=formed / bit1..32=design / bit33..63=mode」这一布局**。⇒ 将来有人调整 `packed()`/`unpack()` 的位移，**旧存档会被静默重新解释**（往返测试仍然全绿）。
2. **两条 codec 的键名不同、且无人校验它们一致**：两条路径各自往返都能过，但**若其中一条改了键名或语义，另一条不会失败**——今天没有任何测试断言「同一状态经两条路径序列化后语义一致」。
3. **范围不对称未记录**：`design` 32 位、`mode` **31 位**（`>>> 33` + `0x7FFFFFFF`），而 `record` 的紧凑构造器只拒绝负数（`:17`）。⇒ `mode` 的理论上限是 `Integer.MAX_VALUE` 但打包只有 31 位，超出部分会被**静默截断**（`& 0x7FFFFFFF` 会丢最高位）。

## 1. 交付（最小、可证伪）

1. **位布局契约测试**（新的或扩充 `MultiblockFormedStateTest`）：**直接断言位**，而不是只做往返——
   - `formed=true` 时 `packed() & 1L == 1`；`formed=false` 时低 6 位为 0（对 `UNFORMED` 断言 `packed()==0`）；
   - 给一个已知 `(design, mode)` 断言**精确的 packed 常量**（例如用小值如 `(5, 6)` 手算期望值并写死），使位移变化**必红**；
   - 断言 `design` 与 `mode` 的**位置不重叠**（例如 `design=1, mode=0` 与 `design=0, mode=1` 产生不同的 packed，且 `design` 的那一位在低位段、`mode` 的在高位段）。
2. **范围契约**：至少锁定「负数被拒」（既有）**并**明确 `mode` 超出 31 位的**实际行为**——**先测量**：构造 `mode = Integer.MAX_VALUE` 走一遍 `packed()→unpack()`，把**真实结果**写进回报与测试注释。若确实静默截断：
   - 首选**加一条断言把该行为钉住**（哪怕行为是截断，也要显式记录），或
   - 若判定应在构造器拒绝，则**停下报告**（属行为变更，需 owner 定）——**不要**顺手改校验。
3. **两条 codec 的一致性测试**：断言「同一 `MultiblockFormedState` 经 `MultiblockControllerRuntime.save/load` 与 `MultiblockStructureRuntime.saveFormedState/loadFormedState` **得到相同状态**」，并断言**两边的键名各自缺失时都回退 `UNFORMED`**（防将来改键名无声失配）。
4. **（仅文档）**：把位布局与两条 codec 的键名写进 `MultiblockFormedState` 的 javadoc（**不改行为**），使下一个改动者看得到「这是已验收的存档格式」。

## 2. 验收标准

1. 位布局断言**可证伪**：给出「改动前必红」的证伪方式（例如临时把 `>>> 33` 改成 `>>> 32` → 必红），附红→绿原文。
2. `mode` 溢出**先测量后记录**：给出实测结果与依据；**不擅自改行为**（若需改，停下报告）。
3. 两条 codec 一致性测试**可证伪**（例如临时把某一条的键名改掉 → 必红）。
4. 既有测试全绿；**不得放宽/删除任何断言**；**不改任何序列化行为**（本片是「钉住现状 + 记录」）。
5. 若发现**存档兼容性真问题**（如确有布局漂移或键名失配导致的历史行为差）→ **停下报告**，不在本片顺手修。

## 3. 不在本片范围

- **引入新的 schema 版本机制**（复核已指出「无版本」表述过强、且无证据表明造成损坏）——`#290` 已按 P3「演进约定」处理，本片**不推广**迁移框架；
- `#316`（S6/D157）、`#283`（S7/D158）、`#288`/`#315`（S8/D159）；
- 多方块形成/失效的**行为**逻辑。

## 4. 风险与注意

- **最容易犯的错**：把它做成「重构打包格式」——那是**行为/存档变更**，本片**只钉现状**。
- `MultiblockControllerRuntime` 与 `MultiblockStructureRuntime` 分属两条运行时路径（控制器 vs 结构），**不要**为了「统一键名」而改动其中一条：键名是**已写入存档的格式**，改它需要迁移策略（属 owner 决策）。
- 交付形式：**独立 PR，等外部复审（不自行合并）**。