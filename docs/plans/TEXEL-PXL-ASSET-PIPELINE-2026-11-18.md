# Texel / PXL 资产管线 —— 计划书 v3（定稿待批）

状态：**v3 定稿版，待 Owner 批准执行**
起草：2026-11-18 · v3：2026-11-19 · 上游工具 `gt6-modern/texel` v0.1.0（Apache-2.0）

按 Owner 定的顺序组织：**S1 最小试点 → S2 规格测试 → S3a 去重 → S3b 全量 + 幂等**。规则文档改动集中在 §2，批准后才落盘。

---

## 0. 决策台账（Owner 已裁定，不再讨论）

| # | 决策 | 依据 |
|---|---|---|
| D1 | **导入资源全量 PXL 化**：所有非 legacy 贴图（≈15,778 文件），含尚未枚举的 407 个 block 贴图 | Owner 裁定 |
| D2 | **`textures/**/legacy/**` 冻结**：外部项目参考集，不转换、不改像素、字节锁与原 provenance 一字不动 | Owner 裁定 |
| D3 | 产物 PNG 入库，落 `src/main/resources`（与现状一致），PXL 源落 `neoforge/src/main/pxl/` | Owner 裁定 |
| D4 | 等价判据 = **逐像素**相等；**不要求 PNG 字节相同**（texel 会升级、跨平台有差异） | Owner 裁定 |
| D5 | texel 版本**可升级**，不并入 T000 基线；升级要重跑 S2 与全量校验 | Owner 裁定 |
| D6 | 增量：`.pxl` 未变则**不重新翻译**；必须重编译时先比对像素，等价则不落盘 | Owner 裁定 |
| D7 | 染色在**运行时**（`item_layers` / `tintindex`），**不做编译期烘色** | 见 §6.2 的规模证据 |
| D8 | 从交付账本 / `PARITY_MATRIX` 导出 `tint-targets.tsv`，作去重的交叉校验表 | Owner 裁定 |

---

## 1. 范围与实测基线

### 1.1 目录清单

| 目录 | 文件数 | 唯一内容 | 处理 |
|---|---:|---:|---|
| `textures/**/legacy/**` | 2,054 | 1,948 | **冻结** |
| `item/material_family` | 8,610 | 453 | 去重后 PXL 化（S3a） |
| `block/material_family` | 3,034 | 85 | 去重后 PXL 化（S3a） |
| `block/machine` | 3,584 | 886 | 全量 PXL 化（S3b） |
| `item/material` / `block/material` | 68 / 25 | 26 / 22 | 逐文件（S3b） |
| `item/form_shape` | 20 | 20 | 逐文件（S3b，试点在此） |
| `armor` / `gui` | 24 / 6 | — | 逐文件（S3b） |
| 其余 block 子目录 | 407 | 待枚举 | 纳入，S3b 第一步枚举 |

全树 17,832 个 PNG / ≈3,440 唯一内容（冗余 ≈80.7%）。`legacy` 两区去重率仅 5%，正是逐字节导入的证据。

### 1.2 `material_family` 形状分类（41 族 × 210 文件 = 105 形状 × 本体+overlay，逐像素实测）

| 分类 | item | block | 说明 |
|---|---:|---:|---|
| A：41 族文件完全相同 | 45 / 210 形状 | 53 / 74 形状 | **98 个形状可 41→1，无需染色** |
| B：单掩膜 + 单色 | 0 | 0 | 不存在 |
| C：族间确有差异 | 165 | 21 | 每形状只有 2–5 种不同内容 |

### 1.3 「主色 + 形态」能否精确复现（已证伪，记录备忘）

按「一掩膜 + 一基色 × 标量色阶」复现 41 族：item **0/165**、block **0/21** 通过。仅 overlay 类接近（`billet_overlay` 40/41、`boulegt_overlay` 40/41、`bolt_overlay` 39/41、`blockraw_overlay` 29/41）。

结论：现有族级美术带 per-family 多级调色板，不是单基色缩放。因此 **S3a 用内容寻址去重，不假设可从主色生成**；若日后要物质级生成，前置是反推 legacy `gregapi/render/TextureSet.java` 与 `gregapi/data/MT.java` 的调色算法，须另立任务。

---

## 2. S0 — 规则草案（先过目，批准后才落盘）

### 5-A `AGENTS.md` → Asset rules 新增小节

```markdown
### 像素源格式（PXL）

- 自有与已导入的像素美术以 PXL 为**源格式**入库（`neoforge/src/main/pxl/`），
  `.png` 是**入库的编译产物**。源、产物与 targets 清单都必须提交。
- 等价判据是**逐像素**相等。PNG 字节由编译器与平台决定，不构成契约；
  texel 升级或跨平台重编译导致字节变化允许，像素变化不允许。
- 增量：`.pxl` 未变化时不得重新翻译；必须重编译时先比对像素，等价则不落盘。
- `textures/**/legacy/**` 是外部项目参考集：**不转换、不修改**，保持逐字节原样
  与既有字节锁。需要改动其像素的诉求一律另立资产，不得就地改写。
- 「物质 × 形态」美术不得 per-material 复制文件：一形态一掩膜，物质颜色由
  `Material` 主色在**渲染期**施加（`item_layers` / `tintindex`）；族间确有差异者
  以显式 `<shape>@<variant>` 记录。编译期烘色的产物数按全物质笛卡尔积不可控，
  默认不做。
- 锁：`legacy/**` 保持字节锁；PXL 承载产物按**像素哈希**锁定。
```

### 5-B `docs/assets/ASSET_PROVENANCE.md` → Import policy 加两条 + 一句边界

- **多源一目标（N:1）**：逐个源路径 + SHA-256；声明像素等价已实测（工具 + 日期）；保留 CC0 归属与无 logo 结论；目标侧锁像素哈希并写明「像素而非字节等价」。
- **派生（derived）**：记录掩膜来源（PXL 路径 + legacy 出处）、染色规则（主色取自 `core` 哪个字段）、是否逐像素等价于任一原图；不得与「exact unmodified copy」混写。
- **边界**：`legacy/**` 的记录维持现状，该目录不参与任何转换流程。

### 5-C `docs/reference/DECISIONS.md` 新增一条

`PXL as project-owned pixel source format (2026-11-19)`：
1. PXL 为自有与已导入美术的源格式，PNG 产物入库；
2. 契约是像素等价，字节不稳定；
3. `texel_version` 是可升级参数（非 T000 基线）；升级流程 = 改版本 → 全量 `compilePxl` → `verifyPxl`（像素级）→ 重跑 S2 → 像素不变直接合入，像素变化必须单独 review 产物 diff 并追加记录；
4. `legacy/**` 冻结为外部参考集；
5. 掩膜 × 运行时染色是「物质 × 形态」的唯一表达；不在编译期烘色（附 §6.2 的规模测算）。

### S0 附加前置检查（不改文档，只登记）

1. 按 `docs/coordination/CLAIMS.md` 登记 claim，写清写域：`neoforge/src/main/pxl/**`、`neoforge/build.gradle`、被转换的纹理目录、相关测试与 provenance 记录。
2. 按 `AGENTS.md` #497 的 delivery gating 核对：本计划只做**格式与去重**，不新增美术、不改变任何行的外观；不得借机美化 `DROP_PENDING` / `PHASE_13_COMPAT` 行。

---

## 3. S1 — 最小试点（单一形状）

**对象**：`textures/item/form_shape/ring.png`（137 B，本项目原创、不在任何字节锁内、唯一生产路径是 `FormIconShapeArt.draw("ring")`）。

**核心机制：编译 → 比对 → 条件写回**

```
compilePxl   逐 target 编译到 build/pxl-out/（不写 resources）
verifyPxl    把 build/pxl-out 的像素与入库 PNG 比对
             像素一致  → 通过，不写文件（字节与 mtime 都不动）
             像素不一致 → 写回 resources 并让任务失败，要求 review 该 diff
```

这一层同时满足 D4 与 D6：干净检出、Gradle 缓存丢失、texel 升级后重跑都不会弄脏工作树，只有真实像素变化才落盘。

**改动清单**

| 文件 | 内容 |
|---|---|
| `neoforge/src/main/pxl/item/form_shape/ring.pxl` | 唯一像素源（`char` 档、单层、`fill/rect/pixel`） |
| `neoforge/src/main/pxl/targets.tsv` | 一行 target 映射 |
| `neoforge/build.gradle` | `compilePxl` + `verifyPxl`，显式 inputs/outputs，增量生效 |
| `gradle.properties` + `docs/guides/BUILD_VERSIONS.md` | `texel_version=0.1.0`，标注可升级、记当前使用版本 |
| `PxlShapeArtTest` | 2 例：`ringPngMatchesPxlPixels`、`recompileWritesNothingWhenPixelsMatch` |
| `FormIconAssetsProvider` | `draw("ring")` 改读产物，`usedShapes()` 语义不变 |
| `FormIconAssetsTest` | 仅该形状断言 byte→pixel |
| `docs/reference/DECISIONS.md` | 5-C |

**验收**

```bash
./gradlew :neoforge:compilePxl
./gradlew :neoforge:verifyPxl
./gradlew :neoforge:test --tests '*PxlShapeArtTest*' --tests '*FormIconAssetsTest*'
./gradlew :neoforge:runData     # 之后 diff src/generated/resources
```

**幂等判据**：① `compilePxl` 连跑两次，工作树零 diff、入库 PNG 不变；② `ring.png` 与试点前逐点像素相等；③ `runData` 前后 `src/generated/resources` 零 diff。

**回滚**：删 `neoforge/src/main/pxl/`、还原 `draw("ring")` 与两处断言、`ring.png` 从 git 恢复。

---

## 4. S2 — 规格覆盖（8 组 13 例）

| # | 规格面 | 测试 |
|---|---|---|
| 1 | 三档 encoding + 61/62、255/256 档位派生边界 | `PxlEncodingTierTest`（2 例） |
| 2 | 八图元全覆盖 + 越界裁剪不报错 | `PxlOpsCoverageTest`（2 例） |
| 3 | 三 blend（normal / multiply / mask） | `PxlBlendTest`（1 例） |
| 4 | bindings：注入成功 / 缺失或非法报错 | `PxlBindingsTest`（2 例） |
| 5 | 16×512 动画条带无损往返 | `PxlAnimationStripTest`（1 例） |
| 6 | 非规范输入必须被接受（CRLF、乱序、`4.0`、尾随空白） | `PxlNonCanonicalInputTest`（1 例） |
| 7 | 错误面 `PXL002` / `PXL005` / `PXL006` | `PxlRejectTest`（2 例） |
| 8 | 同源两次编译**像素一致**；像素等价时不写盘 | `PxlCompileIdempotenceTest`（2 例） |

**验收**：`./gradlew :neoforge:test --tests '*Pxl*'`、`./gradlew test` 全绿；`*Pxl*` 连跑两次结果一致。

---

## 5. S3a — `material_family` 内容寻址去重（11,644 → ≈650）

1. **逐形状分类落表**：A 类 98 个形状 41→1；C 类 186 个形状按内容归并（每形状 2–5 种）。
2. **掩膜资产化**：每个唯一内容一份 canonical PXL（≈650 份），`<shape>@<variant>` 仅用于 C 类。
3. **模型指向**：41 族模型改为引用共享掩膜文件（内容寻址），物质颜色仍由 `item_layers` / `tintindex` 施加，**不改染色路径**。
4. **`tint-targets.tsv` 交叉校验**：从 `PARITY_MATRIX` / 交付账本导出（物质 × 形态 × 交付状态 × 当前贴图路径）。用途：确认去重不动未交付行、反查每个形态被哪些已交付物质引用；若日后改走物质级烘色，同表可直接当染色 target，无需重导。
5. **清单入库**：形状 → variant 数、被引用族、每族主色实算结果。

**验收**

- 合并前后逐 (族, 形状) **像素比对全等**（不是字节）。
- 去重脚本重跑零改动。
- 资产锁迁移：仅这 11,644 个文件从字节锁改像素锁 + N:1 记录；`legacy/**` 的锁一字不改。
- `./gradlew test`、`runData` 零 diff。

---

## 6. S3b — 其余目录全量 PXL 化 + 全量幂等

### 6.1 步骤

1. 枚举剩余 407 个 block 贴图，`targets.tsv` 与清单双向校验，无遗漏。
2. 批量导入：`texel-importer` 为每个非 legacy PNG 产出 canonical PXL；按目录拆成可审的多个 PR。
3. 逐目录 provenance 迁移（N:1 / derived，像素哈希）。
4. 锁迁移：仅被转换目录，字节断言改像素断言。

### 6.2 为什么不在编译期烘色（记录用）

- 物质 ≈1,497（`material-catalog.tsv` 1,498 行含表头），形态 179（item 105 + block 74）→ 全量烘色 ≈**26.8 万张 PNG**，包体与图集加载不可行。
- 运行时染色成本：物品侧为顶点色相乘 + 一次表查值（vanilla 皮革甲/药水同款）；方块侧在区块烘焙期求色并写入顶点，非每帧。物质已是注册变体，颜色在 blockstate 层确定，烘焙期求值免费。
- 结论：运行时染色≈零成本，编译期烘色收益仅是省一次查表，代价是构建时间与仓库体积。

### 6.3 全量幂等验收

| 步骤 | 命令 | 判据 |
|---|---|---|
| 全量编译 | `./gradlew :neoforge:compilePxl` | 全部 target 成功 |
| 全量校验 | `./gradlew :neoforge:verifyPxl` | 每个产物与编译结果逐点相等 |
| 编译幂等 | 重复上两步并比对工作树 | 零 diff（含 `mcmeta`） |
| 数据生成幂等 | `./gradlew :neoforge:runData` + `diff -ru` | `src/generated/resources` 零 diff |
| 回归 | `./gradlew test`、`./gradlew build` | 全绿 |
| 端到端 | `bash qa/run-acceptance.sh` | `datagen: passed`，单测数不下降 |

等价、幂等、未回归三者齐备才算完成。

---

## 7. 风险

| 风险 | 处置 |
|---|---|
| 全量转换形成不可审的大 PR | 按 S3a / S3b 逐目录拆多个 PR，每个附像素比对报告 |
| 染色路径被无意改动 | S3a 明确只改贴图引用，不改 `item_layers` / `tintindex`；由像素回归保证外观不变 |
| C 类形状误并被视觉回归 | 逐 (族, 形状) 像素全等断言；`<shape>@<variant>` 白名单来自实算 |
| texel 升级改变字节 | 条件写回吸收；像素变化必须显式 review |
| 407 个未枚举文件漏网 | S3b 第一步强制枚举 + targets 双向校验 |
| `legacy/**` 被误纳入转换 | 转换脚本硬白名单 + 测试断言 `legacy/**` 下无 `.pxl` |

---

## 8. 明确不在本计划内

- 物质级编译期烘色（需先反推 `TextureSet.java` / `MT.java` 调色算法，另立任务）。
- `block/machine` 的 N:1 内容寻址收敛（先去重登记，收敛另立任务）。
- 任何美术改进、任何 `DROP_PENDING` / `PHASE_13_COMPAT` 行的呈现工作（#497）。
