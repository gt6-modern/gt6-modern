# 贴图文本镜像原型（TSL）— 试转报告

**日期：** 2026-10-31
**分支：** `review/texture-mirror-prototype`
**性质：** review 侧只读试转。不改真源、不接构建、不写 `src/**`，不占任何 B 包认领。
**方案文档：** `docs/topics/TEXTURE_TEXT_MIRROR.md`（PR #541）

---

## 1. 做了什么

三个纯标准库 Python 模块，跑通「PNG → 文本 → PNG 像素」闭环：

| 模块 | 行数 | 职责 |
|---|---|---|
| `tools/review/texture_mirror/png_codec.py` | 529 | 纯 `zlib`/`struct` 的 PNG 解码 + 确定性编码；不依赖 PIL |
| `tools/review/texture_mirror/tsl.py` | 529 | 像素 ⇄ 文本定义（palette / sprite / 三档编码 / 渲染器） |
| `tools/review/texture_mirror/mirror.py` | 161 | 端到端驱动：解码 → 转文本 → 回渲 → 逐像素比对 → 汇总 |

测试：`test_png_codec.py` 398 行、`test_tsl.py` 270 行、`test_tsl_index4.py` 89 行。

用纯标准库而不是 Pillow，是被数据逼出来的：`block/fluid/source` 有 12 个文件带 `iCCP`/`zTXt`，
一次基于 PIL 的普查把其中 10 个判成"损坏"（见 #543）。自写解码器对同一批文件 255/255 全部成功。

---

## 2. 验证结果

### 2.1 编解码器

```
RESULT decode_ok=255 decode_fail=0 roundtrip_ok=20 roundtrip_fail=0 edge_ok=4
```

- `block/fluid/source` **255/255** 解码成功（含 12 个 `iCCP` 文件），`aerotheum.png` = 16×512。
- 20 个真实文件做 decode → encode → decode，像素逐字节相同。
- 边界：坏 CRC、截断 IDAT、`interlace=1`、bit depth 16 全部按预期抛错。

### 2.2 文本格式

```
RESULT roundtrip=7 det=2 ops=1 layers=2 validation=3 failures=0
RESULT index4_roundtrip=1 tokens=1 determinism=1 boundaries=4 reject=1 failures=0
```

### 2.3 三个数据集

| 数据集 | 文件 | 解码失败 | 像素等价 | PNG 往返 | 不同位图 | 文本体积 | PNG 体积 | 倍数 | 耗时 |
|---|---|---|---|---|---|---|---|---|---|
| 精选样本（各子树取样） | 9 | 0 | **9/9** | 9/9 | 8 | 104,289 B | 26,278 B | **3.97×** | 0.19 s |
| `block/fluid/source` 全量 | 255 | 0 | **255/255** | 255/255 | 191（64 个重复） | 4,405,985 B | 1,384,026 B | **3.18×** | 8.17 s |
| `item/material_family` 前 400 | 400 | 0 | **400/400** | 400/400 | **131**（269 个重复） | 509,888 B | 102,862 B | **4.96×** | 2.88 s |

按 400 文件 / 2.88 s 的速度外推，`item/material_family` 全量 8,610 个文件约 **62 秒**。

---

## 3. 三个实测发现

### 3.1 两档编码不够，必须有第三档

首次跑 `--all-fluid` 直接崩在：

```
ValueError: index encoding holds at most 256 palette slots, got 336
```

触发文件 `block/fluid/source/dragonbreath.png`（16×512、**336 色**）。全库普查里颜色数最大值是 **2763**。
两档十六进制（1 字符 / 2 字符）撑不住流体渐变条，因此加了第三档：

| 非透明颜色数 | encoding | token |
|---|---|---|
| ≤ 61 | `char` | 单字符 |
| ≤ 255 | `index` | 2 位十六进制 |
| 更多 | **`index4`** | 4 位十六进制（上限 65536） |

全量 255 个流体条里只有 `dragonbreath.png` 一个需要 `index4`，但这一个就足以证明两档方案不成立。

### 3.2 文本比 PNG 大 3–5 倍

`item/material_family` 的 16×16 图，文本是 PNG 的 **4.96 倍**；流体条是 **3.18 倍**。
镜像不是替代品，也不会更省空间——它的价值只有"可读、可 diff"，这一点必须在文档里说清楚，免得被误当成压缩方案。

### 3.3 转写器还没有利用语言里的图元，这是最大的改进空间

现在 `mirror.py` 只把每张图写成 `grid`（逐像素）。而实测的重复率说明大量图根本不需要逐像素：

- `item/material_family` 400 个文件只有 **131 个不同位图**；
- 全库 **5,289 张单色图只来自 57 种颜色**——这类图本可以写成一行 `fill`。

语言里已经有 `fill` / `rect` / `line` / `mirror`，只是转写器没有用。下一步最划算的改动是：**整图纯色 → `fill` 一行；行/列同色段 → `rect`**，预计能把单色图的文本从数百字节压到几十字节，并让 diff 更容易读。

---

## 4. 复现

```bash
# 在仓库根目录
python tools/review/texture_mirror/test_png_codec.py
python tools/review/texture_mirror/test_tsl.py
python tools/review/texture_mirror/test_tsl_index4.py

python tools/review/texture_mirror/mirror.py --out .tmp/mirror-sample --sample
python tools/review/texture_mirror/mirror.py --out .tmp/mirror-fluid  --all-fluid
python tools/review/texture_mirror/mirror.py --out .tmp/mirror-mf     --all-material-family --limit 400
```

输出目录结构：`<out>/tsl/<原相对路径>.tsl` 与 `<out>/summary.json`、`<out>/tsl/bindings.tsv`。

---

## 5. 边界与未做

- **只读仓库**，只写自己的输出目录；不生成任何进入资源根的文件。
- **不接 Gradle / CI**，无 datagen provider、无 verify 任务。
- **不改台账、不改字节断言、不动 legacy 素材。**
- 未实现 `variant`（`extends`+`patch`）的转写：目前每个文件独立成 sprite，跨文件复用尚未收敛。
- 未做 `stamp`、未做 `.mcmeta` 帧语义（流体条按整张静态图处理）。
- 沙箱限制：本机 `.git/refs` 与 `tools/` 目录不可写，分支与文件均通过 GitHub API 建立；本地无 commit。

---

## 6. 结论

- **闭环成立**：三档编码 + 纯标准库编解码 + 逐像素回验，664 个样本文件（9 + 255 + 400）**零解码失败、零像素差异**。
- **两个必须带进方案文档的修正**：编码需要三档（不是两档）；文本体积是 PNG 的 3–5 倍，不能当作体积优化手段。
- **一个已知改进方向**：转写器应输出 `fill`/`rect` 而不是逐像素 `grid`，否则"可读"只兑现了一半——单色图现在是一大坨重复字符，读起来并不比 PNG 友好。
