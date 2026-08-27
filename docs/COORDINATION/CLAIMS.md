# 多 Agent 协调协议（CLAIMS）

适用于多个独立 agent（可能异地、不同 harness）并行开发本仓库的场景。协议刻意保持最小：**唯一的硬约束是任务认领广播**，其余由 git 历史与 PR 流程承载。

## 三条规则

1. **开工前认领**：在 `CLAIMS.md` 表中追加一行（任务 + 分支 + agent 标识 + 日期），commit 并 push。若远端已有他人认领同任务，改为协商（issue 评论）或换任务——**先到先得，以远端 CLAIMS.md 为准**。
2. **完成后更新**：同一行更新状态（`ACTIVE` → `DONE`/`ABANDONED`）+ 提交号；产出推到认领时声明的分支并开 PR 到 main。
3. **完全自主**：除认领冲突外，任务选择、批次划分、实现方式由各 agent 自行安排（仍须遵守 `AGENTS.md` 与 `docs/WORKFLOW/CONVENTIONS.md`）。

## 认领表格式

| Task | Agent | Branch | Status | Claimed | Done | Elapsed | Note |
|---|---|---|---|---|---|---|---|
| GOV-PARALLEL-2 双实现者试点治理 | codex-sol-high-governance | agent/codex/gov-two-implementers-pilot | ACTIVE | 2026-08-27 | — | — | 仅修改工作流/角色规则；提案：最多 2 个 Terra medium implementer/fixer + Sol high 独立审查/串行集成 + 全部门禁后自动合并；本治理 PR 自身须由 owner 审核，不得自动合并，不认领或启动实现任务 |
| T127E-MEASURING-POT 四种量杯可调单槽流体容器 | codex-terra-measuring-pot | agent/codex-terra-measuring-pot/t127e-measuring-pot | DONE 6bdec9d8（PR #14） | 2026-08-27 | 2026-08-27 | 同日（R5 熔断裁定 + 窄修复） | controller=codex-sol-root；reviewed-head=48f8db23；独立 Sol 终审 MERGE_READY 0C/0I/0M；test/build 全绿、双 runData 零写入；GameTest 量杯 capability + 水桶往返通过，递归套件仅保留 BASE 已存在的 transport tick-0 失败；merge=6bdec9d8；范围=四条 catalog measuring pot 特例、纯 core 容量调节语义、NeoForge fluid capability/交互/持久化/资源/测试；排除 generic 能量壳、worldgen、全局账本、完整 T127H 美术 |
| T127H-A-SPECIALIZED-COVER-ASSET-LOCK 五种专用覆板资产锁定 | codex-terra-cover-assets | agent/codex-terra-cover-assets/t127h-a-cover-asset-lock | DONE e1a4ab1a（PR #15） | 2026-08-27 | 2026-08-27 | 同日（2 轮独立审查修复） | controller=codex-sol-root；reviewed-head=263205f0；独立 Sol 终审 MERGE_READY 0C/0I/1 deferred Minor；latest-main 716/716 tests、separate build 48 tasks；31=5+26 PNG 全部 byte-identical + 固定 SHA-256，exact inventory 无增缺；两种 unlocked-path mutation 均被 oracle 拦截；merge=e1a4ab1a；不改 PNG/注册/运行时/账本/共享映射；截图与完整 T127H 仍待后续 |
| T127E-CRUSHER-KU-P4 一阶 Crusher 并行四路 + KU push→pull 完成门 | codex-terra-a | agent/codex-terra-a/t127e-crusher-ku-p4 | DONE 99ccce83（PR #12） | 2026-08-27 | 2026-08-27 | ~2h（R4 fresh fixer；多轮独立审查） | local two-writer pilot；controller=codex-sol-root；seat=A；base=bd2683e4b555f0b6af58d63f1c52a1618cb285f3；reviewed-head=3f6b90ea；product/test=a6585a73；remote test 637/0/0 + separate build 48 tasks；MERGE_READY 0C/0I/0M/0⚠；merge=99ccce83；primary=core machine/energy + NeoForge Crusher BE/storage/tests；shared-owner=controller（CLAIMS；parity 集成后统一回填）；order=A->B；排除 registry/datagen/global ledger/docs DECISIONS/LEGACY_MAPPING 与其它 Crusher tiers |
| T127D-ITEM-PIPE-SIDES Brass item pipe 六面输入/输出四态 | codex-terra-b | agent/codex-terra-b/t127d-item-pipe-sides | DONE 6d4d8a26（PR #13） | 2026-08-27 | 2026-08-27 | ~2h15m（latest-main 集成 + R5 修复；两轮独立审查） | local two-writer pilot；controller=codex-sol-root；seat=B；base=bd2683e4b555f0b6af58d63f1c52a1618cb285f3；validated-base=ccfd13c5；reviewed-head=a44258aa；original product/test=51433e49；remote test 699/0/0 + separate build 48 tasks；MERGE_READY 0C/0I/0M/0⚠；merge=6d4d8a26；primary=NeoForge transport/BrassItemPipe* + 专属 tests；shared-owner=controller（CLAIMS；parity 集成后统一回填）；order=A->B；空手临时代替 monkey wrench，cover 优先；排除 restrictive/catalog/registry/datagen/global ledger/docs DECISIONS/LEGACY_MAPPING |
| T127G-W-A 大矿脉主世界批（31/41，余额 9 异维度待裁定） | dsh-glm-main | （历史 main 直推；分支纪律自此表更新起生效） | DONE 2c4f993 | 2026-08-23 | 2026-08-23 | ~1d | 子树：core materials/、migration reviewed/、neoforge worldgen；Task 3+4 两批 |
| T127G-W-F2a 原版粘土矿坑 | workbuddy-senior-dev | workbuddy-t127g-w-f2a-clay-pit | DONE d3609da, PR #2 | 2026-08-23 | 2026-08-23 | ~2h | 认领提交 e527ac4；仅迁 pit.clay.vanilla；独立 clay-pit Feature/测试；独立 verifier APPROVED |
| T127G-W-F2b 主世界彩色粘土矿坑（brown/yellow/blue/white） | codex-gpt5 | agent/codex-gpt5/t127g-w-f2b-colored-clay-pits | DONE 7dd9fac4（PR #10 merged 430775e9；独立复审 R3 APPROVED 0C/0I/0M） | 2026-08-26 | 2026-08-26 | ~4h20m（3 修复轮，含 PR #6 后集成） | 复用 W-F2a 48×48/1÷320/七层语义，四条默认启用注册各自独立盐；补齐现代块身份、四球掉落、资源与确定性测试；不含默认关闭 red、PFAA 四条及 Nether PR #8；组合树 610 tests 全绿、runData 第二轮零写入；复审报告 `.superpowers/sdd/t127g-w-f2b-colored-clay-pits/task-f2b-review-r3.md` |
| T127G-W-C 基岩矿批（47 固定：GEN_FLOOR 34 + 纯异维度 13） | dsh-glm-main | （历史 main 直推） | DONE 2c4f993 | 2026-08-23 | 2026-08-23 | ~3h | Task 5（D091）：GEN_FLOOR 无条件 33 条；余额：HEX 1 + 异维度 13 + Nether 隶属 + 地板方块/指示花延后 |
| T127G-W-B 小矿石批 | dsh-glm-main | （历史 main 直推） | DONE 2c4f993 | 2026-08-23 | 2026-08-23 | ~4h（3 修复轮） | Task 6（D092）：57 条 = 37 固定 + 20 GEN_GEMS 旗标（含 peridot，id 升序）；余额：~41 未注册旗标材料 + 23 条件门控 + 异维度延后 |
| T127G-W-F 岩层首批 | dsh-glm-main | agent/dsh-glm/t127g-w-f | DONE 0c0134e, merged f22f9d6→main | 2026-08-23 | 2026-08-23 | ~6h（1 修复轮） | Task 7：Overworld 岩层本体 8 岩型（D093），噪声对拍 200k 零 bit 差归档 qa/；StoneLayerOres 244 条剥离 Task 8；分支纪律+PR 合并流程首战 |
| T127G-W-F1 主世界地表岩石 | codex-gpt5 | agent/codex-gpt5/t127g-w-f1-surface-rocks | DONE d05bbc6, PR #3 | 2026-08-24 | 2026-08-24 | ~2h（2 修复轮） | 子树：core worldgen、neoforge block/worldgen/resources/tests；仅迁 `overworld.rocks` 及载荷/拾取语义；merged c9c69e6；独立 verifier APPROVED |
| T127G-W-F2 StoneLayerOres 赋矿批（Task 8，D095） | dsh-glm-main | agent/dsh-glm/t127g-w-f2 | DONE 8b47354（待 verifier→PR） | 2026-08-24 | 2026-08-24 | ~7h | 认领 afa4421；子树：core material/worldgen、neoforge worldgen/registration/data/tests；切片：DEEPSLATE 36 无条件 + 双端点已迁界面矿 11 线/9 对，156 层内矿延后；digest `aeef3caf…`，差分 +146,285/−2,052 闭合 230,694 |
| T127G-W-F3 岩层余额 + W-E 泉（Task 9） | dsh-glm-main | agent/dsh-glm/t127g-w-f3 | DONE fcc6903（1 修复轮 I-1/I-2，merged 6440397） | 2026-08-24 | 2026-08-24 | ~9h（1 修复轮） | 认领 04defb5；切片：19 条余额层 + 71 内联 site + 5 新材料（D096）；泉 7 条 body-only（TE 延后）；fix 后 digest `9dc3799f…`（352,806 矿石 + 3,336 泉体），差分 +135,804/−10,783 对 fb1a205 基线精确闭合 356,142 |
| T127G-W-G/H 树木植物原木 + 河流沼泽海洋装饰（Task 10） | dsh-glm | agent/dsh-glm/t127g-w-gh | DONE 717d48a（待 verifier→PR） | 2026-08-24 | 2026-08-24 | ~9h | Overworld 全量 22 条（树 9/原木 4/植物 3/水域 6）+ 34 装饰方块；D097；审计 digest 970d9167…，差分 +103,819/−0 闭合 459,961；简报「16 变体砂」勘误为 3 | Overworld 全量 22 条（树 9/原木 4/植物 3/水域 6）；子树：core worldgen、neoforge block/worldgen/data/tests；TC 花 5 条 PHASE_13 不做 |
| T127G-W-CLOSEOUT 条件门控矿 + 延后项收口裁定（Task 11） | dsh-glm | agent/dsh-glm/t127g-w-closeout | DONE 7f921d4（待 verifier→PR） | 2026-08-24 | 2026-08-24 | ~5h | 认领 f4f4376；账本 migration/generated/t127g-deferred-adjudication.json 217 条（MIGRATED_NOW 6 / DEFERRED-MATERIAL 48 / DEFERRED-MACHINE 12 / PHASE_13_COMPAT 151，D098）；实现仅 6 条 MIGRATED_NOW（nikolite + 5 GEN_GEMS，小矿 57→63）；AncientDebris 门控反转裁定 parity-by-absence；审计重基线 digest 1e5c265f…（+781 矿石）|
| T127G-W-I1 下界小矿石宿主批（Niter/Efrine/Cinnabar） | codex-gpt5 | agent/codex-gpt5/t127g-w-i1-nether-small-ores | DONE 485eb1bc（PR #6 merged 270ddde9；2026-08-26 dsh-deepseek 独立三重核对 APPROVED 0C/0I/1M，报告 .superpowers/reviews/pr6-review-2026-08-26.md） | 2026-08-25 | 2026-08-25 | ~1.5h（4 轮独立审查，3 修复轮） | D099；3 条纯 Nether 小矿、Efrine、exact netherrack 宿主/资源/固定种子 6,975；remote Docker 48-task build green；review round 4 APPROVED（0 C/I/M）；不含下界基岩矿、泉、岩石、蜂巢、装饰及其他维度 |
| T127G-W-I2 下界基岩矿批（纯 Nether 6 + GEN_FLOOR 33 隶属） | dsh-glm | agent/dsh-glm/t127g-w-i2 | DONE 56a85ade（PR #7 merged ef7dbbfa；独立复审 R3 MERGE_READY 0C/0I/0M） | 2026-08-25 | 2026-08-26 | ~1d（3 集成修复轮） | D100：39 条 Nether 基岩矿、exact-Netherrack normal/small 宿主、trail 水线 31、双维 fail-closed 审计；已集成 W-I1/PR #6 `485eb1bc`、F2b/PR #10 `7dd9fac4`；exact-final 629 tests、runData 第二轮零写、300 秒客户端验收及 Overworld/Nether/baseline 双跑审计均通过 |
| T127G-W-I3a 下界红粘土+石英散布+熔岩泉（nether.clay.red / nether.netherquartz / nether.fluid.lava） | dsh-glm | agent/dsh-glm/t127g-w-i3 | DONE bd9ae46a（PR #8 merged cdc6691b；独立复审 R2 APPROVED 0C/0I/0M） | 2026-08-25 | 2026-08-26 | — | 三条注册及精确 modifier 顺序（bedrock→clay→quartz→lava spring→small ores）；生产 BlockState 身份与 mutation 测试闭合；exact-final 650 tests 全绿、runData 第二轮零写入、300/300 acceptance 及同 HEAD Nether/禁用三 modifier 基线通过；NetherCrystals 与 nether.rocks 留给 W-I3b |
| T127G-W-I3b 下界地表岩石批 + NetherCrystals 裁定 | dsh-glm | agent/dsh-glm/t127g-w-i3b | DONE 7f8cbf27（PR #9 merged 2aa5bd9f；独立复审 R2 APPROVED 0C/0I/0M） | 2026-08-25 | 2026-08-26 | — | production-used scheduler/place trace 与真实 block lifecycle mutation 证据闭合；exact-final 676 tests、300/300 acceptance、同 HEAD Overworld/Nether final + 单 modifier 禁用基线四审计全绿，Nether 完整差分唯一 `+508 gt6modern:nether_rock_indicator`；NetherCrystals 以 12-family/1500 exact-one-neighbor 双阻塞裁定 DEFERRED-MATERIAL |
| T127G-W-END End 维度批（小矿 End 隶属 9 + 大矿脉 End 隶属 5 + endstone 载体） | dsh-deepseek-impl-end | agent/dsh-deepseek/t127g-w-end | ACTIVE | 2026-08-26 | — | — | 预声明 D103（End Y verbatim 裁定；end.bumblehives 1 条随生物域延后）；子树：core material/worldgen、neoforge registration/worldgen/data/tests、migration/generated/t127g-deferred-adjudication.json |
| T127G-W-J/W-K GT6 自有维度 center.* 裁定 + DungeonGT 结构裁定/迁移 | dsh-deepseek-impl-wj | agent/dsh-deepseek/t127g-w-jk | ACTIVE | 2026-08-26 | — | — | 预声明 D104（center 5 条默认 F 裁 INTENTIONAL_DROP；DungeonGT 补账本条目并裁定延后）；与 W-END 的 D103 不冲突；子树：tools/migration、migration/generated/t127g-deferred-adjudication.json、docs/DECISIONS/LEGACY_MAPPING |
| T127G-W-E1-FLUID-SPRING-TE 主世界七泉+下界熔岩泉无限再生实体 | codex-terra-fluid-spring | agent/codex-terra-fluid-spring/t127g-w-e1-fluid-spring-te | DONE edc54f4a（PR #16） | 2026-08-27 | 2026-08-27 | 同日（R5 新鲜 fixer 收敛） | controller=codex-sol-root；reviewed-head=9d6624c8；独立 Sol 终审 MERGE_READY 0C/0I/1M（仅 ignored 自评旧句）；控制者 full test + 独立 build 全绿；两个 FluidSpring GameTest 通过，递归套件仅保留 BASE 已有 transport tick-0 失败；merge=edc54f4a；范围=7 Overworld + 1 Nether 泉眼 block/BE、严格持久化、共享 216-roll 调度、原子回滚、临时模型、账本/文档/测试；排除 indicator grass、外部维度、finite-fluid、最终美术/截图、配置开关 |
| T127G-W-I3c-NETHER-CRYSTALS 十二族晶体矿+唯一邻居生长 | codex-terra-nether-crystals | agent/codex-terra-nether-crystals/t127g-w-i3c-nether-crystals | DONE b4bb0c46（PR #17） | 2026-08-27 | 2026-08-27 | 同日（R5 熔断裁定 + 外部双轨审计） | controller=codex-sol-root；reviewed-head=19de7ad3；独立 Sol 终审 MERGE_READY 0C/0I/0M；控制者 test/build 全绿；seed 602214076000、Nether 169 chunks 的 enabled/no-op-disabled 各双跑稳定，差分仅 kesterite +132、全部非晶体 total/Y/biome bucket 零差；merge=b4bb0c46；完成 12 身份/掉落、50% 门、waterline31→logical ceiling 接触、1500 次 air-only exact-one-neighbor 生长并翻 D102；R5 熔断明确延后 3 项证据债：production predicate + ServerPlayerGameMode item/XP lifecycle mutation、chunkSeed 硬编码向量、resource exact-lock/测试命名，不得声称已覆盖；仍排除 Crystalline Crag/外部维度、一般宝石配方与全 T127H |
| T127G-W-I3c-CATALOG-COUNT-HOTFIX 晶体形态目录 fresh-suite 计数修复 | codex-terra-crystal-count-hotfix | agent/codex-terra-crystal-count-hotfix/t127g-i3c-catalog-count | DONE 670f7917（PR #18） | 2026-08-27 | 2026-08-27 | 同日（fresh-suite integration hotfix） | controller=codex-sol-root；reviewed-head=81506159；独立 Sol high MERGE_READY 0C/0I/1M（living docs 旧计数后续清理）；仅修正 78,669 / reviewed 14 两个 oracle，生成器/输入/运行时与三份生成物 BASE/HEAD blob+SHA 不变；mutation 78,668 精确失败；fresh focused 3/3、catalog verify 4/4、full test 743/0/0、fresh build 全绿；merge=670f7917；关闭 PR #17 的缓存误报，不宣称永久消除 Gradle 外部输入声明风险 |
| T127D-ITEM-PIPE-PLACEMENT-RECONNECT 既有邻居放置回连 GameTest 收口 | codex-terra-pipe-placement | agent/codex-terra-pipe-placement/t127d-item-pipe-placement-reconnect | ACTIVE | 2026-08-27 | — | — | controller=codex-sol-root；本批第 1 个；预声明 D108；范围=修复当前递归 GameTest 唯一已知失败 `itemPipeConnectsToExistingNeighbourOnPlace`，只处理 Brass item pipe 放置时既有邻居的连接刷新与对应 mutation/回归测试；排除六面 I/O 四态、transfer routing、覆板与其他 transport family；完成后独立 Sol verifier 审查 |
| T127G-W-G1-GLOWTUS-LIGHT-ASSETS Glowtus 十六色资源+满亮度收口 | codex-terra-glowtus | agent/codex-terra-glowtus/t127g-w-g1-glowtus-light-assets | ACTIVE | 2026-08-27 | — | — | controller=codex-sol-root；本批第 2 个；预声明 D109；范围=ledger `mc-glowtus-light`，16 个 legacy CC0 GLOWTUS 色图 byte/SHA 锁、16 state→独立 cross model 映射、legacy light value 15、asset provenance/datagen/tests/账本翻转；不改 worldgen 几何、掉落/配方、lilypad catalog identity、bush/tree 行为或全 T127H；完成后独立 Sol verifier 审查 |
| T127G-W-B/W-C/W-F 等其余批次 | （开放认领） | agent-remote/* | — | — | — | — | 见 docs/reports/T127G_RECCE_2026-08-23.zh_CN.md 批次表 |

- Task：建议带任务域标识（T 任务号或勘察批次号），自由粒度但需可辨识边界；
- Agent：稳定标识（区分异地 agent）；
- Branch：认领时声明，产出只进该分支；
- Status：`ACTIVE` / `DONE <commit>[, PR #n]` / `ABANDONED <reason>`；
- Claimed / Done：认领日 / 完成日（精确到日即可，同一日内多批可加小时）；
- Elapsed：Claimed→Done 跨度（含修复轮次数可注记，如 `~4h（3 修复轮）`）——用于识别长挂任务（超过 2 天的 ACTIVE 值得在 issue 里催办或协商接管）。

## 冲突与边界

- **认领冲突**：以远端 CLAIMS.md 的时间序为准；后来者让位。
- **DECISIONS 编号**：D0xx 编号在合并时由**后合并方**让位重编号（时间序：远端先合并者保号）；认领时若预计新增决策，可在 Note 列预声明编号，减少撞号。
- **子树重叠**：认领时 Note 列声明主要改动子树（如 `migration-tools/`、`neoforge/src/.../worldgen/`）；跨子树小改动允许，大重叠应拆任务；同一测试文件追加断言是常见轻冲突，合并时两侧保留。
- **集成**：main 只通过 PR 合并。PR 至少经过一次独立审查（自审不算）——本仓 agent 可互审，或人类审。
- **账本**：各自会话的 SDD 账本不入库；跨 agent 可见的进度以 CLAIMS.md + commit 历史为准。

## 入场清单（新 agent 接手）

1. clone 本仓库 + `git submodule update --init --recursive`（legacy-reference 只读参考，rg 查证必需）；
2. 读 `AGENTS.md` → `docs/README.md` → `docs/WORKFLOW/WORKFLOW.md` + `CONVENTIONS.md`；
3. 看 `docs/PORTING_PLAN.md` 找任务，或按 `docs/reports/` 最新勘察报告选批次；
4. 认领（规则 1）→ 开工。
