# 资产、呈现与来源（`assets/`）

本目录记录**当前有效（LIVE）**的美术来源、许可与呈现规则。导入或改进任何资产前，先读 [`ASSET_PROVENANCE.md`](ASSET_PROVENANCE.md)，并遵守 [`../architecture/MATERIAL_PRESENTATION.md`](../architecture/MATERIAL_PRESENTATION.md) 与根 `AGENTS.md` 的资产交付门禁（#497）。

## 内容导航

| 页面 | 负责内容（Owns） |
| --- | --- |
| [`ASSET_PROVENANCE.md`](ASSET_PROVENANCE.md) | 资产来源与许可总账：每一项导入/自绘资产的出处、可追溯路径与校验信息 |
| [`MACHINE_VISUALS.md`](MACHINE_VISUALS.md) | 机器朝向、状态与必要的动态视觉 |
| [`STATIC_MATERIAL_TEXTURES.md`](STATIC_MATERIAL_TEXTURES.md) | 静态物质贴图系统（含 PXL 源与渲染期着色） |
| [`FLUID_PIPE_ASSET_PROVENANCE.md`](FLUID_PIPE_ASSET_PROVENANCE.md) | 长距离流体管道的源资产记录 |
| [`UI_COMPONENT_AUDIT.md`](UI_COMPONENT_AUDIT.md) | UI 组件审计记录 |
| [`advanced-button-assets.json`](advanced-button-assets.json) | `ASSET_PROVENANCE.md` §advanced button 引用的按钮资产清单（被来源文档直接链接） |

## 维护规则

- 新资产导入必须**同时**在 [`ASSET_PROVENANCE.md`](ASSET_PROVENANCE.md) 追加具名小节（出处、许可、逐文件映射/哈希），不得改写旧条目。
- PXL 源是自有与已导入像素美术的源格式（`neoforge/src/main/pxl/`），逐像素等价判据与增量规则见根 `AGENTS.md` 与 [`../reference/DECISIONS.md`](../reference/DECISIONS.md)（D192–D194）。
- 生成物与可重写数据不在这里：PXL 锁表与视觉族清单见 [`../evidence/README.md`](../evidence/README.md)；冻结的旧计划/报告见 [`../archive/README.md`](../archive/README.md)。
- 本目录不放生成的贴图产物或二进制资产本体，只放文档与清单。
