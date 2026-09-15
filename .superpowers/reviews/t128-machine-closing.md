# T128 机判线收尾报告（t28：T128-CANDIDATE-REVIEW-3）+ needs-human 分域统计

- 分支：agent/dsh-glm/t128-candidate-review-3（stacked 链 t17←t23←t26←t28）

## 一、收尾批审计（全量 11/11，无抽样——全集即样本）

| 候选 | 裁定镜像 | T127G 账本行（legacy 引用） |
|---|---|---|
| nether.clay.red | MIGRATED | nd-nether.clay.red（Loader_Worldgen L599, D101） |
| nether.netherquartz | MIGRATED | nd-nether.netherquartz（L600, D101） |
| nether.nethercrystals | MIGRATED | nd-nether.nethercrystals（L601, D102/D107） |
| nether.rocks | MIGRATED | sr-nether.rocks（L619, D102） |
| nether.fluid.lava | MIGRATED | fs-nether.fluid.lava（L797, D101/D106） |
| ore.small.nikolite | MIGRATED | cond-ore.small.nikolite（L875, D098） |
| center.beacon/biomes/nexus/streets/testing | INTENTIONAL_DROP ×5 | dd-center.*（L646-L650, D123） |

核对：裁定方向 + 账本 symbol 一致 + 底层人工裁定带理由——11/11 全对（100%）。

## 二、转正与机判线终点

- resolutions/014-t128-machine-closing.json（decision T128-TRIAGE-3；MIGRATED 6 条带 target/testEvidence——引用各自批次的真实测试；DROP 5 条带 decision）
- ledger：UNREVIEWED 21,571 → **21,560**；MIGRATED 3,847 → 3,853；INTENTIONAL_DROP 0 → 5
- triage：**machineDecided = 0**——机判线关闭，剩余 UNREVIEWED 全部为 needs-human
- 三批累计：241（TRIAGE-1）+ 128（TRIAGE-2）+ 11（TRIAGE-3）= 380 = t17 机判总量，全部转正

## 三、needs-human 21,560 分域统计（下阶段规划供料）

### 按类别
| 类别 | 数量 |
|---|---|
| assets | 19,938 |
| recipes | 1,420 |
| worldgen | 198 |
| entities | 4 |

### 按原因（可对应未来批次）
| 原因 | 数量 | 建议下阶段批次 |
|---|---|---|
| 贴图 stem 不匹配任何已迁移符号 | 13,915 | 资产艺术批（T127H-VISUAL 扩展）或逐目录资产映射 |
| 机器面纹理（top/bottom/front/…） | 3,441 | 机器视觉批（按机器家族分片） |
| 数字 meta 纹理 | 1,915 | 随机器视觉批（宿主可解析后归并） |
| 逐条配方调用 | 1,376 | 配方迁移批（按 Loader/RecipeMap 分片） |
| 非纹理资产 | 667 | 资产批（models/sounds/lang 等） |
| 无 T127G 裁定行的 worldgen 注册 | 154 | worldgen 裁定补充批（多为未审计切片） |
| 无现代符号匹配的 recipe map | 44 | 机器/配方联合批（判定 map 是否 INTENTIONAL_DROP/延后） |
| 无机器可读映射的 worldgen 类 | 43 | worldgen 类映射批 |
| 实体类 | 4 | 实体批 |

## 四、守卫

- T128CandidateReview3Test：11 行批次（6 MIGRATED+5 DROP）、UNREVIEWED=21,560、machineDecided=0、候选清单空
- T128CandidateReview2Test 计数锁按批间演进松弛（≤21,571 上限+不可变 128 行）；batch1 同模式（≤21,699+241 行）
