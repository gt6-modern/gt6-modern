# GT6 Modern 自动验收环境

## 目标

以后不再要求用户在每一个任务后重复手工摆机器、等待加工、退出世界再进入。`qa/run-acceptance.sh` 会在 Linux Docker 编译环境中完成大部分重复验收，并生成机器可读和中文报告。

统一入口：

```bash
bash qa/run-acceptance.sh
```

默认使用项目自己的 `neoforge/build/acceptance` 隔离目录，不读取或修改日常开发世界。

## 自动执行的层次

| 层次 | 自动检查内容 | 当前实现 |
|---|---|---|
| Core / JUnit | 配方、流体、能量、状态机、不变量 | 自动运行全部测试 |
| NeoForge / JUnit | 注册、NBT、能力、菜单、资源 | 自动运行全部测试 |
| Datagen | 生成资源与仓库内容一致 | `runData` 后检查差异 |
| 专用服务器 | 真正加载 NeoForge、模组和配方 | 等待服务器达到 `Done` |
| 真实世界场景 | 放置方块、写入物品、等待 tick、读取 NBT 并断言 | RCON 驱动隔离世界 |
| 保存重启 | 加工中保存、停止进程、重启同一世界、检查最终输出 | Phase 5 已覆盖 |
| 客户端冒烟 | 真实客户端资源重载、模型/纹理图集创建 | Xvfb 无界面运行 |

## Phase 5 当前场景

`qa/scenarios/phase5_powered_chain.sh` 自动验证：

1. 粉碎机在 0 KU 时暂停且不吞输入。
2. 青铜蒸汽机正面向粉碎机背面传递 KU。
3. 铜矿只生成一批 2 个粉碎铜矿。
4. 铁矿加工到中途后保存并关闭服务器。
5. 重启同一世界后进度不倒退，最终只生成一批 2 个铁粉。
6. 能量、物品和进度都来自真实服务器 BlockEntity NBT，而不是测试替身。

## 报告位置

每次执行会覆盖上一次临时验收世界，并在以下位置留下最新结果：

- `neoforge/build/acceptance/report/summary.md`
- `neoforge/build/acceptance/report/summary.json`
- `neoforge/build/acceptance/report/gradle-build.log`
- `neoforge/build/acceptance/report/datagen.log`
- `neoforge/build/acceptance/report/server-first.log`
- `neoforge/build/acceptance/report/server-restart.log`
- `neoforge/build/acceptance/report/client.log`

脚本失败时返回非零退出码，因此以后可以直接接入本地定时任务或 GitHub Actions，但当前不依赖 GitHub Actions。

## 如何增加新阶段测试

新增功能时优先按以下顺序处理：

1. 纯逻辑不变量写入 Core JUnit。
2. NBT、能力、菜单等平台边界写入 NeoForge JUnit。
3. 需要真实世界 tick、方向、方块邻接或重启的行为，加入新的 `qa/scenarios/*.sh` 场景。
4. 只把画面审美、动画是否自然、鼠标手感等无法稳定机器判定的内容留给里程碑人工测试。

## 仍需人工测试的内容

自动环境可以覆盖逻辑、服务端状态、保存恢复和客户端资源加载，但以下内容仍建议只在重要里程碑人工检查一次：

- 模型、纹理、动画是否好看或符合视觉预期。
- 鼠标点击、拖拽和界面布局的主观手感。
- 不同显卡/驱动上的真实渲染问题。
- 多个真人同时操作时的体验问题。

这类测试不会再安排在每个小任务后执行。
