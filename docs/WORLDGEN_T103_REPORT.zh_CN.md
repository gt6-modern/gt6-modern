# GT6 Modern T103 世界生成替代报告

## 结论

T103 已通过自动化硬门，可以进入下一任务 T110。新主世界中，原版铜、铁、
金的小矿簇与大型噪声矿脉都不会继续提供这些金属；GT6 自有矿石与确定性
大矿脉已经启用。原版方块注册、旧世界中的既有方块、命令用途和下界金矿均
未删除。

Amulet 图形检查按项目负责人的要求暂缓。本报告只声明服务器端生成、资源
打包和自动统计通过，不声明已经在 Amulet 中打开或保存过世界。

## 本批内容

- 注册普通/深板岩 Copper、Iron、Gold、Tin 共 8 个 GT6 矿石方块及物品。
- 增加 Gold 的 7 种 starter 形态和 Crusher 配方：1 Gold Ore → 2 Crushed
  Gold Ore，384 ticks，16 KU/t。
- 启用 4 个主世界、biome-agnostic 的 starter 矿脉；间距 3 chunks，出生点
  最小距离 16 blocks，指示石暂不启用。
- 移除原版 8 个 Overworld placed feature。
- 在 `raw_generation` 精确清理 Minecraft `OreVeinifier` 生成的 Copper Ore、
  Deepslate Iron Ore、Raw Copper Block 和 Raw Iron Block；清理发生在结构和
  普通 placed feature 之前，不会扫掉它们后来有意放置的同 ID 方块。
- GT6 只替换 `stone_ore_replaceables` 与 `deepslate_ore_replaceables`；没有
  原版方块 fallback，也不会主动替换未声明兼容的模组岩石。

## Starter 矿脉参数

| 矿脉 | Base-Y / 最大层 exclusive | Weight | Density | Size | 当前四层材料 |
|---|---:|---:|---:|---:|---|
| Copper | `[-48, -16)` | 80 | 4 | 24 | Copper |
| Gold | `[-40, -8)` | 5 | 3 | 16 | Gold |
| Iron | `[-32, 16)` | 120 | 4 | 24 | Iron |
| Tin | `[-8, 64)` | 170 | 5 | 24 | Tin |

Weight、Density、Size 保留自 GT6 对应 Copper、Gold、Iron、Cassiterite
注册；高度按现代负数世界逐条重划。由于 Pyrite、Chalcopyrite、Limonite、
Stannite、Cassiterite 等复合矿物尚未批量迁移，当前四个角色暂用对应直接
金属。这是明确的过渡内容，不是假装完整复合矿物链已经完成。

## 固定种子审计

- 模式：`gt6_replacement`
- Seed：`602214076000`
- 范围：X/Z chunks 64–76，各 169 chunks
- 高度：Y -64..319，32-block 分桶
- Structures：关闭
- 两轮精确摘要：
  `8e6f8f140aa950a3e18064d6678299b2a832c1bfeef31217e45cfef4853a9850`
- Configuration digest：
  `2e6f3b0f3a030334ae5db0af014d4161a56b2e6bf528c3f57df338b4eb544103`
- 两轮总数差：0
- 最大 block/Y/biome 桶差：0
- 确定性矿脉身份：25
- 第一次生成/扫描：13,971.151 ms / 423.894 ms
- 第二次生成/扫描：13,900.117 ms / 465.304 ms
- 最大单 chunk 样本：1,520.116 ms / 1,494.644 ms

| 方块 | 实际数量 |
|---|---:|
| `gt6modern:copper_ore` | 0 |
| `gt6modern:deepslate_copper_ore` | 7,521 |
| `gt6modern:gold_ore` | 0 |
| `gt6modern:deepslate_gold_ore` | 0 |
| `gt6modern:iron_ore` | 5,423 |
| `gt6modern:deepslate_iron_ore` | 10,009 |
| `gt6modern:tin_ore` | 46,727 |
| `gt6modern:deepslate_tin_ore` | 1,011 |
| 6 种原版主世界铜/铁/金矿合计 | 0 |
| `minecraft:raw_copper_block` | 0 |
| `minecraft:raw_iron_block` | 0 |
| `minecraft:nether_gold_ore`（主世界扫描） | 0 |

本窗口未选中 Gold 矿脉，符合 legacy weight 5 的稀有度；这不代表生成链
断裂。纯 Core 固定种子目录测试在更大确定性区域内要求 Copper、Gold、Iron、
Tin 四种定义都能被选中，Gold 的方块、资源、标签和加工配方也均已注册。
实际丰富度仍按原计划留给后续游玩测量调整。

## 审计器修正

T103 实跑发现并修复了三类不能靠单元测试假设的问题：

1. 候选矿脉中心可能位于当前 `WorldGenRegion` 外，直接读取其 biome 会导致
   `Requested chunk unavailable during world generation`。Starter 目录现明确
   限定为 biome-agnostic，并只读取当前可用 chunk；不强制加载邻区。
2. Minecraft 大型铜/铁噪声矿脉不是 placed feature，单移除 8 个 feature
   后仍出现 23 个 Copper Ore。现用早期、范围受限的 cleanup 同时清理其 raw
   metal block，门禁也显式跟踪这两个方块。
3. “边生成边扫描”会被后续邻区跨边界 feature 改写。现先完成全部区块，再
   扫描最终状态；复现 lane 单独固定 Minecraft 后台生成线程为 1。正常编译
   与 Docker 的 16 CPU / 32 GiB 上限不变。

## 尚未完成

- 最终 GT6 矿石贴图与材质系统属于 T110；当前模型仍引用可辨认但临时的
  Minecraft 纹理。
- 复合矿物、副产物、indicator rocks、最终掉落/Fortune 规则和长期平衡仍
  需要后续小批次与实际游玩验证。
- Amulet 只读 UI、截图和资源包展示未执行，不能从本报告推导为已验证。
