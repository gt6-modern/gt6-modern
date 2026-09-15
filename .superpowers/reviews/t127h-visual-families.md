# T127H-VISUAL 视觉族截图验证产线 — 审阅报告（implementer-glm52-b，2026-08-30）

## 交付物
- `qa/derive-visual-families.js`：从 datagen 产物（blockstates + models/block parent 结构）确定性推导视觉族清单，写入 tracked manifest。
- `docs/reports/screenshots/visual-families-manifest.json`：8 族 / 795 方块全量清单，每族含 representative/members/screenshot/status 字段与可复现 captureCommand。
- `neoforge/src/test/.../VisualFamiliesManifestTest.java`：manifest 完整性防回归（族清单精确匹配 8 族、每族 ≥1 条、representative 的 blockstate 在 classpath 存在、成员总数 ≥790、脚本↔manifest 接线检查）。

## 视觉族清单（8 族，代表 id）
| 族 | 成员数 | 代表 |
|---|---|---|
| custom-element-cutout（矿石切面元素模型） | 512 | almandine_ore |
| plain-cube（cube_all 简方块） | 255 | asphalt |
| rotated-multi-variant（轴向/旋转多变体，原木族） | 13 | bluemahoe_log |
| liquid-fallback（液体回退模型） | 9 | gas_natural_gas |
| machine-oriented（facing+machine_state 机器族） | 2 | bronze_steam_engine |
| multipart-connection（管道多部件连接） | 2 | brass_item_pipe |
| cross-plant（十字植物） | 1 | glowtus |
| top-bottom-side（上/下/侧三层） | 1 | fluid_spring_indicator_grass |

## 截图状态：如实标注未实机
- 本 Windows 主机无法运行 Xvfb 视觉 QA 泳道（`qa/run-visual-qa.sh` 需要 Xvfb/openbox）；Docker 路线在 t4 已实测不可用（卷挂载路径翻译问题）。
- 全部 8 族条目 `status=pending-real-client`、`screenshot=null`，manifest `policy`/`captureCommand` 字段写明 Linux 宿主复现命令与补齐流程。
- 在 Linux 宿主执行 `bash qa/run-visual-qa.sh` 后，将各族截图放至 `docs/reports/screenshots/<family>.png` 并回填 manifest 的 screenshot/status 字段；完整性测试只锁清单结构，不锁截图文件（pending 合法）。

## 自动资源检查
全注册表自动资源检查已由 t15 的 AssetCoverageLockTest 达标（零机械缺口），本批不重复；两者共同构成 T127H 视觉验收面。

## 验证
- `VisualFamiliesManifestTest` 定向绿。
- `gradle test build` 两次独立调用全绿（见任务记录）。
- 推导脚本双跑字节一致（确定性 manifest）。
