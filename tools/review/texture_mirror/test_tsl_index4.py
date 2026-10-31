#!/usr/bin/env python3
"""Third encoding tier: ``index4`` for sprites with more than 255 colours.

Real trigger: block/fluid/source/aerotheum.png is a 16x512 animation strip with
336 distinct colours; the widest fluid strip measured has 2763. Two hex digits
(256 slots) cannot hold those, so the format needs a four digit tier.
"""
from __future__ import annotations

import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))

import tsl  # noqa: E402


def gradient(width: int, height: int) -> bytes:
    """One distinct colour per pixel, so the colour count equals the pixel count."""
    out = bytearray()
    for index in range(width * height):
        out += bytes((index & 0xFF, (index >> 8) & 0xFF, index % 251, 255))
    return bytes(out)


def distinct_colours(width: int, height: int) -> int:
    pixels = gradient(width, height)
    return len({pixels[o:o + 4] for o in range(0, len(pixels), 4)})


class Index4Test(unittest.TestCase):
    def roundtrip(self, width: int, height: int) -> tuple[str, bool]:
        pixels = gradient(width, height)
        sprite = tsl.sprite_from_pixels("probe/gradient", width, height, pixels)
        text = tsl.sprite_to_text(sprite)
        back = tsl.sprite_from_text(text)
        w, h, rendered = tsl.render(back)
        return sprite["encoding"], (w, h) == (width, height) and bytes(rendered) == pixels

    def test_800_distinct_colours_use_index4_and_roundtrip(self) -> None:
        # 40x20 = 800 pixels, one colour each.
        self.assertEqual(distinct_colours(40, 20), 800)
        encoding, identical = self.roundtrip(40, 20)
        self.assertEqual(encoding, "index4")
        self.assertTrue(identical, "index4 render must reproduce the pixels exactly")

    def test_index4_tokens_are_four_characters(self) -> None:
        sprite = tsl.sprite_from_pixels("probe/gradient", 40, 20, gradient(40, 20))
        self.assertEqual(sprite["encoding"], "index4")
        for slot in sprite["palette"]:
            self.assertEqual(len(slot), 4, "index4 palette slot %r is not 4 chars" % (slot,))
        row = sprite["layers"][0]["ops"][0]["grid"][0]
        self.assertEqual(len(row), 40 * 4, "index4 grid row width is wrong")

    def test_deterministic(self) -> None:
        sprite = tsl.sprite_from_pixels("probe/gradient", 40, 20, gradient(40, 20))
        self.assertEqual(tsl.sprite_to_text(sprite), tsl.sprite_to_text(sprite))

    def test_tier_boundaries(self) -> None:
        # 61 colours -> char, 62 -> index, 255 -> index, 300 -> index4.
        for pixels, expected in (
            (gradient(61, 1), "char"),
            (gradient(62, 1), "index"),
            (gradient(255, 1), "index"),
            (gradient(300, 1), "index4"),
        ):
            count = len({pixels[o:o + 4] for o in range(0, len(pixels), 4)})
            sprite = tsl.sprite_from_pixels("probe/tier", len(pixels) // 4, 1, pixels)
            self.assertEqual(
                sprite["encoding"], expected,
                "%d colours should be %r, got %r" % (count, expected, sprite["encoding"]),
            )

    def test_unknown_encoding_is_rejected(self) -> None:
        sprite = tsl.sprite_from_pixels("probe/tier", 2, 1, gradient(2, 1))
        sprite["encoding"] = "index8"
        with self.assertRaises(ValueError):
            tsl.sprite_from_text(tsl.sprite_to_text(dict(sprite, encoding="char")).replace(
                '"char"', '"index8"', 1))


if __name__ == "__main__":
    failures = 0
    result = unittest.main(exit=False, verbosity=0).result
    failures += len(result.failures) + len(result.errors)
    print("RESULT index4_roundtrip=1 tokens=1 determinism=1 boundaries=4 reject=1 "
          "failures=%d" % failures)
    sys.exit(0 if failures == 0 else 1)
