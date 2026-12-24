# Task

P12-E05 — Survival M1 青铜固体燃烧箱 1102 / 蒸汽锅炉 1202 阶段交付。

状态：功能候选已实现，最终 test/build、资源同步和本类真实 GameTest 门禁通过，等待控制者终审与发布。P12-E05 保持 PARTIAL，未声明完整生存进度或玩家验收完成。

# Changed

- `core/.../machine/SolidBurningBox.java`、`SteamBoiler.java`：燃料、灰烬、HU、水、蒸汽、冷却、结垢和危险状态；纯语义版本化快照。
- `neoforge/.../machine/SurvivalSteamRuntime.java`：真实物品/流体能力、方向、HU 与蒸汽传递、服务器火焰与爆炸，以及原子保存恢复。
- `MachineBlock`、`MachineBlockEntity`、`Gt6MachineCapabilities`：仅 1102/1202 接入新运行时；玩家正面投煤/点火/取灰、空手取未燃燃料、水桶补水、空手锅炉读数、接触与拆除危险。
- `MachineBlockItem`、`StarterTranslations` 和生成语言：两个准确机器名、燃料说明、参数化锅炉状态，共增加 4 个双语键。
- `SurvivalSteamTest`、`SurvivalSteamRuntimeTest`、`SurvivalSteamGameTests`：语义/真实适配器/玩家流水线和供能链；三个 GameTest 使用独立 `survival_steam` 批次。`GeneratedStarterResourcesTest` 将完整覆盖计数明确增加 4，并检查打包的四键及状态参数。

# Legacy references

固定基线 `3703e40308c8c030763fd6297dea8b210d2a77b1`。

- `gregtech/tileentity/energy/generators/MultiTileEntityGeneratorSolid.java`：`onTick2`、物品槽、玩家/工具交互、HU 输出面、接触伤害；`MultiTileEntityGeneratorMetal.java`：继承运行时与呈现路径。
- `gregtech/tileentity/energy/converters/MultiTileEntityBoilerTank.java`：转换、冷却、结垢、流体面、HU 注入、接触、拆除和爆炸。
- `gregapi/recipes/maps/RecipeMapFurnaceFuel.java`：动态燃料及灰烬批次规则；`gregapi/data/CS.java`：`EU_PER_FURNACE_TICK`；`gregapi/data/MT.java` L1521–1522：煤/木炭燃烧目标；`gregapi/util/OM.java` L460–467：灰烬粉堆选择。
- `gregapi/util/WD.java`：`burn`/`fire`；`gregapi/util/UT.java`：`Code.scale`；`gregtech/loaders/b/Loader_MultiTileEntities.java` L524/L555/L586：1102、1202、1302 注册。

# Behavior preserved

煤/木炭每件为 1600 熔炉 tick × 25 GU × 75% = 30000 HU，灰烬质量 U/4 对应一个小堆深色灰烬/灰烬。燃烧每 tick 先花费 24 HU，再在低于 48 HU 时尝试续燃；未送出的热量仍消耗，进气和待输出灰烬可阻断续燃。

锅炉水量上限 4000 L，HU/蒸汽界限 480000；每 80 HU 转换 1 L 水为效率调整前 160 L 蒸汽，每 tick 最多 187 次。保留 128 tick 冷却计时、1536 HU / 3072 L 冷却损失和结垢。蒸汽超过 240000 L 才向上输出，通常最多 48 L/t，超过 360000 L 时最多 96 L/t。保留接触热、过热/满压和有压拆除/爆炸传播；不增加旧版此源中不存在的缺水回填爆炸。

实际操作需要先停止现有蒸汽机，让锅炉蓄压，再开启蒸汽机。测试在 460000 L 时启机；空手锅炉反馈给出当前水、蒸汽、上限与此操作提示。24 HU/t 经锅炉/引擎转换不能持续满足粉碎机 16 KU/t，因此这里是蓄压后的加工批次，不是持续满速供能声明。

# Intentional differences

见 D141。经控制者明确批准，本检查点仅支持原版煤/木炭并拒绝其他燃料；完整材料燃料/容器/Firestone 与批量灰烬映射继续开放。保存使用原子语义快照，持久化旧版重载时会重置的冷却计时；已有满压恢复态在再次转换前作为危险处理。NeoForge 使用即时爆炸生命周期；待输出灰烬随拆除掉落。

未完成范围包括旧版完整灭火/铲灰/凿子除垢工具、跨模组氧气规则和审核后的机器美术。已保留结垢运算。引擎和粉碎机生产代码未改。

# Validation

以下结果由控制者在 `192.168.88.9` 的隔离 Docker 环境取得；本机未运行 Gradle。

- 初始真实能力 RED：燃烧箱无物品槽、锅炉无水能力，2 项断言失败；随后核心和平台定向测试转绿。
- 独立审查的两项 Important 均先复现：危险快照再次转换越界；真实玩家空手流水线无法取灰/未燃燃料。修复后核心/平台定向测试 GREEN，23 秒。
- 最新两次 `runData`：20 秒 / 24 秒，第二次 `written: 0`。
- 批次隔离后的 66 项 GameTest 中，本类 3 项全部通过：煤/水→管道→现有蒸汽机→粉碎机、空手取灰、空手取未燃燃料。候选全量 GameTest 仍有 1 项既有 solar-roof 失败（expected 32, got 16），未修改该用例或放宽断言。
- 未修改的基线 `30c3782c` 运行 63 项 GameTest，同样复现 solar-roof（expected 32, got 16），并有 light-0/random-tick 用例失败；`baseline-gametest.log`，33 秒。由此确认屋顶失败在本变更之前已存在，全量 GameTest 不标记为通过。
- 供能链 GameTest 使用真实注册方块、玩家物品/水桶交互、实际能力和生产 ticker，并在燃烧/升压中替换恢复 BlockEntity。其加速 tick 和 BlockEntity 重载不等同于进程重启或玩家验收。
- 新增键计数与社区翻译协调产物已同步：保持完整覆盖率守卫，明确从 7358 增至 7362，并增加四键/参数检查。控制者已回写 3 个语言文件及 3 个社区 reviewed 派生产物。
- 最终远端 `test build`：GREEN，36 秒，52 个任务，包含全部固定源校验及 14727 个翻译条目校验。最终构建与资源门禁已通过。
- 独立整分支终审：0 Critical / 0 Important / 1 Minor；唯一 Minor 是 D141 状态仍写远端门禁待完成，已按上述真实结果修正文案。终审为只读静态审查，支持提交 PR 等待外部审核，不构成合并授权。

# Documentation updated

`docs/DECISIONS.md` D141、`docs/LEGACY_MAPPING.md`、`docs/PARITY_MATRIX.md` 和本报告。

# Risks / TODO

全量 GameTest 的既有屋顶失败已在未修改基线复现，作为遗留问题保留；不声称全量 GameTest 通过。本工作线真实运行门禁是本类 3 项 GameTest，其中保存验证为 BlockEntity 重载；不将其称为进程重启，也不额外设置锅炉整机进程重启为本检查点交付前提。计划中的质量线真实进程重启证据另列。上述工具/燃料/美术缺口和玩家验收不计为整包完成。

自评：独占 E05 范围、先查固定源再实现、RED→GREEN、远端测试和不自行发布的要求已遵守。主要偏离为获准燃料子集和 D141 生命周期现代化；主要风险是外部完整验收与未覆盖的工具/美术。流程建议：持续区分 BlockEntity 恢复、进程重启和玩家验收。

# Next task

控制者完成终审与 PR 发布；不开始下一个能力包。
