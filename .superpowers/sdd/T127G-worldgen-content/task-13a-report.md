# Task 13a 报告 — T127G-W-I3a 下界装饰小特性（红粘土/下界石英/熔岩泉，D101）

> 本批由控制者直接实现（三次子代理早夭后接管）；验证门（独立 verifier：Nether 审计窗重基线 + WSL Docker 全量验收 + 文档数字核对）随后执行。

## 简报与切片
- 勘察 W-I-C 四条中拆出三条低风险（L599 nether.clay.red / L600 nether.netherquartz / L797 nether.fluid.lava）；nether.rocks（24 分支表）与 nether.nethercrystals（CrystalOres/Crag 依赖，R3/R6）另立 W-I3b。
- 前任实现者两次崩溃遗留：red_clay 注册（保留）、NetherRack 族半成品（已移 .tmp/wi3b-stash 供 3b 使用）。

## 实现
- core：NetherClay（列谓词 ~1/8、带 y33-34）、NetherQuartz（双带 40+0..199，修复前任负模数 bug：legacy get 返回 0..199）、NetherLavaSprings（L797 verbatim）。
- neoforge：Gt6NetherClayFeature / Gt6NetherQuartzFeature（目标 netherrack_netherquartz_ore）/ Gt6NetherLavaSpringFeature（body-only、**netherrack** 封壁 per legacy L69 DIM_NETHER 分支、独立 feature id）；Gt6Worldgen 注册 + 3×(configured+placed) JSON + 3 biome modifier（#minecraft:is_nether；spring 排序在 bedrock_ores 之后）。
- red_clay：decor 块 31→32、Gt6Blocks/Gt6Items/ItemStateAudit(6,269/133)/self-drops(3,064)/lang coverage(6,280) 锁更新；en "Red Clay" / zh 红粘土（T127H 复审）。

## 验证（实现侧实测）
- gradle test build check 全绿（223 neoforge + core 测试，含新 NetherDecorCatalogsTest 三锁）。
- runData 双跑幂等（第二次 0 写入；首跑仅新增 red_clay lang 键）。
- 账本生成器双跑字节一致 SHA-256 961e80c0f40343d29804e12ebf9973c59a10db41bcdb71905d8f1ce00fd57538（217 项：MIGRATED_NOW 16 / DEFERRED-MATERIAL 48 / DEFERRED-MACHINE 12 / PHASE_13_COMPAT 141）。

## WORKFLOW 自评四段
1. 旧据核实：NetherClay/Quartz/FluidSpring L69 分支、NoiseGenerator L49-51 全部实读（本会话）；D100 水线 31 复用。
2. 结构披露：cellular 噪声不逐字复刻（稳定世界种子抽取，D101 差异声明）；泉指示草不放置（D096/D100 延后）；3b 范围文件未入库。
3. 验证证据：如上；Nether 审计窗重基线（应仅新增 clay/quartz/spring 桶，基岩桶 bit 不变）与 Overworld digest 1e5c265f… 不变 —— **留给 verifier 独立复跑**（本报告不预填）。
4. 改进回流：子代理连续 3 次早夭（均发生在启动阅读阶段）→ 控制者接管实现；后续大批次应再拆小或由控制者分段实现。

## 验证门补证（控制者自跑，子代理基础设施早夭后接管）

- **Overworld 审计**：digest `1e5c265f…` 双跑逐位一致（与 D098/D100 基线相同，零扰动）。
- **Nether 审计**：双跑一致 digest `85fff1aec8c5a38716780c6f868a7af9e9a3aa6110b04fadb0f67c22fa0c0487`；对 W-I2 基线 `049576ed…` 差分精确闭合：+20,426 `netherrack_nether_quartz_ore`（≈121/区块，旧版逐列双带散点）、−16/−5/−2 niter/efrine/cinnabar 小矿与 −28 原版金矿（石英/红粘土先占宿主 + 泉体覆写，与旧版注册序同机制的竞争/覆写），总数 9,424→29,799。
- **审计首轮暴露并修复一个真 bug**：石英载体 id 误拼 `netherrack_netherquartz_ore`（材料路径实为 `nether_quartz`，D100）导致特性静默 no-op——空差分即探测信号；修复提交 `49d4b132`。
- **WSL Docker 全量验收：通过**（构建/单测 329+223/datagen 一致/专服 Phase 5-9/xvfb 300 秒客户端；JAR `696b187e…`）。过程性 QA 修复：`GT6_ACCEPTANCE_SERVER_SECONDS` 可配（默认 180 不变；负载机上 gradle --no-daemon 冷启 + 首世界创建两次复现 180s 超时，同 CLIENT_SECONDS 先例）。

## 状态契约
DONE（原 DONE_WITH_CONCERNS 的两项补证已闭环）