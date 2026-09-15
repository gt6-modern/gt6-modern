# P12-H05 本地化域缺口盘点与实施计划

状态：`P12-H05 — 全部玩家文本的 en_us/zh_cn、术语一致性、参数兼容和字体白名单`（PARTIAL）。
基线：`origin/main` @ `2ef76c519`（本报告在该基线上盘点）。

## 1. 当前基线

- 生成目录 `en_us.json` / `zh_cn.json` 各 **12,922** 键，`zh_cn` 无缺失/多余键
  （`coverage/zh_cn.json`：canonical=translated=12,922）。
- 覆盖面：材料/形态物品名、流体与桶名、覆板（cover）反馈消息、蒸汽锅炉/引擎反馈、
  死亡消息、管道反馈、创造标签页、传送/世界内容方块名等，均由
  `StarterTranslations` 确定性生成并通过 `:neoforge:runData` 双跑 written:0 校验。
- `zh_cn` 为一等校验语言；`en_ud` 为资源结构测试语言（故意部分覆盖）。
- 社区翻译（TeamNED，CC BY-NC-SA 4.0）保持在基础模组之外
  （`localization/mappings/legacy_gt6_keys.json`：external_resource_pack_only）。

## 2. 缺口清单（对照 pinned legacy @3703e403）

### G1 — 机器逐变体显示名（最大缺口，本切片目标）

`MachineBlockItem` 目前把全部 1,354 个 T127E 机器变体解析为 **26 个族模板键 +
raw legacy 数字 ID**（如 "Basic Processing Machine 20001"，zh "基础加工机 20001"）。
这是当前玩家可见文本中粒度最粗、最不像 legacy 的部分。legacy 通过
`aMat.getLocal()+"..."` 与 `GT_LanguageManager`/`GregTech.lang` 提供真实名称。

对 `core/.../machine/generated/machine-catalog.tsv`（T127E 生成的 1,354 行）的
`localisedName` 字段盘点结果：

| 分类 | 行数 | 说明 |
|---|---|---|
| 静态名（无 Java 拼接） | **450** | 433 个去重名称；可直接成为 en_us 规范名 |
| 材料拼接表达式 | **904** | `"... (" + aMat.getLocal() + ")"` 等；材料取值需逐个
legacy `Loader_*` 类核对，属于独立后续切片 |

静态名集合覆盖：大型多方块（Large Crusher / Distillation Tower / Fusion Reactor /
核堆芯）、储罐主阀/气压计/发电机机壳（全材料阶梯）、燃料棒全家族（铀/钚/钍/镅/
那夸达…及乏燃料棒）、传感器家族（*-O-Meter）、微型传送门、木桶/物品桶（含
Thaumcraft/Botania/AM2 交叉木种）、鼓（Drum）全材料阶梯、墙（Wall）全材料阶梯、
过滤/物流/储罐桥接件、ZPM 等。

### G2 — 材料参数化机器名（904 行，依赖 legacy 取证）

模板约 20 个（Steam Engine、Steam Boiler Tank、Burning Box、Crucible、Mold、
Basin、Capsule-Cell-Container、Anvil、Transformer 等），但每个变体引用的
legacy 材料（`aMat`）必须回到 pinned legacy 的对应 `Loader_*` 注册点取证，
不能从现代目录猜。**S2 已实施**（取证结论随附）：

- 904 行拼接行中 **883 行**已重放出真实名称（另 2 行为 legacyId 特例键
  solid_bronze / boiler_bronze，不参与逐变体键）：en_us 逐 token 重放 legacy
  拼接（材料取 pinned `setLocal`/工厂显示名的本地名，`CS.VN` 电压代码原样
  保留），zh_cn 由审校片段表 `ZH_CN_MACHINE_NAME_PIECES` + 审校材料术语拼装；
  两端均 fail-closed。
- T127E 生成器新增 `MT.DATA.<Tier>_T[<n>]` 层级材料数组取证
  （pinned MT.java L3689-L3692），138 行层级材料行的材料 id 由此补全；
  `ANY.Quartz`（pinned ANY.java L72/L131）按 legacy 别名本地名 "Quartz" 解析。
- 剩余 **19 行**保持 26 族占位模板：15 行 metal-set 家族（legacy 中 61 种材料
  的注册塌缩成 1 行目录：Chest/Safe/Crafting Table/Locker/Drawer/Mass
  Storage/Bookshelf/Bottlecrate/Hopper/Queue Hopper/Scaffold）与 4 行塌缩的
  层级循环（`VN[i]`/`+i+`：Battery Box/Large Battery Box/Crystal Charger/
  Large Crystal Charger）。这些行的真实命名需要 T127E 目录先做"每材料一个
  方块"的建模拆分，不属于本切片。

### G3 — 非 zhen 材料名补齐

机器名中出现但 `ZH_CN_MATERIAL_NAMES` 未收录的材料词：
osmium（锇）、tungsten_alloy（钨合金）、galvanized_steel（镀锌钢）、gaia（盖亚）、
awakened_draconium（觉醒龙锭）。在本切片的机器名表内按现有译名风格补齐使用，
不改动材料目录本体。

### G4 — 字体白名单 / en_ud

`en_ud` 保持故意部分覆盖（结构测试），字体白名单验收（H05 描述中的"字体白
名单"）依赖 H06 真实客户端门，本切片不动。

## 3. 实施顺序

1. **S1（本切片）— 机器逐变体名基础设施 + 静态名全量（450 行 / 433 名称）**
   - key：`machine.gt6modern.variant.<entry.id().getPath() 的 '/'→'.'>`
     （例：`machine.gt6modern.variant.machine.storage_item.0177`）。
     按现代 id 而非 legacyId 生成键，因 legacyId 存在多对一（如 9200 ×49）。
   - `MachineBlockItem.getName`：静态名条目优先解析逐变体键；其余条目维持
     26 族模板 + legacyId 现状。键存在性由同一静态名谓词在生成端保证，运行时
     不做资源探测。
   - `StarterTranslations`：对全部 450 个静态名条目生成 en_us（=legacy 目录名，
     规范回退）与 zh_cn（审校映射表，按英文名键控）；zh 优先复用
     `ZH_CN_MATERIAL_NAMES` 既有审校术语。
2. **S2（后续）— 材料参数化机器名（904 行）**：逐 legacy `Loader_*` 取证
   `aMat` 实参，模板化生成；与 H03 机器模型锁定共用取证表。
3. **S3（后续）— 术语一致性扫描 + 字体白名单**：依赖 H06 客户端证据。

## 4. 验收标准

- S1 验收（本切片）：
  - 每个静态名条目在 `en_us.json` 与 `zh_cn.json` 中各有逐变体键，coverage
    报告保持零缺失/零多余；
  - zh 译名复用既有审校材料术语（抽查对照 `ZH_CN_MATERIAL_NAMES`）；
  - `:neoforge:runData` 双跑第二次 written:0；
  - 既有 26 族模板行为对非静态名条目保持不变（GameTest/单测回归）；
  - 新增单测：谓词与目录静态名集合一致、双目录键集合一致、抽查译名。
- S2/S3 门槛：见第 3 节各自取证依赖。

## 5. 风险

- zh 机器名为本切片新增审校值，术语（鼓/主阀/主机壳/计量传感器等）需 PR 独立
  审查确认；生成端保留人工 zh 值不被覆盖的既有规则不受影响。
- `localisedName` 中残留 legacy 拼写（如 "Millenium"、"Greg o'Lantern"）按
  legacy 行为规范原样保留为 en_us 规范名（对齐 pinned legacy，不改写）。
