#!/usr/bin/env python3
"""End-to-end texture text mirror prototype: PNG -> TSL -> PNG(pixels).

Read-only on the repository; writes only under --out (must be inside .tmp/).

Usage:
    python .tmp/proto/mirror.py --out .tmp/texture-mirror --sample
    python .tmp/proto/mirror.py --out .tmp/texture-mirror --all-fluid
"""
from __future__ import annotations

import argparse
import hashlib
import json
import pathlib
import sys
import time

HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import png_codec  # noqa: E402
import tsl  # noqa: E402

TEX = pathlib.Path("neoforge/src/main/resources/assets/gt6modern/textures")

# A deliberate spread: monochrome, low-colour, high-colour, animated strip with iCCP,
# non-square armour sheet, and a byte-identical-across-families candidate.
SAMPLE = [
    "item/material_family/copper/billet.png",
    "item/material_family/copper/billet_overlay.png",
    "item/material_family/iron/billet.png",
    "block/material_family/brick/blockdust.png",
    "block/material_family/brick/blockdust_overlay.png",
    "block/machine/basicmachines/autoclave/overlay_active/front.png",
    "block/fluid/source/aerotheum.png",
    "block/fluid/source/dragonbreath.png",
    "block/fluid/source/oil.png",
    "armor/legacy/hazard_biochemgas/0.png",
]


def rel_id(rel: pathlib.Path) -> str:
    return rel.with_suffix("").as_posix()


def main(argv):
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", required=True)
    ap.add_argument("--sample", action="store_true", help="use the curated SAMPLE list")
    ap.add_argument("--all-fluid", action="store_true", help="every block/fluid/source PNG")
    ap.add_argument("--all-material-family", action="store_true",
                    help="every item/material_family PNG (8610 files)")
    ap.add_argument("--limit", type=int, default=0)
    args = ap.parse_args(argv)

    out = pathlib.Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    tsl_out = out / "tsl"
    tsl_out.mkdir(exist_ok=True)

    if args.sample:
        targets = [TEX / p for p in SAMPLE]
    elif args.all_fluid:
        targets = sorted((TEX / "block/fluid/source").glob("*.png"))
    elif args.all_material_family:
        targets = sorted((TEX / "item/material_family").rglob("*.png"))
    else:
        ap.error("pick a scope")
    targets = [t for t in targets if t.is_file()]
    if args.limit:
        targets = targets[: args.limit]

    rows = []
    failures = []
    by_pixels = {}
    t0 = time.time()
    decode_fail = 0

    for path in targets:
        rel = path.relative_to(TEX)
        try:
            img = png_codec.decode_png(path.read_bytes())
        except Exception as exc:  # noqa: BLE001 - report, never guess
            decode_fail += 1
            failures.append(f"{rel}: decode {type(exc).__name__}: {exc}")
            continue

        original = bytes(img.pixels)
        digest = hashlib.sha256(original).hexdigest()
        by_pixels.setdefault(digest, []).append(rel.as_posix())

        sid = rel_id(rel)
        sprite = tsl.sprite_from_pixels(sid, img.width, img.height, original)
        text = tsl.sprite_to_text(sprite)
        dest = tsl_out / (rel.as_posix() + ".tsl")
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(text, encoding="utf-8", newline="\n")

        back = tsl.sprite_from_text(text)
        w, h, pixels = tsl.render(back)
        same = (w, h) == (img.width, img.height) and bytes(pixels) == original
        if not same:
            failures.append(f"{rel}: render mismatch")

        png_roundtrip = None
        try:
            re_bytes = png_codec.encode_png(png_codec.Image(img.width, img.height, bytearray(original)))
            again = png_codec.decode_png(re_bytes)
            png_roundtrip = bytes(again.pixels) == original
            if not png_roundtrip:
                failures.append(f"{rel}: png roundtrip mismatch")
        except Exception as exc:  # noqa: BLE001
            failures.append(f"{rel}: encode {type(exc).__name__}: {exc}")

        rows.append({
            "path": rel.as_posix(),
            "size": f"{img.width}x{img.height}",
            "colours": len(sprite["palette"]),
            "encoding": sprite["encoding"],
            "tsl_bytes": len(text.encode("utf-8")),
            "png_bytes": path.stat().st_size,
            "pixel_identical": same,
            "png_roundtrip": png_roundtrip,
        })

    bindings = tsl_out / "bindings.tsv"
    with bindings.open("w", encoding="utf-8", newline="\n") as handle:
        handle.write("texture_path\tdescription\tpixel_sha256\n")
        for row in rows:
            handle.write(f"{row['path']}\t{row['path'].rsplit('.', 1)[0]}\t"
                         f"{hashlib.sha256(bytes(png_codec.decode_png((TEX / row['path']).read_bytes()).pixels)).hexdigest()[:16]}\n")

    summary = {
        "files": len(rows),
        "decode_fail": decode_fail,
        "pixel_identical": sum(1 for r in rows if r["pixel_identical"]),
        "png_roundtrip_ok": sum(1 for r in rows if r["png_roundtrip"]),
        "distinct_bitmaps": len(by_pixels),
        "duplicate_files": sum(len(v) - 1 for v in by_pixels.values()),
        "tsl_bytes": sum(r["tsl_bytes"] for r in rows),
        "png_bytes": sum(r["png_bytes"] for r in rows),
        "failures": failures,
        "seconds": round(time.time() - t0, 2),
        "rows": rows,
        "duplicate_groups": {k: v for k, v in by_pixels.items() if len(v) > 1},
    }
    (out / "summary.json").write_text(json.dumps(summary, indent=2, ensure_ascii=False),
                                      encoding="utf-8", newline="\n")

    print(f"files={summary['files']} decode_fail={summary['decode_fail']} "
          f"pixel_identical={summary['pixel_identical']} png_roundtrip={summary['png_roundtrip_ok']} "
          f"distinct={summary['distinct_bitmaps']} failures={len(failures)} "
          f"tsl={summary['tsl_bytes']}B png={summary['png_bytes']}B seconds={summary['seconds']}")
    for f in failures[:10]:
        print(f"  ! {f}")
    return 0 if not failures and decode_fail == 0 else 1


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
