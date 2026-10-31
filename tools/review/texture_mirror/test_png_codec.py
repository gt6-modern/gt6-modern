"""Self-check for ``.tmp/proto/png_codec.py`` (stdlib ``unittest`` only).

Run directly::

    python .tmp/proto/test_png_codec.py

It prints exactly one summary line at the end, e.g.::

    RESULT decode_ok=255 decode_fail=0 roundtrip_ok=20 roundtrip_fail=0 edge_ok=4

Exit code is 0 only when every test passed and no failure counter is non-zero.
"""

from __future__ import annotations

import struct
import unittest
import zlib
from pathlib import Path

import sys

sys.path.insert(0, str(Path(__file__).resolve().parent))

from png_codec import Image, PngError, decode_png, encode_png  # noqa: E402

REPO_ROOT = Path(__file__).resolve().parents[2]
TEXTURE_DIR = (
    REPO_ROOT
    / "neoforge"
    / "src"
    / "main"
    / "resources"
    / "assets"
    / "gt6modern"
    / "textures"
    / "block"
    / "fluid"
    / "source"
)

STATS = {
    "decode_ok": 0,
    "decode_fail": 0,
    "roundtrip_ok": 0,
    "roundtrip_fail": 0,
    "edge_ok": 0,
}


# ---------------------------------------------------------------------------
# helpers for crafting malformed PNGs
# ---------------------------------------------------------------------------

def _chunk(ctype: bytes, payload: bytes) -> bytes:
    return (
        struct.pack(">I", len(payload))
        + ctype
        + payload
        + struct.pack(">I", zlib.crc32(ctype + payload) & 0xFFFFFFFF)
    )


def _ihdr(width, height, bit_depth, color_type, interlace=0) -> bytes:
    return struct.pack(
        ">IIBBBBB", width, height, bit_depth, color_type, 0, 0, interlace
    )


def _synthetic(width, height, bit_depth, color_type, interlace=0,
               idat=b"") -> bytes:
    return b"".join((
        b"\x89PNG\r\n\x1a\n",
        _chunk(b"IHDR", _ihdr(width, height, bit_depth, color_type, interlace)),
        _chunk(b"IDAT", idat),
        _chunk(b"IEND", b""),
    ))


def _split(png: bytes):
    chunks = []
    pos = 8
    while pos < len(png):
        (length,) = struct.unpack(">I", png[pos:pos + 4])
        ctype = png[pos + 4:pos + 8]
        payload = png[pos + 8:pos + 8 + length]
        chunks.append((ctype, payload))
        pos += 12 + length
    return chunks


def _rebuild(chunks) -> bytes:
    return b"\x89PNG\r\n\x1a\n" + b"".join(_chunk(t, p) for t, p in chunks)


def gradient_image(width: int, height: int) -> Image:
    """Deterministic RGBA test image covering all channels, incl. alpha."""
    pixels = bytearray(width * height * 4)
    i = 0
    for y in range(height):
        for x in range(width):
            pixels[i] = (x * 255) // max(1, width - 1) if width > 1 else 0
            pixels[i + 1] = (y * 255) // max(1, height - 1) if height > 1 else 0
            pixels[i + 2] = (x * 7 + y * 13) & 0xFF
            pixels[i + 3] = 255 - ((x * 5 + y * 11) & 0xFF)
            i += 4
    return Image(width, height, pixels)


# ---------------------------------------------------------------------------
# 1. synthetic round trips
# ---------------------------------------------------------------------------

class TestSyntheticRoundtrip(unittest.TestCase):
    def _roundtrip(self, width, height):
        src = gradient_image(width, height)
        encoded = encode_png(src)
        # determinism: same Image -> identical bytes
        self.assertEqual(encoded, encode_png(src))
        decoded = decode_png(encoded)
        self.assertIsInstance(decoded, Image)
        self.assertEqual((decoded.width, decoded.height), (width, height))
        self.assertIsInstance(decoded.pixels, bytearray)
        self.assertEqual(len(decoded.pixels), width * height * 4)
        self.assertEqual(bytes(decoded.pixels), bytes(src.pixels))
        # re-encoding the decoded image must reproduce the same bytes
        self.assertEqual(encode_png(decoded), encoded)

    def test_16x16(self):
        self._roundtrip(16, 16)

    def test_1x1(self):
        self._roundtrip(1, 1)

    def test_17x13(self):
        self._roundtrip(17, 13)

    def test_64x32(self):
        self._roundtrip(64, 32)

    def test_encoded_structure(self):
        encoded = encode_png(gradient_image(5, 3))
        self.assertTrue(encoded.startswith(b"\x89PNG\r\n\x1a\n"))
        chunks = _split(encoded)
        self.assertEqual([t for t, _ in chunks], [b"IHDR", b"IDAT", b"IEND"])
        ihdr = chunks[0][1]
        self.assertEqual(struct.unpack(">IIBBBBB", ihdr),
                         (5, 3, 8, 6, 0, 0, 0))
        raw = zlib.decompress(chunks[1][1])
        self.assertEqual(len(raw), 3 * (5 * 4 + 1))
        for row in range(3):
            self.assertEqual(raw[row * 21], 0, "every scanline must use filter 0")

    def test_decode_rejects_non_bytes(self):
        with self.assertRaises(PngError):
            decode_png("not bytes")  # type: ignore[arg-type]


# ---------------------------------------------------------------------------
# 2. all real texture files
# ---------------------------------------------------------------------------

class TestRealFilesDecode(unittest.TestCase):
    def test_all_files_decode(self):
        self.assertTrue(TEXTURE_DIR.is_dir(), "missing %s" % TEXTURE_DIR)
        files = sorted(TEXTURE_DIR.glob("*.png"))
        self.assertEqual(len(files), 255, "expected 255 PNG files")
        failures = []
        for path in files:
            try:
                image = decode_png(path.read_bytes())
            except PngError as exc:
                STATS["decode_fail"] += 1
                failures.append("%s: %s" % (path.name, exc))
                continue
            except Exception as exc:  # noqa: BLE001 - report, do not crash
                STATS["decode_fail"] += 1
                failures.append("%s: unexpected %s: %s"
                                % (path.name, type(exc).__name__, exc))
                continue
            STATS["decode_ok"] += 1
            self.assertGreater(image.width, 0)
            self.assertGreater(image.height, 0)
            self.assertEqual(len(image.pixels),
                             image.width * image.height * 4)
        self.assertEqual(failures, [], "\n".join(failures))

    def test_aerotheum_dimensions(self):
        image = decode_png((TEXTURE_DIR / "aerotheum.png").read_bytes())
        self.assertEqual((image.width, image.height), (16, 512))


# ---------------------------------------------------------------------------
# 3. real file round trips (decode -> encode -> decode)
# ---------------------------------------------------------------------------

class TestRealFilesRoundtrip(unittest.TestCase):
    def test_twenty_files_roundtrip(self):
        files = sorted(TEXTURE_DIR.glob("*.png"))
        self.assertGreaterEqual(len(files), 20)
        step = max(1, len(files) // 20)
        sample = files[::step][:20]
        self.assertEqual(len(sample), 20)
        for path in sample:
            first = decode_png(path.read_bytes())
            second = decode_png(encode_png(first))
            try:
                self.assertEqual(first.width, second.width, path.name)
                self.assertEqual(first.height, second.height, path.name)
                self.assertEqual(bytes(first.pixels), bytes(second.pixels),
                                 path.name)
            except AssertionError:
                STATS["roundtrip_fail"] += 1
                raise
            STATS["roundtrip_ok"] += 1


# ---------------------------------------------------------------------------
# 4. edge cases
# ---------------------------------------------------------------------------

class TestEdgeCases(unittest.TestCase):
    def test_bad_crc(self):
        encoded = encode_png(gradient_image(8, 8))
        chunks = _split(encoded)
        broken = []
        for ctype, payload in chunks:
            if ctype == b"IDAT":
                corrupted = bytearray(payload)
                corrupted[0] ^= 0xFF
                # keep the original (now wrong) CRC in place
                broken.append((ctype, bytes(corrupted), False))
            else:
                broken.append((ctype, payload, True))
        png = b"\x89PNG\r\n\x1a\n" + b"".join(
            struct.pack(">I", len(p)) + t + p + struct.pack(
                ">I", zlib.crc32(t + p) & 0xFFFFFFFF
            )
            for t, p, _ in broken
        )
        with self.assertRaises(PngError):
            decode_png(png)
        STATS["edge_ok"] += 1

    def test_truncated_idat(self):
        encoded = encode_png(gradient_image(8, 8))
        chunks = _split(encoded)
        truncated = []
        for ctype, payload in chunks:
            if ctype == b"IDAT":
                truncated.append((ctype, payload[: max(2, len(payload) // 2)]))
            else:
                truncated.append((ctype, payload))
        with self.assertRaises(PngError):
            decode_png(_rebuild(truncated))
        STATS["edge_ok"] += 1

    def test_interlaced_header(self):
        with self.assertRaises(PngError) as ctx:
            decode_png(_synthetic(4, 4, 8, 6, interlace=1))
        self.assertIn("interlac", str(ctx.exception).lower())
        STATS["edge_ok"] += 1

    def test_bit_depth_16_header(self):
        with self.assertRaises(PngError) as ctx:
            decode_png(_synthetic(4, 4, 16, 6))
        self.assertEqual(str(ctx.exception), "unsupported bit depth 16")
        STATS["edge_ok"] += 1

    def test_bad_signature(self):
        with self.assertRaises(PngError):
            decode_png(b"not a png at all")

    def test_bad_crc_in_ignored_ancillary_is_tolerated(self):
        # 10 real GT6 textures ship a miscomputed iCCP CRC; ignoring a chunk we
        # never read must not fail the decode (see decode_png docstring).
        encoded = encode_png(gradient_image(4, 4))
        chunks = _split(encoded)
        out = [b"\x89PNG\r\n\x1a\n"]
        iccp = b"\x00\x00\x00garbage-profile"
        for ctype, payload in chunks:
            out.append(_chunk(ctype, payload))
            if ctype == b"IHDR":
                out.append(_chunk(b"iCCP", iccp))
        png = bytearray(b"".join(out))
        # corrupt the iCCP CRC (the 4 bytes after its payload)
        pos = png.index(b"iCCP") + 4 + len(iccp)
        png[pos] ^= 0xFF
        image = decode_png(bytes(png))
        self.assertEqual(bytes(image.pixels),
                         bytes(gradient_image(4, 4).pixels))

    def test_gray_trns_and_palette_paths(self):
        # 1-bit palette with tRNS, 2x2, filter 0
        palette = b"\xff\x00\x00\x00\xff\x00"
        rows = bytes([0x00, 0b01000000, 0x00, 0b10000000])
        png = b"".join((
            b"\x89PNG\r\n\x1a\n",
            _chunk(b"IHDR", _ihdr(2, 2, 1, 3)),
            _chunk(b"PLTE", palette),
            _chunk(b"tRNS", b"\x80"),  # index 0 -> alpha 0x80
            _chunk(b"IDAT", zlib.compress(rows, 6)),
            _chunk(b"IEND", b""),
        ))
        image = decode_png(png)
        self.assertEqual(
            bytes(image.pixels),
            bytes([0xFF, 0x00, 0x00, 0x80, 0x00, 0xFF, 0x00, 0xFF,
                   0x00, 0xFF, 0x00, 0xFF, 0xFF, 0x00, 0x00, 0x80]),
        )

    def test_gray8_trns_key(self):
        rows = bytes([0x00, 0x00, 0x40, 0x80])
        png = b"".join((
            b"\x89PNG\r\n\x1a\n",
            _chunk(b"IHDR", _ihdr(3, 1, 8, 0)),
            _chunk(b"tRNS", struct.pack(">H", 0x40)),
            _chunk(b"IDAT", zlib.compress(rows, 6)),
            _chunk(b"IEND", b""),
        ))
        image = decode_png(png)
        self.assertEqual(
            bytes(image.pixels),
            bytes([0, 0, 0, 255, 0x40, 0x40, 0x40, 0, 0x80, 0x80, 0x80, 255]),
        )

    def test_all_five_filters(self):
        # 3x5 RGB, one row per filter type; expectations hand-computed below.
        width = 3
        raw = bytearray()
        raw += bytes([0, 10, 20, 30, 40, 50, 60, 70, 80, 90])     # row 0 None
        raw += bytes([1, 10, 20, 30, 50, 70, 90, 120, 150, 180])  # row 1 Sub
        raw += bytes([2, 1, 2, 3, 4, 5, 6, 7, 8, 9])              # row 2 Up
        raw += bytes([3, 8, 10, 12, 14, 16, 18, 20, 22, 24])      # row 3 Average
        raw += bytes([4, 2, 2, 2, 3, 3, 3, 4, 4, 4])              # row 4 Paeth
        png = b"".join((
            b"\x89PNG\r\n\x1a\n",
            _chunk(b"IHDR", _ihdr(width, 5, 8, 2)),
            _chunk(b"IDAT", zlib.compress(bytes(raw), 6)),
            _chunk(b"IEND", b""),
        ))
        image = decode_png(png)
        self.assertEqual((image.width, image.height), (3, 5))
        expected_rows = [
            [10, 20, 30, 40, 50, 60, 70, 80, 90],                     # None
            [10, 20, 30, 60, 90, 120, 180, 240, 44],                  # Sub
            [11, 22, 33, 64, 95, 126, 187, 248, 53],                  # Up
            [13, 21, 28, 52, 74, 95, 139, 183, 98],                   # Average
            [15, 23, 30, 55, 77, 98, 143, 187, 102],                  # Paeth
        ]
        pixels = bytes(image.pixels)
        self.assertEqual(len(pixels), 3 * 5 * 4)
        for y, row in enumerate(expected_rows):
            got = []
            for value in pixels[y * 12:(y + 1) * 12]:
                got.append(value)
            expected = []
            for i in range(0, len(row), 3):
                expected.extend([row[i], row[i + 1], row[i + 2], 255])
            self.assertEqual(got, expected, "row %d" % y)


# ---------------------------------------------------------------------------
# runner: keep unittest, add the required summary line
# ---------------------------------------------------------------------------

def main() -> int:
    loader = unittest.TestLoader()
    suite = unittest.TestSuite()
    for case in (TestSyntheticRoundtrip, TestRealFilesDecode,
                 TestRealFilesRoundtrip, TestEdgeCases):
        suite.addTests(loader.loadTestsFromTestCase(case))

    result = unittest.TextTestRunner(verbosity=2).run(suite)

    print(
        "RESULT decode_ok=%d decode_fail=%d roundtrip_ok=%d "
        "roundtrip_fail=%d edge_ok=%d"
        % (
            STATS["decode_ok"],
            STATS["decode_fail"],
            STATS["roundtrip_ok"],
            STATS["roundtrip_fail"],
            STATS["edge_ok"],
        )
    )

    counters_clean = (
        STATS["decode_fail"] == 0
        and STATS["roundtrip_fail"] == 0
        and STATS["decode_ok"] == 255
        and STATS["roundtrip_ok"] == 20
    )
    return 0 if (result.wasSuccessful() and counters_clean) else 1


if __name__ == "__main__":
    sys.exit(main())
