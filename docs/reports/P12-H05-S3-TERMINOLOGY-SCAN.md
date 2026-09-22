# P12-H05-S3 术语一致性扫描 + 字体白名单报告

状态：DONE（S3 修正随本报告实施，见 §5）
基线：`agent/agents-steam/p12-h05-s2-material-names` @ `a8ed51b55`（含 H05 S1+S2 全部翻译键）
范围：`en_us.json` / `zh_cn.json`（各 14,386 键）+ `StarterTranslations` 生成端映射表。
门禁：`:neoforge:test` 全绿；`:neoforge:runData` 双跑第二次 `written: 0`（见 §6）。

## 1. 扫描方法

对全部 14,386 对 en/zh 键值做四类扫描：

1. **材料术语一致性**：以 `MACHINE_MATERIAL_LOCAL_NAMES`（94 个机器材料，en 本地名）
   × `ZH_CN_MATERIAL_NAMES`（1,360 条审校术语）为审校基准，检查含该英文材料的
   en 值在 zh 值中是否复用同一审校术语；排除两类既有约定（`GT6<类>：`前缀的
   待审区行 2,862 条、zh 原样回显 en 的未翻译行）后逐条人工复核。
2. **机器前缀/后缀模式**：枚举全部含 `Auto/Automatic/自动` 的行（23 行）。
3. **电压层级**：枚举全部含 `ULV/LV/MV/HV/EV/IV/LuV/ZPM/UV/PUV*/XV` 的行
   （192 行），对照 pinned `CS.VN`（`LEGACY_VOLTAGE_NAMES`）。
4. **字体白名单**：对 zh 全部值逐码点分类（URO / Ext-A / 兼容表意文字 /
   全半角 / PUA / 平面 2+ / 其他 BMP）。

## 2. 结论 A — 材料术语：机器名内部发现 2 处真实漂移（已修）

排除"Black/Stone 作为颜色词/岩层宿主词"（约 900 条误报）与 GT6 前缀待审区后，
审校术语体系内部的一致性很好；机器逐变体名中仅发现 2 处静态名（S1 表
`ZH_CN_MACHINE_VARIANT_NAMES`）偏离 S2 参数化行所复用的审校材料术语
（`ZH_CN_MATERIAL_NAMES`）：

| 键 | en（legacy 规范名，不改） | 修正前 zh | 修正后 zh | 审校术语依据 |
|---|---|---|---|---|
| `machine.gt6modern.variant.machine.fluid_tank.32090` | Tungsten Alloy Drum | 钨合金鼓 | **HSLA钨合金鼓** | `hsla_tungsten_alloy = HSLA钨合金`（同材料 S2 行 32636/32091 已用此术语） |
| `machine.gt6modern.variant.machine.multiblock_part.18044` | Large Osmium Coil | 大型锇线圈 | **大型元素锇线圈** | `osmium_elemental = 元素锇`（同材料 S2 行 1887/1037/… 已用此术语） |

其余 G3 材料（镀锌钢/盖亚之魂/觉醒龙锭/杜拉尼姆/暗铁等）在静态名与参数化名中
逐条对照一致。材料目录内的复合名（陨焰钢系、花生木、化石木等）为专门审校全名，
与成分材料术语差异属有意保留，不计为漂移。

## 3. 结论 B — 前后缀模式与电压层级：一致（无需修正）

- **自动 X 模式**：全部已翻译行统一为 `自动<功能>（材料）`（自动锤/自动点火器/
  自动合成机）；6 行 `GT6技术部件：Auto …` 为 GT6 前缀待审区约定，不算模式漂移。
- **电压层级**：zh 全部 192 行原样保留 `ULV…XV` 代码（对齐 pinned `CS.java`
  `VN[]` 行为规范），未出现"高压/低压"等意译混用（zh 文本中的 6 处"高压"均为
  非 tier 语义的普通词，如高压蒸汽）。层级对照即 legacy 代码原样：
  `ULV/LV/MV/HV/EV/IV/LuV/ZPM/UV/PUV1-5/XV`。

## 4. 结论 C — form.* 形态模板：系统性信息丢失 + 99 处占位（已修，本次主体修正）

原 `chineseFormName()` 启发式只识别形态关键词，导致两类问题：

1. **修饰语丢失 → 同名冲突**（玩家可见歧义）。英文模板中 pre/post 修饰语
   （Small/Tiny/Dense/Poor/Rich/Double/…/宿主岩石）在 zh 中被整体丢弃，例如
   `Small/Dense/Poor/Rich/Normal/Raw %1$s Ore` 六个不同模板全部塌缩成
   `%1$s·矿石`；粉族（小堆/微小堆/含杂/洗净/精炼）、宝石品质族（9 档）、
   板/锭倍数族、管道口径族、毛坯工具头族同样塌缩。而具体物品行
   （`item.gt6modern.*`，如"小堆锇粉/微量洗净…"）是已审校的，模板层与物品层
   自相矛盾。
2. **99 处 `·形态（English）` 占位**：启发式未覆盖的形态（电池、胶囊、机械
   外壳、子弹、板条箱、石族、电路…）输出半成品占位文本。

**修正**：以完整审校表 `ZH_CN_FORM_NAMES`（326 条 = 全部 form 路径，值为含
`%1$s` 占位的完整显示模式）替换启发式，fail-closed（缺条目中止 datagen）。
术语对齐既有审校词：小堆粉/微小堆粉/洗净/精炼/粉碎矿（物品行同词）、宿主岩石
（玄武岩/间界石/圣石/活石/深板岩/坑石/死岩/末地石…复用 `ZH_CN_MATERIAL_NAMES`）、
行星/卫星用标准天文译名（木卫二/谷神星/火卫一…，与 `mars_stone=火星岩石`、
`moon_stone=月球岩石` 一致）。英文侧不动（legacy 规范名原样保留）。
新增回归测试 `FormTemplateTerminologyTest`：
- zh 模板全覆盖且无 `形态（` 占位、必含 `%1$s`；
- 不同 en 模板不得塌缩为同一 zh 模板（en 本身同文的 arrow/arrow_gt_wood、
  chunk/chunk_gt、scrap/scrap_gt 按 en 原样保留重复）。

**附带修正 — bumble_hive datagen 漂移**：扫描发现 coverage（14,385）与
en_us.json（14,386）键数差 1，根因是 P12-G08 把 `block.gt6modern.bumble_hive`
直接写进生成 lang 文件而没有生成逻辑（zh 侧在本次 runData 中被清除）。
按 H03 分支已审校的漂移修复（`1684eda90`）在 `addBumbleTranslations` 补上
`block.gt6modern.bumble_hive`（大黄蜂巢 / Bumblebee Hive），两端键集恢复一致，
coverage 计数恢复 14,386 = 文件实际键数。

## 5. 结论 D — 字体白名单：通过（H06 客户端证据）

zh 全部值码点扫描，落于 Minecraft 默认字体（unifont）覆盖范围内：

| 类别 | 结果 |
|---|---|
| CJK 统一表意文字（U+4E00–9FFF）、CJK 标点（U+3000–303F）、全半角（U+FF00–FFEF） | 唯一使用类别，全部可渲染 |
| CJK 兼容表意文字（U+F900–FAFF）、Ext-A/B+、PUA | **0 处** |
| 其他 BMP：`·`（U+00B7 间隔号，`%1$s·线材` 模式）、`×`（U+00D7，核堆 2x2 键）、`ñ`（pina colada 流体） | 均在 unifont 覆盖内 |

本次修正新增字符全部为 URO 汉字与 CJK 标点，未引入新类别。
H06 真实客户端截图（`docs/reports/screenshots/real-client/`，如
`c1-form-ore-noon.png`）确认 zh 模板与材料名在客户端实际渲染正常，无豆腐块。

遗留观察（不在本切片修，属社区翻译待审区约定）：2,862 行 `GT6<类>：English`
前缀待审区（GT6流体 1,350 / GT6工具 331 / GT6食物 261 / 瓶装 215 / 技术部件 40 /
书籍 31 / 护甲 24 等）与 1,018 行 CJK-拉丁紧邻（其中绝大多数即上述待审区行）。
建议后续切片按 GT6 前缀类逐区审校补齐，补齐时注意"Latin 与 CJK 之间加空格、
单位/型号除外"的排版规则。

## 6. 验证

- `JAVA_HOME=BellSoft LibericaJDK-21 GRADLE_USER_HOME=.gradle-ci-home
  ./gradlew --no-daemon --console=plain :neoforge:test` — BUILD SUCCESS
  （含新增 `FormTemplateTerminologyTest`）。
- `:neoforge:runData` 双跑 — 第二次 `written: 0`（幂等）。

## 7. 改动清单

- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
  - 新增 `ZH_CN_FORM_NAMES`（326 条审校形态模式）+ fail-closed
    `chineseFormPattern`；删除关键词启发式 `chineseFormName`；
  - `Tungsten Alloy Drum` → `HSLA钨合金鼓`；`Large Osmium Coil` → `大型元素锇线圈`；
  - `addBumbleTranslations` 补 `block.gt6modern.bumble_hive` 生成（漂移修复）。
- `neoforge/src/test/java/org/gt6modern/neoforge/data/FormTemplateTerminologyTest.java`（新增）。
- 生成产物：`neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
  （form.* 模板 326 值重写 + 2 处机器名修正 + bumble_hive 键恢复）与
  `lang/coverage/zh_cn.json`（计数修正）；`en_us.json` 仅 bumble_hive 值
  按审校修复更新为 "Bumblebee Hive"。
