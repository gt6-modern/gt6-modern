# Task 8 审查报告 — W-F2 StoneLayerOres 赋矿批（D095）

审查者：verifier（独立三重核对）。输入：task-8-brief.md / task-8-report.md / task-8-review-package.txt（BASE 535c988 → HEAD 8b47354，2 commits，208 files，+4,993/−72，与 stat 一致）。分支文件经 `git show origin/agent/dsh-glm/t127g-w-f2:` 核对。legacy 原文全部按 pinned commit 独立读取。

## A. 规格合规性

### 简报 5 项

| # | 需求 | 结论 | 独立核实 |
|---|------|------|---------|
| 1 | 机制核实 | ✅（含 1 处 Important 偏差见 B-1） | `StoneLayerOres.check`（L87/L91）= `band && nextInt((int)U) < chance && biome` 短路序 ✓；`set`（L98-105）带边 small / 中部 `nextBoolean` 50/50 ✓；层内宽窗 `tScan[6]==tScan[0] ? normal : small`（WorldgenStoneLayers L100/L153）✓；界面 `StoneLayer.get(tScan[5],tScan[1])` 有向查表（L106/L160-171）✓；放置失败继续迭代（`&& … break` 仅成功时）✓。三区触发差异已核实（见 S1）。**例外**：tScan 窗口锚点实现与文档均偏移 +1（B-1）。 |
| 2 | 材料与切片 | ✅ | 8 材料 T120 逐字核对 MT.java（见 S5）；切片 36+11 构成核实（见 S3）；「至少 deepslate 42 全量」按干净安装等价达成（36 无条件 + 6 mod 门控槽 legacy 干净安装即 null，L98-103 逐一确认：Salt/Nikolite/Draconium/HexoriumBlack/HexoriumWhite/DeepIron），偏离已在报告 §2 与 D095 披露。 |
| 3 | 迁移 + 两跑 + 逐桶差分 | ✅ | digest `aeef3caf…` 两跑一致、config digest 不变、230,694、169 chunks（task8-summary.json 核实）；差分闭合独立复算（见 S4）。 |
| 4 | 测试 | ✅ | 表锁（计数/顺序/精确取值/U-n 常量推导/带端语义）与选择器 scripted-Random 测试的语义与 legacy 原文逐条比对一致；计数更新（144/348/2,919/853/6,064/1,100/6,069/6,011→6,069）内部自洽。未重跑（报告有 gradle 证据，按 verifier 边界只审语义）。 |
| 5 | 五文档更新 | ✅ | DECISIONS D095 / LEGACY_MAPPING 新行+D093 延后句修正 / PARITY_MATRIX 岩层行扩写 / WORLDGEN_MODEL task-8 段 / CLAIMS 认领均在 diff 中；数字核对见 C。 |

### 七项特别核

**S1 D095(a) 深板岩表宿主触发+回退 —「死代码」主张属实，再解释可接受（附 1 条 Minor 补充）**
- 独立核实：`setNoDeep()` 全 Loader_Worldgen 仅 3 处（L367/L369/L371），均为 Granite 岩的 sulfur/nitrate/lignite **变体层**，不属于 task-7 迁移的 8 个自身身份层。legacy 门控链：L77（init 槽）/ L196（roll 槽）在 `tY-2+6 < 24 && mNoDeep` 时把槽替换为 `StoneLayer.DEEPSLATE`；42 条 site 表挂在 DEEPSLATE 层的内联 `mOres` 上，仅经层内分支（`tScan[5]==tScan[1]` 均为 DEEPSLATE）消费。8 迁移层无一携带 mNoDeep ⇒ 该表对它们在 legacy 干净安装中**确实不可达 = 死代码**，实现者主张成立。
- legacy 深板岩区（对 8 层）的实际行为：普通层替换 + 内联/界面矿，**无** 42 表内容；且 1.7.10 无原版 deepslate，DEEPSLATE 层是 Slate 石层。
- 裁定：宿主侧查表 + 无 site 回退层表是**真实的行为再解释**（现代深板岩区新增 legacy 干净安装不会放置的矿石），但方向与 D093(c) 既定泛化边界、slate 防易燃矿意图一致，且在 D095(a) 中如实披露并给出理由——**保真性可接受，无需改判**。Minor 补充：现代实现对深板岩宿主**不分内/界面**一律先查 DEEPSLATE 表（legacy 仅层内分支消费该表，界面分支走 MAP 且 DEEPSLATE 无 MAP 条目）；该差异被 D095(a) 伞面覆盖但未明说，建议 D095 补一句。

**S2 概率预设推翻 — 属实**
- `CS.java` L120：`U = 648648000` ✓。消费方式：`StoneLayerOres.check` L91 `aRandom.nextInt((int)U) < mChance`（WorldgenStoneLayers L100/L106 传入 aRandom 的重载）✓。构造 chance 全部为 `U/n` 常量（L120 常量表逐项整数除复核：U64=10,135,125、U12=54,054,000、U8=81,081,000、U16=40,540,500、U32=20,270,250、U128 floor=5,067,562、U240=2,702,700）✓。
- 1/128 = 表面指示岩石（WorldgenStoneLayers L92/L179）、1/100 = 随机小宝石（L112/L165），均延后子系统——简报预设确被源码推翻，实现者处置正确。

**S3 切片 36+11 — 属实**
- DEEPSLATE 42 构成独立重数：L62-L97 共 36 条无条件（材料/chance/带/生物群系组/顺序**逐条**与 `StoneLayerOreTables.DEEPSLATE_SITES` 比对一致，含 L63 Diamond 第二位、L75 Redstone 唯一无门控、L72/73 Amber 双线、L92/93 双 limonite）；L98-L103 共 6 条 mod 门控（干净安装 null）。42 = 36+6 ✓。
- 界面 11 线 / 9 有向条目独立核实：L502/L505 bothsides(Limestone,Basalt)、L555/L560 bothsides(GraniteBlack,Marble)、L561-565 **topbottom 单向**(GraniteBlack→Basalt)、L566/L568、L569/L571 bothsides(Zircon) ✓；对 L481-L571 全区间复查，**无其它双端点均属 8 迁移层的对**——闭包主张成立。

**S4 差分逐桶闭合 — 算术精确闭合；量化复核通过；1 处归因错误（B-2）**
- 独立复算 `task8-counts-diff.csv`（325 行）：+146,285 / −2,052 / 324 变化桶 / 净 +144,233；86,461 + 144,233 = **230,694 精确闭合** ✓。原始文件独立求和：task7-counts-a = 86,461（1,194 桶）、task8-counts-a = 230,694（1,282 桶）✓。
- 抽查大增量桶（>5 个，counts-a vs task7 双向核对）：lead@forest 0→14,736、hematite@forest 0→14,026、small_lead@forest 0→13,206、redstone@forest 0→9,687、amber@forest 0→3,200、zircon@forest 178→604 ✓ 全部一致。
- redstone 独立量化复算：U16（1/16）× 带 −60..−44（21 层）× 169×256=43,264 列 ≈ 56.8k，再乘表序在 redstone 之前 13 个 U64/U32 site 的累计先占 ≈ ×0.75 → **≈42.6k，实测 42,763（normal 22,417 + small 20,346，聚合精确等于报告值）**——数量级与机制归因双双确认。报告自评「未解析复算」的缺口由本审查补上。
- 损失侧：192 个损失桶全在 y<0 深板岩段（minY=−64：141 桶 −1,816；minY=−32：51 桶 −236），最大 deepslate_copper_ore@forest −498，与同 step 次序交互归因一致 ✓。
- ❌ **归因错误**：报告「diamond +57（granite_black→basalt）」——+57 桶为 `deepslate_diamond_ore@jungle`，jungle 门控正对应 **DEEPSLATE 表 L63 site（JUNGLE/VOLCANIC）**，而界面 diamond 是无门控的；反证：同一 gb→basalt 界面对上的 graphite（U8 = 8× 概率）增益为 **0**，故 +57 不可能来自该界面对。见 B-2。

**S5 8 材料 T120 逐字 — 全部属实**
- MT.java 原文核对：Amethyst 8313（SiO2 4/Fe 1，166,120,241,127）✓；Topaz 8306（Al2O3 5/SiO2 3/F 2/H2O 3）✓；BlueTopaz 8307（同 Topaz，123,150,220,127）✓；Tanzanite 8308（15/18/4/3/4，64,0,200,127）✓；Mithril 8678（Pt 2/Ma 1，100,140,250；`heat(Pt)` 复制铂点 → 现代 2041/4098，GeneratedBulkMaterials L128 确认；Ma=Magic 为 MT.java L539 虚构元素，D081 先例引用正确）✓；DiamondPink 8424（C 4，240,160,160；`heat(4200, C.mBoilingPoint)` → 4300，MT L392 碳沸点核实）✓；Brown/YellowLimonite 9106/9137（Fe 1/H 1/O 2，`heat(1523)` 单参 → 沸点 2×1523=3046，OreDictMaterial L906-913 语义核实；BogIron 别名 → zh「沼铁矿」）✓。`pink_diamond` id 合规。

**S6 界面 site 线「9 有向对」双向性 — 保真**
- `bothsides` = 两次有向注册（StoneLayer L144-146）、`MAP.get(top,bottom)` 有向（L163-171）✓；迁移表 bothsides 双向各持 site 副本、topbottom(GraniteBlack,Basalt) 单向，`basalt→granite_black` 查空由代码与测试双重锁定 ✓。

**S7 D094→D095 让位 — 合规**
- main 上 D094 归属 W-F1（审查包内 main 侧 DECISIONS.md 上下文可见「D094 — W-F1 Overworld surface rocks」）；D095 头部明记让位理由（CLAIMS 重编号规则）✓。

## B. 代码质量

- **Important B-1｜tScan 窗口锚点整体偏移 +1（实现 + 文档双重失真）**
  依据：legacy `WorldgenStoneLayers` L75-78 init 于 `k-2`、主循环自 tY=1 起、L193-194 roll 注入 `L(tY+4)`——归纳可得处理块 Y 时的不变式为 **`tScan[k] = L(Y+k−3)`**：`tScan[3]=L(Y)`（当前层，实现者自己的注释也承认这一点）、`tScan[1]=L(Y−2)`、`tScan[5]=L(Y+2)`、`tScan[0]=L(Y−3)`、`tScan[6]=L(Y+3)`。而 `Gt6StoneLayerFeature` 的 window 初始化为 `minY+k−2`、roll 注入 `L(y+4)`（即 window[k]=L(y+k−2)），并传入 (window[0], window[1], window[5], window[6]) = L(Y−2), L(Y−1), L(Y+3), L(Y+4)。
  后果：界面判定比较 L(Y+3) vs L(Y−1)（legacy 为 L(Y+2) vs L(Y−2)，对称 ±2），宽窗 small 判定比较 L(Y+4) vs L(Y−2)（legacy L(Y+3) vs L(Y−3)）——界面矿柱相对地层边界**上移 1 格且窗口不对称**，未记录为 intentional difference；同时 selector javadoc / D095 Context / WORLDGEN_MODEL / 报告把「tScan[5]=Y+3、tScan[1]=Y−1、tScan[6]=Y+4、tScan[0]=Y−2」当作 legacy 事实陈述，与源码矛盾（文档数字失真 = Important）。修复：window 锚点改为 `k−3`/roll `y+3`（或等价地传 window 前移一位），同步四处文档，重跑两测出新 digest。
- **Important B-2｜报告差分归因事实错误**：「diamond +57（granite_black→basalt）」错误——该桶为 DEEPSLATE 表 L63 jungle site 的产物；同界面对的 graphite（U8）零增益构成内部反证。会误导后续批次对界面对实际产出的判断。修复：报告勘误（+57 归 DEEPSLATE 表；gb→basalt 界面对本批实测约零产出）。
- **Minor M-1**：现代深板岩宿主不分内/界面一律先查 DEEPSLATE 表（legacy 仅层内分支消费）；被 D095(a) 覆盖但建议补一句明示。
- **Minor M-2**：`StoneLayerOreTables` javadoc 对 6 个 mod 门控槽的行号表述混乱（"DeepIron L104... precisely L98-L103"）；实际 L98-L103。
- **Minor M-3**：报告措辞：「coal/copper/sphalerite +7-9k」中 copper 实为 9,150；「lead/hematite +28,9xx」中 hematite 实为 27,391（lead 28,939 属实）。
- **Minor M-4**：RandomSource 匿名桥只覆盖两个消费操作（实现者已自评披露）；建议加注释声明契约。
- 结构/边界：core 新文件零 MC/NeoForge import ✓；record 校验、不可变 List/Set、宿主感知放置 + 失败回退镜像 legacy `placeBlock` 失败语义 ✓。

## C. 文档核对

| 文档 | 结果 |
|------|------|
| DECISIONS D095 | 数字全部复核：U/n 常量、36/6/42、11 线/9 有向、8 primaries、332→348（117×2+114 ✓）、digest/230,694 ✓；**Context 中 tScan 窗口描述继承 B-1 的事实错误（Important）**。 |
| LEGACY_MAPPING | 新行（W-F2）符号/行号/取值与 legacy 原文一致 ✓；D093 行延后句修正准确（task 8 已交付项移出 deferred）✓。 |
| PARITY_MATRIX | 岩层行 332→348、36 site、9 有向、19 tag、延后清单——与产物一致 ✓。 |
| WORLDGEN_MODEL | task-8 段数字一致 ✓；同样继承 B-1 的窗口描述（Important，随 B-1 一并修）。 |
| CLAIMS / 报告 / summary JSON | 认领 afa4421；报告 +146,285/−2,052/324 桶/192 损失桶/digest/26.6s/26.1s 全部与 `task8-summary.json` 及独立复算一致 ✓；例外 = B-2 的 diamond 归因。 |

## 结论

- 简报 5 项 + 七项特别核：**12/13 通过**；B-1（窗口偏移）为机制核实项内的实质偏差。
- 总体判定：**DONE_WITH_CONCERNS 维持，合并前建议一轮 fixer**：① B-1 代码锚点 + 四处文档 + 重跑两测出新 digest/差分表；② B-2 报告勘误。Minor 四条进账本延后。
- 值得肯定：差分闭合数字经三通道（diff CSV、两份 counts-a、summary JSON）独立复算全部精确；redstone +42,763 由本审查完成实现者遗留的解析量化复核（预测 ≈42.6k）；「死代码」与「概率预设推翻」两个关键主张均经 legacy 原文独立证实。
