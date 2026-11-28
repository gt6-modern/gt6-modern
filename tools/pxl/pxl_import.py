#!/usr/bin/env python3
"""PXL 导入器 —— 开发辅助脚本，不参与构建、CI 或验收门禁。

Gradle 侧（`compilePxl` / `verifyPxl`）只用 Java 的 `texel-cli`；`check`、`build`
与 `qa/run-acceptance.sh` 都不会调用本脚本。它存在只是为了让「PNG → canonical PXL」
这一步可被人重演，而不是只能依赖一次性临时脚本（D193 修订）。

    # dry-run：只报告会写什么
    python tools/pxl/pxl_import.py --dirs block/fluid block/tree

    # 真正写 PXL，并追加缺失的 targets.tsv 行
    python tools/pxl/pxl_import.py --dirs block/fluid --write

    # 复现校验：用仓库 PNG 重新导入，与已提交的 PXL 逐字节比较
    python tools/pxl/pxl_import.py --check --dirs item block armor gui

约定：

* `textures/**/legacy/**` 是冻结区，**任意**路径段等于 `legacy` 都跳过
  （`armor/legacy` 曾因只检查首段而被误纳入，2026-11-21 评审 P1）。
* `{item,block}/material_family`（S3a 内容寻址去重）与 `item/form_shape`（S1 试点）
  由各自阶段拥有，默认跳过；`--include-dedup` 可强制处理。
* 像素口径是**原始采样**：灰度/索引 PNG 按存储值展开，不做色彩管理，与游戏侧
  stb_image 一致（D192）。
* 只依赖标准库，与 `tools/`、`qa/` 下既有 Python 辅助脚本同一约束。
"""

import argparse
import os
import struct
import sys
import zlib

TOKENS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxy"
SKIP_SEGMENTS = ("legacy",)
# 由去重/试点阶段拥有的目录，默认不参与本工具的批量导入。
OWNED_PREFIXES = ("item/material_family", "block/material_family", "item/form_shape")
TEXTURES = os.path.join(
    "neoforge", "src", "main", "resources", "assets", "gt6modern", "textures"
)
PXL_ROOT = os.path.join("neoforge", "src", "main", "pxl")
TARGETS = os.path.join(PXL_ROOT, "targets.tsv")


def _samples(row, count, depth):
    if depth == 8:
        return list(row[:count])
    out = []
    if depth == 4:
        for byte in row:
            out.extend((byte >> 4, byte & 0x0F))
    elif depth == 2:
        for byte in row:
            out.extend((byte >> 6, (byte >> 4) & 3, (byte >> 2) & 3, byte & 3))
    elif depth == 1:
        for byte in row:
            out.extend((byte >> bit) & 1 for bit in range(7, -1, -1))
    else:
        raise ValueError("unsupported bit depth %s" % depth)
    return out[:count]


def decode(path):
    """返回 (width, height, [(r,g,b,a), ...])，取原始采样，不做色彩管理。"""
    data = open(path, "rb").read()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("not a PNG: " + path)
    index = 8
    idat = b""
    width = height = depth = colour = None
    palette = None
    trns = None
    while index < len(data):
        (length,) = struct.unpack(">I", data[index : index + 4])
        kind = data[index + 4 : index + 8]
        chunk = data[index + 8 : index + 8 + length]
        index += 12 + length
        if kind == b"IHDR":
            width, height, depth, colour, _c, _f, _i = struct.unpack(
                ">IIBBBBB", chunk
            )
        elif kind == b"PLTE":
            palette = [
                (chunk[i], chunk[i + 1], chunk[i + 2])
                for i in range(0, len(chunk) - 2, 3)
            ]
        elif kind == b"tRNS":
            trns = chunk
        elif kind == b"IDAT":
            idat += chunk
        elif kind == b"IEND":
            break
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[colour]
    bits = channels * depth
    stride = (width * bits + 7) // 8
    bpp = max(1, bits // 8)
    raw = zlib.decompress(idat)
    rows = []
    previous = bytearray(stride)
    cursor = 0
    for _y in range(height):
        filter_type = raw[cursor]
        cursor += 1
        line = bytearray(raw[cursor : cursor + stride])
        cursor += stride
        if filter_type == 1:
            for x in range(bpp, stride):
                line[x] = (line[x] + line[x - bpp]) & 0xFF
        elif filter_type == 2:
            for x in range(stride):
                line[x] = (line[x] + previous[x]) & 0xFF
        elif filter_type == 3:
            for x in range(stride):
                left = line[x - bpp] if x >= bpp else 0
                line[x] = (line[x] + ((left + previous[x]) >> 1)) & 0xFF
        elif filter_type == 4:
            for x in range(stride):
                left = line[x - bpp] if x >= bpp else 0
                up = previous[x]
                up_left = previous[x - bpp] if x >= bpp else 0
                estimate = left + up - up_left
                da, db, dc = (
                    abs(estimate - left),
                    abs(estimate - up),
                    abs(estimate - up_left),
                )
                predictor = (
                    left if (da <= db and da <= dc) else (up if db <= dc else up_left)
                )
                line[x] = (line[x] + predictor) & 0xFF
        rows.append(bytes(line))
        previous = line

    pixels = []
    per_pixel = channels if depth == 8 else 1
    for y in range(height):
        values = _samples(rows[y], width * per_pixel, depth)
        for x in range(width):
            if colour == 3:
                slot = values[x]
                red, green, blue = palette[slot]
                alpha = trns[slot] if trns is not None and slot < len(trns) else 255
                pixels.append((red, green, blue, alpha))
            elif colour == 0:
                grey = values[x]
                alpha = 255
                if trns is not None and len(trns) >= 2:
                    if grey == struct.unpack(">H", trns[:2])[0]:
                        alpha = 0
                pixels.append((grey, grey, grey, alpha))
            elif colour == 2:
                red, green, blue = values[x * 3 : x * 3 + 3]
                pixels.append((red, green, blue, 255))
            elif colour == 4:
                grey, alpha = values[x * 2 : x * 2 + 2]
                pixels.append((grey, grey, grey, alpha))
            else:
                pixels.append(tuple(values[x * 4 : x * 4 + 4]))
    return width, height, pixels


def pxl_text(width, height, pixels):
    """按 PXL Core §3.7 的规范形式序列化；档位由 palette 长度派生（§4.5）。"""
    palette = []
    slot_of = {}
    for pixel in pixels:
        if pixel[3] == 0:
            continue
        key = "%02X%02X%02X%02X" % pixel
        if key not in slot_of:
            slot_of[key] = len(palette) + 1
            palette.append(key)
    if len(palette) <= 61:
        encoding, token_width, transparent = "char", 1, "."
    elif len(palette) <= 255:
        encoding, token_width, transparent = "index", 2, "00"
    else:
        encoding, token_width, transparent = "index4", 4, "0000"

    def token(slot):
        return TOKENS[slot - 1] if token_width == 1 else "%0*X" % (token_width, slot)

    grid = []
    for y in range(height):
        row = []
        for x in range(width):
            pixel = pixels[y * width + x]
            row.append(
                transparent
                if pixel[3] == 0
                else token(slot_of["%02X%02X%02X%02X" % pixel])
            )
        grid.append("".join(row))

    lines = [
        "{",
        '  "format": "PXL",',
        '  "version": 1,',
        '  "encoding": "%s",' % encoding,
        '  "width": %d,' % width,
        '  "height": %d,' % height,
        '  "palette": [',
    ]
    for position, colour in enumerate(palette):
        lines.append(
            '    "%s"%s' % (colour, "," if position < len(palette) - 1 else "")
        )
    lines += [
        "  ],",
        '  "layers": [',
        "    {",
        '      "name": "mask",',
        '      "blend": "normal",',
        '      "ops": [',
        "        {",
        '          "op": "grid",',
        '          "x": 0,',
        '          "y": 0,',
        '          "grid": [',
    ]
    for position, row in enumerate(grid):
        lines.append(
            '            "%s"%s' % (row, "," if position < len(grid) - 1 else "")
        )
    lines += ["          ]", "        }", "      ]", "    }", "  ]", "}"]
    return "\n".join(lines) + "\n"


def skipped(relative):
    parts = relative.split("/")
    if any(part in SKIP_SEGMENTS for part in parts):
        return True
    return any(relative.startswith(prefix + "/") for prefix in OWNED_PREFIXES)


def collect(directories, include_dedup):
    """返回 [(stem, sourcePath)]，stem 形如 `block/fluid/source/steam`。"""
    entries = []
    for directory in directories:
        base = os.path.join(TEXTURES, directory.replace("/", os.sep))
        if not os.path.isdir(base):
            raise SystemExit("not a texture directory: %s" % directory)
        for root, _dirs, names in os.walk(base):
            for name in sorted(names):
                if not name.endswith(".png"):
                    continue
                relative = (
                    os.path.relpath(os.path.join(root, name), TEXTURES)
                    .replace(os.sep, "/")
                )
                if include_dedup:
                    if any(part in SKIP_SEGMENTS for part in relative.split("/")):
                        continue
                elif skipped(relative):
                    continue
                entries.append((relative[:-4], os.path.join(root, name)))
    return sorted(entries)


def declared_artifacts():
    rows = set()
    if not os.path.exists(TARGETS):
        return rows
    for line in open(TARGETS, encoding="utf-8"):
        if not line.strip() or line.startswith("#"):
            continue
        fields = line.rstrip("\n").split("\t")
        if len(fields) >= 3:
            rows.add(fields[2])
    return rows


def main():
    parser = argparse.ArgumentParser(
        description="Import PNG textures into canonical PXL sources (development aid; "
                    "not part of the Gradle build or CI)."
    )
    parser.add_argument("--dirs", nargs="+", required=True,
                        help="texture dirs, e.g. block/fluid")
    parser.add_argument("--write", action="store_true",
                        help="write PXL and append missing target rows")
    parser.add_argument("--check", action="store_true",
                        help="compare committed PXL with a fresh import")
    parser.add_argument("--include-dedup", action="store_true",
                        help="also process material_family / item/form_shape")
    args = parser.parse_args()

    if args.write and args.check:
        raise SystemExit("--write and --check are mutually exclusive")

    entries = collect(args.dirs, args.include_dedup)
    if not entries:
        raise SystemExit("no PNG matched the requested directories")

    declared = declared_artifacts()
    mismatched = []
    written = 0
    additions = []
    for stem, source in entries:
        width, height, pixels = decode(source)
        text = pxl_text(width, height, pixels)
        pxl_path = os.path.join(PXL_ROOT, stem.replace("/", os.sep) + ".pxl")
        if args.check:
            if not os.path.exists(pxl_path):
                mismatched.append("%s: missing PXL source" % stem)
                continue
            committed = open(pxl_path, encoding="utf-8", newline="").read()
            if committed != text:
                mismatched.append("%s: committed PXL differs from a fresh import" % stem)
            continue
        if args.write:
            os.makedirs(os.path.dirname(pxl_path), exist_ok=True)
            with open(pxl_path, "w", encoding="utf-8", newline="\n") as handle:
                handle.write(text)
            written += 1
            out = "assets/gt6modern/textures/" + stem + ".png"
            if out not in declared:
                additions.append(
                    "%s\t%s\t%s\t-" % (stem.replace("/", "_"), stem + ".pxl", out)
                )
        else:
            print("would write", pxl_path)

    if args.check:
        if mismatched:
            print("\n".join(mismatched))
            print("reproducibility check failed for %d source(s)" % len(mismatched))
            return 1
        print("reproducibility check passed for %d source(s)" % len(entries))
        return 0

    if args.write:
        if additions:
            with open(TARGETS, "a", encoding="utf-8", newline="\n") as handle:
                for row in additions:
                    handle.write(row + "\n")
        print("wrote %d PXL source(s), appended %d target row(s)"
              % (written, len(additions)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
