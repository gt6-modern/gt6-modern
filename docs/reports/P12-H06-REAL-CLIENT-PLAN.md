# P12-H06 真实客户端视觉验收 —— 首批 9 族代表截图计划（T-H06-1）

- 分支：`agent/agents-steam/p12-h06-real-client`（基于 main a7ad07337）
- 结论来源：H06 可行性试点（本机 `gradlew :neoforge:runClient` 成功启动真实客户端并截屏主菜单，渲染正常非纯黑，截图存 `.wt/h06-pilot/mc-mainmenu-854x480.png`）

## 截屏方法

- 客户端：`gradlew :neoforge:runVisualQaClient`（既有 run 配置：用户名 `VisualQA`、1280x720、`--quickPlayMultiplayer` 自动连接本地服务器、gameDirectory 固定于 `neoforge/build/visual-qa/client`，不污染仓库工作树）。
- 服务器：`gradlew :neoforge:acceptanceServer`（--nogui，gameDir `neoforge/build/acceptance/runtime/server`），首启前写入 `eula.txt` 与 `server.properties`（`online-mode=false`、`gamemode=creative`、`force-gamemode=true`、RCON 127.0.0.1:25596 / 本地口令，与 `qa/run-visual-qa.sh` 相同）。
- 驱动：RCON（PowerShell 实现标准 RCON 二进制协议，替代脚本中的 perl/rcon.pl）执行 `setblock`/`tp ... facing ...`/`time set noon`/`weather clear`/`effect give ... night_vision` 等定点摆放与视角控制。
- 截屏：Windows 会话内 `SetWindowPos(HWND_TOPMOST)` 置顶客户端窗口 + GDI `CopyFromScreen` 按窗口矩形截取（试点已验证 PrintWindow 对 GL 表面白屏、SetForegroundWindow 被前台锁定拦截，置顶方案有效）。分辨率 1280x720（窗口含标题栏边框，截取后按内容区裁切到 1280x720 内容矩形）。
- 命名与存放：`docs/reports/screenshots/real-client/<family>.png`，family 取 `visual-families-manifest.json` 的 `families[].family` 字段。

## 9 族代表（main 当前 manifest）

| family | representative |
|---|---|
| cross-plant | bedrock_indicator_alpine_catchfly |
| custom-element-cutout | alexandrite_ore |
| liquid-fallback | gas_natural_gas |
| machine-oriented | bronze_steam_engine |
| multipart-connection | brass_item_pipe |
| plain-cube | asphalt |
| rotatable-pillar | bluemahoe_beam |
| single-variant | machine/fluid_tank/32077 |
| top-bottom-side | fluid_spring_indicator_grass |

摆放在世界出生点四周的展示墙（每族一块，同一截面便于定点观察），`tp VisualQA <x> <y> <z> facing ...` 定点逐族截屏。

## 资源重载证据

- 基线：客户端首次资源加载的 `client.log` 中 `ModelManager` 缺失纹理清单。
- 重载：RCON 执行 `/reload` 前后各抓取一次客户端日志缺失纹理集合，比对无新增；已知占位缺口（`nether_rock_indicator` 引用 vanilla ancient_debris/basalt、`form_ore_basalt` 引用 vanilla basalt、goat_horn 音效等）单独列表，不冒充通过。

## 边界

- 不修改生产代码与资产；仅新增本计划文档、截图与证据文件。
- 已知占位缺口清单随截图批次更新；未覆盖族/缺口在报告中如实标注。
