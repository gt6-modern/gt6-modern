# T127H-A 专用覆板资产锁定报告

日期：2026-08-27
范围：Redstone Emitter、Item Filter、Fluid Filter、Cover Controller 与 Shutter 的既有遗留美术资产。

## 实测清单

- 物品图标：5 个 PNG，来自 `gt.multiitem.technological/{1021,1023,1024,1025,1026}.png`。
- 方块表面：26 个 PNG：公共 `base` 1 个、`coverswitch` 2 个、`filteritem` 2 个、`filterfluid` 2 个、`shutter` 2 个、`redstoneemitter` 的 `underlay` 与 0–15 前景 17 个。
- 合计：31 个 PNG；专用回归测试以确定性的 modern-path → legacy-path 映射锁定每个文件的 SHA-256、逐字节相等性、PNG 解码、尺寸、颜色模型和 alpha 兼容性，并拒绝目录内任何额外或缺失 PNG。

## 来源与许可边界

所有 31 项均映射到固定遗留修订 `3703e40308c8c030763fd6297dea8b210d2a77b1` 的对应原始文件；来源为 `legacy-reference/LICENSE.assets` 与 `COPYING.assets` 所述默认 CC0 1.0 资产许可。此范围不含 GregTech 徽标或其衍生物。目录级 provenance 已在 `docs/topics/ASSET_PROVENANCE.md` 现有记录中完整列明，故本次未重复修改。

## 运行时引用与证据

测试精确白名单核验五个物品模型的顶层键仅为 `parent`、`textures` 且纹理键仅为 `layer0`，并逐个绑定对应现代路径。它还穷举并绑定 `SideAttachmentRenderer` 的五个 cover-ID 分支、全部八次 `texture(...)` 调用及状态 helper：基础层、两种过滤器状态、控制器双层、Shutter 双态和 Redstone Emitter `underlay + 0..15`；额外调用、未锁定路径、过滤器分支互换或状态范围放宽均会失败。

本报告仅完成资产 provenance/test closure。截图与完整 T127H 验收仍待后续任务完成，不能据此宣称 T127H 完成。
