# GT6 Modern Phase 12 地基阶段审计报告（非完成报告）

日期：2026-08-18

范围：T113、T120–T126、T127+ 首个真实内容批次

更正结论：**这里只完成了 Phase 12 的批量迁移地基和首批 20 种材料，
Phase 12 本身没有完成。** 第一版报告错误地把开放式 `T127+` 的首批样板
视为计划节点完成，并由此给出了过高的总计划比例。该完成口径现已撤销。

## 1. 分阶段提交

| 提交 | 范围 | 结果 |
|---|---|---|
| `cd9d7a5` | T113 | 只有一个真实机器界面，保留原生 Crusher Screen；新增 UI 提取门禁，第二个真实界面出现时强制复审 |
| `5a6e1ee` | T120 初版 | 生成 5,886 条七类候选；后来确认覆盖面不足，已由 schema 2 扩展 |
| `0fcde6a` | T121–T127 | 多批次审核生成器、首批 20 种材料、100 个物品形态、资源/翻译/QA 和真实客户端验证脚本 |

Phase 8–T112 的更早分阶段提交及审计见
`docs/PHASE_8_T112_COMMIT_AUDIT_2026-08-18.zh_CN.md`。

## 2. T120 发现层

固定旧版提交：`3703e40308c8c030763fd6297dea8b210d2a77b1`。

| 类别 | 候选数 |
|---|---:|
| 材料 | 1,115 |
| 前缀/形态 | 452 |
| 配方/配方图 | 3,187 |
| 机器 | 255 |
| 流体 | 453 |
| 覆板 | 78 |
| 世界生成 | 346 |
| 独立物品注册/类 | 1,032 |
| 方块注册/类 | 171 |
| MultiTile 注册 | 1,366 |
| 实体 | 4 |
| 能源/运输类型 | 82 |
| 美术、语言、声音等资产文件 | 20,139 |
| 合计 | 28,680 |

清单摘要、来源和完整候选分别保存在
`migration/generated/legacy-inventory-summary.json`、
`legacy-provenance.json`、`legacy-inventory.json`。发现层不直接注册内容。
初版七类摘要
`3af7b1c5f62821b71e29582af77366c797ddfde7d53aeae4ef2af90bd974b24c`
已由全覆盖 schema 2 摘要
`6198c20b95a1937e055240b1871bc91c3c65336c45da316c4fd021d2e9bd907c`
替代。

## 3. T121–T126 生成地基

`ReviewedContentGenerator` 只读取 `migration/reviewed` 下按文件名排序的
审核 JSON：

- 每个材料批次必须有 20–50 项并标记 `APPROVED_FOR_GENERATION`；
- 每项必须引用当前 T120 清单中的来源键，且旧版提交必须一致；
- 逐批验证边界后，再对所有批次做全局材料 ID、元素符号、配方 ID 和翻译键
  冲突检查；
- 新批次会和旧批次累积生成，不会覆盖第一批；临时第二批测试已证明两批会
  得到 40 种材料、200 个形态；
- `check` 会重新生成全部跟踪输出并逐字节拒绝漂移。

当前审核生成摘要：

- 审核批次：1；
- 材料：20；
- 物品形态：100；
- 已有 Crusher 配方定义：4；
- 批量翻译键：100；
- 生成器整体摘要：
  `cc37af6fbad038345a95b882d7adf3f7ec9970e63000f76e1795f36059b7ecb1`；
- Manifest 载荷摘要：
  `35e5c0bc80d07d5e0d6b5cb635c09b2b54dc7cf4ca5e24077b9c2768452d46cd`。

## 4. T127 首批真实内容

本批迁移 Aluminium、Antimony、Bismuth、Chromium、Cobalt、Iridium、
Lead、Lithium、Magnesium、Manganese、Molybdenum、Neodymium、Nickel、
Osmium、Palladium、Platinum、Silver、Titanium、Tungsten、Zinc。

每种材料只开放经过审核的五种形态：粉、小堆粉、微小堆粉、锭、粒。
没有自动添加矿石、粉碎矿、机器配方或获得方式。四条 Copper/Gold/Iron/Tin
Crusher 配方只是改由审核生成器输出，行为和数值没有改变。

运行时结果：

- 材料注册表：25（原 5 + 新 20）；
- material/form 物品：133（原 33 + 新 100）；
- 当前全部 GT6 Modern 物品状态审计：151；
- 新物品模型：100；
- 新 Common Item Tags：100；
- `en_us`：190 条；`zh_cn`：190 条，完整对应；
- 已有中文人工值保留：100；
- 批次缺失、过期、冲突、占位符问题：0。

本批没有加入新 PNG。100 个模型复用 T110 已审计的 GT6 非 Logo
`METALLIC`、`COPPER`、`SHINY` 模板及各材料审核颜色。

## 5. 自动验证

远程 Linux Docker 构建器使用 16 CPU、32 GiB：

- `./gradlew clean test build --no-daemon`：通过；
- 43 个 Gradle 任务参与（36 个执行、7 个命中缓存），核心、NeoForge、
  本地化和迁移工具测试全部通过；
- T113 UI 门禁通过；
- T120 与审核生成器的精确再生成门禁通过；
- 3 个语言目录、383 条总翻译通过验证；
- 两次 datagen 聚合摘要一致：
  `3f0095b323869cf1dd18680b728e8c6ed3c80867c7455305fc5f0663a882cb4a`。

唯一编译提示是既有世界生成 Feature 使用 NeoForge 标记的废弃 API；本阶段
没有新增编译错误或测试失败。

## 6. 真实服务器与图形验证

只更新隔离的 `25576` 图形测试服；用户使用的 `25575` 测试服未修改且一直
保持健康。最终构建 JAR 与图形服实际加载 JAR 的 SHA-256 完全相同：

`4430a73b883661f27360fb083d3d41948340f353072741776dec1407f2088a2d`

Optimized FPS 3.1.23 的真实 NeoForge 客户端完成连接。RCON 逐一确认 20 个
`gt6modern:*_ingot` 均为服务器真实物品；客户端日志没有 GT6 缺失模型、
缺失纹理或 GT6 transformer 调用栈。三张最终证据：

| 截图 | 内容 | SHA-256 |
|---|---|---|
| `20-t127-bulk-metals-inventory.png` | 无悬浮遮挡的 20 种新锭总览 | `688cde1c2a959ef5ee5588c89ac5a7ba87da71724bacfa216aa5df285cb0c8cc` |
| `21-t127-aluminium-ingot-tooltip.png` | “铝锭”及 `gt6modern:aluminium_ingot` | `e308ed1753cfae9a1e612c901d95b4c7dea2562c00bd68182450c7db5f0037a2` |
| `22-t127-zinc-ingot-tooltip.png` | “锌锭”及 `gt6modern:zinc_ingot` | `3b6af54b40a42dcc2870237858f6f069ca09ff67f128641c577547fbb2a78616` |

三张图已人工检查：20 个槽位完整、GT6 锭形状正常、各材料颜色可区分、中文
名称和注册 ID 正确，没有紫黑缺失纹理。截图是代表性图形冒烟测试；全部 100
个形态由逐资源自动测试覆盖。

## 7. 当前总计划进度与边界（已更正）

原 `65/76（约 85.5%）` 只数了任务标题，并把无限内容批次当成一个已完成
节点，不能继续使用。目前只能确认：T120–T126 工具链完成，T127A 的第一批
20 种材料完成；其余全量内容仍在 Phase 12。

Phase 12 已细分为 T127A–T127H、T128 和 T129。必须完成全部 GT6-owned
材料、有效形态、物品、方块、流体、机器、多方块、配方、能源/运输、覆板和
世界内容，并把全部 28,680 条候选去重分类到有证据的终态，才能宣布完成。

T095+、其他运输类型和 RU/HU/EU 仍按真实机器需求分批实现，不在单批中
盲目展开；但因为 Phase 12 要完成全部机器，所以这些依赖最终也必须在 T129
前补齐。Phase 13 保持未开始，不再作为当前下一步。
