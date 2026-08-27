# T127G-W-I3c 下界晶体矿迁移报告

本批仅迁移 `nether.nethercrystals`（Loader L601）。现代 Feature 固定在原版下界，保留 50% 首掷跳过、31 水线向上预增量扫描、Nether Brick/非岩石拒绝、接触面下方晶种门槛、12 种固定顺序的 `StoneLayerNoise(seed,-1)` 选择，以及 1500 次、每次五个 RNG 调用的六向恰一邻居生长。

12 个现代晶体块分别具有稳定注册身份和 BlockItem；掉落为携带材料组件的 `ore_raw`，无 Fortune 为 2，有 Fortune 为 `2 + nextInt(fortune*2+2)`，经验为 `3 + nextInt(4)`。模型目前为项目内临时表现，最终美术仍归 T127H。

不实现 Crystalline Crag、生物群系映射、外维度、一般宝石配方或任何其他下界通道。账本仅将 `nd-nether.nethercrystals` 翻为 `MIGRATED_NOW`（D107）。
