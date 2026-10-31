"""Self-check for tsl.py -- standard library only.

Run with: python .tmp/proto/test_tsl.py
"""

import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import tsl

TALLY = {"roundtrip": 0, "det": 0, "ops": 0, "layers": 0, "validation": 0}


# --------------------------------------------------------------------------
# fixtures
# --------------------------------------------------------------------------

def _pixels(width, height, shade):
    """Build RGBA8 bytes; ``shade(x, y, index)`` returns a 4-tuple."""
    out = bytearray(width * height * 4)
    for y in range(height):
        for x in range(width):
            offset = (y * width + x) * 4
            out[offset:offset + 4] = bytes(shade(x, y, y * width + x))
    return out


def _alpha_mix(x, y, index):
    phase = index % 5
    if phase == 0:
        return (0, 0, 0, 0)              # canonical transparent
    if phase == 1:
        return (10, 20, 30, 0)           # alpha 0 but non-zero RGB
    if phase == 2:
        return (200, 100, 50, 128)       # half transparent
    if phase == 3:
        return (255, 255, 255, 255)
    return (1, 2, 3, 1)


def _roundtrip_cases():
    """(name, width, height, pixels) -- 7 round-trip subjects."""
    return [
        ("1x1-transparent", 1, 1, bytearray(4)),
        ("16x16-mono", 16, 16, bytes((0x8C, 0x4A, 0x2F, 0xFF)) * 256),
        (
            "16x16-three",
            16, 16,
            _pixels(16, 16, lambda x, y, i: (
                (255, 0, 0, 255), (0, 255, 0, 255), (0, 0, 255, 255),
            )[i % 3]),
        ),
        # 61 distinct colours: the last one that still fits "char".
        ("16x16-61colours", 16, 16, _pixels(16, 16, lambda x, y, i: ((i % 61) * 4, 0, 0, 255))),
        # 62 distinct colours: must flip to "index".
        ("16x16-62colours", 16, 16, _pixels(16, 16, lambda x, y, i: ((i % 62) * 4, 0, 0, 255))),
        # 200 distinct colours. Note: the brief names an 8x8 canvas, but 8x8 is
        # only 64 pixels and cannot hold 200 distinct colours, so the canvas is
        # widened to 20x10 = 200 pixels (one colour per pixel).
        ("20x10-200colours", 20, 10, _pixels(20, 10, lambda x, y, i: (i % 200, 0, 0, 255))),
        ("16x16-alpha", 16, 16, _pixels(16, 16, _alpha_mix)),
    ]


OPS_SPRITE = {
    "kind": "sprite",
    "id": "review/ops",
    "size": "4x4",
    "encoding": "char",
    "palette": {
        ".": "00000000",
        "0": "FF0000FF",
        "1": "00FF00FF",
        "2": "0000FFFF",
        "3": "FFFFFFFF",
    },
    "layers": [
        {
            "name": "base",
            "blend": "normal",
            "ops": [
                {"fill": "0"},
                {"rect": {"x": 1, "y": 1, "w": 2, "h": 2, "color": "1"}},
                {"pixel": {"x": 3, "y": 3, "color": "2"}},
                {"line": {"x1": 0, "y1": 0, "x2": 3, "y2": 0, "color": "3"}},
                {"mirror": "x"},
                {"erase": {"x": 0, "y": 1, "w": 1, "h": 2}},
            ],
        }
    ],
}

# Hand-computed by walking OPS_SPRITE op by op:
#   fill "0"          -> all red
#   rect 1,1,2,2 "1"  -> centre green
#   pixel 3,3 "2"     -> bottom-right blue
#   line 0,0 -> 3,0   -> top row white
#   mirror "x"        -> column 0 copied to column 3, column 1 to column 2
#                        (bottom row becomes all red again)
#   erase 0,1,1,2     -> left column of rows 1..2 cleared
OPS_EXPECTED = [
    "3333",
    ".110",
    ".110",
    "0000",
]


class TslTest(unittest.TestCase):

    # -- 1. composite round-trip -------------------------------------------
    def test_roundtrip(self):
        for name, width, height, pixels in _roundtrip_cases():
            with self.subTest(case=name):
                sprite = tsl.sprite_from_pixels("review/" + name, width, height, pixels)

                if name == "16x16-61colours":
                    self.assertEqual(sprite["encoding"], "char")
                elif name in ("16x16-62colours", "20x10-200colours"):
                    self.assertEqual(sprite["encoding"], "index")
                elif name == "16x16-three":
                    # palette follows first appearance; transparent always owns "."
                    self.assertEqual(
                        list(sprite["palette"].items()),
                        [
                            (".", "00000000"),
                            ("0", "FF0000FF"),
                            ("1", "00FF00FF"),
                            ("2", "0000FFFF"),
                        ],
                    )

                text = tsl.sprite_to_text(sprite)
                parsed = tsl.sprite_from_text(text)
                out_width, out_height, rendered = tsl.render(parsed)

                self.assertEqual((out_width, out_height), (width, height))
                self.assertEqual(bytes(rendered), bytes(pixels), name)
                TALLY["roundtrip"] += 1

    # -- 2. determinism ----------------------------------------------------
    def test_determinism(self):
        cases = [case for case in _roundtrip_cases()
                 if case[0] in ("16x16-61colours", "20x10-200colours")]
        self.assertEqual(len(cases), 2)
        for name, width, height, pixels in cases:
            with self.subTest(case=name):
                sprite = tsl.sprite_from_pixels("review/" + name, width, height, pixels)
                first = tsl.sprite_to_text(sprite).encode("utf-8")
                second = tsl.sprite_to_text(sprite).encode("utf-8")
                self.assertEqual(first, second)
                TALLY["det"] += 1

    # -- 3. op semantics ---------------------------------------------------
    def test_ops(self):
        width, height, rendered = tsl.render(OPS_SPRITE)
        self.assertEqual((width, height), (4, 4))
        palette = OPS_SPRITE["palette"]

        expected_bytes = bytearray()
        for y, row in enumerate(OPS_EXPECTED):
            self.assertEqual(len(row), 4)
            for x, slot in enumerate(row):
                offset = (y * 4 + x) * 4
                want = bytes.fromhex(palette[slot])
                self.assertEqual(
                    bytes(rendered[offset:offset + 4]), want,
                    "pixel (%d,%d) expected slot %r" % (x, y, slot),
                )
                expected_bytes += want

        self.assertEqual(bytes(rendered), bytes(expected_bytes))
        TALLY["ops"] += 1

    # -- 4. layers ---------------------------------------------------------
    def test_layers_normal(self):
        # opaque blue under alpha=128 red, normal blend:
        #   out_a = 128 + 255*(255-128)/255 = 255
        #   out_r = (255*128*255 + 0) / (255*255) = 128
        #   out_g = 0
        #   out_b = (0 + 255*255*127) / (255*255) = 127
        sprite = {
            "kind": "sprite",
            "id": "review/layers-normal",
            "size": "2x1",
            "encoding": "char",
            "palette": {".": "00000000", "0": "0000FFFF", "1": "FF000080"},
            "layers": [
                {"name": "base", "blend": "normal", "ops": [{"fill": "0"}]},
                {"name": "top", "blend": "normal", "ops": [{"fill": "1"}]},
            ],
        }
        width, height, rendered = tsl.render(sprite)
        self.assertEqual((width, height), (2, 1))
        self.assertEqual(bytes(rendered), bytes([128, 0, 127, 255]) * 2)
        TALLY["layers"] += 1

    def test_layers_multiply(self):
        # multiply: rgb = sr*dr/255 rounded, alpha = source alpha (128)
        #   r = (128*200 + 127) // 255 = 100
        #   g = (128*100 + 127) // 255 = 50
        #   b = (128*50  + 127) // 255 = 25
        sprite = {
            "kind": "sprite",
            "id": "review/layers-multiply",
            "size": "2x1",
            "encoding": "char",
            "palette": {".": "00000000", "0": "C86432FF", "1": "80808080"},
            "layers": [
                {"name": "base", "blend": "normal", "ops": [{"fill": "0"}]},
                {"name": "shade", "blend": "multiply", "ops": [{"fill": "1"}]},
            ],
        }
        width, height, rendered = tsl.render(sprite)
        self.assertEqual((width, height), (2, 1))
        self.assertEqual(bytes(rendered), bytes([100, 50, 25, 128]) * 2)
        TALLY["layers"] += 1

    # -- 5. format validation ---------------------------------------------
    def test_validation(self):
        pixels = bytes([255, 0, 0, 255, 0, 255, 0, 255, 255, 0, 0, 255, 0, 255, 0, 255])
        good = tsl.sprite_from_pixels("review/validation", 2, 2, pixels)
        good_text = tsl.sprite_to_text(good)

        # height in "size" disagrees with the number of grid rows
        wrong_rows = json.loads(good_text)
        wrong_rows["size"] = "2x4"
        with self.assertRaises(ValueError):
            tsl.sprite_from_text(json.dumps(wrong_rows))
        TALLY["validation"] += 1

        # unknown encoding
        wrong_encoding = json.loads(good_text)
        wrong_encoding["encoding"] = "hex"
        with self.assertRaises(ValueError):
            tsl.sprite_from_text(json.dumps(wrong_encoding))
        TALLY["validation"] += 1

        # palette is missing a slot the grid uses
        missing_slot = json.loads(good_text)
        del missing_slot["palette"]["0"]
        with self.assertRaises(ValueError):
            tsl.sprite_from_text(json.dumps(missing_slot))
        TALLY["validation"] += 1


def main():
    suite = unittest.TestLoader().loadTestsFromTestCase(TslTest)
    result = unittest.TextTestRunner(verbosity=2).run(suite)
    failures = len(result.failures) + len(result.errors)
    print(
        "RESULT roundtrip=%d det=%d ops=%d layers=%d validation=%d failures=%d"
        % (
            TALLY["roundtrip"],
            TALLY["det"],
            TALLY["ops"],
            TALLY["layers"],
            TALLY["validation"],
            failures,
        )
    )
    return 0 if result.wasSuccessful() and failures == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
