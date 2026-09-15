# T127G-W-I2 独立验证评审（task 12：下界基岩矿批）

- 验证者：独立 verifier（未参与实现）
- 日期：2026-08-25
- 分支/HEAD：`agent/dsh-glm/t127g-w-i2` @ `57de148e`（已推送）；diff base = merge-base origin/main（含 W-I1 merge 15e32026；569 文件 +15293/−207，其中 W-I1 与 datagen 波动占大头，W-I2 主体 = 354aebd5 + 两项仓内修复 2c54c993/57de148e + CLAIMS 773be70d）
- 结论：**APPROVED_WITH_FOLLOWUPS**（无 Critical / 无 Important；修复轮数 0）

## A. 强制复跑证据（全部独立执行，非转述）

| 项 | 声明 | 独立复跑结果 | 判定 |
|---|---|---|---|
| gradle test build（CONVENTIONS §4 直连 gradle.bat） | 全绿，core 326 / neoforge 223 | `test build` BUILD SUCCESSFUL（41s）；随后 `--rerun-tasks` 强制全量重跑 core+neoforge 测试再全绿（2m39s），XML 汇总 **core 326 / neoforge 223，failures 0 / errors 0** | ✅ |
| runData 双跑零 diff | 第二跑 written: 0 | 两次独立 Gradle 调用，各跑后与快照 `diff -ru` 均 0 差异，tracked 树 0 脏 | ✅ |
| Overworld digest | `1e5c265f…` 与 D098 基线逐位一致 | 本机 pwsh 审计通道（169 区块、a/b 双跑）reproduce `1e5c265f5ae7…bb09b`，config digest `2e6f3b0f…` 亦与归档一致 | ✅ |
| Nether 终态 | `049576ed…` 双跑一致 | 独立复跑 a/b 双跑均 `049576edd…d665a`，block_totals 逐块一致 | ✅ |
| Nether 差分闭合 | +82/+295，−1 cinnabar | 归档 CSV（final-a vs baseline-a）重算：仅 3 行差 — `netherrack_small_nether_quartz_ore` +295、`netherrack_nether_quartz_ore` +82、`netherrack_small_cinnabar_ore` 635→634（−1）；总数 3924−3548=376=377−1；**我方全新复跑的 final block_totals 与归档 final-a 完全一致（295/82/634）**，闭合成立 | ✅ |
| 账本生成器 | SHA `ce678267…` 双跑一致，13/144 | 双跑均原样写回，SHA `ce678267dca0…06aaa` 与提交零差异；217 items，MIGRATED_NOW 13 / PHASE_13_COMPAT 144 / DEFERRED-MATERIAL 48 / DEFERRED-MACHINE 12 | ✅ |
| 7 项翻转 | 6×boax-ore.bedrock.* + cs-gen-floor-nether | diff 逐条核对：6 条纯 Nether + cs-gen-floor-nether，计数 6→13 / 151→144 | ✅ |

### 概率预算故事复核

netherquartz 遗留概率 2000（Loader_Worldgen.java L762，现代目录同值 2000，测试锁死）→ 每区块 1/2000；169 区块 λ=0.0845，P(X≥1)=1−(1−1/2000)^169≈**8.1%**。观测到 1 个矿床落在上尾预算内，且矿床块结构（82 正常 + 295 small ≈ 1/6:2/6 比例 + trail 全 small）与单矿床期望吻合。−1 cinnabar：新 feature 插入 underground_ores 步骤改变了同步骤后续 feature 的随机消费顺序，属确定性 feature-order 交互（双跑可复现、幅度 1 块、已在 D100 披露）——判定为**可接受的已知交互，非泄漏**。

## B. Legacy 保真抽查（legacy-reference@3703e403 原文核对）

- Loader_Worldgen L725-L757（33 GEN_FLOOR）+ L758-L763（6 纯 Nether）：逐条对照前 ~12 条 + 全量由 NetherBedrockOresTest 39 条 verbatim 锁（概率/花对/顺序全中，含 legacy 同名双 stibnite 的 arsenopyrite(8000,B0)/stibnite(4000,B1) 处理与 D091 Overworld 目录一致）。✅
- CS.java L966：GEN_FLOOR 数组确实含 GEN_NETHER → 33 条复制语义成立。✅
- WorldgenOresBedrock L141-236：每区块 nextInt(prob)==0、6×6 地板 1/6 正常+2/6 小矿+强制中央大矿、D1/D2 muffin、trail 随机游走至 waterLevel、**L192 DIM_NETHER→Blocks.netherrack（无 deepslate）**——现代侧 OreBlockResolver NETHERRACK 车道 + 无 deepslate 泄漏（审计 Nether 窗 deepslate 计数 0）。✅
- WD.java L429-430：waterLevel = hasNoSky→31 ✅（`NetherWorldgenSemantics.WATER_LEVEL=31`，NETHER 维度显式传入，其余维度 getSeaLevel 不变）；L740-779 setOre/setSmallOre 的 netherrack 精确车道与 modern resolver 一致。✅
- 地板锚定 = getMinBuildHeight（y0），y127 天花板不参与（与 legacy generateVein 一致）；指示花仍延后（Palette.NONE 哨兵仅作无损表示）。✅
- 材料 ID/颜色对 MT.java L1537-1556：Firestone 8342 / Glowstone 8341 / Gloomstone 8456 / NetherQuartz 8346 / VoidQuartz 8457 全对。✅

## C. 文档/数字核对（verifier §C 强制节）

- D100、LEGACY_MAPPING L162、PARITY_MATRIX L65/66、CLAIMS W-I2 行、D098 账本：逐段读，数字（39/33+6/461/156/925/6,268/3,063/13/144/217/31/水线）与实测/测试锁一致（461=Gt6BlocksTest:49、156=StarterMaterialsTest:63、925/3063/6279 均有测试锁且全绿）。无事实性数字错误。✅
- core 零 `import net.minecraft`（grep 0 条 + Gradle 门禁在本次 build 中通过）。✅
- 审计维度参数化：AUDITED_DIMENSIONS fail-closed（未知维度 violation）、Nether 立场（原版下界矿不追踪/允许、Overworld 家族不得泄漏、GT6_REPLACEMENT 需有载体、无矿脉身份）与 D100 文本一致；NEther_GOLD_ORE 仅在 Overworld 断言缺席，digest 仍覆盖。✅

## D. 五项自评关注裁定

1. **两项仓内修复（超范围但必要）— 批准（ratify，不要求 revert/split）**
   - 2c54c993 lineSeparator→LF（6 生成器）：CONVENTIONS §8.5 明文；Linux 侧输出本就是 LF（行为不变），Windows 侧由"必然 stale"变为与 tracked 一致；本次 build 中 5 个 verify 任务全绿佐证。行为保持。✅
   - 57de148e 客户端异常 grep 收窄：原 `Exception.*gt6modern` 会误杀 vanilla BlockStateModelLoader WARN（历史上靠 55s 提前击杀掩盖）；新口径保留 FATAL|ModLoadingException|Failed to load mod。**注（follow-up F3）**：收窄后含 gt6modern 帧的非致命异常不再触发失败，建议后续以显式 WARN 白名单恢复更强口径。`GT6_ACCEPTANCE_CLIENT_SECONDS=300` 是脚本既有 env（qa/run-acceptance.sh:16），非仓内改动。✅
2. **低功效 Nether 窗（169 区块 1 矿床）— 可接受，需 follow-up（F1）**：最高概率注册 λ≈0.084，多数注册在本窗内期望 ≪1，窗口只能验证"通道 + 单矿床结构 + 差分精确性"；重基线时扩窗（如 96×96 区块）留给后续批次，实现者已如实披露。
3. **W-I1 的 3 条小矿账本行未翻 — 可接受，归 codex/控制者（F2）**：`smallax-ore.small.niter/efrine/cinnabar` 仍 PHASE_13_COMPAT 而实现已上线；W-I2 不代翻符合范围纪律，但账本与现实不一致应由 W-I1 owner 或控制者收口。
4. METALLIC 占位纹理族 + 3 个英文回退译名 → T127H（已声明，非本批范围）。接受。
5. muffin 无矿格石改写分支（legacy GENERATED_NO_BEDROCK_ORE 体替换）延后——D091/D100 一致，接受。

## E. 发现清单（分级）

- **Critical**：无。
- **Important**：无。
- **Minor**（不阻塞，进账本）：
  1. Nether final 与 baseline 的 `configuration_digest` 相同（c68817…）——该 digest 对 biome modifier 数据包不敏感，不能单独作为"基线 vs 终态"证据（真正证据是 deterministic_digest 差分）；建议在 D100 或审计文档注明其覆盖范围。
  2. `counts.csv` 缺 nether_quartz 桶行（summary.counts 其实含）——实现者已披露，疑写入器 tracked 子集逻辑，留待查。
  3. Windows 下审计 pwsh 脚本必须用 pwsh 7（powershell 5 对无 BOM UTF-8 中文按 GBK 解析直接 parse error）；建议 README/脚本注释标注。
  4. 验收口径措辞：勘察 §5 应明示"概率×区块数预算允许二项上尾（单矿床观测合法）"（实现者改进建议 1，技术内容成立，采编归控制者）。

## F. Follow-ups（非阻塞）

- F1 Nether 审计扩窗重基线（下批 worldgen 批次顺带）。
- F2 W-I1 三条账本行翻转收口（codex/控制者）。
- F3 run-acceptance 客户端口径后续以白名单方式再收紧。
- F4 T127H：461 块资产截图/模型复核 + 3 个中文译名。

## 结论

七项验证 mandate 全部独立复跑通过；legacy 保真抽查全对；文档数字零失真；两项超范围仓内修复行为保持、批准保留。**APPROVED_WITH_FOLLOWUPS**（F1-F4）。
