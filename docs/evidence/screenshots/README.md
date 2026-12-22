# 视觉族清单与截图证据（`evidence/screenshots/`）

本目录保存仍由 QA 工具维护的视觉族证据；与冻结归档不同，这里的清单会被确定性派生工具更新，截图在通过门禁的运行后发布。

| 页面 | 负责内容（Owns） |
| --- | --- |
| [`visual-families-manifest.json`](visual-families-manifest.json) | 由 `node qa/derive-visual-families.js` 从生成的 blockstates 确定性派生；`node qa/derive-visual-families.js --check` 做字节级新鲜度门禁（清单的 `policy` 文本嵌入本目录路径） |
| `t127h-family-*.png` | 由 `qa/run-visual-qa.sh` 在 Linux + Xvfb 车道通过所有门禁后发布；不得用旧截图或伪造清单 |
| [`t127h-capture-attestation.json`](t127h-capture-attestation.json) | 同一条车道在 PASS 后写入，绑定族代表、PNG 哈希与提交；部分族已被裁定撤回，保持 `pending-real-client` |

## 规则

- 永远不要手动编辑清单或 attestation；改模型或资产后重跑对应工具并提交生成结果。
- 相关消费者：`VisualFamiliesManifestTest`、[`../README.md`](../README.md)、[`../../guides/CI.md`](../../guides/CI.md)、[`../../coordination/windows/B04.md`](../../coordination/windows/B04.md)。移动本目录必须同步修改 `qa/derive-visual-families.js`、`qa/run-visual-qa.sh`、`VisualFamiliesManifestTest` 与相关文档路径。
- PXL 锁表在同级的 [`../data/`](../data/README.md)。
