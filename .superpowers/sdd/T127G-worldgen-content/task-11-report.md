# Task 11 报告 — 条件门控矿 + 延后项收口裁定（T127G-W-CLOSEOUT）

- 分支：`agent/dsh-glm/t127g-w-closeout`；认领 f4f4376；实现提交 **7f921d42**（+CLAIMS/报告收口提交）。
- 状态：DONE_WITH_CONCERNS（见自评 3）。

## 1. 裁定账本（本批主体）

`migration/generated/t127g-deferred-adjudication.json`，217 条，生成器 `tools/migration/scripts/generate-t127g-deferred-adjudication.ps1`（幂等、字节确定：两次运行 SHA-256 均为 `aa2227f1e39d4f88ec0bf98bed09a49de251346dee4a343ec211ff91edb9e6e8`；CRLF→LF 归一、UTF-8 无 BOM、键排序）。生成器内置断言：所有类别计数对 `worldgen-audit.json` 与钉定旧源实测，任何漂移即中止。

裁定分布（实测）：

| 裁定 | 条数 | 构成 |
|---|---|---|
| MIGRATED_NOW | 6 | nikolite（L875，`!MT.Nikolite.mHidden` clean-install 为真）+ 5 个已注册 GEN_GEMS 旗标材料 sapphire8304/topaz8306/blue_topaz8307/tanzanite8308/amethyst8313（L878 循环参数 5/250/1） |
| DEFERRED-MATERIAL | 48 | 旗标普查未注册 36（逐条 unlockMaterial，双遍 MT.java 扫描：7 个旗标工厂 48 调用点 + 13 直挂行 = 61，25 注册/36 延后；Sugilite 反抽查不带旗标）+ 岩层精选 7（FluoriteWhite L239/Bromargyrite L262/Dioptase L286/Dolomite L297/Phosphorite L380/PhosphorusRed L381/Alexandrite L402）+ 岩层分组余额 3（96/31/85，对账 123 adds）+ 深海矿墩 MnO2/Pyrolusite 2（D097(b)） |
| DEFERRED-MACHINE | 12 | 泉 TE 无限复涌 L77-109 / 泉指示草 D096(d) / 基岩矿地板方块 L141-142 D091(b) / 指示花 L147 D091(b) / 岩层指示岩 1/128 / 随机小宝石 1/100 / setNoDeep L367/369/371 / 树生长/树胶/枫糖 D097(d) / 浆果 / glowtus 光 / 小矿砾石/沙/地狱岩/末地石宿主 D092(c) / 自定义槽模板 L775/883/928 —— 各带依赖批次指针 |
| PHASE_13_COMPAT | 151 | 21 mod 门控小矿（AA/AE/ARS/HEX/TC/IHL 名称映射；AE 注明 1.21.1 NeoForge 后继存在待 PHASE_13 复评）+ ancientdebris 门控反转特例（1.21.1 原版自带 → 忠实翻译为不注册，parity by absence）+ 小矿异维度 15（nether 三连 niter/efrine/cinnabar 标 W-I）+ 大矿脉异维度 9 + 基岩矿异维度 13（纯地狱系标 W-I）+ 基岩矿 HEX 条件 1 + vanilla 式矿 35（全 GEN_TWILIGHT）+ 泉 9（nether lava 标 W-I）+ 地表岩石 10 + 蜂巢 9（注实体域）+ TC 植物 5 + 地狱装饰 3（W-I）+ 石团模板 4 + 默认关闭注册 8（石团 overworld/nether 模板 + pit.clay.red + center.* 5，parity by absence/配置面批次）+ 深板岩 mod 槽 6（L98-L103）+ GEN_FLOOR 含 Nether（CS L966，W-I）+ stonelayers 外维伞 1 |

## 2. 实现（仅 MIGRATED_NOW 6 条）

- `SmallOreMaterials.NIKOLITE`：T120 锁定（MT.java L1541）：uumMcfg Sodalite 5/Cu 3/SiO2 1/Ar 1（Ar 未注册，D081 组件先例）、heat(1500,3000)、RGBA(60,180,200,255)、tags 仅 ORE_FORMS+DUST_FORMS。
- `OverworldSmallOres`：+nikolite(−54,−24,4)（10/40/4 经 y−64），置于 sulfur 后；5 宝石按 legacy id 升序插入（ruby 后 sapphire；green_sapphire 后 topaz/blue_topaz/tanzanite；peridot 后 amethyst）。小矿 57→63。
- `StarterTranslations`：zh_cn 尼古拉石（legacy Electrotine/Teslatite 别名不迁，T120 身份政策）。
- 涟漪计数锁全部实测更新：ore blocks 358→372（123 families×2 + 126 small）、材料注册表 149→150、form items/tags 883→889、item states 6,130→6,149、lang keys 6,141→6,160、self-drops 2,960→2,974、texture profiles 149→150；审计 tracked 集亦更新（WorldgenAuditPolicyTest 358→372）。
- 文档：DECISIONS **D098**、PARITY_MATRIX（small-ores 行推进 + 新增裁定行）、LEGACY_MAPPING（small-ore/bedrock 行推进 + 新增裁定总行）、CLAIMS DONE。

## 3. 验证（全部实测）

- 生成器两跑字节一致（SHA-256 相同，217 条，全部类别断言通过）。
- `gradle test build` 全绿 **两次连续**（core 310 / neoforge 217 tests）。
- runData 两跑：第二跑生成树 SHA-256 与第一跑相同（`35ae8610…`）。
- 世界生成审计重基线（qa/run-worldgen-audit.ps1，pwsh7）：固定种子 602,214,076,000、169 chunks × 2，digest 逐位一致 `1e5c265f5ae7f5f4fd044399f837f6cb1be6296a3cddfba12fbd996961ebb09b`（task-10 基线 970d9167… 因 +6 小矿而变化，GT6 矿石 352,806→353,587，+781），0 原版目标矿石，泉体 3,336 / 装饰 103,819 不变，配置 digest 不变 `2e6f3b0f…`，全部硬门通过。

## 4. 对计划的两处勘误（以旧源实测为准）

1. **Dolomite 行号**：计划写 L300，实测 L300 为 `MT.Bone`；Dolomite 自有层注册首见 **L297**（L297-299），账本已按 L297 记录并在生成器内注释勘误。
2. **DEFERRED-MATERIAL=48 的构成**：计划算式 36+8+3+1 中 curated 为 7 而非 8；闭合为 36+7+3+**2**（pylon 为 MnO2 与 Pyrolusite 两条，D097(b) 原文两材料并列）。总数仍为 48，不变。

## 自评

1. **合规清单**：①裁定账本机器可读+脚本幂等 ✅；②四类裁定全覆盖（217 条）✅；③AncientDebris 反转裁定明确 ✅（parity by absence，含 GEN_NETHER/GEN_MARS 越域注记）；④DECISIONS/PARITY_MATRIX/LEGACY_MAPPING/CLAIMS ✅；⑤gradle test build 全绿 ✅；⑥本批新增世界生成仅 6 条 MIGRATED_NOW ✅；⑦core 无 MC/NeoForge import ✅（verify 门禁过）；⑧报告+自评 ✅；⑨分支提交+push ✅；⑩未开 PR、未做 Task 12/T127H ✅。
2. **偏离与原因**：(a) Dolomite 行号与 pylon 条数两处按旧源实测修正（见 §4），均在生成器内留痕；曾把「5 宝石+loop 说明条」误计 MIGRATED_NOW=7，生成器断言当场拦截后删除说明条（宝石条自身已引用 L878）；(b) L99 深板岩 nikolite 槽（`!mHidden`，clean-install 为真）随 deepslate-mod-slot 组归 PHASE_13_COMPAT——计划如此规定，但严格说该槽条件为真、材料今已注册，深板岩表补全批次应优先处理（已在 D098 与账本 rationale 披露）；(c) nikolite zh_cn 定名「尼古拉石」为音译（community 翻译库无此词条，属 T127H 术语终审范围）。
3. **已知风险点**：(1) 深板岩 nikolite 槽的组级裁定（上述 b）最可能被挑战；(2) 岩层分组余额 96/31/85 是计数锁而非逐条枚举（计划授权，账本记录推导式），verifier 复核时需对 D093-D096 切片数字；(3) 审计运行需 pwsh7（Windows PowerShell 5.1 读 UTF-8 无 BOM 脚本会解析失败——qa 脚本既有事实，非本批引入；生成器脚本自身为 ASCII、5.1 可跑且已实测）。
4. **改进建议**：(1) qa/run-worldgen-audit.ps1 首行的目录守卫在 build/worldgen-audit 缺失时直接 Resolve-Path 失败，建议改为 New-Item -Force 后再校验；(2) 简报/计划中的行号引用建议交付前用 rg 抽查（本批 Dolomite 一处漂移即源于此）；(3) PowerShell 5.1 多行命令参数换行会解析失败（本次实测踩坑），CONVENTIONS §8 可补一条「PS 脚本命令调用单行化」。

## Fix round 1 (verifier I-1 / I-2)

- **I-1**：修正生成器 section 21 两处 legacyRef.file 路径笔误——MultiTileEntityFluidSpring.java → src/main/java/gregtech/tileentity/misc/，WorldgenOresBedrock.java → src/main/java/gregapi/worldgen/（与 legacy-reference 实际路径及 LEGACY_MAPPING L111/L118 一致）。重新生成账本，两次运行字节一致，新 SHA-256 `55435a7aaa59a18fe27f2cf6ad41daea60733d24fe2bc67ce26cc3593a28b75f`（Windows PowerShell 5.1，217 条，各类计数不变 6/48/12/151）。
- **I-2**：D098 两处 ancient-debris gate 行号 L836 → L852；D098 evidence hash 同步更新为上述新 SHA。
- **验证**：gradlew.bat test build BUILD SUCCESSFUL（48 tasks: 14 executed, 34 up-to-date，含各 verify 门禁）。无其他改动。
