# P12 · Issue #355 影响面确认：legacy 台账 CRLF 指纹审计（决策备忘录）

- 日期：2026-10-01
- 分支：`agent/captain/issue-355-crlf-fingerprint-audit`（基于 main `fd7e1865b`；仅文档，不 push / 不开 PR）
- 性质：**方向无关影响面确认**。修复方向 (a)/(b)/(c) 为 Owner 决策点，本备忘录只给测量数据与各方向代价，不做方向推荐。
- 测量环境：Windows 11，legacy-reference 子模块为 CRLF 检出（子模块 `core.autocrlf=true`），pin `3703e40308c8c030763fd6297dea8b210d2a77b1`。

## 0. 方法

1. 读 `tools/migration` / `tools/localization` 生产源码，定位全部「读 legacy 文件原始字节 + SHA-256」站点（`grep readAllBytes`：生产源码中恰好 3 处；再以全部 `sha256(` 调用点逐个归因排除非文件字节站点）。
2. 每站点三方对照：pinned blob 内容 SHA（`git cat-file --batch` 批量导出后逐文件计算，并与单文件 `git cat-file blob | sha256sum` 交叉验证）／工作区 CRLF 副本 SHA（逐文件计算）／已提交台账记录值。
3. 台账覆盖统计直接解析 `migration/generated/legacy-inventory.json`（29,119 条 entry，20,732 个 distinct source path）。
4. 测量注意：本机 `git archive` 受 `core.autocrlf=true` 影响，tar 输出同样被 CRLF 化（初测因此得到假阴性，已弃用）；`cat-file` 不受影响。

## 1. 站点清单（全量）

「文本 legacy 文件按**原始字节**哈希 + 结果进已提交台账/与已提交台账比对」的生产站点共 **3 处**，与 issue 所点名的 D₁ 组完全吻合，未发现 issue 之外的新站点：

| # | 站点 | 哈希的 legacy 文件 | 结果去向 | 比对门禁 |
|---|---|---|---|---|
| S1 | `HandlerRecipeRuleAuditGenerator.java:83`（tools/migration） | `src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java`（常量 `HandlerCraftingRuleCatalog.LEGACY_SOURCE`，core `.../recipe/rule/HandlerCraftingRuleCatalog.java:18`） | `migration/generated/handler-recipe-rule-audit.json` 顶层 `legacySourceSha256`（`:142`） | `:178` `require(sourceSha == legacy-inventory.json 中该文件条目的 source.fileSha256)`；64 条规则全部经此门禁 |
| S2 | `LegacyInventoryGenerator.java:823`（调用点 `:731`/`:760`） | 全部被扫描的 legacy 文件（20,732 个 distinct path：材料/配方/机器/流体/盖板/worldgen/物品/方块/multiTile/实体/能源/资产） | `migration/generated/legacy-inventory.json` 每 entry `source.fileSha256`（`legacy-inventory-summary.json` 无哈希字段） | `verify` 模式 `verifyAgainst` 确定性重生成比对（`:180`）；台账同时被 S1 `:178` 消费 |
| S3 | `LegacyLocalizationImporter.java:341`（tools/localization，`verifyPinnedInput`） | `--input` 传入的 lang 文件（`TeamNED/gregtech6-chinese-translation` `lang/oredict/zh_cn.lang` @ `f2cd5fbe52edb14f8e0bc9abc0d8cf21c95a80f8`，外部仓库） | 不写台账；消费已提交 mapping 台账 `localization/mappings/legacy_gt6_keys.json` 的 `source.sha256` | `:341` 与 pinned 值不符即抛异常；`generated_bulk_gt6_keys.json` 无 `sha256` 字段（`:337` 对 null 直接跳过） |

**同型排除**（其余 `sha256(` 站点共 21 处，均不受 CRLF 影响）：
- `HandlerRecipeRuleAuditGenerator:344`、`LegacyInventoryGenerator:201/:725/:754/:875`、`LegacyFluidCatalogGenerator:807/:835/:1331`、`LegacyFormContentCatalogGenerator:1515`、`LegacyMaterialCatalogGenerator:161/:237/:345`、`T128TriageGenerator:550`：哈希对象为自身拼接的规范化文本或生成后的 JSON 内容，输入不含工作区换行；
- `LegacyLocalizationImporter:128/:204/:256` 的 `value_sha256`：哈希 `LegacyLangParser`（`readLine()`，行终止符被剥离）解析出的字符串值，不携带 `\r`。

## 2. 每站点三方对照

### S1 — Loader_Recipes_Handlers.java

| 口径 | SHA-256 | 台账记录 |
|---|---|---|
| pinned blob 内容（LF） | `b6e4973c d8fe16038868f6fafd28528234b8299c6da8f448aad18414055c382b` | **0 处** |
| 工作区 CRLF 副本 | `1a7d8b0a 749f4bbc32534e373ed59e5dd4a05bdfae6e8ad0874b640012722167` | `handler-recipe-rule-audit.json` 顶层 `legacySourceSha256`（1 处）+ `legacy-inventory.json` 中 64 行（`grep -c` 复核：64/0，与 issue 一致） |

### S2 — legacy-inventory.json 全量（20,732 文件 / 29,119 条 entry）

| 测量 | 结果 |
|---|---|
| 台账值 == 工作区 CRLF 副本 | **20,732 / 20,732 文件（29,119 / 29,119 条，100%）** |
| 台账值 == pinned blob 原文 | 19,548 文件「碰巧一致」——因为上游 GregTech-6 仓库多数文本 blob 本身就是 CRLF（二进制资产不受换行影响） |
| CRLF 副本 ≠ pinned blob 原文的文件 | **1,184 个**（593 `.java` + 579 `.mcmeta` + 12 `.bat`；即 blob 为 LF、检出时被 `autocrlf` 转换的文件），涉及 **9,571 条** entry |
| blob == CRLF 副本的文件 | 19,548 个（其中二进制资产占绝大多数），涉及 19,548 条 entry |

分类目受影响条目数（CRLF≠blob 文件所在条目，方向 (a) 下数值会变）：

| 类目 | 条目 | 受影响 |
|---|---|---|
| materials | 1,497 | 1,497 |
| recipes | 3,169 | 3,169 |
| multitile_registrations | 1,354 | 1,354 |
| items | 1,123 | 1,123 |
| prefixes_forms | 452 | 452 |
| fluids | 453 | 453 |
| worldgen | 346 | 346 |
| machines | 255 | 255 |
| blocks | 167 | 167 |
| energy_transport | 82 | 82 |
| covers | 78 | 78 |
| entities | 4 | 4 |
| assets | 20,139 | 591 |
| **合计** | **29,119** | **9,571（32.9%）** |

### S3 — TeamNED zh_cn.lang（网络复核）

| 口径 | SHA-256 | 结果 |
|---|---|---|
| pinned revision `f2cd5fbe…` 原始内容（GitHub raw 下载，4,674,751 字节） | `5c95621d 5358fa8e0876ed3ef5138aea3676705da78ab1879fcba47e7833eee8` | == 台账 `legacy_gt6_keys.json` `source.sha256` **完全一致** |

S3 **无失真**：其台账值本就是外部 pinned 内容的原字节（raw 获取不经过本机检出），门禁语义正确。本机无该文件工作区副本不构成影响——任何本地副本若被 CRLF 化，`:341` 门禁会正确拒绝。`generated_bulk_gt6_keys.json` 无 `sha256` 字段，不受影响。

## 3. 受影响台账总账

| 台账文件 | 记录值口径 | 需重生成？ |
|---|---|---|
| `migration/generated/legacy-inventory.json`（29,119 条） | 100% CRLF 工作区口径；0 条 blob-LF 口径（对 1,184 个 blob-LF 文件） | **是**（(a)/(b) 均需） |
| `migration/generated/handler-recipe-rule-audit.json`（顶层 1 字段 + `:178` 门禁消费 inventory 64 行） | CRLF 口径 | **是**（随 inventory 一并） |
| `localization/mappings/legacy_gt6_keys.json`（1 处 `source.sha256`） | 外部 pinned 原字节，无失真 | 否（除非 Owner 决定统一换口径语义） |

## 4. 三个修复方向的实测代价

| 方向 | 生成器改动 | 台账重生成 | **台账数值变化的条目（实测）** | 口径语义 | 跨环境可比 |
|---|---|---|---|---|---|
| **(a) 改读 pinned blob** | 3 站点改从 git 对象读（或等价机制） | inventory + handler audit 一次性重生成 | **9,571 / 29,119 条**（+ handler audit 1 字段） | 与本仓已确立的「锁定已提交 blob」先例一致（见 §5） | 是（LF/CRLF 检出同值） |
| **(b) 改读 LF 归一文本** | 3 站点归一换行再哈希（与 S1 `:344` 自身做法一致） | 同上 | **29,043 / 29,119 条**——因为上游多数文本 blob 本身是 CRLF，归一后与现值几乎全部不同；仅 76 条（二进制/无换行文件）不变 | 新口径：LF 归一文本（既非 blob 原文也非 CRLF 副本） | 是（抽样 200/200 验证工作区归一 == blob 归一） |
| **(c) 保持原始字节 + 显式环境限定** | 无代码改动（只加文档/门禁声明） | 无 | **0 条** | 「仅在同一检出上自洽」 | 否（LF 检出上 `:178` 等 `require` 仍会失败，除非同时放宽门禁——issue 已明示不得放宽） |

**如实转述 lead 倾向**：issue 中 lead 倾向 (b)（与本文件 `:344` 内部做法一致、跨环境可比）。但实测补了一个 issue 里没有的数字：因为上游 GregTech-6 多数文本文件本来就是 CRLF 存储，**(b) 的台账重写面（29,043 条）约为 (a)（9,571 条）的 3 倍**；(a) 则与本仓 #205-F1 修正后已确立的 blob 口径一致。代码改动量方向相反：(b) 只改哈希输入（几行/站点），(a) 需要生成器拿到 pinned blob（子模块对象库读取或 `git show` 管道，改动面更大）。最终取舍由 Owner 定。

## 5. 与 #205-F1 的口径核对

- PR #205（P12-H02 资产交付）复审中的 F1 发现 = 「资产清单哈希记录的是工作区 CRLF 副本、而非已提交 blob」。
- 最终修正口径：**已提交 blob**。证据：`docs/DECISIONS.md:580`（「2026-09-27 修正哈希口径……`sha256` 列锁定**已提交 blob**（非 CRLF 工作区副本）」，清单 `docs/reports/data/P12-H02-ASSET-SHA256.tsv` 13,853 行）；`docs/PARITY_MATRIX.md:80` 与 `docs/PLANS/PHASE12-capability-packages.md:100` 同口径记载。
- 结论：**方向 (a) 在本仓有已落地的先例**（H02 资产清单即 blob 口径）；方向 (b) 将引入第三种口径（LF 归一文本），与 H02 先例不同但与 S1 `:344` 内部行摘要做法一致。若 Owner 重视全仓「指纹=已提交字节」口径统一，(a) 与先例一致；若重视与生成器内部既有归一做法的自洽，(b) 一致。此为决策输入，非推荐。

## 6. 未能本地确认项

无。三个站点全部完成本地（S3 经网络）确认：
- S1/S2 的 legacy 路径常量均为编译期常量（`HandlerCraftingRuleCatalog.LEGACY_SOURCE` 与 `LegacyInventoryGenerator` 的扫描根 `--legacy-root`）；
- S3 的外部 pinned 内容经 GitHub raw 实取复核。

## 7. 测量可复现性备注

- blob 侧批量导出：`git --git-dir=<modules/legacy-reference> cat-file --batch < requests.txt > dump.bin`（20,732 请求，dump 17,304,197 字节，0 missing），与单文件 `git cat-file blob <pin>:<path> | sha256sum` 抽样一致。
- **警告**：本机 `git archive <pin>` 输出受 `core.autocrlf=true` + 属性影响同样被 CRLF 化（实测 Loader_Recipes_Handlers.java 在 tar 中为 CRLF），不可作为 blob 口径测量手段。
- 中间产物：`D:/AI/WorkBuddy/GT6/tmp-audit/`（requests、dump、per-file SHA 映射），审计后可清理。

## 8. 边界声明

本备忘录不含任何生成器代码改动、未重生成任何台账、未 push、未开 PR。修复实现（含台账一次性重生成与口径迁移）待 Owner 在 (a)/(b)/(c) 中拍板后另行切片。
